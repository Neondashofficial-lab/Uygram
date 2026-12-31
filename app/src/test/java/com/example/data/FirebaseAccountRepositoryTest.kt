package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FirebaseAccountRepositoryTest {

    @Test
    fun `username is normalized consistently for unique lookup`() {
        assertEquals("alex_123", FirebaseAccountRepository.normalizeUsername(" @Alex_123 "))
    }

    @Test
    fun `username rejects invalid and reserved values`() {
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseAccountRepository.normalizeUsername("two words")
        }
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseAccountRepository.normalizeUsername("admin")
        }
    }
}
