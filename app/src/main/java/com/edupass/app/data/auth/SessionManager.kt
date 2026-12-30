package com.edupass.app.data.auth

import android.content.Context
import androidx.annotation.VisibleForTesting
import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.LoginResponse
import com.edupass.app.data.remote.dto.RefreshRequest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.util.concurrent.atomic.AtomicLong

sealed class SessionRestoreResult {
    data class Restored(val session: PersistedSession) : SessionRestoreResult()
    data object NoSession : SessionRestoreResult()
    data object AuthFailed : SessionRestoreResult()
    data class TransientError(
        val session: PersistedSession,
        val cause: Throwable?
    ) : SessionRestoreResult()
}

/**
 * Single source of truth for the authenticated Android session.
 *
 * Guarantees:
 * - Persists the complete [PersistedSession] via [SessionStorage] (Android Keystore AES-GCM).
 * - Restores sessions on startup and proactively refreshes expired access tokens.
 * - Uses a [Mutex] to guarantee single-flight refresh across concurrent API calls.
 * - Uses a monotonically increasing generation counter so a stale in-flight refresh
 *   cannot overwrite a newer login or resurrect a logged-out session.
 * - Clears persisted storage only on explicit logout ([clearSession]) or unrecoverable
 *   authentication failures (HTTP 401/403 from `/auth/refresh`), never on transient
 *   network or 5xx errors.
 * - Never logs access tokens or refresh tokens.
 */
class SessionManager internal constructor(
    private val storage: SessionStorage,
    private val refreshTokenCall: suspend (refreshToken: String) -> Result<LoginResponse>,
    private val clockEpochSeconds: () -> Long = { System.currentTimeMillis() / 1000L }
) {
    private val mutex = Mutex()
    private val sessionGeneration = AtomicLong(0)

    private val _currentSession = MutableStateFlow<PersistedSession?>(null)
    val currentSession: StateFlow<PersistedSession?> = _currentSession.asStateFlow()

    private val _unrecoverableAuthFailure = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val unrecoverableAuthFailure: SharedFlow<Unit> = _unrecoverableAuthFailure.asSharedFlow()

    /**
     * Persists a complete authenticated session after login and updates in-memory state.
     */
    suspend fun saveSession(session: PersistedSession) {
        mutex.withLock {
            sessionGeneration.incrementAndGet()
            storage.save(session)
            _currentSession.value = session
        }
    }

    /**
     * Updates the persisted and in-memory `mustChangePassword` flag (e.g., after
     * completing the mandatory password change flow).
     */
    suspend fun updateMustChangePassword(mustChangePassword: Boolean) {
        mutex.withLock {
            val current = _currentSession.value ?: return@withLock
            val updated = current.copy(
                mustChangePassword = mustChangePassword,
                profile = current.profile.copy(must_change_password = mustChangePassword)
            )
            storage.save(updated)
            _currentSession.value = updated
        }
    }

    /**
     * Restores the stored session during app startup before deciding navigation.
     *
     * - If no stored session exists, returns [SessionRestoreResult.NoSession].
     * - If the stored access token is still valid (outside the skew window), updates
     *   in-memory state and returns [SessionRestoreResult.Restored].
     * - If the stored access token is expired and a refresh token exists, attempts
     *   to refresh via `/api/v1/auth/refresh`:
     *   - On success: saves and returns [SessionRestoreResult.Restored].
     *   - On 401/403: clears storage & memory and returns [SessionRestoreResult.AuthFailed].
     *   - On transient error (IO / 5xx): keeps storage & memory intact and returns
     *     [SessionRestoreResult.TransientError] so the user is not kicked to login.
     */
    suspend fun restoreSession(): SessionRestoreResult {
        return mutex.withLock {
            val generationAtStart = sessionGeneration.get()
            val stored = storage.load() ?: run {
                _currentSession.value = null
                return@withLock SessionRestoreResult.NoSession
            }

            // Populate in-memory state before deciding whether to refresh
            _currentSession.value = stored

            if (!stored.isAccessTokenExpired(clockEpochSeconds())) {
                return@withLock SessionRestoreResult.Restored(stored)
            }

            if (stored.refreshToken.isBlank()) {
                clearInternal()
                return@withLock SessionRestoreResult.AuthFailed
            }

            when (val refreshOutcome = performRefreshLocked(stored, generationAtStart)) {
                is RefreshOutcome.Success -> SessionRestoreResult.Restored(refreshOutcome.session)
                RefreshOutcome.UnrecoverableAuthFailure -> SessionRestoreResult.AuthFailed
                is RefreshOutcome.TransientFailure ->
                    SessionRestoreResult.TransientError(stored, refreshOutcome.cause)
                RefreshOutcome.Discarded -> {
                    val latest = _currentSession.value
                    if (latest != null) SessionRestoreResult.Restored(latest)
                    else SessionRestoreResult.NoSession
                }
            }
        }
    }

    /**
     * Refreshes the access token after a protected API call returned HTTP 401.
     *
     * Safe for concurrent callers: if another request already refreshed the token
     * since [failedAccessToken] was sent, returns the new access token immediately
     * without issuing a duplicate `/auth/refresh` request.
     *
     * @return the fresh access token to retry with, or `null` if refresh failed or no
     *         session is active.
     */
    suspend fun refreshForUnauthorized(failedAccessToken: String): String? {
        return mutex.withLock {
            val current = _currentSession.value ?: return@withLock null
            val generationAtStart = sessionGeneration.get()

            // Another concurrent request already refreshed the token.
            if (current.accessToken != failedAccessToken && current.accessToken.isNotBlank()) {
                return@withLock current.accessToken
            }

            if (current.refreshToken.isBlank()) {
                clearInternal()
                _unrecoverableAuthFailure.tryEmit(Unit)
                return@withLock null
            }

            when (val outcome = performRefreshLocked(current, generationAtStart)) {
                is RefreshOutcome.Success -> outcome.session.accessToken
                RefreshOutcome.UnrecoverableAuthFailure -> {
                    _unrecoverableAuthFailure.tryEmit(Unit)
                    null
                }
                is RefreshOutcome.TransientFailure -> null
                RefreshOutcome.Discarded -> _currentSession.value?.accessToken
            }
        }
    }

    /**
     * Explicitly clears persisted and in-memory session state (logout).
     */
    suspend fun clearSession() {
        mutex.withLock {
            clearInternal()
        }
    }

    /**
     * Non-suspending synchronous clear helper for logout flows that immediately
     * update UI state; invalidates any in-flight refresh via generation bump.
     */
    fun clearSessionSync() {
        sessionGeneration.incrementAndGet()
        storage.clear()
        _currentSession.value = null
    }

    private fun clearInternal() {
        sessionGeneration.incrementAndGet()
        storage.clear()
        _currentSession.value = null
    }

    private sealed class RefreshOutcome {
        data class Success(val session: PersistedSession) : RefreshOutcome()
        data object UnrecoverableAuthFailure : RefreshOutcome()
        data class TransientFailure(val cause: Throwable?) : RefreshOutcome()
        data object Discarded : RefreshOutcome()
    }

    private suspend fun performRefreshLocked(
        current: PersistedSession,
        generationAtStart: Long
    ): RefreshOutcome {
        val result = try {
            refreshTokenCall(current.refreshToken)
        } catch (t: Throwable) {
            Result.failure(t)
        }

        // Discard if logout or another login occurred while refresh was in flight.
        if (sessionGeneration.get() != generationAtStart) {
            return RefreshOutcome.Discarded
        }

        return result.fold(
            onSuccess = { response ->
                if (response.access_token.isBlank() || response.refresh_token.isBlank()) {
                    clearInternal()
                    RefreshOutcome.UnrecoverableAuthFailure
                } else {
                    val now = clockEpochSeconds()
                    val expiresAt = resolveExpiryEpochSeconds(response, now)
                    val refreshed = current.copy(
                        accessToken = response.access_token,
                        refreshToken = response.refresh_token,
                        tokenType = response.token_type.ifBlank { current.tokenType },
                        expiresAtEpochSeconds = expiresAt,
                        mustChangePassword = response.must_change_password,
                        profile = current.profile.copy(
                            must_change_password = response.must_change_password
                        )
                    )
                    storage.save(refreshed)
                    _currentSession.value = refreshed
                    RefreshOutcome.Success(refreshed)
                }
            },
            onFailure = { err ->
                if (isUnrecoverableAuthError(err)) {
                    clearInternal()
                    RefreshOutcome.UnrecoverableAuthFailure
                } else {
                    // Preserve stored session on transient network/5xx errors.
                    RefreshOutcome.TransientFailure(err)
                }
            }
        )
    }

    private fun isUnrecoverableAuthError(error: Throwable): Boolean {
        return error is HttpException && (error.code() == 401 || error.code() == 403)
    }

    companion object {
        @Volatile
        private var instance: SessionManager? = null

        fun get(context: Context): SessionManager {
            return instance ?: synchronized(this) {
                instance ?: SessionManager(
                    storage = KeystoreSessionStorage(context.applicationContext),
                    refreshTokenCall = { refreshToken ->
                        try {
                            val response = ApiClient.authApiService.refreshSession(
                                RefreshRequest(refresh_token = refreshToken)
                            )
                            Result.success(response)
                        } catch (e: Exception) {
                            Result.failure(e)
                        }
                    }
                ).also { instance = it }
            }
        }

        fun resolveExpiryEpochSeconds(
            response: LoginResponse,
            nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
        ): Long? {
            return response.expires_at
                ?: response.expires_in?.let { nowEpochSeconds + it }
                ?: JwtExpiryParser.extractExpEpochSeconds(response.access_token)
        }

        @VisibleForTesting
        fun resetForTesting() {
            instance = null
        }
    }
}
