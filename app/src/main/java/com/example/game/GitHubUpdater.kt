package com.example.game

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

class GitHubUpdater {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  suspend fun checkLatestRelease(repoSlug: String): UpdateCheckState = withContext(Dispatchers.IO) {
    val cleanRepo = normalizeRepoSlug(repoSlug)
    val currentVersion = BuildConfig.VERSION_NAME
    if (cleanRepo.isBlank() || !cleanRepo.contains("/") || cleanRepo.split("/").size != 2) {
      return@withContext UpdateCheckState(
        isChecking = false,
        currentVersion = currentVersion,
        statusMessage = "আপনার GitHub রিপোজিটরি লিখুন (যেমন: username/bangla-world)।",
      )
    }

    runCatching {
      val releaseJson = fetchLatestReleaseJson(cleanRepo)
      if (releaseJson == null) {
        return@withContext UpdateCheckState(
          isChecking = false,
          currentVersion = currentVersion,
          statusMessage = "এই রিপোজিটরিতে এখনো কোনো GitHub Release পাওয়া যায়নি। Push করার পর Actions থেকে রিলিজ তৈরি হবে।",
        )
      }

      val tagName = releaseJson.optString("tag_name", currentVersion)
        .removePrefix("v")
        .removePrefix("V")
        .trim()
      val rawNotes = releaseJson.optString("body", "").trim()
      val releaseNotes = formatShortReleaseNotes(rawNotes)
      val htmlUrl = releaseJson.optString("html_url", "https://github.com/$cleanRepo/releases")

      var apkUrl = ""
      var apkSizeBytes = 0L
      val assets = releaseJson.optJSONArray("assets")
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name", "")
          if (name.endsWith(".apk", ignoreCase = true)) {
            apkUrl = asset.optString("browser_download_url", "")
            apkSizeBytes = asset.optLong("size", 0L)
            break
          }
        }
      }

      val hasNewer = isNewerVersion(latest = tagName, current = currentVersion)
      val sizeLabel = if (apkSizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", apkSizeBytes / (1024f * 1024f))
      } else {
        ""
      }

      UpdateCheckState(
        isChecking = false,
        currentVersion = currentVersion,
        latestVersion = tagName,
        hasUpdate = hasNewer,
        hasDirectApk = apkUrl.isNotBlank(),
        apkSizeLabel = sizeLabel,
        releaseNotes = releaseNotes,
        downloadUrl = apkUrl.ifEmpty { htmlUrl },
        releasePageUrl = htmlUrl,
        statusMessage = when {
          hasNewer && apkUrl.isNotBlank() ->
            "নতুন ভার্সন v$tagName পাওয়া গেছে! ডাউনলোড করে ইনস্টল করুন।"
          hasNewer ->
            "নতুন ভার্সন v$tagName পাওয়া গেছে! GitHub রিলিজ পেজ থেকে APK নিন।"
          else ->
            "আপনার গেমটি সর্বশেষ ভার্সনে (v$currentVersion) আপডেট আছে।"
        },
      )
    }.getOrElse { err ->
      UpdateCheckState(
        isChecking = false,
        currentVersion = currentVersion,
        statusMessage = "ইন্টারনেট সংযোগ পাওয়া যায়নি বা সার্ভার রেসপন্স করেনি (${err.localizedMessage ?: "Offline"})।",
      )
    }
  }

  private fun fetchLatestReleaseJson(cleanRepo: String): JSONObject? {
    val latestReq = Request.Builder()
      .url("https://api.github.com/repos/$cleanRepo/releases/latest")
      .header("Accept", "application/vnd.github+json")
      .header("User-Agent", "BanglaWorld-Android-Updater")
      .build()

    client.newCall(latestReq).execute().use { res ->
      if (res.isSuccessful) {
        val body = res.body?.string().orEmpty()
        if (body.isNotBlank()) return JSONObject(body)
      }
      if (res.code != 404) {
        throw IllegalStateException("HTTP ${res.code}")
      }
    }

    // Fallback: check /releases?per_page=1 in case latest release is tagged as pre-release
    val listReq = Request.Builder()
      .url("https://api.github.com/repos/$cleanRepo/releases?per_page=1")
      .header("Accept", "application/vnd.github+json")
      .header("User-Agent", "BanglaWorld-Android-Updater")
      .build()

    client.newCall(listReq).execute().use { res ->
      if (!res.isSuccessful) {
        if (res.code == 404) return null
        throw IllegalStateException("HTTP ${res.code}")
      }
      val body = res.body?.string().orEmpty()
      val arr = JSONArray(body)
      return if (arr.length() > 0) arr.optJSONObject(0) else null
    }
  }

  private fun formatShortReleaseNotes(raw: String): String {
    if (raw.isBlank()) return "নতুন আপডেট ও পারফরম্যান্স উন্নতি।"
    val cleaned = raw
      .replace("**", "")
      .lines()
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .take(6)
      .joinToString("\n")
    return if (cleaned.length > 360) cleaned.take(357) + "..." else cleaned
  }

  internal fun normalizeRepoSlug(input: String): String {
    var s = input.trim()
      .removePrefix("https://github.com/")
      .removePrefix("http://github.com/")
      .removePrefix("github.com/")
      .removeSuffix(".git")
      .trim('/')
    val parts = s.split("/").filter { it.isNotBlank() }
    return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else s
  }

  internal fun isNewerVersion(latest: String, current: String): Boolean {
    val lParts = latest.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val maxLen = maxOf(lParts.size, cParts.size)
    for (i in 0 until maxLen) {
      val l = lParts.getOrElse(i) { 0 }
      val c = cParts.getOrElse(i) { 0 }
      if (l > c) return true
      if (l < c) return false
    }
    return false
  }
}
