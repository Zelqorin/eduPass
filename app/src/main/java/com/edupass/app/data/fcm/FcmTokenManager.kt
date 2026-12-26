package com.edupass.app.data.fcm

import android.content.Context
import androidx.annotation.VisibleForTesting
import com.edupass.app.data.repository.DeviceTokenRepository
import com.google.firebase.messaging.FirebaseMessaging
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages the Firebase Cloud Messaging (FCM) registration token lifecycle.
 *
 * Responsibilities:
 * - Retrieve the current FCM token via [FirebaseMessaging]
 * - Receive token refresh callbacks from [EdupassFirebaseMessagingService]
 * - Retain the token when no authenticated session exists, and register it
 *   with the backend once the user logs in
 * - Prevent duplicate registration requests (only re-register when the token changes)
 * - Retry registration on network failure (configurable attempts)
 * - Invalidate in-flight registrations and unregistrations on logout/account
 *   switch to prevent stale operations from associating a token with the wrong user
 * - Never log complete FCM tokens or access tokens
 *
 * Thread-safe: All public methods are safe to call from any coroutine context.
 * Registration and unregistration are dispatched on [Dispatchers.Default].
 */
class FcmTokenManager internal constructor(
    private val context: Context?,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val maxRegistrationRetries: Int = 3,
    private val retryDelayMs: Long = 2000
) {

    private val TAG = "FcmTokenManager"

    /** The most recently retrieved FCM token (may be null). */
    @Volatile
    private var fcmToken: String? = null

    /** The last token that was successfully registered with the backend. */
    @Volatile
    private var lastRegisteredToken: String? = null

    /** The access token of the currently authenticated user (may be null). */
    @Volatile
    private var accessToken: String? = null

    /** Whether a registration is currently in flight. */
    @Volatile
    private var isRegistering = false

    /** Monotonically increasing registration ID used to invalidate stale in-flight registrations. */
    private val registrationCounter = AtomicLong(0)

    /** Monotonically increasing session generation used to invalidate stale unregistrations. */
    private val sessionGeneration = AtomicLong(0)

    /** Scope for launching registration coroutines. */
    private val scope = CoroutineScope(Dispatchers.Default)

    /**
     * Companion factory that creates (or returns) a singleton instance per Context.
     * In production this is obtained via dependency injection; for this codebase
     * a simple holder is sufficient.
     */
    companion object {
        @Volatile
        private var instance: FcmTokenManager? = null

        fun get(context: Context): FcmTokenManager {
            return instance ?: synchronized(this) {
                instance ?: FcmTokenManager(
                    context = context.applicationContext,
                    deviceTokenRepository = DeviceTokenRepository()
                ).also { instance = it }
            }
        }

        @VisibleForTesting
        fun reset() {
            instance = null
        }
    }

    /**
     * Sets the access token for the currently authenticated user.
     * Call this after a successful login so that token refreshes can register
     * the new token against the correct user account.
     *
     * Increments the session generation so that any in-flight unregister from
     * a previous session will detect it is stale and discard its cleanup.
     */
    fun setAccessToken(token: String?) {
        accessToken = token
        sessionGeneration.incrementAndGet()
    }

    /**
     * Clears the stored access token. Call this on logout or account switch.
     */
    fun clearAccessToken() {
        accessToken = null
        sessionGeneration.incrementAndGet()
    }

    /**
     * Initializes Firebase Cloud Messaging and retrieves the current token.
     * Should be called once during Application/Activity startup.
     *
     * After retrieving the token, if an access token is provided the device is
     * registered immediately. Otherwise the token is retained and registered
     * later via [registerAfterLogin].
     */
    suspend fun initialize(accessToken: String? = null) {
        if (accessToken != null) {
            this.accessToken = accessToken
            sessionGeneration.incrementAndGet()
        }

        val token = getToken()
        fcmToken = token
        val currentAccessToken = this.accessToken

        if (token != null && currentAccessToken != null && currentAccessToken.isNotBlank()) {
            val currentId = registrationCounter.incrementAndGet()
            registerToken(token, currentAccessToken, currentId)
        }
    }

    /**
     * Returns the current FCM token without triggering a network request.
     * Returns null if the token has not yet been retrieved.
     */
    fun getCurrentToken(): String? = fcmToken

    /**
     * Returns the current access token. For testing only.
     */
    @VisibleForTesting
    fun getAccessTokenForTesting(): String? = accessToken

    /**
     * Sets a new FCM token (called by [EdupassFirebaseMessagingService.onNewToken]).
     * If an access token is available, registers immediately; otherwise retains
     * the token for later registration via [registerAfterLogin].
     */
    fun onNewToken(token: String) {
        fcmToken = token
        val currentAccessToken = this.accessToken
        if (currentAccessToken != null && currentAccessToken.isNotBlank()) {
            val currentId = registrationCounter.incrementAndGet()
            scope.launch {
                registerToken(token, currentAccessToken, currentId)
            }
        }
    }

    /**
     * Registers the current FCM token with the backend. Should be called after
     * a successful user login. If no token has been retrieved yet, this is a
     * no-op. If the token is the same as the last registered one, registration
     * is skipped to prevent duplicate requests.
     *
     * Each call increments an internal registration counter so that if a
     * previous registration is still in flight when this method is called
     * (e.g. after logout and immediate re-login by another user), the stale
     * registration's completion is detected and its result discarded. This
     * prevents an old registration from incorrectly associating the device
     * token with the new user.
     *
     * @param accessToken the Supabase access token (Bearer)
     */
    suspend fun registerAfterLogin(accessToken: String) {
        this.accessToken = accessToken
        sessionGeneration.incrementAndGet()
        val token = fcmToken
        if (token == null || token.isBlank()) {
            return
        }
        if (lastRegisteredToken == token) {
            return
        }
        val currentId = registrationCounter.incrementAndGet()
        registerToken(token, accessToken, currentId)
    }

    /**
     * Clears the stored FCM token, access token, and registration state.
     * Should be called on logout or account switch so that a previous user's
     * token is not associated with another account.
     *
     * Calling [clear] also increments the session generation, which causes
     * any in-flight unregister from the previous session to detect that it
     * is stale and discard its cleanup upon completion.
     */
    fun clear() {
        fcmToken = null
        lastRegisteredToken = null
        accessToken = null
        isRegistering = false
        sessionGeneration.incrementAndGet()
        registrationCounter.incrementAndGet()
    }

    /**
     * Unregisters the current FCM token from the backend, then clears local
     * state. Should be called before [clear] during logout or account switch
     * so the server-side record is removed when possible.
     *
     * The unregister call is fire-and-forget with respect to logout: network
     * failures are logged but do not block the local logout flow. Local state
     * is only cleared if the session generation has not changed since the
     * unregister call began, ensuring that a newer session (e.g. another user
     * logging in) is not accidentally wiped by a stale unregister completion.
     *
     * @param accessToken the Supabase access token (Bearer) of the current user
     */
    suspend fun unregister(accessToken: String) {
        val token = fcmToken
        if (token == null || token.isBlank()) {
            return
        }
        this.accessToken = accessToken
        // Capture the session generation at the start of unregister. If the
        // session changes (another user logs in) while this network call is
        // in flight, the finally block will skip clearing local state.
        val unregisterGeneration = sessionGeneration.get()
        try {
            val result = deviceTokenRepository.unregisterDevice(accessToken, token)
            if (result.isFailure) {
                // Unregister failures are not fatal to logout; local state
                // is cleared regardless (if session hasn't changed). Errors
                // are swallowed silently to avoid logging tokens or crashing
                // the logout flow.
            }
        } catch (e: Exception) {
            // Swallow; logout proceeds regardless.
        } finally {
            // Only clear local state if no newer session has taken over.
            if (sessionGeneration.get() == unregisterGeneration) {
                clear()
            }
            // If the session generation changed, a newer session owns this
            // manager instance and its state must be preserved.
        }
    }

    /**
     * Returns whether a registration request is currently in flight.
     */
    fun isRegistrationInProgress(): Boolean = isRegistering

    private suspend fun registerToken(token: String, accessToken: String, registrationId: Long) {
        if (isRegistering) {
            return
        }
        isRegistering = true
        try {
            var lastError: Throwable? = null
            for (attempt in 1..maxRegistrationRetries) {
                // Abort if this registration has been invalidated by a
                // subsequent login/logout cycle.
                if (registrationCounter.get() != registrationId) {
                    return
                }

                try {
                    val result = deviceTokenRepository.registerDevice(accessToken, token)
                    if (result.isSuccess) {
                        // Double-check that this registration is still current
                        // before updating shared state.
                        if (registrationCounter.get() == registrationId) {
                            lastRegisteredToken = token
                        }
                        return
                    } else {
                        val err = result.exceptionOrNull() ?: Exception("Unknown error")
                        lastError = err
                    }
                } catch (e: Exception) {
                    lastError = e
                }

                if (attempt < maxRegistrationRetries) {
                    // Re-check validity before retrying.
                    if (registrationCounter.get() != registrationId) {
                        return
                    }
                    delay(retryDelayMs)
                }
            }
        } finally {
            // Only clear the in-flight flag if this registration is still current.
            // If a newer registration has taken over, leave isRegistering as-is
            // so the newer registration's finally block manages it.
            if (registrationCounter.get() == registrationId) {
                isRegistering = false
            }
        }
    }

    /**
     * Retrieves the current FCM token from Firebase. Runs on the caller's context.
     */
    private suspend fun getToken(): String? = withContext(Dispatchers.Default) {
        try {
            Tasks.await(FirebaseMessaging.getInstance().token)
        } catch (e: Exception) {
            null
        }
    }
}
