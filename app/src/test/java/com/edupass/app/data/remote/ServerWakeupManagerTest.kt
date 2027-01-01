package com.edupass.app.data.remote

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerWakeupManagerTest {

    @After
    fun tearDown() {
        ServerWakeupManager.resetForTesting()
    }

    @Test
    fun `fast request never sets waking up state`() = runBlocking {
        ServerWakeupManager.resetForTesting(delayMs = 150L)

        ServerWakeupManager.onRequestStarted()
        delay(30L)
        assertFalse(ServerWakeupManager.isServerWakingUp.value)
        ServerWakeupManager.onRequestFinished()

        delay(200L)
        assertFalse(ServerWakeupManager.isServerWakingUp.value)
    }

    @Test
    fun `slow request raises waking up state and clears when all finish`() = runBlocking {
        ServerWakeupManager.resetForTesting(delayMs = 80L)

        ServerWakeupManager.onRequestStarted()
        ServerWakeupManager.onRequestStarted()
        delay(140L)
        assertTrue(ServerWakeupManager.isServerWakingUp.value)

        // One request completes, another is still pending -> stay visible
        ServerWakeupManager.onRequestFinished()
        assertTrue(ServerWakeupManager.isServerWakingUp.value)

        // Last request completes -> dismiss immediately
        ServerWakeupManager.onRequestFinished()
        assertFalse(ServerWakeupManager.isServerWakingUp.value)
    }

    @Test
    fun `extra finish calls never push counter negative`() = runBlocking {
        ServerWakeupManager.resetForTesting(delayMs = 80L)

        ServerWakeupManager.onRequestFinished()
        ServerWakeupManager.onRequestStarted()
        delay(140L)
        assertTrue(ServerWakeupManager.isServerWakingUp.value)

        ServerWakeupManager.onRequestFinished()
        assertFalse(ServerWakeupManager.isServerWakingUp.value)
    }
}
