package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject

data class ReleaseInfo(
  val tagName: String,
  val versionName: String,
  val title: String,
  val releaseNotes: String,
  val htmlUrl: String,
  val apkUrl: String,
  val apkFileName: String,
  val apkSizeBytes: Long,
) {
  val sizeMegabytesLabel: String
    get() =
      if (apkSizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", apkSizeBytes / (1024.0 * 1024.0))
      } else {
        "Tamaño desconocido"
      }
}

sealed class AppUpdateState {
  data object Idle : AppUpdateState()

  data object Checking : AppUpdateState()

  data class UpToDate(val currentVersion: String) : AppUpdateState()

  data class Available(
    val release: ReleaseInfo,
    val currentVersion: String,
    val bannerDismissed: Boolean = false,
  ) : AppUpdateState()

  data class Downloading(
    val release: ReleaseInfo,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val progress: Float?,
  ) : AppUpdateState()

  data class ReadyToInstall(
    val release: ReleaseInfo,
    val apkFile: File,
    val needsPermission: Boolean,
  ) : AppUpdateState()

  data class Error(
    val message: String,
    val release: ReleaseInfo? = null,
  ) : AppUpdateState()
}

object AppUpdater {
  const val GITHUB_OWNER = "nanowrg"
  const val GITHUB_REPO = "Simplefx-Trade-"
  const val RELEASES_PAGE_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
  const val LATEST_RELEASE_API_URL =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

  const val CHECK_COOLDOWN_MS: Long = 30L * 60L * 1000L
  const val UPDATES_SUBDIR = "updates"
  private const val MAX_REDIRECTS = 6
  private const val MAX_FILENAME_LENGTH = 100
  private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

  val ALLOWED_GITHUB_HOSTS: Set<String> =
    setOf(
      "github.com",
      "api.github.com",
      "objects.githubusercontent.com",
      "release-assets.githubusercontent.com",
      "github-releases.githubusercontent.com",
    )

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .followRedirects(false)
      .followSslRedirects(false)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .build()
  }

  /**
   * Detects Robolectric JVM test runs so background startup checks never fire real HTTP requests.
   */
  fun isRunningUnderRobolectric(): Boolean {
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return true
    return runCatching {
      Class.forName("org.robolectric.Robolectric")
      true
    }.getOrDefault(false)
  }

  /**
   * Validates that a URL uses HTTPS strictly on port 443, has no embedded credentials,
   * and matches one of the exact official GitHub release domains.
   */
  fun isAllowedGitHubHttpsUrl(rawUrl: String?): Boolean {
    if (rawUrl.isNullOrBlank()) return false
    val trimmed = rawUrl.trim()
    val parsed = trimmed.toHttpUrlOrNull() ?: return false
    if (parsed.scheme != "https") return false
    if (parsed.port != 443) return false
    if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
    val host = parsed.host.lowercase(Locale.US)
    return host in ALLOWED_GITHUB_HOSTS
  }

  /**
   * Parses a version tag such as "v1.2.3", "1.2", or "v1.2.3-rc1" into numeric segments.
   * Returns null if no valid numeric prefix exists.
   */
  fun parseVersionParts(rawVersion: String): List<Int>? {
    val cleaned =
      rawVersion.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .trim()
    if (cleaned.isEmpty()) return null
    val segments = cleaned.split('.')
    if (segments.isEmpty()) return null
    val numbers = mutableListOf<Int>()
    for (segment in segments) {
      if (segment.isEmpty() || !segment.all { it.isDigit() }) return null
      val value = segment.toIntOrNull() ?: return null
      numbers.add(value)
    }
    return numbers
  }

  /**
   * Compares two version strings numerically. Returns > 0 if candidate is newer than current,
   * 0 if equal, and < 0 if older.
   */
  fun compareVersions(candidate: String, current: String): Int {
    val a = parseVersionParts(candidate) ?: return -1
    val b = parseVersionParts(current) ?: return 1
    val maxLen = maxOf(a.size, b.size)
    for (i in 0 until maxLen) {
      val av = a.getOrElse(i) { 0 }
      val bv = b.getOrElse(i) { 0 }
      if (av != bv) return av.compareTo(bv)
    }
    return 0
  }

  fun isNewerVersion(candidate: String, current: String): Boolean =
    compareVersions(candidate, current) > 0

  /**
   * Strips directory separators, traversal markers, and unsafe characters from an APK filename.
   */
  fun sanitizeApkFileName(
    rawName: String?,
    fallbackVersion: String = "update",
  ): String {
    val safeFallbackVersion =
      fallbackVersion.replace(Regex("[^A-Za-z0-9._-]"), "").trim('.').ifEmpty { "update" }
    val fallback = "SimpleFX-$safeFallbackVersion.apk"
    if (rawName.isNullOrBlank()) return fallback

    val baseOnly = rawName.substringAfterLast('/').substringAfterLast('\\')
    val noTraversal = baseOnly.replace("..", "")
    val filtered = noTraversal.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_', '.')
    if (filtered.isEmpty()) return fallback

    val withExt =
      if (filtered.lowercase(Locale.US).endsWith(".apk")) filtered else "$filtered.apk"
    if (withExt.length <= MAX_FILENAME_LENGTH) return withExt

    val stemBudget = (MAX_FILENAME_LENGTH - 4).coerceAtLeast(1)
    val stem = withExt.dropLast(4).take(stemBudget).trimEnd('.', '_')
    return if (stem.isEmpty()) fallback else "$stem.apk"
  }

  /**
   * Parses GitHub's `/releases/latest` JSON payload while strictly ignoring drafts,
   * prereleases, and assets hosted outside official HTTPS GitHub domains.
   */
  fun parseLatestReleaseJson(jsonBody: String): ReleaseInfo? {
    if (jsonBody.isBlank()) return null
    val root = runCatching { JSONObject(jsonBody) }.getOrNull() ?: return null
    if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
      return null
    }

    val tagName = root.optString("tag_name").trim()
    if (tagName.isEmpty() || parseVersionParts(tagName) == null) return null

    val versionName = tagName.removePrefix("v").removePrefix("V").trim()
    val title = root.optString("name").trim().ifEmpty { "Versión $tagName" }
    val releaseNotes = root.optString("body").trim()
    val rawHtmlUrl = root.optString("html_url").trim()
    val htmlUrl =
      if (isAllowedGitHubHttpsUrl(rawHtmlUrl)) rawHtmlUrl else RELEASES_PAGE_URL

    val assets = root.optJSONArray("assets") ?: return null
    for (i in 0 until assets.length()) {
      val asset = assets.optJSONObject(i) ?: continue
      val assetName = asset.optString("name").trim()
      if (!assetName.lowercase(Locale.US).endsWith(".apk")) continue
      val downloadUrl = asset.optString("browser_download_url").trim()
      if (!isAllowedGitHubHttpsUrl(downloadUrl)) continue
      val sizeBytes = asset.optLong("size", 0L).coerceAtLeast(0L)
      return ReleaseInfo(
        tagName = tagName,
        versionName = versionName,
        title = title,
        releaseNotes = releaseNotes,
        htmlUrl = htmlUrl,
        apkUrl = downloadUrl,
        apkFileName = sanitizeApkFileName(assetName, versionName),
        apkSizeBytes = sizeBytes,
      )
    }
    return null
  }

  suspend fun checkForUpdate(
    currentVersion: String,
    client: OkHttpClient = httpClient,
  ): ReleaseInfo? =
    withContext(Dispatchers.IO) {
      val headers =
        mapOf(
          "Accept" to "application/vnd.github+json",
          "User-Agent" to "SimpleFX-QuickTrade/$currentVersion",
        )
      executeWithValidatedRedirects(
        client = client,
        initialUrl = LATEST_RELEASE_API_URL,
        headers = headers,
      ).use { response ->
        if (!response.isSuccessful) {
          throw IOException("GitHub respondió con código HTTP ${response.code}.")
        }
        val body = response.body?.string().orEmpty()
        val parsed = parseLatestReleaseJson(body) ?: return@withContext null
        if (isNewerVersion(parsed.versionName, currentVersion)) parsed else null
      }
    }

  /**
   * Downloads the verified release APK into `cacheDir/updates/`, clearing old APK files first
   * and validating every redirect hop stays on HTTPS official GitHub hosts.
   */
  suspend fun downloadApk(
    context: Context,
    release: ReleaseInfo,
    currentVersion: String,
    onProgress: (downloadedBytes: Long, totalBytes: Long, progress: Float?) -> Unit,
    client: OkHttpClient = httpClient,
  ): File =
    withContext(Dispatchers.IO) {
      val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
      cleanOldUpdates(updatesDir)

      val safeName = sanitizeApkFileName(release.apkFileName, release.versionName)
      val targetFile = File(updatesDir, safeName)
      val canonicalDir = updatesDir.canonicalPath + File.separator
      if (!targetFile.canonicalPath.startsWith(canonicalDir)) {
        throw SecurityException("Ruta de destino APK no válida.")
      }

      val partFile = File(updatesDir, "$safeName.part")
      if (!partFile.canonicalPath.startsWith(canonicalDir)) {
        throw SecurityException("Ruta temporal APK no válida.")
      }

      val headers =
        mapOf(
          "Accept" to "application/octet-stream",
          "User-Agent" to "SimpleFX-QuickTrade/$currentVersion",
        )

      try {
        executeWithValidatedRedirects(
          client = client,
          initialUrl = release.apkUrl,
          headers = headers,
        ).use { response ->
          if (!response.isSuccessful) {
            throw IOException("No se pudo descargar el APK (HTTP ${response.code}).")
          }
          val body = response.body ?: throw IOException("Respuesta vacía al descargar el APK.")
          val reportedLength = body.contentLength()
          val totalBytes = if (reportedLength > 0L) reportedLength else release.apkSizeBytes

          body.byteStream().use { input ->
            FileOutputStream(partFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              var downloaded = 0L
              var lastEmitMs = 0L
              while (true) {
                coroutineContext.ensureActive()
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read

                val now = System.currentTimeMillis()
                if (now - lastEmitMs >= 100L || (totalBytes > 0L && downloaded >= totalBytes)) {
                  val progress =
                    if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    else null
                  onProgress(downloaded, totalBytes, progress)
                  lastEmitMs = now
                }
              }
              output.flush()
            }
          }
        }

        if (!partFile.exists() || partFile.length() <= 0L) {
          throw IOException("El archivo APK descargado está vacío.")
        }

        if (targetFile.exists()) targetFile.delete()
        if (!partFile.renameTo(targetFile)) {
          partFile.copyTo(targetFile, overwrite = true)
          partFile.delete()
        }
        targetFile
      } catch (e: Exception) {
        partFile.delete()
        throw e
      }
    }

  fun cleanOldUpdates(updatesDir: File) {
    if (!updatesDir.exists()) return
    updatesDir.listFiles()?.forEach { file ->
      if (file.isFile && (file.name.endsWith(".apk", ignoreCase = true) || file.name.endsWith(".part", ignoreCase = true))) {
        runCatching { file.delete() }
      }
    }
  }

  fun canInstallPackages(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }

  fun buildManageUnknownSourcesIntent(context: Context): Intent =
    Intent(
      Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
      Uri.parse("package:${context.packageName}"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

  fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> =
    runCatching {
      val updatesDir = File(context.cacheDir, UPDATES_SUBDIR)
      val canonicalDir = updatesDir.canonicalPath + File.separator
      if (!apkFile.exists() || !apkFile.canonicalPath.startsWith(canonicalDir)) {
        throw SecurityException("Archivo APK fuera del directorio permitido.")
      }
      val uri =
        FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          apkFile,
        )
      val installIntent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, APK_MIME_TYPE)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(installIntent)
    }

  fun openReleasePageInBrowser(context: Context, rawUrl: String): Result<Unit> =
    runCatching {
      val safeUrl = if (isAllowedGitHubHttpsUrl(rawUrl)) rawUrl else RELEASES_PAGE_URL
      val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
    }

  private fun executeWithValidatedRedirects(
    client: OkHttpClient,
    initialUrl: String,
    headers: Map<String, String>,
  ): Response {
    var currentUrl = initialUrl
    repeat(MAX_REDIRECTS + 1) {
      if (!isAllowedGitHubHttpsUrl(currentUrl)) {
        throw SecurityException("URL bloqueada por seguridad: dominio no permitido o sin HTTPS.")
      }
      val reqBuilder = Request.Builder().url(currentUrl)
      headers.forEach { (k, v) -> reqBuilder.header(k, v) }
      val response = client.newCall(reqBuilder.build()).execute()
      val code = response.code
      val isRedirect = code == 301 || code == 302 || code == 303 || code == 307 || code == 308
      if (!isRedirect) {
        return response
      }
      val location = response.header("Location")
      val nextUrl =
        location?.let { response.request.url.resolve(it)?.toString() }
      response.close()
      if (nextUrl.isNullOrBlank() || !isAllowedGitHubHttpsUrl(nextUrl)) {
        throw SecurityException("Redirección bloqueada: destino no permitido o sin HTTPS.")
      }
      currentUrl = nextUrl
    }
    throw IOException("Demasiadas redirecciones al consultar GitHub.")
  }
}
