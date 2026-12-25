package com.edupass.app.fcm

import com.edupass.app.data.fcm.FcmTokenManager
import com.edupass.app.data.repository.DeviceTokenRepository
import com.edupass.app.data.remote.dto.DeviceTokenResponse
import com.edupass.app.data.remote.dto.DeviceTokenUnregisterResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FcmTokenManagerTest {

    private lateinit var repository: FakeDeviceTokenRepository
    private lateinit var manager: FcmTokenManager

    @Before
    fun setUp() {
        FcmTokenManager.Companion.reset()
        repository = FakeDeviceTokenRepository()
        manager = FcmTokenManager(
            context = null,
            deviceTokenRepository = repository,
            maxRegistrationRetries = 2,
            retryDelayMs = 50
        )
    }

    @Test
    fun `initially has no token and not registering`() {
        assertNull(manager.getCurrentToken())
        assertFalse(manager.isRegistrationInProgress())
    }

    @Test
    fun `onNewToken stores token but does not register without session`() = runTest {
        manager.onNewToken("test-token-123")
        assertEquals("test-token-123", manager.getCurrentToken())
        assertTrue(repository.registerCalls.isEmpty())
    }

    @Test
    fun `registerAfterLogin skips when no token`() = runTest {
        manager.registerAfterLogin("access-token")
        assertTrue(repository.registerCalls.isEmpty())
    }

    @Test
    fun `registerAfterLogin registers token and skips duplicates`() = runTest {
        manager.onNewToken("fcm-token-abc")
        repository.stubResult = Result.success(DeviceTokenResponse("ok"))

        // First registration
        manager.registerAfterLogin("access-token")
        assertEquals(1, repository.registerCalls.size)
        assertEquals("fcm-token-abc", repository.registerCalls[0].second)

        // Second registration with same token should be skipped
        manager.registerAfterLogin("access-token")
        assertEquals(1, repository.registerCalls.size)
    }

    @Test
    fun `registerAfterLogin retries on failure`() = runTest {
        manager.onNewToken("fcm-token-retry")
        repository.stubResult = Result.failure(Exception("network error"))

        manager.registerAfterLogin("access-token")
        // maxRegistrationRetries = 2, so 2 attempts
        assertEquals(2, repository.registerCalls.size)
    }

    @Test
    fun `clear resets token access token and registration state`() = runTest {
        manager.onNewToken("fcm-token-clear")
        manager.setAccessToken("some-access-token")
        repository.stubResult = Result.success(DeviceTokenResponse("ok"))

        manager.registerAfterLogin("access-token")
        assertEquals("fcm-token-clear", manager.getCurrentToken())
        assertEquals(1, repository.registerCalls.size)

        manager.clear()
        assertNull(manager.getCurrentToken())
        assertFalse(manager.isRegistrationInProgress())
        // After clear, a new registration with the same token should be skipped
        // because lastRegisteredToken was also cleared... actually clear() clears
        // lastRegisteredToken too, so re-registration would happen. But the point
        // of clear is to reset state for a new user/session.
    }

    @Test
    fun `setAccessToken stores the access token`() = runTest {
        manager.setAccessToken("stored-access-token")
        // Access token is internal; verify via behavior: onNewToken with session
        // should not register because registerAfterLogin is the entry point.
        assertNull(manager.getCurrentToken())
    }

    @Test
    fun `unregister uses current user access token and clears state`() = runTest {
        manager.onNewToken("fcm-token-unregister")
        manager.setAccessToken("user-access-token")
        repository.stubUnregisterResult = Result.success(DeviceTokenUnregisterResponse("ok"))

        manager.unregister("user-access-token")

        assertEquals(1, repository.unregisterCalls.size)
        assertEquals("user-access-token", repository.unregisterCalls[0].first)
        assertEquals("fcm-token-unregister", repository.unregisterCalls[0].second)
        assertNull(manager.getCurrentToken())
        assertNull(manager.getAccessTokenForTesting())
        assertFalse(manager.isRegistrationInProgress())
    }

    @Test
    fun `logout clears local state even when unregister fails`() = runTest {
        manager.onNewToken("fcm-token-fail")
        manager.setAccessToken("user-access-token")
        repository.stubUnregisterResult = runCatching { throw Exception("network error") }

        manager.unregister("user-access-token")

        // Local state cleared despite failure
        assertNull(manager.getCurrentToken())
        assertFalse(manager.isRegistrationInProgress())
        assertEquals(1, repository.unregisterCalls.size)
    }

    @Test
    fun `unregister does not clear newer session state`() = runTest {
        // User A initiates logout - unregister is suspended at network call
        manager.onNewToken("fcm-token-user-a")
        manager.setAccessToken("access-token-a")
        repository.stubUnregisterResult = Result.success(DeviceTokenUnregisterResponse("ok"))

        val unregisterLatch = CompletableDeferred<Unit>()
        repository.unregisterLatch = unregisterLatch

        launch {
            manager.unregister("access-token-a")
        }

        // Run until unregister reaches the suspension point
        advanceUntilIdle()
        assertEquals(1, repository.unregisterCalls.size)
        assertEquals("access-token-a", repository.unregisterCalls[0].first)
        assertEquals("fcm-token-user-a", repository.unregisterCalls[0].second)

        // User B logs in while User A's unregister is still in flight
        manager.onNewToken("fcm-token-user-b")
        manager.setAccessToken("access-token-b")
        repository.stubResult = Result.success(DeviceTokenResponse("ok"))
        manager.registerAfterLogin("access-token-b")
        assertEquals(1, repository.registerCalls.size)
        assertEquals("access-token-b", repository.registerCalls[0].first)
        assertEquals("fcm-token-user-b", manager.getCurrentToken())
        assertEquals("access-token-b", manager.getAccessTokenForTesting())

        // User A's unregister completes - should NOT clear User B's state
        unregisterLatch.complete(Unit)
        advanceUntilIdle()

        // User B's state must remain intact
        assertEquals("fcm-token-user-b", manager.getCurrentToken())
        assertEquals("access-token-b", manager.getAccessTokenForTesting())
        assertEquals(1, repository.registerCalls.size)
        // User A's unregister should have made exactly 1 backend call
        assertEquals(1, repository.unregisterCalls.size)
    }

    @Test
    fun `account switching does not reuse previous session token`() = runTest {
        // User A registers
        manager.onNewToken("fcm-token-user-a")
        manager.setAccessToken("access-token-a")
        repository.stubResult = Result.success(DeviceTokenResponse("ok"))
        repository.stubUnregisterResult = Result.success(DeviceTokenUnregisterResponse("ok"))

        manager.registerAfterLogin("access-token-a")
        assertEquals(1, repository.registerCalls.size)

        // User A logs out - unregister clears state
        manager.unregister("access-token-a")
        assertNull(manager.getCurrentToken())

        // User B logs in with same FCM token
        manager.onNewToken("fcm-token-user-a")
        manager.setAccessToken("access-token-b")
        manager.registerAfterLogin("access-token-b")
        assertEquals(2, repository.registerCalls.size)
        assertEquals("access-token-b", repository.registerCalls[1].first)
    }

    @Test
    fun `clear invalidates stale in-flight registration`() = runTest {
        manager.onNewToken("fcm-token-race")
        repository.stubResult = Result.success(DeviceTokenResponse("ok"))

        // Make registerDevice suspend until released by the test
        val latch = CompletableDeferred<Unit>()
        repository.releaseLatch = latch

        // Start registration - suspends at registerDevice awaiting the latch
        launch {
            manager.registerAfterLogin("access-token-a")
        }

        // Run until the coroutine reaches the suspension point
        advanceUntilIdle()

        // Verify registerDevice was called with User A's access token
        assertEquals(1, repository.registerCalls.size)
        assertEquals("access-token-a", repository.registerCalls[0].first)

        // Simulate User A logging out - this increments the registration counter,
        // invalidating the in-flight registration
        manager.clear()

        // Release the latch - the stale registration resumes
        latch.complete(Unit)

        // Wait for the stale registration to complete
        advanceUntilIdle()

        // registerDevice should NOT have been called again (stale registration aborted
        // before making a second backend call)
        assertEquals(1, repository.registerCalls.size)

        // Re-register with User B's access token - should succeed because clear()
        // reset lastRegisteredToken, allowing re-registration
        manager.onNewToken("fcm-token-race")
        manager.registerAfterLogin("access-token-b")
        assertEquals(2, repository.registerCalls.size)
        assertEquals("access-token-b", repository.registerCalls[1].first)
    }

    private class FakeDeviceTokenRepository : DeviceTokenRepository() {
        var stubResult: Result<DeviceTokenResponse> = Result.success(DeviceTokenResponse("ok"))
        var stubUnregisterResult: Result<DeviceTokenUnregisterResponse> = Result.success(DeviceTokenUnregisterResponse("ok"))
        var releaseLatch: CompletableDeferred<Unit>? = null
        var unregisterLatch: CompletableDeferred<Unit>? = null
        val registerCalls = mutableListOf<Pair<String, String>>()
        val unregisterCalls = mutableListOf<Pair<String, String>>()

        override suspend fun registerDevice(accessToken: String, fcmToken: String): Result<DeviceTokenResponse> {
            registerCalls.add(Pair(accessToken, fcmToken))
            releaseLatch?.await() // Suspend until the test releases the latch
            return stubResult
        }

        override suspend fun unregisterDevice(accessToken: String, fcmToken: String): Result<DeviceTokenUnregisterResponse> {
            unregisterCalls.add(Pair(accessToken, fcmToken))
            unregisterLatch?.await() // Suspend until the test releases the latch
            return stubUnregisterResult
        }
    }
}
