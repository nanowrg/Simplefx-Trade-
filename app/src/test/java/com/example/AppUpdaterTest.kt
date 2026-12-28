package com.example

import com.example.update.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppUpdaterTest {

  @Test
  fun compareVersions_handlesNumericSegmentsAndPrefixes() {
    assertTrue(AppUpdater.isNewerVersion("v1.0.1", "1.0"))
    assertTrue(AppUpdater.isNewerVersion("v1.10.0", "1.2.9"))
    assertTrue(AppUpdater.isNewerVersion("2.0.0", "v1.9.9"))
    assertEquals(0, AppUpdater.compareVersions("v1.0.0", "1.0"))
    assertEquals(0, AppUpdater.compareVersions("v1.2", "1.2.0"))
    assertFalse(AppUpdater.isNewerVersion("v1.0.0", "1.0.0"))
    assertFalse(AppUpdater.isNewerVersion("v0.9.5", "1.0.0"))
    assertFalse(AppUpdater.isNewerVersion("invalid-tag", "1.0.0"))
  }

  @Test
  fun isAllowedGitHubHttpsUrl_allowsOnlyOfficialHostsOverHttps() {
    val allowed =
      listOf(
        "https://api.github.com/repos/nanowrg/Simplefx-Trade-/releases/latest",
        "https://github.com/nanowrg/Simplefx-Trade-/releases/download/v1.2.0/app-release.apk",
        "https://objects.githubusercontent.com/github-production-release-asset/12345",
        "https://release-assets.githubusercontent.com/foo/bar.apk",
        "https://github-releases.githubusercontent.com/baz/app.apk",
      )
    allowed.forEach { url ->
      assertTrue("Expected allowed: $url", AppUpdater.isAllowedGitHubHttpsUrl(url))
    }

    val blocked =
      listOf(
        "http://github.com/nanowrg/Simplefx-Trade-/releases/download/v1.2.0/app.apk",
        "http://api.github.com/repos/nanowrg/Simplefx-Trade-/releases/latest",
        "https://evil-github.com/app.apk",
        "https://github.com.attacker.com/app.apk",
        "https://objects.githubusercontent.com.evil.org/app.apk",
        "https://user:pass@github.com/nanowrg/Simplefx-Trade-/releases/download/v1.2.0/app.apk",
        "https://github.com:8443/nanowrg/Simplefx-Trade-/releases/download/v1.2.0/app.apk",
        "javascript:alert(1)",
        "file:///sdcard/app.apk",
        "",
      )
    blocked.forEach { url ->
      assertFalse("Expected blocked: $url", AppUpdater.isAllowedGitHubHttpsUrl(url))
    }
  }

  @Test
  fun parseLatestReleaseJson_parsesValidReleaseAndIgnoresDraftOrPrerelease() {
    val validJson =
      """
      {
        "tag_name": "v1.4.2",
        "name": "SimpleFX v1.4.2",
        "draft": false,
        "prerelease": false,
        "html_url": "https://github.com/nanowrg/Simplefx-Trade-/releases/tag/v1.4.2",
        "body": "- Nuevo gráfico ORB\n- Mejoras de rendimiento",
        "assets": [
          {
            "name": "checksums.txt",
            "size": 120,
            "browser_download_url": "https://github.com/nanowrg/Simplefx-Trade-/releases/download/v1.4.2/checksums.txt"
          },
          {
            "name": "SimpleFX-v1.4.2.apk",
            "size": 15728640,
            "browser_download_url": "https://github.com/nanowrg/Simplefx-Trade-/releases/download/v1.4.2/SimpleFX-v1.4.2.apk"
          }
        ]
      }
      """.trimIndent()

    val parsed = AppUpdater.parseLatestReleaseJson(validJson)
    assertNotNull(parsed)
    assertEquals("v1.4.2", parsed!!.tagName)
    assertEquals("1.4.2", parsed.versionName)
    assertEquals("SimpleFX-v1.4.2.apk", parsed.apkFileName)
    assertEquals(15728640L, parsed.apkSizeBytes)
    assertEquals("15.0 MB", parsed.sizeMegabytesLabel)
    assertTrue(parsed.releaseNotes.contains("ORB"))

    // Draft must be ignored
    val draftJson = validJson.replace("\"draft\": false", "\"draft\": true")
    assertNull(AppUpdater.parseLatestReleaseJson(draftJson))

    // Prerelease must be ignored
    val prereleaseJson = validJson.replace("\"prerelease\": false", "\"prerelease\": true")
    assertNull(AppUpdater.parseLatestReleaseJson(prereleaseJson))

    // Untrusted APK host must be rejected
    val evilHostJson =
      validJson.replace(
        "https://github.com/nanowrg/Simplefx-Trade-/releases/download/v1.4.2/SimpleFX-v1.4.2.apk",
        "https://attacker.example.com/SimpleFX-v1.4.2.apk",
      )
    assertNull(AppUpdater.parseLatestReleaseJson(evilHostJson))

    // Release without APK asset returns null
    val noApkJson =
      """
      {
        "tag_name": "v1.5.0",
        "draft": false,
        "prerelease": false,
        "assets": [
          {
            "name": "notes.md",
            "size": 200,
            "browser_download_url": "https://github.com/nanowrg/Simplefx-Trade-/releases/download/v1.5.0/notes.md"
          }
        ]
      }
      """.trimIndent()
    assertNull(AppUpdater.parseLatestReleaseJson(noApkJson))
  }

  @Test
  fun sanitizeApkFileName_preventsTraversalAndNormalizesExtension() {
    assertEquals("evil.apk", AppUpdater.sanitizeApkFileName("../../dir/evil.apk"))
    assertEquals("app_release.apk", AppUpdater.sanitizeApkFileName("..\\..\\app release.apk"))
    assertEquals("SimpleFX-1.2.0.apk", AppUpdater.sanitizeApkFileName("SimpleFX-1.2.0"))
    assertEquals("SimpleFX-1.2.0.apk", AppUpdater.sanitizeApkFileName("   ", "1.2.0"))
    assertEquals("SimpleFX-1.2.0.apk", AppUpdater.sanitizeApkFileName("///../..", "1.2.0"))

    val hugeName = "a".repeat(160) + ".apk"
    val sanitizedHuge = AppUpdater.sanitizeApkFileName(hugeName)
    assertTrue(sanitizedHuge.endsWith(".apk"))
    assertTrue(sanitizedHuge.length <= 100)
  }

  @Test
  fun robolectricDetection_preventsAutomaticStartupCheck() {
    assertTrue(AppUpdater.isRunningUnderRobolectric())
  }
}
