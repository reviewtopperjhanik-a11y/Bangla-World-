package com.example.game

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class ManifestFetchResult(
  val entries: List<MapPackManifestEntry>,
  val fromRemote: Boolean,
  val statusMessage: String,
)

class MapPackManager(context: Context) {
  private val packsDir = File(context.filesDir, "map_packs").apply { mkdirs() }
  private val manifestCacheFile = File(packsDir, "manifest_cache.json")

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val updaterHelper = GitHubUpdater()

  fun packFileFor(packId: String): File = File(packsDir, "$packId.json")

  fun isPackDownloaded(packId: String): Boolean {
    if (packId == BuiltInMapPackCatalog.BASE_PACK_ID) return true
    val f = packFileFor(packId)
    return f.exists() && f.length() > 10L
  }

  fun getInstalledPackIdsOnDisk(): Set<String> {
    val result = mutableSetOf(BuiltInMapPackCatalog.BASE_PACK_ID)
    val files = packsDir.listFiles() ?: return result
    for (f in files) {
      if (f.isFile && f.name.endsWith(".json") && f.name != "manifest_cache.json" && f.length() > 10L) {
        result.add(f.name.removeSuffix(".json"))
      }
    }
    return result
  }

  fun getInstalledStorageBytes(): Long {
    val files = packsDir.listFiles() ?: return 0L
    return files
      .filter { it.isFile && it.name.endsWith(".json") && it.name != "manifest_cache.json" }
      .sumOf { it.length() }
  }

  fun loadCachedManifestEntries(): List<MapPackManifestEntry> {
    if (manifestCacheFile.exists()) {
      val cached = runCatching { MapPackParser.parseManifest(manifestCacheFile.readText()) }.getOrNull()
      if (!cached.isNullOrEmpty()) return cached
    }
    return BuiltInMapPackCatalog.defaultRemoteEntries
  }

  fun loadAllInstalledCustomPacks(): List<CustomCityPackData> {
    val files = packsDir.listFiles() ?: return emptyList()
    val list = mutableListOf<CustomCityPackData>()
    for (f in files) {
      if (!f.isFile || !f.name.endsWith(".json") || f.name == "manifest_cache.json") continue
      runCatching { MapPackParser.parseCityPack(f.readText()) }
        .onSuccess { pack ->
          if (pack.builtInZone == null || pack.terrainPatches.isNotEmpty() || pack.buildings.isNotEmpty()) {
            list.add(pack)
          }
        }
    }
    return list
  }

  fun deletePack(packId: String): Boolean {
    if (packId == BuiltInMapPackCatalog.BASE_PACK_ID) return false
    val f = packFileFor(packId)
    val tmp = File(packsDir, "$packId.json.tmp")
    if (tmp.exists()) tmp.delete()
    return if (f.exists()) f.delete() else true
  }

  suspend fun fetchManifest(repoSlug: String): ManifestFetchResult = withContext(Dispatchers.IO) {
    val cleanRepo = updaterHelper.normalizeRepoSlug(repoSlug)
    if (cleanRepo.isBlank() || !cleanRepo.contains("/")) {
      return@withContext ManifestFetchResult(
        entries = loadCachedManifestEntries(),
        fromRemote = false,
        statusMessage = "সঠিক GitHub Repo দিন (যেমন: username/Bangla-World-)।",
      )
    }

    val urlsToTry = listOf(
      "https://raw.githubusercontent.com/$cleanRepo/main/maps/manifest.json",
      "https://raw.githubusercontent.com/$cleanRepo/master/maps/manifest.json",
    )

    var lastErr = ""
    for (url in urlsToTry) {
      val attempt = runCatching {
        val req = Request.Builder()
          .url(url)
          .header("User-Agent", "BanglaWorld-MapPack-Manager")
          .build()
        client.newCall(req).execute().use { res ->
          if (!res.isSuccessful) {
            throw IllegalStateException("HTTP ${res.code}")
          }
          val body = res.body?.string().orEmpty()
          val parsed = MapPackParser.parseManifest(body)
          if (parsed.isEmpty()) {
            throw IllegalStateException("Empty manifest")
          }
          manifestCacheFile.writeText(body)
          parsed
        }
      }
      if (attempt.isSuccess) {
        val list = attempt.getOrThrow()
        return@withContext ManifestFetchResult(
          entries = list,
          fromRemote = true,
          statusMessage = "GitHub থেকে ${list.size}টি ম্যাপ প্যাক পাওয়া গেছে!",
        )
      } else {
        lastErr = attempt.exceptionOrNull()?.localizedMessage ?: "Network Error"
      }
    }

    val msg = if (lastErr.contains("404")) {
      "GitHub-এ এখনো maps/manifest.json পাওয়া যায়নি (404)। কোড GitHub-এ Push করলে নতুন ম্যাপ ডাউনলোড হবে।"
    } else {
      "সার্ভারে সংযোগ পাওয়া যায়নি ($lastErr)। ক্যাশড ম্যাপ তালিকা দেখানো হচ্ছে।"
    }

    ManifestFetchResult(
      entries = loadCachedManifestEntries(),
      fromRemote = false,
      statusMessage = msg,
    )
  }

  suspend fun downloadPack(
    repoSlug: String,
    entry: MapPackManifestEntry,
    onProgress: (progress: Float, downloadedBytes: Long) -> Unit,
  ): Result<CustomCityPackData> = withContext(Dispatchers.IO) {
    val cleanRepo = updaterHelper.normalizeRepoSlug(repoSlug)
    if (cleanRepo.isBlank() || !cleanRepo.contains("/")) {
      return@withContext Result.failure(IllegalArgumentException("সঠিক GitHub Repo কনফিগার করা নেই।"))
    }

    val urlsToTry = listOf(
      "https://raw.githubusercontent.com/$cleanRepo/main/maps/${entry.file}",
      "https://raw.githubusercontent.com/$cleanRepo/master/maps/${entry.file}",
    )

    var lastThrowable: Throwable? = null
    for (url in urlsToTry) {
      val tmpFile = File(packsDir, "${entry.id}.json.tmp")
      val result = runCatching {
        val req = Request.Builder()
          .url(url)
          .header("User-Agent", "BanglaWorld-MapPack-Manager")
          .build()
        client.newCall(req).execute().use { res ->
          if (!res.isSuccessful) {
            throw IllegalStateException("HTTP ${res.code}")
          }
          val body = res.body ?: throw IllegalStateException("Empty response body")
          val totalBytes = body.contentLength().takeIf { it > 0L } ?: entry.sizeBytes.coerceAtLeast(1L)

          body.byteStream().use { input ->
            FileOutputStream(tmpFile).use { output ->
              val buffer = ByteArray(4096)
              var downloaded = 0L
              while (true) {
                if (!coroutineContext.isActive) {
                  throw CancellationException("Download cancelled")
                }
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read
                val prog = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.99f)
                onProgress(prog, downloaded)
              }
              output.flush()
            }
          }

          val text = tmpFile.readText()
          val parsed = MapPackParser.parseCityPack(text)
          val dest = packFileFor(entry.id)
          if (dest.exists()) dest.delete()
          if (!tmpFile.renameTo(dest)) {
            tmpFile.copyTo(dest, overwrite = true)
            tmpFile.delete()
          }
          onProgress(1f, dest.length())
          parsed
        }
      }

      if (result.isSuccess) {
        return@withContext result
      } else {
        if (tmpFile.exists()) tmpFile.delete()
        val err = result.exceptionOrNull()
        if (err is CancellationException) throw err
        lastThrowable = err
      }
    }

    Result.failure(lastThrowable ?: IllegalStateException("ম্যাপ ডাউনলোড ব্যর্থ হয়েছে"))
  }

  companion object {
    fun formatSizeLabel(bytes: Long): String {
      return when {
        bytes <= 0L -> "বেস"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
      }
    }
  }
}
