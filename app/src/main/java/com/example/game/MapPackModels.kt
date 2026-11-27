package com.example.game

import org.json.JSONArray
import org.json.JSONObject

enum class MapPackDownloadStatus {
  BASE_INCLUDED,
  NOT_DOWNLOADED,
  DOWNLOADING,
  INSTALLED,
  ERROR,
}

data class MapPackManifestEntry(
  val id: String,
  val titleBn: String,
  val subtitleBn: String,
  val version: Int,
  val sizeBytes: Long,
  val file: String,
  val builtInZone: WorldZone?,
  val accentHex: Long,
  val previewTagBn: String,
  val spawnX: Float,
  val spawnZ: Float,
) {
  val isBaseMap: Boolean get() = builtInZone == WorldZone.DHAKA
}

data class MapPackUiItem(
  val entry: MapPackManifestEntry,
  val status: MapPackDownloadStatus,
  val progress: Float = 0f,
  val downloadedBytes: Long = 0L,
  val errorMessage: String? = null,
)

data class PackBounds(
  val minX: Float,
  val maxX: Float,
  val minZ: Float,
  val maxZ: Float,
) {
  fun contains(x: Float, z: Float): Boolean = x in minX..maxX && z in minZ..maxZ
}

data class PackTerrainBox(
  val cx: Float,
  val cy: Float,
  val cz: Float,
  val sx: Float,
  val sy: Float,
  val sz: Float,
  val colorHex: Long,
  val isWater: Boolean,
)

data class PackBuildingDef(
  val type: String,
  val cx: Float,
  val cy: Float,
  val cz: Float,
  val sx: Float,
  val sy: Float,
  val sz: Float,
  val colorHex: Long,
  val accentHex: Long,
  val yawDeg: Float = 0f,
  val collidable: Boolean = true,
)

data class PackLandmarkDef(
  val id: String,
  val nameBn: String,
  val x: Float,
  val z: Float,
  val radius: Float,
  val colorHex: Long,
  val packId: String,
  val packTitleBn: String,
)

data class PackMissionDef(
  val id: String,
  val titleBn: String,
  val descriptionBn: String,
  val requiredVehicle: VehicleType?,
  val pickupX: Float,
  val pickupZ: Float,
  val dropX: Float,
  val dropZ: Float,
  val rewardTaka: Int,
  val rewardCoins: Int,
  val rewardGems: Int,
  val timeLimitSec: Int,
  val packId: String,
)

data class PackVehicleSpawn(
  val type: VehicleType,
  val x: Float,
  val z: Float,
  val yawDeg: Float,
)

data class PackNpcSpawn(
  val startX: Float,
  val startZ: Float,
  val endX: Float,
  val endZ: Float,
  val walkSpeed: Float,
  val shirtHex: Long,
  val pantsHex: Long,
)

data class PackCollectibleSpawn(
  val id: Int,
  val x: Float,
  val z: Float,
  val isGem: Boolean,
)

data class CustomCityPackData(
  val id: String,
  val titleBn: String,
  val subtitleBn: String,
  val version: Int,
  val builtInZone: WorldZone?,
  val spawnX: Float,
  val spawnZ: Float,
  val accentHex: Long,
  val bounds: PackBounds?,
  val terrainPatches: List<PackTerrainBox>,
  val roads: List<RoadSegment>,
  val buildings: List<PackBuildingDef>,
  val landmarks: List<PackLandmarkDef>,
  val missions: List<PackMissionDef>,
  val vehicles: List<PackVehicleSpawn>,
  val npcs: List<PackNpcSpawn>,
  val collectibles: List<PackCollectibleSpawn>,
)

object BuiltInMapPackCatalog {
  const val BASE_PACK_ID = "dhaka"

  val baseDhakaEntry = MapPackManifestEntry(
    id = BASE_PACK_ID,
    titleBn = WorldZone.DHAKA.titleBn,
    subtitleBn = WorldZone.DHAKA.subtitleBn,
    version = 1,
    sizeBytes = 0L,
    file = "",
    builtInZone = WorldZone.DHAKA,
    accentHex = WorldZone.DHAKA.accentHex,
    previewTagBn = "বেস ম্যাপ (ইনস্টলড)",
    spawnX = WorldZone.DHAKA.spawnX,
    spawnZ = WorldZone.DHAKA.spawnZ,
  )

  val defaultRemoteEntries: List<MapPackManifestEntry> = listOf(
    MapPackManifestEntry(
      id = "north_bengal",
      titleBn = WorldZone.NORTH_BENGAL.titleBn,
      subtitleBn = WorldZone.NORTH_BENGAL.subtitleBn,
      version = 1,
      sizeBytes = 1420L,
      file = "north_bengal.json",
      builtInZone = WorldZone.NORTH_BENGAL,
      accentHex = WorldZone.NORTH_BENGAL.accentHex,
      previewTagBn = "ঐতিহ্য ও রাজবাড়ি",
      spawnX = WorldZone.NORTH_BENGAL.spawnX,
      spawnZ = WorldZone.NORTH_BENGAL.spawnZ,
    ),
    MapPackManifestEntry(
      id = "sylhet",
      titleBn = WorldZone.SYLHET.titleBn,
      subtitleBn = WorldZone.SYLHET.subtitleBn,
      version = 1,
      sizeBytes = 1360L,
      file = "sylhet.json",
      builtInZone = WorldZone.SYLHET,
      accentHex = WorldZone.SYLHET.accentHex,
      previewTagBn = "পাহাড় ও চা বাগান",
      spawnX = WorldZone.SYLHET.spawnX,
      spawnZ = WorldZone.SYLHET.spawnZ,
    ),
    MapPackManifestEntry(
      id = "padma_sundarbans",
      titleBn = WorldZone.PADMA_SUNDARBANS.titleBn,
      subtitleBn = WorldZone.PADMA_SUNDARBANS.subtitleBn,
      version = 1,
      sizeBytes = 1580L,
      file = "padma_sundarbans.json",
      builtInZone = WorldZone.PADMA_SUNDARBANS,
      accentHex = WorldZone.PADMA_SUNDARBANS.accentHex,
      previewTagBn = "নদী ও ম্যানগ্রোভ",
      spawnX = WorldZone.PADMA_SUNDARBANS.spawnX,
      spawnZ = WorldZone.PADMA_SUNDARBANS.spawnZ,
    ),
    MapPackManifestEntry(
      id = "bandarban_ctg",
      titleBn = WorldZone.BANDARBAN_SYLHET.titleBn,
      subtitleBn = WorldZone.BANDARBAN_SYLHET.subtitleBn,
      version = 1,
      sizeBytes = 1490L,
      file = "bandarban_ctg.json",
      builtInZone = WorldZone.BANDARBAN_SYLHET,
      accentHex = WorldZone.BANDARBAN_SYLHET.accentHex,
      previewTagBn = "বন্দর ও মেঘের পাহাড়",
      spawnX = WorldZone.BANDARBAN_SYLHET.spawnX,
      spawnZ = WorldZone.BANDARBAN_SYLHET.spawnZ,
    ),
    MapPackManifestEntry(
      id = "coxs_bazar",
      titleBn = WorldZone.COXS_BAZAR.titleBn,
      subtitleBn = WorldZone.COXS_BAZAR.subtitleBn,
      version = 1,
      sizeBytes = 1390L,
      file = "coxs_bazar.json",
      builtInZone = WorldZone.COXS_BAZAR,
      accentHex = WorldZone.COXS_BAZAR.accentHex,
      previewTagBn = "সমুদ্র সৈকত ও দ্বীপ",
      spawnX = WorldZone.COXS_BAZAR.spawnX,
      spawnZ = WorldZone.COXS_BAZAR.spawnZ,
    ),
  )

  fun packIdForZone(zone: WorldZone): String = when (zone) {
    WorldZone.DHAKA -> BASE_PACK_ID
    WorldZone.NORTH_BENGAL -> "north_bengal"
    WorldZone.SYLHET -> "sylhet"
    WorldZone.PADMA_SUNDARBANS -> "padma_sundarbans"
    WorldZone.BANDARBAN_SYLHET -> "bandarban_ctg"
    WorldZone.COXS_BAZAR -> "coxs_bazar"
  }
}

object MapPackParser {
  fun parseHexColor(raw: String?, fallback: Long): Long {
    if (raw.isNullOrBlank()) return fallback
    val cleaned = raw.trim().removePrefix("0x").removePrefix("0X").removePrefix("#")
    val parsed = cleaned.toLongOrNull(16) ?: return fallback
    return if (cleaned.length <= 6) (0xFF000000L or parsed) else parsed
  }

  fun parseManifest(jsonText: String): List<MapPackManifestEntry> {
    val root = JSONObject(jsonText)
    val packsArr = root.optJSONArray("packs") ?: return emptyList()
    val result = mutableListOf<MapPackManifestEntry>()
    for (i in 0 until packsArr.length()) {
      val obj = packsArr.optJSONObject(i) ?: continue
      val id = obj.optString("id").trim()
      val file = obj.optString("file").trim()
      if (id.isBlank() || file.isBlank()) continue
      val zoneStr = obj.optString("builtInZone", "").trim()
      val builtInZone = if (zoneStr.isNotBlank() && zoneStr != "null") {
        runCatching { WorldZone.valueOf(zoneStr) }.getOrNull()
      } else {
        null
      }
      result.add(
        MapPackManifestEntry(
          id = id,
          titleBn = obj.optString("titleBn", id),
          subtitleBn = obj.optString("subtitleBn", ""),
          version = obj.optInt("version", 1),
          sizeBytes = obj.optLong("sizeBytes", 1500L),
          file = file,
          builtInZone = builtInZone,
          accentHex = parseHexColor(obj.optString("accentHex"), 0xFF008751L),
          previewTagBn = obj.optString("previewTagBn", "শহর প্যাক"),
          spawnX = obj.optDouble("spawnX", 0.0).toFloat(),
          spawnZ = obj.optDouble("spawnZ", 16.0).toFloat(),
        ),
      )
    }
    return result
  }

  fun parseCityPack(jsonText: String): CustomCityPackData {
    val obj = JSONObject(jsonText)
    val id = obj.optString("id").trim()
    require(id.isNotBlank()) { "Map pack missing id" }

    val titleBn = obj.optString("titleBn", id)
    val subtitleBn = obj.optString("subtitleBn", "")
    val version = obj.optInt("version", 1)
    val zoneStr = obj.optString("builtInZone", "").trim()
    val builtInZone = if (zoneStr.isNotBlank() && zoneStr != "null") {
      runCatching { WorldZone.valueOf(zoneStr) }.getOrNull()
    } else {
      null
    }
    val spawnX = obj.optDouble("spawnX", 0.0).toFloat()
    val spawnZ = obj.optDouble("spawnZ", 16.0).toFloat()
    val accentHex = parseHexColor(obj.optString("accentHex"), 0xFF008751L)

    val boundsObj = obj.optJSONObject("bounds")
    val bounds = if (boundsObj != null) {
      PackBounds(
        minX = boundsObj.optDouble("minX", -100.0).toFloat(),
        maxX = boundsObj.optDouble("maxX", 100.0).toFloat(),
        minZ = boundsObj.optDouble("minZ", -100.0).toFloat(),
        maxZ = boundsObj.optDouble("maxZ", 100.0).toFloat(),
      )
    } else {
      null
    }

    val terrainPatches = parseArray(obj.optJSONArray("terrainPatches")) { t ->
      PackTerrainBox(
        cx = t.optDouble("cx").toFloat(),
        cy = t.optDouble("cy", -0.35).toFloat(),
        cz = t.optDouble("cz").toFloat(),
        sx = t.optDouble("sx", 20.0).toFloat(),
        sy = t.optDouble("sy", 0.7).toFloat(),
        sz = t.optDouble("sz", 20.0).toFloat(),
        colorHex = parseHexColor(t.optString("colorHex"), 0xFF4F8245L),
        isWater = t.optBoolean("isWater", false),
      )
    }

    val roads = parseArray(obj.optJSONArray("roads")) { r ->
      RoadSegment(
        cx = r.optDouble("cx").toFloat(),
        cz = r.optDouble("cz").toFloat(),
        len = r.optDouble("len", 40.0).toFloat(),
        width = r.optDouble("width", 9.0).toFloat(),
        alongZ = r.optBoolean("alongZ", false),
      )
    }

    val buildings = parseArray(obj.optJSONArray("buildings")) { b ->
      PackBuildingDef(
        type = b.optString("type", "box"),
        cx = b.optDouble("cx").toFloat(),
        cy = b.optDouble("cy", 0.0).toFloat(),
        cz = b.optDouble("cz").toFloat(),
        sx = b.optDouble("sx", 10.0).toFloat(),
        sy = b.optDouble("sy", 10.0).toFloat(),
        sz = b.optDouble("sz", 10.0).toFloat(),
        colorHex = parseHexColor(b.optString("colorHex"), 0xFFE8DFCAL),
        accentHex = parseHexColor(b.optString("accentHex"), 0xFF90A4AEL),
        yawDeg = b.optDouble("yawDeg", 0.0).toFloat(),
        collidable = b.optBoolean("collidable", true),
      )
    }

    val landmarks = parseArray(obj.optJSONArray("landmarks")) { lm ->
      PackLandmarkDef(
        id = lm.optString("id"),
        nameBn = lm.optString("nameBn"),
        x = lm.optDouble("x").toFloat(),
        z = lm.optDouble("z").toFloat(),
        radius = lm.optDouble("radius", 30.0).toFloat(),
        colorHex = parseHexColor(lm.optString("colorHex"), accentHex),
        packId = id,
        packTitleBn = titleBn,
      )
    }

    val missions = parseArray(obj.optJSONArray("missions")) { m ->
      val reqVehStr = m.optString("requiredVehicle", "").trim()
      val reqVeh = if (reqVehStr.isNotBlank() && reqVehStr != "null") {
        runCatching { VehicleType.valueOf(reqVehStr) }.getOrNull()
      } else {
        null
      }
      PackMissionDef(
        id = m.optString("id"),
        titleBn = m.optString("titleBn"),
        descriptionBn = m.optString("descriptionBn"),
        requiredVehicle = reqVeh,
        pickupX = m.optDouble("pickupX").toFloat(),
        pickupZ = m.optDouble("pickupZ").toFloat(),
        dropX = m.optDouble("dropX").toFloat(),
        dropZ = m.optDouble("dropZ").toFloat(),
        rewardTaka = m.optInt("rewardTaka", 800),
        rewardCoins = m.optInt("rewardCoins", 40),
        rewardGems = m.optInt("rewardGems", 4),
        timeLimitSec = m.optInt("timeLimitSec", 120),
        packId = id,
      )
    }

    val vehicles = parseArray(obj.optJSONArray("vehicles")) { v ->
      val vType = runCatching { VehicleType.valueOf(v.optString("type", "RICKSHAW")) }
        .getOrDefault(VehicleType.RICKSHAW)
      PackVehicleSpawn(
        type = vType,
        x = v.optDouble("x").toFloat(),
        z = v.optDouble("z").toFloat(),
        yawDeg = v.optDouble("yawDeg", 0.0).toFloat(),
      )
    }

    val npcs = parseArray(obj.optJSONArray("npcs")) { n ->
      PackNpcSpawn(
        startX = n.optDouble("startX").toFloat(),
        startZ = n.optDouble("startZ").toFloat(),
        endX = n.optDouble("endX").toFloat(),
        endZ = n.optDouble("endZ").toFloat(),
        walkSpeed = n.optDouble("walkSpeed", 2.2).toFloat(),
        shirtHex = parseHexColor(n.optString("shirtHex"), 0xFF008751L),
        pantsHex = parseHexColor(n.optString("pantsHex"), 0xFF1F3A5FL),
      )
    }

    val collectibles = parseArray(obj.optJSONArray("collectibles")) { c ->
      PackCollectibleSpawn(
        id = c.optInt("id", 900),
        x = c.optDouble("x").toFloat(),
        z = c.optDouble("z").toFloat(),
        isGem = c.optBoolean("isGem", false),
      )
    }

    return CustomCityPackData(
      id = id,
      titleBn = titleBn,
      subtitleBn = subtitleBn,
      version = version,
      builtInZone = builtInZone,
      spawnX = spawnX,
      spawnZ = spawnZ,
      accentHex = accentHex,
      bounds = bounds,
      terrainPatches = terrainPatches,
      roads = roads,
      buildings = buildings,
      landmarks = landmarks,
      missions = missions,
      vehicles = vehicles,
      npcs = npcs,
      collectibles = collectibles,
    )
  }

  private inline fun <T> parseArray(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
    if (arr == null) return emptyList()
    val out = ArrayList<T>(arr.length())
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      out.add(mapper(obj))
    }
    return out
  }
}
