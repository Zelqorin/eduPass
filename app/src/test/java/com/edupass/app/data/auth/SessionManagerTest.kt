package com.edupass.app.data.auth

import com.edupass.app.data.remote.dto.LoginResponse
import com.edupass.app.data.remote.dto.StudentProfile
import com.edupass.app.data.remote.dto.UserProfile
import com.edupass.app.ui.notifications.NotificationNavigator
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger

class SessionManagerTest {

    private class InMemorySessionStorage : SessionStorage {
        var stored: PersistedSession? = null
        var clearCalls: Int = 0

        override fun save(session: PersistedSession) {
            stored = session
        }

        override fun load(): PersistedSession? = stored

        override fun clear() {
            stored = null
            clearCalls++
        }
    }

    private fun fakeJwt(expEpochSeconds: Long): String {
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"ES256","typ":"JWT"}""".toByteArray())
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"user-1","exp":$expEpochSeconds,"aud":"authenticated"}""".toByteArray())
        return "$header.$payload.sig"
    }

    private fun sampleProfile(role: String = "student", mustChangePassword: Boolean = false) =
        UserProfile(
            id = "user-1",
            college_id = if (role == "student") "22CSE1047" else "FAC101",
            full_name = "Test User",
            role = role,
            department_id = "dept-1",
            must_change_password = mustChangePassword,
            is_active = true
        )

    private fun sampleStudentProfile() = StudentProfile(
        roll_number = "22CSE1047",
        semester = 6,
        section = "A",
        section_id = "sec-1",
        department = "CSE",
        department_code = "CSE",
        academic_year = "2025-26",
        is_cr = false
    )

    private fun sampleSession(
        accessToken: String,
        refreshToken: String = "refresh-1",
        expiresAt: Long? = null,
        role: String = "student",
        mustChangePassword: Boolean = false
    ) = PersistedSession(
        accessToken = accessToken,
        refreshToken = refreshToken,
        tokenType = "bearer",
        expiresAtEpochSeconds = expiresAt,
        mustChangePassword = mustChangePassword,
        profile = sampleProfile(role = role, mustChangePassword = mustChangePassword),
        studentProfile = if (role == "student") sampleStudentProfile() else null
    )

    private fun httpException(code: Int): HttpException {
        val body = """{"detail":"Invalid or expired refresh token"}"""
            .toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<Any>(code, body))
    }

    @Test
    fun persistedSession_toString_neverLeaksTokens() {
        val session = sampleSession(
            accessToken = "super-secret-access-token",
            refreshToken = "super-secret-refresh-token",
            expiresAt = 1_800_000_000L
        )
        val text = session.toString()
        assertFalse(text.contains("super-secret-access-token"))
        assertFalse(text.contains("super-secret-refresh-token"))
    }

    @Test
    fun jwtExpiryParser_extractsExpClaim() {
        val jwt = fakeJwt(1_800_001_234L)
        assertEquals(1_800_001_234L, JwtExpiryParser.extractExpEpochSeconds(jwt))
        assertNull(JwtExpiryParser.extractExpEpochSeconds("not-a-jwt"))
    }

    @Test
    fun loginSave_andRestart_restoresCompleteSessionWithoutRefresh() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        val refreshCount = AtomicInteger(0)

        // First process saves session after login
        val managerBeforeKill = SessionManager(
            storage = storage,
            refreshTokenCall = {
                refreshCount.incrementAndGet()
                Result.failure(AssertionError("Should not refresh valid token"))
            },
            clockEpochSeconds = { now }
        )
        val saved = sampleSession(
            accessToken = fakeJwt(now + 3600),
            refreshToken = "refresh-valid",
            expiresAt = now + 3600
        )
        managerBeforeKill.saveSession(saved)

        // Simulate app process kill: brand new SessionManager instance sharing only storage
        val managerAfterKill = SessionManager(
            storage = storage,
            refreshTokenCall = {
                refreshCount.incrementAndGet()
                Result.failure(AssertionError("Should not refresh valid token"))
            },
            clockEpochSeconds = { now + 100 }
        )

        val result = managerAfterKill.restoreSession()
        assertTrue(result is SessionRestoreResult.Restored)
        val restored = (result as SessionRestoreResult.Restored).session
        assertEquals(saved.accessToken, restored.accessToken)
        assertEquals(saved.refreshToken, restored.refreshToken)
        assertEquals(saved.profile, restored.profile)
        assertEquals(saved.studentProfile, restored.studentProfile)
        assertEquals(0, refreshCount.get())
        assertEquals(restored, managerAfterKill.currentSession.value)
    }

    @Test
    fun restoreSession_noStoredSession_returnsNoSession() = runTest {
        val manager = SessionManager(
            storage = InMemorySessionStorage(),
            refreshTokenCall = { Result.failure(AssertionError("Unexpected refresh")) }
        )

        assertEquals(SessionRestoreResult.NoSession, manager.restoreSession())
        assertNull(manager.currentSession.value)
    }

    @Test
    fun restoreSession_expiredAccessToken_refreshesAndPersistsRotatedTokens() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        val expiredSession = sampleSession(
            accessToken = fakeJwt(now - 300),
            refreshToken = "old-refresh",
            expiresAt = now - 300
        )
        storage.save(expiredSession)

        val newAccess = fakeJwt(now + 3600)
        val refreshCount = AtomicInteger(0)
        val manager = SessionManager(
            storage = storage,
            refreshTokenCall = { token ->
                assertEquals("old-refresh", token)
                refreshCount.incrementAndGet()
                Result.success(
                    LoginResponse(
                        access_token = newAccess,
                        refresh_token = "new-refresh",
                        token_type = "bearer",
                        must_change_password = false,
                        expires_at = now + 3600,
                        expires_in = 3600
                    )
                )
            },
            clockEpochSeconds = { now }
        )

        val result = manager.restoreSession()
        assertTrue(result is SessionRestoreResult.Restored)
        val restored = (result as SessionRestoreResult.Restored).session
        assertEquals(1, refreshCount.get())
        assertEquals(newAccess, restored.accessToken)
        assertEquals("new-refresh", restored.refreshToken)
        assertEquals(expiredSession.profile, restored.profile)
        assertEquals(expiredSession.studentProfile, restored.studentProfile)
        assertEquals(newAccess, storage.stored?.accessToken)
        assertEquals("new-refresh", storage.stored?.refreshToken)
    }

    @Test
    fun restoreSession_invalidOrRevokedRefreshToken_clearsSessionAndReturnsAuthFailed() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        storage.save(
            sampleSession(
                accessToken = fakeJwt(now - 300),
                refreshToken = "revoked-refresh",
                expiresAt = now - 300
            )
        )

        val manager = SessionManager(
            storage = storage,
            refreshTokenCall = { Result.failure(httpException(401)) },
            clockEpochSeconds = { now }
        )

        assertEquals(SessionRestoreResult.AuthFailed, manager.restoreSession())
        assertNull(storage.stored)
        assertNull(manager.currentSession.value)
        assertEquals(1, storage.clearCalls)
    }

    @Test
    fun restoreSession_transientNetworkError_preservesStoredSession() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        val stored = sampleSession(
            accessToken = fakeJwt(now - 300),
            refreshToken = "valid-refresh",
            expiresAt = now - 300
        )
        storage.save(stored)

        val manager = SessionManager(
            storage = storage,
            refreshTokenCall = { Result.failure(IOException("No internet")) },
            clockEpochSeconds = { now }
        )

        val result = manager.restoreSession()
        assertTrue(result is SessionRestoreResult.TransientError)
        assertNotNull(storage.stored)
        assertEquals(0, storage.clearCalls)
        assertEquals(stored, manager.currentSession.value)
    }

    @Test
    fun concurrentUnauthorizedCalls_performSingleFlightRefresh() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        val staleAccess = fakeJwt(now - 10)
        val refreshedAccess = fakeJwt(now + 3600)
        val refreshCount = AtomicInteger(0)

        val manager = SessionManager(
            storage = storage,
            refreshTokenCall = {
                refreshCount.incrementAndGet()
                delay(50)
                Result.success(
                    LoginResponse(
                        access_token = refreshedAccess,
                        refresh_token = "rotated-refresh",
                        token_type = "bearer",
                        must_change_password = false,
                        expires_at = now + 3600
                    )
                )
            },
            clockEpochSeconds = { now }
        )
        manager.saveSession(sampleSession(accessToken = staleAccess, refreshToken = "initial-refresh"))

        val tokens = (1..5).map {
            async { manager.refreshForUnauthorized(staleAccess) }
        }.awaitAll()

        assertEquals(1, refreshCount.get())
        assertTrue(tokens.all { it == refreshedAccess })
        assertEquals(refreshedAccess, manager.currentSession.value?.accessToken)
        assertEquals("rotated-refresh", storage.stored?.refreshToken)
    }

    @Test
    fun unauthorizedRefresh_withRevokedToken_emitsUnrecoverableAuthFailureAndClears() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        val staleAccess = fakeJwt(now - 10)
        val manager = SessionManager(
            storage = storage,
            refreshTokenCall = { Result.failure(httpException(403)) },
            clockEpochSeconds = { now }
        )
        manager.saveSession(sampleSession(accessToken = staleAccess, refreshToken = "revoked"))

        var failureEmitted = false
        val listener = launch(start = CoroutineStart.UNDISPATCHED) {
            manager.unrecoverableAuthFailure.first()
            failureEmitted = true
        }

        val refreshed = manager.refreshForUnauthorized(staleAccess)
        listener.join()

        assertNull(refreshed)
        assertTrue(failureEmitted)
        assertNull(storage.stored)
        assertNull(manager.currentSession.value)
    }

    @Test
    fun explicitLogout_clearsSessionAndBlocksInFlightRefreshResurrection() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        val staleAccess = fakeJwt(now - 10)
        val manager = SessionManager(
            storage = storage,
            refreshTokenCall = {
                delay(100)
                Result.success(
                    LoginResponse(
                        access_token = fakeJwt(now + 3600),
                        refresh_token = "should-be-discarded",
                        token_type = "bearer",
                        must_change_password = false,
                        expires_at = now + 3600
                    )
                )
            },
            clockEpochSeconds = { now }
        )
        manager.saveSession(sampleSession(accessToken = staleAccess, refreshToken = "active"))

        val refreshJob = async { manager.refreshForUnauthorized(staleAccess) }
        delay(20)
        manager.clearSessionSync()

        val result = refreshJob.await()
        assertNull(result)
        assertNull(storage.stored)
        assertNull(manager.currentSession.value)
    }

    @Test
    fun updateMustChangePassword_persistsAcrossRestart() = runTest {
        val storage = InMemorySessionStorage()
        val now = 1_800_000_000L
        val manager = SessionManager(
            storage = storage,
            refreshTokenCall = { Result.failure(AssertionError("Unexpected refresh")) },
            clockEpochSeconds = { now }
        )
        manager.saveSession(
            sampleSession(
                accessToken = fakeJwt(now + 3600),
                refreshToken = "refresh-1",
                expiresAt = now + 3600,
                mustChangePassword = true
            )
        )

        manager.updateMustChangePassword(false)

        val restored = (SessionManager(
            storage = storage,
            refreshTokenCall = { Result.failure(AssertionError("Unexpected refresh")) },
            clockEpochSeconds = { now }
        ).restoreSession() as SessionRestoreResult.Restored).session

        assertFalse(restored.mustChangePassword)
        assertFalse(restored.profile.must_change_password)
    }

    @Test
    fun notificationDeepLinks_studentAndFacultyTargetsStillResolve() {
        assertEquals(
            NotificationNavigator.DEST_PASSES,
            NotificationNavigator.destinationKey("permission_approved", "req-1", "student")
        )
        assertEquals(
            NotificationNavigator.DEST_STUDENT_REQUEST_DETAIL,
            NotificationNavigator.destinationKey("permission_rejected", "req-1", "student")
        )
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REVIEW_REQUEST,
            NotificationNavigator.destinationKey("permission_submitted", "req-2", "faculty")
        )
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REQUESTS,
            NotificationNavigator.destinationKey("permission_submitted", null, "faculty")
        )
    }
}
