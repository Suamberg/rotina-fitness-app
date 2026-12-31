package com.rotinafitness.app

import com.rotinafitness.app.update.GitHubReleaseParser
import com.rotinafitness.app.update.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun versionComparatorHandlesSemverAndPrefixes() {
        assertTrue(VersionComparator.isRemoteNewer("1.2.0", "v1.3.0"))
        assertTrue(VersionComparator.isRemoteNewer("1.9.0", "v1.10.0"))
        assertTrue(VersionComparator.isRemoteNewer("1.2.0", "1.2.1"))
        assertFalse(VersionComparator.isRemoteNewer("1.3.0", "v1.3.0"))
        assertFalse(VersionComparator.isRemoteNewer("1.3.0", "v1.2.9"))
        assertFalse(VersionComparator.isRemoteNewer("1.3.0", "v1.3.0-beta1"))
        assertTrue(VersionComparator.isRemoteNewer("1.2.0", "V2.0.0-rc1"))
    }

    @Test
    fun releaseParserExtractsApkAssetAndSha256Digest() {
        val sampleHash = "3d07c2341dc7be9a9bc0505402fe7f35bcd63c9d08d5ccc64a2d962f21acaf9e"
        val json = """
            {
              "tag_name": "v1.3.0",
              "name": "RotinaFitness v1.3.0",
              "body": "Atualizador interno adicionado.",
              "html_url": "https://github.com/Suamberg/rotina-fitness-app/releases/tag/v1.3.0",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://github.com/Suamberg/rotina-fitness-app/releases/download/v1.3.0/checksums.txt",
                  "size": 120
                },
                {
                  "name": "RotinaFitness-v1.3.0.apk",
                  "browser_download_url": "https://github.com/Suamberg/rotina-fitness-app/releases/download/v1.3.0/RotinaFitness-v1.3.0.apk",
                  "size": 19996130,
                  "digest": "sha256:$sampleHash"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubReleaseParser.parseLatestRelease(json)
        assertNotNull(parsed)
        assertEquals("v1.3.0", parsed?.tagName)
        assertEquals("RotinaFitness v1.3.0", parsed?.title)
        assertEquals(19996130L, parsed?.apkSizeBytes)
        assertEquals(sampleHash, parsed?.sha256Hex)
        assertTrue(parsed?.apkUrl?.endsWith(".apk") == true)
    }

    @Test
    fun releaseParserRejectsReleaseWithoutTrustedApkAsset() {
        val noApkJson = """
            {
              "tag_name": "v1.3.0",
              "name": "No APK",
              "assets": [
                {
                  "name": "notes.txt",
                  "browser_download_url": "https://github.com/Suamberg/rotina-fitness-app/releases/download/v1.3.0/notes.txt",
                  "size": 12
                }
              ]
            }
        """.trimIndent()
        assertNull(GitHubReleaseParser.parseLatestRelease(noApkJson))

        val untrustedHostJson = """
            {
              "tag_name": "v1.3.0",
              "name": "Bad Host",
              "assets": [
                {
                  "name": "app.apk",
                  "browser_download_url": "https://evil.example.com/app.apk",
                  "size": 100
                }
              ]
            }
        """.trimIndent()
        assertNull(GitHubReleaseParser.parseLatestRelease(untrustedHostJson))
    }

    @Test
    fun parsePartsHandlesShortOrInvalidTagsSafely() {
        assertEquals(listOf(1, 3), VersionComparator.parseParts("v1.3"))
        assertEquals(emptyList<Int>(), VersionComparator.parseParts("   "))
        assertFalse(VersionComparator.isRemoteNewer("1.2.0", ""))
    }
}
