package com.example.game

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GitHubUpdater {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .build()

  suspend fun checkLatestRelease(repoSlug: String): UpdateCheckState = withContext(Dispatchers.IO) {
    val cleanRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
    val currentVersion = BuildConfig.VERSION_NAME
    if (!cleanRepo.contains("/") || cleanRepo.split("/").size != 2) {
      return@withContext UpdateCheckState(
        isChecking = false,
        currentVersion = currentVersion,
        statusMessage = "সঠিক ফরম্যাটে GitHub রিপোজিটরি লিখুন (যেমন: username/bangla-world)।",
      )
    }

    val apiUrl = "https://api.github.com/repos/$cleanRepo/releases/latest"
    val request =
      Request.Builder()
        .url(apiUrl)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "BanglaWorld-Android-Updater")
        .build()

    runCatching {
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          val msg =
            if (response.code == 404) {
              "এই রিপোজিটরিতে এখনো কোনো GitHub Release প্রকাশিত হয়নি (404)।"
            } else {
              "GitHub API ত্রুটি (${response.code})। পরে আবার চেষ্টা করুন।"
            }
          return@withContext UpdateCheckState(
            isChecking = false,
            currentVersion = currentVersion,
            statusMessage = msg,
          )
        }

        val body = response.body?.string().orEmpty()
        val json = JSONObject(body)
        val tagName = json.optString("tag_name", currentVersion).removePrefix("v").trim()
        val releaseNotes = json.optString("body", "নতুন ম্যাপ, যানবাহন ও বাগ ফিক্স।").take(350)
        val htmlUrl = json.optString("html_url", "https://github.com/$cleanRepo/releases")

        var apkUrl = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
          for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            if (name.endsWith(".apk", ignoreCase = true)) {
              apkUrl = asset.optString("browser_download_url", "")
              break
            }
          }
        }

        val hasNewer = isNewerVersion(latest = tagName, current = currentVersion)
        UpdateCheckState(
          isChecking = false,
          currentVersion = currentVersion,
          latestVersion = tagName,
          hasUpdate = hasNewer,
          releaseNotes = releaseNotes,
          downloadUrl = apkUrl.ifEmpty { htmlUrl },
          statusMessage =
            if (hasNewer) {
              "নতুন ভার্সন v$tagName পাওয়া গেছে! ডাউনলোড করে ইনস্টল করুন।"
            } else {
              "আপনার গেমটি সর্বশেষ ভার্সনে (v$currentVersion) আপডেট আছে।"
            },
        )
      }
    }.getOrElse { err ->
      UpdateCheckState(
        isChecking = false,
        currentVersion = currentVersion,
        statusMessage = "ইন্টারনেট সংযোগ পাওয়া যায়নি বা সার্ভার রেসপন্স করেনি (${err.localizedMessage ?: "Offline"})।",
      )
    }
  }

  private fun isNewerVersion(latest: String, current: String): Boolean {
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
