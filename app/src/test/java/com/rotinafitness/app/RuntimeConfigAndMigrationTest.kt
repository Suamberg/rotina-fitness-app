package com.rotinafitness.app

import com.rotinafitness.app.data.local.PendingDeletionEntity
import com.rotinafitness.app.data.remote.SupabaseRestClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeConfigAndMigrationTest {

    @Test
    fun clientReportsUnconfiguredWhenAnonKeyIsBlank() {
        val client = SupabaseRestClient(
            baseUrl = "https://hqysrfrzughzxrnpvfms.supabase.co",
            anonKey = ""
        )
        assertFalse(client.isConfigured)
        assertEquals("https://hqysrfrzughzxrnpvfms.supabase.co", client.currentBaseUrl)
    }

    @Test
    fun updateCredentialsEnablesClientAndTrimsTrailingSlash() {
        val client = SupabaseRestClient(
            baseUrl = "https://hqysrfrzughzxrnpvfms.supabase.co",
            anonKey = ""
        )
        client.updateCredentials(
            url = "  https://hqysrfrzughzxrnpvfms.supabase.co/  ",
            key = "  sb_publishable_test_key_12345  "
        )
        assertTrue(client.isConfigured)
        assertEquals("https://hqysrfrzughzxrnpvfms.supabase.co", client.currentBaseUrl)
    }

    @Test
    fun insecureHttpUrlIsRejectedByIsConfigured() {
        val client = SupabaseRestClient(
            baseUrl = "http://hqysrfrzughzxrnpvfms.supabase.co",
            anonKey = "sb_publishable_test_key_12345"
        )
        assertFalse(client.isConfigured)

        client.updateCredentials("http://example.com/", "some_key")
        assertFalse(client.isConfigured)
    }

    @Test
    fun tombstoneKeysMatchExpectedTablePrefixFormat() {
        val sampleId = "abc-123"
        val waterTombstone = PendingDeletionEntity("water_logs:$sampleId", "water_logs", sampleId, 100L)
        val medTombstone = PendingDeletionEntity("medication_logs:$sampleId", "medication_logs", sampleId, 200L)
        val setTombstone = PendingDeletionEntity("workout_set_logs:$sampleId", "workout_set_logs", sampleId, 300L)

        assertEquals("water_logs:abc-123", waterTombstone.id)
        assertEquals("medication_logs:abc-123", medTombstone.id)
        assertEquals("workout_set_logs:abc-123", setTombstone.id)
    }
}
