package com.example.snapharbor.config

import org.junit.Assert.assertEquals
import org.junit.Test

class QueueSettingsTest {

    @Test
    fun sanitizeClampsToBounds() {
        assertEquals(1, QueueSettings.sanitize(0))
        assertEquals(1, QueueSettings.sanitize(-8))
        assertEquals(100, QueueSettings.sanitize(1000))
        assertEquals(10, QueueSettings.sanitize(10))
        assertEquals(25, QueueSettings.sanitize(25))
    }

    @Test
    fun defaultLimitIsTen() {
        assertEquals(10, QueueSettings.DEFAULT_LIMIT)
    }
}
