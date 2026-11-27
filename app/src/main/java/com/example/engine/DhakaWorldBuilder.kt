package com.example.engine

import com.example.game.BanglaWorldCatalog
import com.example.game.CustomCityPackData
import com.example.game.RoadSegment
import com.example.game.WorldZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class WorldBuildData(
  val staticMb: MeshBuilder,
  val waterMb: MeshBuilder,
  val lightsMb: MeshBuilder,
  val colliders: List<Aabb2D>,
  val colliderGrid: SpatialColliderGrid,
  val roads: List<RoadSegment>,
  val tongStalls: List<Vec3>,
  val fuelPumps: List<Vec3>,
  val metroStations: List<Vec3>,
)

data class WorldBuildResult(
  val staticMesh: GpuMesh,
  val waterMesh: GpuMesh,
  val nightLightsMesh: GpuMesh,
  val colliders: List<Aabb2D>,
  val colliderGrid: SpatialColliderGrid,
  val roads: List<RoadSegment>,
  val tongStalls: List<Vec3>,
  val fuelPumps: List<Vec3>,
  val metroStations: List<Vec3>,
)

object DhakaWorldBuilder {

  private const val METRO_TRACK_X = -46f
  private const val METRO_DECK_Y = 9.0f

  @Volatile
  var activeCustomPacks: List<CustomCityPackData> = emptyList()

  fun zoneForCoord(x: Float, z: Float): WorldZone {
    return when {
      x > 495f && z > 660f -> WorldZone.COXS_BAZAR
      x > 290f && z < 45f -> WorldZone.SYLHET
      x > 250f -> WorldZone.BANDARBAN_SYLHET
      z > 255f -> WorldZone.PADMA_SUNDARBANS
      x < -250f || z < -285f -> WorldZone.NORTH_BENGAL
      else -> WorldZone.DHAKA
    }
  }

  fun overlapsAnyRoad(minX: Float, maxX: Float, minZ: Float, maxZ: Float, pad: Float = 1.2f): Boolean {
    val allRoads = BanglaWorldCatalog.roadNetwork + BanglaWorldCatalog.bridgeSpans
    for (r in allRoads) {
      val rMinX = r.minX - pad
      val rMaxX = r.maxX + pad
      val rMinZ = r.minZ - pad
      val rMaxZ = r.maxZ + pad
      if (minX < rMaxX && maxX > rMinX && minZ < rMaxZ && maxZ > rMinZ) {
        return true
      }
    }
    return false
  }

  fun getTerrainHeight(x: Float, z: Float): Float {
    // 1. Buriganga Bridge (x in -6..6, z in 204..250)
    if (x in -6f..6f && z in 204f..250f) {
      return when {
        z < 212f -> (z - 204f) / 8f * 3.4f
        z > 242f -> (250f - z) / 8f * 3.4f
        else -> 3.4f
      }
    }

    // 2. Monumental Padma Multi-Purpose Bridge (x in -6.8..6.8, z in 275..715)
    if (x in -6.8f..6.8f && z in 275f..715f) {
      return when {
        z < 360f -> (z - 275f) / 85f * 10.5f
        z > 630f -> (715f - z) / 85f * 10.5f
        else -> 10.5f
      }
    }

    // 3. Hatirjheel Arch Bridges (x in 60..200, at z = -20 and z = +20)
    if (x in 60f..200f && (z in -23.5f..-16.5f || z in 16.5f..23.5f)) {
      return when {
        x < 72f -> (x - 60f) / 12f * 2.6f
        x > 188f -> (200f - x) / 12f * 2.6f
        else -> 2.6f
      }
    }

    // 4. Sylhet Keane Bridge over Surma River (x in 434..446, z in -90..-46)
    if (x in 434f..446f && z in -90f..-46f) {
      return when {
        z < -82f -> (z + 90f) / 8f * 3.2f
        z > -54f -> (-46f - z) / 8f * 3.2f
        else -> 3.2f
      }
    }

    // 5. Chattogram Karnaphuli Bridge (x in 454..466, z in 384..446)
    if (x in 454f..466f && z in 384f..446f) {
      return when {
        z < 395f -> (z - 384f) / 11f * 3.6f
        z > 435f -> (446f - z) / 11f * 3.6f
        else -> 3.6f
      }
    }

    // 6. Sangsad Bhaban Red Brick South Plaza gentle platform
    if (x in -34f..34f && z in -54f..-32f) {
      return 0.7f
    }

    // 7. Sylhet Tea Hills & Jaflong Foothills (x > 465, z in -440..-140)
    if (x > 465f && z in -440f..-140f) {
      val hillFactor = ((x - 465f) / 80f).coerceIn(0f, 1f)
      val peakTea = maxOf(0f, 1f - Math3D.dist2D(x, z, 520f, -245f) / 62f) * 9.5f
      val peakJaflong = maxOf(0f, 1f - Math3D.dist2D(x, z, 630f, -405f) / 58f) * 13.5f
      val wave = sin((x - 465f) * 0.035f) * cos(z * 0.035f) * 1.8f
      return maxOf(0f, hillFactor * 2.4f + wave * hillFactor + peakTea + peakJaflong)
    }

    // 8. Bandarban Mountain Range & Nilgiri Peak (x > 525, z in 240..480)
    if (x > 525f && z in 240f..480f) {
      val hillFactor = ((x - 525f) / 85f).coerceIn(0f, 1f)
      val wave = sin((x - 525f) * 0.032f) * cos((z - 320f) * 0.032f) * 2.6f
      val peakNilgiri = maxOf(0f, 1f - Math3D.dist2D(x, z, 728f, 350f) / 95f) * 22.0f
      val peakSouth = maxOf(0f, 1f - Math3D.dist2D(x, z, 695f, 445f) / 65f) * 12.0f
      return maxOf(0f, hillFactor * 3.4f + wave * hillFactor + peakNilgiri + peakSouth)
    }

    // 9. Bay of Bengal Ocean & Saint Martin's Island
    if (x > 665f && z > 660f) {
      val dSaint = Math3D.dist2D(x, z, 790f, 1110f)
      if (dSaint < 31f) return 0.45f
      return -0.55f
    }
    if (z > 1098f && x in -220f..350f) {
      return -0.55f
    }

    // 10. Rivers & Lakes
    if (isWaterAt(x, z)) return -0.55f

    return 0f
  }

  fun isWaterAt(x: Float, z: Float): Boolean {
    // Buriganga River (Old Dhaka, z in 212..242)
    if (z in 212f..242f && x in -240f..250f) {
      return x !in -6f..6f
    }
    // Mighty Padma River (z in 360..630, x in -520..260)
    if (z in 360f..630f && x in -520f..260f) {
      return x !in -6.8f..6.8f
    }
    // Rajshahi Padma Western Channel
    if (x in -610f..-540f && z in -260f..240f) {
      return true
    }
    // Mymensingh Brahmaputra River
    if (x in 55f..115f && z in -440f..-300f) {
      return true
    }
    // Barishal Kirtankhola River
    if (x in 160f..225f && z in 750f..930f) {
      return true
    }
    // Sylhet Surma River (x in 310..620, z in -82..-54)
    if (z in -82f..-54f && x in 310f..620f) {
      return x !in 434f..446f
    }
    // Chattogram Karnaphuli River (x in 310..650, z in 395..435)
    if (z in 395f..435f && x in 310f..650f) {
      return x !in 454f..466f
    }
    // Hatirjheel Lake (x in 68..192, z in -55..42)
    if (x in 68f..192f && z in -55f..42f) {
      val onBridge1 = z in -23.5f..-16.5f
      val onBridge2 = z in 16.5f..23.5f
      return !onBridge1 && !onBridge2
    }
    // Sangsad Crescent Lake (x in -55..55, z in -132..-114)
    if (x in -55f..55f && z in -132f..-114f) {
      return x !in -5.5f..5.5f
    }
    // Bay of Bengal at Kuakata South Coast
    if (z > 1098f && x in -220f..350f) {
      return true
    }
    // Bay of Bengal at Cox's Bazar & Saint Martin's Island
    if (x > 665f && z > 660f) {
      return Math3D.dist2D(x, z, 790f, 1110f) >= 30f
    }
    // 10. Custom downloaded city pack water check
    for (pack in activeCustomPacks) {
      for (patch in pack.terrainPatches) {
        if (patch.isWater &&
          x in (patch.cx - patch.sx * 0.5f)..(patch.cx + patch.sx * 0.5f) &&
          z in (patch.cz - patch.sz * 0.5f)..(patch.cz + patch.sz * 0.5f)
        ) {
          return true
        }
      }
    }
    return false
  }

  fun buildWorld(
    includeExtraDetail: Boolean,
    installedZones: Set<WorldZone> = WorldZone.entries.toSet(),
    customPacks: List<CustomCityPackData> = emptyList(),
  ): WorldBuildResult {
    val data = buildWorldData(includeExtraDetail, installedZones, customPacks)
    return WorldBuildResult(
      staticMesh = data.staticMb.buildGpuMesh(),
      waterMesh = data.waterMb.buildGpuMesh(),
      nightLightsMesh = data.lightsMb.buildGpuMesh(),
      colliders = data.colliders,
      colliderGrid = data.colliderGrid,
      roads = data.roads,
      tongStalls = data.tongStalls,
      fuelPumps = data.fuelPumps,
      metroStations = data.metroStations,
    )
  }

  fun buildWorldData(
    includeExtraDetail: Boolean,
    installedZones: Set<WorldZone> = WorldZone.entries.toSet(),
    customPacks: List<CustomCityPackData> = emptyList(),
  ): WorldBuildData {
    activeCustomPacks = customPacks
    val zones = installedZones + WorldZone.DHAKA
    val staticMb = MeshBuilder(196608)
    val waterMb = MeshBuilder(24576)
    val lightsMb = MeshBuilder(24576)
    val colliders = mutableListOf<Aabb2D>()
    val tongStalls = mutableListOf<Vec3>()
    val fuelPumps = mutableListOf<Vec3>()
    val metroStations = mutableListOf<Vec3>()
    val builtInRoads = (BanglaWorldCatalog.roadNetwork + BanglaWorldCatalog.bridgeSpans)
      .filter { zones.contains(zoneForCoord(it.cx, it.cz)) }
    val customRoads = customPacks.flatMap { it.roads }
    val roads = builtInRoads + customRoads

    // 1. Base Geography (only installed zones)
    buildTerrainAndWater(staticMb, waterMb, zones)

    // 2. Interconnected Highways & Bridges (only installed zones)
    buildRoadsAndBridges(staticMb, lightsMb, colliders, includeExtraDetail, zones)

    // 3. Dhaka Base Map Landmarks (always installed)
    buildSangsadBhaban(staticMb, waterMb, lightsMb, colliders)
    buildAhsanManzilAndSadarghat(staticMb, lightsMb, colliders)
    buildLalbaghFort(staticMb, waterMb, colliders)
    buildShaheedMinarAndCurzonHall(staticMb, lightsMb, colliders)
    buildHatirjheel(staticMb, lightsMb, colliders)
    buildMetroLineAndStations(staticMb, lightsMb, colliders, metroStations)
    buildShahjalalAirport(staticMb, lightsMb, colliders)

    // 4. Downloadable Regional Divisions
    if (zones.contains(WorldZone.PADMA_SUNDARBANS)) {
      buildPadmaBridge(staticMb, lightsMb, colliders)
      buildKhulnaBagerhatBarishalKuakata(staticMb, waterMb, lightsMb, colliders, includeExtraDetail)
    }
    if (zones.contains(WorldZone.NORTH_BENGAL)) {
      buildNorthBengalAndMymensingh(staticMb, lightsMb, colliders, includeExtraDetail)
    }
    if (zones.contains(WorldZone.SYLHET)) {
      buildSylhetDivision(staticMb, waterMb, lightsMb, colliders, includeExtraDetail)
    }
    if (zones.contains(WorldZone.BANDARBAN_SYLHET)) {
      buildCumillaChattogramBandarban(staticMb, waterMb, lightsMb, colliders, includeExtraDetail)
    }
    if (zones.contains(WorldZone.COXS_BAZAR)) {
      buildCoxsBazarAndSaintMartin(staticMb, waterMb, lightsMb, colliders)
    }

    // 5. Neighborhoods, Districts, Properties, Tong Stalls, Fuel Pumps & Trees (filtered by installed zones)
    buildDhakaCityBlocks(staticMb, lightsMb, colliders, includeExtraDetail)
    buildDhakaHubDistricts(staticMb, waterMb, lightsMb, colliders, includeExtraDetail)
    buildBuyableProperties(staticMb, lightsMb, colliders, zones)
    buildTongStallsAndPumps(staticMb, lightsMb, colliders, tongStalls, fuelPumps, zones)
    buildTrees(staticMb, colliders, includeExtraDetail, zones)

    // 6. Dynamically Downloaded Custom City Packs (JSON-driven)
    for (pack in customPacks) {
      buildCustomCityPack(pack, staticMb, waterMb, lightsMb, colliders, tongStalls, fuelPumps, includeExtraDetail)
    }

    return WorldBuildData(
      staticMb = staticMb,
      waterMb = waterMb,
      lightsMb = lightsMb,
      colliders = colliders,
      colliderGrid = SpatialColliderGrid(colliders, cellSize = 48f),
      roads = roads,
      tongStalls = tongStalls,
      fuelPumps = fuelPumps,
      metroStations = metroStations,
    )
  }

  private fun buildCustomCityPack(
    pack: CustomCityPackData,
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    tongStalls: MutableList<Vec3>,
    fuelPumps: MutableList<Vec3>,
    extraDetail: Boolean,
  ) {
    for (patch in pack.terrainPatches) {
      if (patch.isWater) {
        waterMb.addBox(patch.cx, patch.cy, patch.cz, patch.sx, patch.sy, patch.sz, patch.colorHex)
      } else {
        mb.addBox(patch.cx, patch.cy, patch.cz, patch.sx, patch.sy, patch.sz, patch.colorHex)
      }
    }

    val roadColor = 0xFF2E3136
    val stripeColor = 0xFFEAECEF
    val curbColor = 0xFFB8C0C8
    for (r in pack.roads) {
      if (r.alongZ) {
        mb.addBox(r.cx, 0.03f, r.cz, r.width + 1.4f, 0.06f, r.len, curbColor)
        mb.addBox(r.cx, 0.05f, r.cz, r.width, 0.08f, r.len, roadColor)
        if (extraDetail) {
          var z = r.cz - r.len * 0.5f + 4f
          while (z < r.cz + r.len * 0.5f - 4f) {
            mb.addBox(r.cx, 0.07f, z, 0.32f, 0.08f, 3.2f, stripeColor)
            z += 9.0f
          }
        }
      } else {
        mb.addBox(r.cx, 0.03f, r.cz, r.len, 0.06f, r.width + 1.4f, curbColor)
        mb.addBox(r.cx, 0.05f, r.cz, r.len, 0.08f, r.width, roadColor)
        if (extraDetail) {
          var x = r.cx - r.len * 0.5f + 4f
          while (x < r.cx + r.len * 0.5f - 4f) {
            mb.addBox(x, 0.07f, r.cz, 3.2f, 0.08f, 0.32f, stripeColor)
            x += 9.0f
          }
        }
      }
    }

    for (b in pack.buildings) {
      val yaw = Math.toRadians(b.yawDeg.toDouble()).toFloat()
      when (b.type) {
        "dome_mosque" -> {
          mb.addBox(b.cx, b.cy + 0.4f, b.cz, b.sx + 2f, 0.8f, b.sz + 2f, 0xFFD7CCC8)
          mb.addBox(b.cx, b.cy + b.sy * 0.5f, b.cz, b.sx, b.sy, b.sz, b.colorHex)
          mb.addBox(b.cx, b.cy + b.sy + 0.3f, b.cz, b.sx + 0.6f, 0.6f, b.sz + 0.6f, 0xFFECEFF1)
          mb.addDome(b.cx, b.cy + b.sy + 0.6f, b.cz, minOf(b.sx, b.sz) * 0.32f, 10, 5, b.accentHex)
          lightsMb.addBox(b.cx, b.cy + b.sy * 0.6f, b.cz + b.sz * 0.5f + 0.08f, b.sx * 0.5f, 0.5f, 0.1f, 0xFFFFE082)
          if (b.collidable) {
            colliders.add(Aabb2D(b.cx - b.sx * 0.5f, b.cx + b.sx * 0.5f, b.cz - b.sz * 0.5f, b.cz + b.sz * 0.5f))
          }
        }
        "palace" -> {
          mb.addBox(b.cx, b.cy + 0.4f, b.cz, b.sx + 1.6f, 0.8f, b.sz + 1.6f, 0xFFE5DED0)
          mb.addBox(b.cx, b.cy + b.sy * 0.5f, b.cz, b.sx, b.sy, b.sz, b.colorHex, yaw)
          mb.addBox(b.cx, b.cy + b.sy + 0.35f, b.cz, b.sx + 0.8f, 0.7f, b.sz + 0.8f, b.accentHex, yaw)
          if (extraDetail) {
            lightsMb.addBox(b.cx, b.cy + b.sy * 0.6f, b.cz + b.sz * 0.5f + 0.08f, b.sx * 0.6f, 1.0f, 0.1f, 0xFFFFE57F)
          }
          if (b.collidable) {
            colliders.add(Aabb2D(b.cx - b.sx * 0.5f, b.cx + b.sx * 0.5f, b.cz - b.sz * 0.5f, b.cz + b.sz * 0.5f))
          }
        }
        "tree_cluster" -> {
          mb.addCylinder(b.cx, b.cy + 1.8f, b.cz, 0.28f, 0.42f, 3.6f, 6, b.accentHex)
          mb.addDome(b.cx, b.cy + 3.4f, b.cz, 2.3f, 7, 3, b.colorHex)
          if (b.collidable) {
            colliders.add(Aabb2D(b.cx - 0.5f, b.cx + 0.5f, b.cz - 0.5f, b.cz + 0.5f))
          }
        }
        "tong_stall" -> {
          mb.addBox(b.cx, b.cy + 0.6f, b.cz, 2.8f, 1.2f, 1.8f, b.colorHex)
          mb.addBox(b.cx, b.cy + 2.5f, b.cz, 3.4f, 0.25f, 2.4f, b.accentHex)
          lightsMb.addBox(b.cx, b.cy + 2.25f, b.cz + 0.5f, 0.35f, 0.25f, 0.35f, 0xFFFFB74D)
          if (b.collidable) {
            colliders.add(Aabb2D(b.cx - 1.5f, b.cx + 1.5f, b.cz - 1.0f, b.cz + 1.8f))
          }
          tongStalls.add(Vec3(b.cx, b.cy, b.cz))
        }
        "fuel_pump" -> {
          mb.addBox(b.cx, b.cy + 3.8f, b.cz, 6.5f, 0.55f, 4.8f, b.colorHex)
          mb.addCylinder(b.cx - 2.4f, b.cy + 1.9f, b.cz, 0.22f, 0.22f, 3.8f, 6, 0xFFECEFF1)
          mb.addCylinder(b.cx + 2.4f, b.cy + 1.9f, b.cz, 0.22f, 0.22f, 3.8f, 6, 0xFFECEFF1)
          mb.addBox(b.cx, b.cy + 1.05f, b.cz, 1.2f, 2.1f, 0.9f, b.accentHex)
          lightsMb.addBox(b.cx, b.cy + 3.5f, b.cz, 4.4f, 0.2f, 2.6f, 0xFFFFFFFF)
          if (b.collidable) {
            colliders.add(Aabb2D(b.cx - 0.7f, b.cx + 0.7f, b.cz - 0.5f, b.cz + 0.5f))
          }
          fuelPumps.add(Vec3(b.cx, b.cy, b.cz))
        }
        else -> {
          mb.addBox(b.cx, b.cy + b.sy * 0.5f, b.cz, b.sx, b.sy, b.sz, b.colorHex, yaw)
          mb.addBox(b.cx, b.cy + b.sy + 0.3f, b.cz, b.sx + 0.4f, 0.6f, b.sz + 0.4f, b.accentHex, yaw)
          if (extraDetail) {
            lightsMb.addBox(b.cx, b.cy + b.sy * 0.6f, b.cz + b.sz * 0.5f + 0.06f, b.sx * 0.65f, 1.0f, 0.1f, 0xFFFFE57F)
          }
          if (b.collidable) {
            colliders.add(Aabb2D(b.cx - b.sx * 0.5f, b.cx + b.sx * 0.5f, b.cz - b.sz * 0.5f, b.cz + b.sz * 0.5f))
          }
        }
      }
    }
  }

  private fun buildTerrainAndWater(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    zones: Set<WorldZone>,
  ) {
    // Dhaka Base Ground & Buriganga River
    mb.addBox(0f, -0.5f, -35f, 540f, 1f, 520f, 0xFF4A7C44)
    waterMb.addBox(5f, -0.45f, 227f, 490f, 0.3f, 30f, 0xFF1F6E7D) // Buriganga

    if (zones.contains(WorldZone.NORTH_BENGAL)) {
      mb.addBox(-310f, -0.5f, -350f, 700f, 1f, 760f, 0xFF4A7C44)
      waterMb.addBox(-575f, -0.45f, -10f, 70f, 0.3f, 500f, 0xFF1F6E7D) // Rajshahi Padma Channel
      waterMb.addBox(85f, -0.45f, -370f, 60f, 0.3f, 140f, 0xFF217A8A)  // Mymensingh Brahmaputra
    }

    if (zones.contains(WorldZone.SYLHET)) {
      mb.addBox(490f, -0.5f, -220f, 440f, 1f, 520f, 0xFF4A7C44)
      waterMb.addBox(465f, -0.45f, -68f, 310f, 0.3f, 28f, 0xFF217A8A) // Sylhet Surma
      buildHillCluster(mb, 520f, -245f, 10.5f, 52f, 0xFF689F38)
      buildHillCluster(mb, 630f, -405f, 14.5f, 50f, 0xFF4E8C38)
      buildHillCluster(mb, 595f, -195f, 8.5f, 36f, 0xFF7CB342)
    }

    if (zones.contains(WorldZone.PADMA_SUNDARBANS)) {
      mb.addBox(-120f, -0.5f, 865f, 820f, 1f, 470f, 0xFF3E7040)
      mb.addBox(-290f, -0.25f, 1055f, 220f, 0.55f, 150f, 0xFF3A5A35)
      mb.addBox(105f, -0.35f, 1075f, 220f, 0.85f, 48f, 0xFFE6C88A)
      waterMb.addBox(-130f, -0.45f, 495f, 780f, 0.3f, 270f, 0xFF1B6475) // Mighty Padma
      waterMb.addBox(192.5f, -0.45f, 840f, 65f, 0.3f, 180f, 0xFF1F6E7D) // Barishal Kirtankhola
      waterMb.addBox(65f, -0.45f, 1150f, 570f, 0.3f, 110f, 0xFF0E7490)  // Kuakata Bay of Bengal
    }

    if (zones.contains(WorldZone.BANDARBAN_SYLHET)) {
      mb.addBox(520f, -0.5f, 360f, 450f, 1f, 620f, 0xFF4F8245)
      waterMb.addBox(480f, -0.45f, 415f, 340f, 0.3f, 40f, 0xFF1D6B7D) // Karnaphuli
      buildHillCluster(mb, 728f, 350f, 23.0f, 78f, 0xFF3E783B) // Nilgiri Peak
      buildHillCluster(mb, 695f, 445f, 13.0f, 52f, 0xFF356A33)
      buildHillCluster(mb, 755f, 275f, 15.5f, 46f, 0xFF2E612D)
    }

    if (zones.contains(WorldZone.COXS_BAZAR)) {
      mb.addBox(580f, -0.5f, 870f, 220f, 1f, 430f, 0xFF4F8245)
      mb.addBox(635f, -0.35f, 875f, 68f, 0.85f, 390f, 0xFFE6C88A)
      waterMb.addBox(790f, -0.45f, 930f, 250f, 0.3f, 540f, 0xFF0E7490)
    }
  }

  private fun buildHillCluster(mb: MeshBuilder, cx: Float, cz: Float, height: Float, radius: Float, colorHex: Long) {
    mb.addCone(cx, height * 0.5f, cz, radius, height, 10, colorHex)
    mb.addCone(cx - radius * 0.45f, height * 0.34f, cz + radius * 0.35f, radius * 0.68f, height * 0.68f, 8, colorHex)
    mb.addCone(cx + radius * 0.45f, height * 0.36f, cz - radius * 0.3f, radius * 0.72f, height * 0.72f, 8, colorHex)
  }

  private fun buildRoadsAndBridges(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
    zones: Set<WorldZone>,
  ) {
    val roadColor = 0xFF2E3136
    val stripeColor = 0xFFEAECEF
    val curbColor = 0xFFB8C0C8

    // Draw ground-level highways & boulevards for installed zones
    for (r in BanglaWorldCatalog.roadNetwork) {
      if (!zones.contains(zoneForCoord(r.cx, r.cz))) continue
      if (r.alongZ) {
        mb.addBox(r.cx, 0.03f, r.cz, r.width + 1.4f, 0.06f, r.len, curbColor)
        mb.addBox(r.cx, 0.05f, r.cz, r.width, 0.08f, r.len, roadColor)
        if (extraDetail) {
          var z = r.cz - r.len * 0.5f + 4f
          while (z < r.cz + r.len * 0.5f - 4f) {
            mb.addBox(r.cx, 0.07f, z, 0.32f, 0.08f, 3.2f, stripeColor)
            z += 9.0f
          }
        }
      } else {
        mb.addBox(r.cx, 0.03f, r.cz, r.len, 0.06f, r.width + 1.4f, curbColor)
        mb.addBox(r.cx, 0.05f, r.cz, r.len, 0.08f, r.width, roadColor)
        if (extraDetail) {
          var x = r.cx - r.len * 0.5f + 4f
          while (x < r.cx + r.len * 0.5f - 4f) {
            mb.addBox(x, 0.07f, r.cz, 3.2f, 0.08f, 0.32f, stripeColor)
            x += 9.0f
          }
        }
      }
    }

    // Buriganga Bridge (x = 0, z = 204..250) — Dhaka Base Map
    mb.addRampZ(0f, 11.5f, 204f, 0.06f, 212f, 3.4f, 0.7f, roadColor)
    mb.addBox(0f, 3.1f, 227f, 12.2f, 0.7f, 30f, curbColor)
    mb.addBox(0f, 3.42f, 227f, 10.8f, 0.14f, 30f, roadColor)
    mb.addRampZ(0f, 11.5f, 242f, 3.4f, 250f, 0.06f, 0.7f, roadColor)
    colliders.add(Aabb2D(-6.9f, -5.9f, 208f, 246f, minY = 2.0f, maxY = 12f, blocksRoads = false))
    colliders.add(Aabb2D(5.9f, 6.9f, 208f, 246f, minY = 2.0f, maxY = 12f, blocksRoads = false))

    // Keane Bridge over Surma River (Sylhet)
    if (zones.contains(WorldZone.SYLHET)) {
      mb.addRampZ(440f, 11.2f, -90f, 0.06f, -82f, 3.2f, 0.65f, roadColor)
      mb.addBox(440f, 2.95f, -68f, 11.8f, 0.6f, 28f, curbColor)
      mb.addBox(440f, 3.24f, -68f, 10.6f, 0.12f, 28f, roadColor)
      mb.addRampZ(440f, 11.2f, -54f, 3.2f, -46f, 0.06f, 0.65f, roadColor)
      mb.addBox(434.4f, 5.0f, -68f, 0.5f, 3.6f, 26f, 0xFFB71C1C)
      mb.addBox(445.6f, 5.0f, -68f, 0.5f, 3.6f, 26f, 0xFFB71C1C)
      colliders.add(Aabb2D(433.4f, 434.4f, -86f, -50f, minY = 2.0f, maxY = 12f, blocksRoads = false))
      colliders.add(Aabb2D(445.6f, 446.6f, -86f, -50f, minY = 2.0f, maxY = 12f, blocksRoads = false))
    }

    // Karnaphuli Bridge & Bandarban Mountain Road
    if (zones.contains(WorldZone.BANDARBAN_SYLHET)) {
      mb.addRampZ(460f, 11.5f, 384f, 0.06f, 395f, 3.6f, 0.7f, roadColor)
      mb.addBox(460f, 3.3f, 415f, 12.2f, 0.65f, 40f, curbColor)
      mb.addBox(460f, 3.64f, 415f, 10.8f, 0.14f, 40f, roadColor)
      mb.addRampZ(460f, 11.5f, 435f, 3.6f, 446f, 0.06f, 0.7f, roadColor)
      colliders.add(Aabb2D(453.2f, 454.3f, 390f, 440f, minY = 2.0f, maxY = 12f, blocksRoads = false))
      colliders.add(Aabb2D(465.7f, 466.8f, 390f, 440f, minY = 2.0f, maxY = 12f, blocksRoads = false))

      var hx = 462f
      while (hx < 696f) {
        val nextHx = (hx + 16f).coerceAtMost(698f)
        val y0 = getTerrainHeight(hx, 350f) + 0.08f
        val y1 = getTerrainHeight(nextHx, 350f) + 0.08f
        mb.addRampX(350f, 7.6f, hx, y0, nextHx, y1, 0.4f, roadColor)
        hx = nextHx
      }
    }

    // Dhaka Zebra Crossings, Elevated Foot-Overbridges & Extra Street Lamps
    if (extraDetail) {
      // Zebra crossings across key Dhaka avenues (surface stripes only, no colliders)
      for (cz in listOf(-12f, 77f, 140f)) {
        for (ox in -4..4 step 2) {
          mb.addBox(ox.toFloat(), 0.08f, cz, 0.85f, 0.08f, 3.0f, stripeColor)
        }
      }
      for (cx in listOf(-137f, 207f)) {
        val rz = if (cx < 0f) -20f else 85f
        for (oz in -3..3 step 2) {
          mb.addBox(cx, 0.08f, rz + oz.toFloat(), 3.0f, 0.08f, 0.8f, stripeColor)
        }
      }

      // 2 Elevated Dhaka Foot-Overbridges (stairs strictly outside road widths, overhead blocksRoads = false)
      val overbridges = listOf(
        Triple(0f, 4f, 16.8f),       // Farmgate / Manik Mia spine (x=0, road -5.5..5.5)
        Triple(-145f, -38f, 14.8f),  // Mirpur West Ave (x=-145, road -149.5..-140.5)
      )
      for ((ox, oz, spanW) in overbridges) {
        val pierOffset = spanW * 0.5f
        mb.addBox(ox - pierOffset, 2.4f, oz, 2.2f, 4.8f, 2.4f, 0xFFCFD8DC)
        mb.addBox(ox + pierOffset, 2.4f, oz, 2.2f, 4.8f, 2.4f, 0xFFCFD8DC)
        mb.addBox(ox, 4.6f, oz, spanW + 2.0f, 0.55f, 2.4f, 0xFFECEFF1)
        mb.addBox(ox, 5.45f, oz - 1.05f, spanW + 1.8f, 1.1f, 0.18f, 0xFFD92B3A)
        mb.addBox(ox, 5.45f, oz + 1.05f, spanW + 1.8f, 1.1f, 0.18f, 0xFFD92B3A)
        mb.addBox(ox, 7.2f, oz, spanW + 2.4f, 0.45f, 2.8f, 0xFF008751)
        lightsMb.addBox(ox, 6.85f, oz, spanW * 0.75f, 0.2f, 1.0f, 0xFFFFE082)
        colliders.add(Aabb2D(ox - pierOffset - 1.1f, ox - pierOffset + 1.1f, oz - 1.2f, oz + 1.2f))
        colliders.add(Aabb2D(ox + pierOffset - 1.1f, ox + pierOffset + 1.1f, oz - 1.2f, oz + 1.2f))
        colliders.add(Aabb2D(ox - pierOffset, ox + pierOffset, oz - 1.2f, oz + 1.2f, minY = 4.2f, maxY = 8.0f, blocksRoads = false))
      }

      // Street Lamps along Dhaka Spine (outside road width)
      for (z in -140..190 step 32) {
        if (abs(z + 20) < 12 || abs(z - 20) < 10 || abs(z - 85) < 10 || abs(z - 148) < 10) continue
        if (z in -132..-32) continue
        mb.addCylinder(6.8f, 2.7f, z.toFloat(), 0.14f, 0.18f, 5.4f, 6, 0xFF455A64)
        mb.addBox(6.1f, 5.3f, z.toFloat(), 1.4f, 0.16f, 0.22f, 0xFF455A64)
        lightsMb.addBox(5.6f, 5.2f, z.toFloat(), 0.6f, 0.2f, 0.35f, 0xFFFFE082)
      }

      // Street Lamps along Manik Mia / Mirpur Rd (z=-20), Uttara Blvd (z=-150) & DU-Motijheel (z=85)
      val avenueLamps = listOf(
        Pair(-130..48 step 28, -26.8f),
        Pair(-130..120 step 30, -156.8f),
        Pair(-130..200 step 30, 78.2f),
      )
      for ((xs, lz) in avenueLamps) {
        for (x in xs) {
          val xf = x.toFloat()
          if (overlapsAnyRoad(xf - 0.6f, xf + 0.6f, lz - 0.6f, lz + 0.6f, pad = 0.8f)) continue
          mb.addCylinder(xf, 2.7f, lz, 0.13f, 0.17f, 5.4f, 6, 0xFF455A64)
          mb.addBox(xf, 5.3f, lz + 0.65f, 0.22f, 0.16f, 1.3f, 0xFF455A64)
          lightsMb.addBox(xf, 5.2f, lz + 1.15f, 0.35f, 0.2f, 0.6f, 0xFFFFE082)
        }
      }
    }
  }

  private fun buildSangsadBhaban(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    val cx = 0f
    val cz = -80f
    val concrete = 0xFFDCDAD5
    val darkRecess = 0xFF2D333B
    val redPlaza = 0xFFA85442

    // Crescent Lake & North Walkway
    waterMb.addBox(cx, -0.05f, -123f, 110f, 0.22f, 18f, 0xFF2A7B88)
    mb.addBox(cx, 0.35f, -123f, 11f, 0.6f, 22f, concrete)
    mb.addBox(cx, 0.04f, -139f, 11f, 0.08f, 14f, 0xFF2E3136)

    // South Plaza connecting down toward Manik Mia (z = -20)
    mb.addBox(cx, 0.35f, -43f, 68f, 0.7f, 22f, redPlaza)
    mb.addRampZ(cx, 18f, -32f, 0.7f, -25.5f, 0.05f, 0.5f, redPlaza)
    mb.addBox(cx, 0.8f, cz, 52f, 1.6f, 40f, concrete)

    // Monumental Octagonal Core
    mb.addCylinder(cx, 12.0f, cz, 15.5f, 15.5f, 23f, 8, concrete)
    mb.addCylinder(cx, 24.5f, cz, 13.0f, 14.8f, 3.0f, 8, 0xFFC5C2BC)

    val offsets = listOf(
      Pair(-19f, 0f), Pair(19f, 0f), Pair(0f, 19f), Pair(0f, -19f),
      Pair(-14.5f, -14.5f), Pair(14.5f, -14.5f), Pair(-14.5f, 14.5f), Pair(14.5f, 14.5f),
    )
    for ((ox, oz) in offsets) {
      mb.addBox(cx + ox, 9.8f, cz + oz, 11.2f, 18.8f, 11.2f, concrete)
      mb.addBox(cx + ox, 10.5f, cz + oz + (if (oz >= 0) 5.7f else -5.7f), 4.5f, 8.5f, 0.3f, darkRecess)
      mb.addBox(cx + ox + (if (ox >= 0) 5.7f else -5.7f), 10.5f, cz + oz, 0.3f, 8.5f, 4.5f, darkRecess)
      // Louis Kahn signature geometric triangle & circular light cutouts
      mb.addBox(cx + ox, 15.6f, cz + oz + (if (oz >= 0) 5.75f else -5.75f), 2.8f, 2.8f, 0.25f, darkRecess)
    }
    // South Plaza Bangladesh National Flag Mast (-24, -38) & glowing plaza bollards
    mb.addBox(cx - 24f, 1.0f, -38f, 3.2f, 0.6f, 3.2f, concrete)
    mb.addCylinder(cx - 24f, 8.5f, -38f, 0.16f, 0.22f, 15f, 6, 0xFFECEFF1)
    mb.addBox(cx - 21.6f, 14.3f, -38f, 4.6f, 2.8f, 0.16f, 0xFF006A4E)
    mb.addCylinder(cx - 21.8f, 14.3f, -38f, 0.85f, 0.85f, 0.24f, 10, 0xFFF42A41)
    lightsMb.addBox(cx - 24f, 1.4f, -38f, 2.2f, 0.2f, 2.2f, 0xFFFFF1A8)
    for (lx in listOf(-20f, -7f, 7f, 20f)) {
      lightsMb.addBox(cx + lx, 1.0f, cz + 25f, 2.2f, 0.3f, 0.5f, 0xFFFFF1A8)
    }
    for (bx in listOf(-28f, -12f, 12f, 28f)) {
      mb.addCylinder(cx + bx, 1.2f, -34f, 0.22f, 0.26f, 1.0f, 6, 0xFF37474F)
      lightsMb.addBox(cx + bx, 1.85f, -34f, 0.36f, 0.3f, 0.36f, 0xFFFFE082)
    }

    colliders.add(Aabb2D(cx - 25.5f, cx + 25.5f, cz - 24f, cz + 24f))
  }

  private fun buildAhsanManzilAndSadarghat(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Pink Palace at (-55, 182) — cleanly between Sadarghat Blvd (z=148) and Buriganga River (z=212)
    val cx = -55f
    val cz = 182f
    val rosePink = 0xFFD86C70
    val whiteTrim = 0xFFF4F2EE
    val domeGrey = 0xFFCFD8DC

    mb.addBox(cx, 0.25f, cz - 14f, 58f, 0.5f, 12f, 0xFF3E7A3E)
    mb.addBox(cx, 0.75f, cz, 56f, 1.5f, 20f, whiteTrim)
    mb.addBox(cx, 5.8f, cz, 52f, 9.2f, 16f, rosePink)
    mb.addBox(cx, 5.8f, cz, 52.8f, 0.55f, 16.6f, whiteTrim)
    mb.addBox(cx, 10.6f, cz, 53.2f, 0.7f, 16.8f, whiteTrim)

    for (px in -22..22 step 4) {
      mb.addBox(cx + px, 5.8f, cz + 8.3f, 0.9f, 9.0f, 0.85f, whiteTrim)
      mb.addBox(cx + px, 5.8f, cz - 8.3f, 0.8f, 9.0f, 0.8f, whiteTrim)
    }
    mb.addBox(cx, 12.6f, cz, 14f, 3.6f, 12f, rosePink)
    mb.addCylinder(cx, 16.2f, cz, 5.6f, 6.0f, 4.2f, 10, whiteTrim)
    mb.addDome(cx, 18.2f, cz, 5.8f, 12, 6, domeGrey)
    mb.addCone(cx, 25.0f, cz, 0.6f, 3.0f, 6, 0xFFF4B400)

    for (step in 0..5) {
      mb.addBox(cx, 0.35f + step * 0.55f, cz + 12.2f - step * 0.7f, 12f, 0.55f, 1.4f, whiteTrim)
    }
    lightsMb.addBox(cx, 11.4f, cz + 8.6f, 12f, 0.4f, 0.3f, 0xFFFFD54F)
    colliders.add(Aabb2D(cx - 27f, cx + 27f, cz - 9f, cz + 11.5f))

    // Sadarghat Boat Terminal Pier (-108, 207) & Stepped River Ghat
    mb.addBox(-108f, 0.45f, 207f, 20f, 0.9f, 7f, 0xFF90A4AE)
    mb.addBox(-108f, 3.0f, 207f, 18f, 0.35f, 6f, 0xFF008751)
    mb.addBox(-108f, 3.4f, 204.4f, 12f, 0.6f, 0.4f, 0xFFD92B3A)
    mb.addBox(-108f, 0.15f, 211.2f, 26f, 0.5f, 2.2f, 0xFFB0BEC5)
    lightsMb.addBox(-108f, 2.75f, 207f, 14f, 0.2f, 3.5f, 0xFFFFE082)
    colliders.add(Aabb2D(-118f, -98f, 203.5f, 210.5f))

    // 3 Multi-Deck Bangladeshi River Launches moored on Buriganga River
    for ((idx, lx) in listOf(-126f, -76f, 48f).withIndex()) {
      val lz = 225.5f + (idx % 2) * 2.0f
      mb.addBox(lx, 0.6f, lz, 20f, 1.6f, 6.2f, 0xFF263238)
      mb.addBox(lx, 2.2f, lz, 17f, 1.7f, 5.4f, 0xFFF5F5F5)
      mb.addBox(lx, 3.8f, lz, 14f, 1.5f, 4.8f, 0xFFECEFF1)
      mb.addBox(lx, 3.1f, lz, 17.2f, 0.32f, 5.5f, if (idx % 2 == 0) 0xFF008751 else 0xFFD92B3A)
      mb.addBox(lx + 4.5f, 5.2f, lz, 4.2f, 1.4f, 3.6f, 0xFF4FC3F7)
      mb.addCylinder(lx - 3.5f, 5.4f, lz, 0.45f, 0.55f, 2.2f, 8, 0xFFD92B3A)
      lightsMb.addBox(lx, 2.3f, lz - 2.75f, 13f, 0.45f, 0.12f, 0xFFFFE082)
      lightsMb.addBox(lx, 3.9f, lz - 2.45f, 10f, 0.4f, 0.12f, 0xFFFFF59D)
      colliders.add(Aabb2D(lx - 10f, lx + 10f, lz - 3.2f, lz + 3.2f, blocksRoads = false))
    }
  }

  private fun buildLalbaghFort(mb: MeshBuilder, waterMb: MeshBuilder, colliders: MutableList<Aabb2D>) {
    // Mughal Fortress at (-110, 48) — clean between z=20.5..75.5, east of x=-140.5 and west of x=-80.5!
    val cx = -110f
    val cz = 48f
    val brickRed = 0xFFA44A3F
    val sandBeige = 0xFFE0C097
    val copperDome = 0xFF4DB6AC

    mb.addBox(cx, 3.0f, cz - 26f, 54f, 6.0f, 2.2f, brickRed)
    colliders.add(Aabb2D(cx - 27f, cx + 27f, cz - 27.1f, cz - 24.9f))

    mb.addBox(cx - 26f, 3.0f, cz, 2.2f, 6.0f, 54f, brickRed)
    colliders.add(Aabb2D(cx - 27.1f, cx - 24.9f, cz - 27f, cz + 27f))

    mb.addBox(cx + 26f, 3.0f, cz - 16f, 2.2f, 6.0f, 22f, brickRed)
    mb.addBox(cx + 26f, 3.0f, cz + 16f, 2.2f, 6.0f, 22f, brickRed)
    mb.addBox(cx + 26f, 6.5f, cz, 2.6f, 1.8f, 11f, brickRed)
    colliders.add(Aabb2D(cx + 24.9f, cx + 27.1f, cz - 27f, cz - 5f))
    colliders.add(Aabb2D(cx + 24.9f, cx + 27.1f, cz + 5f, cz + 27f))

    mb.addBox(cx - 16.5f, 3.5f, cz + 26f, 21f, 7.0f, 2.8f, brickRed)
    mb.addBox(cx + 16.5f, 3.5f, cz + 26f, 21f, 7.0f, 2.8f, brickRed)
    mb.addBox(cx, 7.2f, cz + 26f, 13f, 2.4f, 3.2f, brickRed)
    colliders.add(Aabb2D(cx - 27f, cx - 6f, cz + 24.5f, cz + 27.5f))
    colliders.add(Aabb2D(cx + 6f, cx + 27f, cz + 24.5f, cz + 27.5f))

    mb.addBox(cx, 0.5f, cz, 16f, 1.0f, 16f, sandBeige)
    mb.addBox(cx, 3.4f, cz, 11.5f, 4.8f, 11.5f, sandBeige)
    mb.addDome(cx, 5.8f, cz, 3.8f, 10, 5, copperDome)
    colliders.add(Aabb2D(cx - 6.2f, cx + 6.2f, cz - 6.2f, cz + 6.2f))

    mb.addBox(cx - 15f, 2.6f, cz - 10f, 7f, 5.2f, 13f, 0xFFEDE7DC)
    for (dz in listOf(-4f, 0f, 4f)) {
      mb.addDome(cx - 15f, 5.2f, cz - 10f + dz, 1.9f, 8, 4, 0xFFF5F5F5)
    }
    colliders.add(Aabb2D(cx - 18.8f, cx - 11.2f, cz - 16.8f, cz - 3.2f))

    mb.addBox(cx + 14f, 2.4f, cz + 12f, 12f, 4.8f, 7f, brickRed)
    colliders.add(Aabb2D(cx + 8f, cx + 20f, cz + 8.5f, cz + 15.5f))

    waterMb.addBox(cx + 12f, 0.1f, cz - 8f, 7f, 0.18f, 14f, 0xFF2A7B88)
  }

  private fun buildShaheedMinarAndCurzonHall(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Central Shaheed Minar at (65, 58) — north of z=85 road
    val sx = 65f
    val sz = 58f
    val marbleWhite = 0xFFF8F9FA
    val crimsonSun = 0xFFD32F2F

    mb.addBox(sx, 0.4f, sz, 24f, 0.8f, 16f, 0xFFB71C1C)
    mb.addBox(sx, 1.0f, sz, 21f, 0.45f, 13f, marbleWhite)
    mb.addBox(sx, 6.8f, sz - 2.6f, 7.2f, 7.2f, 0.45f, crimsonSun)
    mb.addBox(sx, 6.8f, sz - 2.6f, 8.6f, 4.6f, 0.42f, crimsonSun)
    mb.addBox(sx, 6.8f, sz - 2.6f, 4.6f, 8.6f, 0.42f, crimsonSun)

    mb.addBox(sx, 6.8f, sz, 1.8f, 11.5f, 0.65f, marbleWhite)
    mb.addBox(sx, 12.8f, sz + 1.0f, 1.8f, 0.65f, 2.4f, marbleWhite)
    mb.addBox(sx - 3.3f, 5.4f, sz + 0.3f, 1.35f, 8.6f, 0.55f, marbleWhite)
    mb.addBox(sx + 3.3f, 5.4f, sz + 0.3f, 1.35f, 8.6f, 0.55f, marbleWhite)
    mb.addBox(sx - 6.3f, 4.1f, sz + 0.6f, 1.2f, 6.2f, 0.5f, marbleWhite)
    mb.addBox(sx + 6.3f, 4.1f, sz + 0.6f, 1.2f, 6.2f, 0.5f, marbleWhite)
    lightsMb.addBox(sx, 1.3f, sz + 4.2f, 14f, 0.25f, 0.35f, 0xFFFFF59D)
    colliders.add(Aabb2D(sx - 8f, sx + 8f, sz - 4f, sz + 3f))

    // Curzon Hall at (125, 118) — south of z=85 road
    val cx = 125f
    val cz = 118f
    val mughalRed = 0xFF8E2E2B
    mb.addBox(cx, 0.4f, cz - 10f, 46f, 0.8f, 8f, 0xFF3E7A3E)
    mb.addBox(cx, 5.0f, cz, 44f, 10f, 16f, mughalRed)
    mb.addBox(cx, 10.3f, cz, 44.8f, 0.7f, 16.6f, marbleWhite)
    mb.addDome(cx, 10.8f, cz, 4.2f, 10, 5, marbleWhite)
    mb.addDome(cx - 14f, 10.8f, cz, 2.6f, 8, 4, marbleWhite)
    mb.addDome(cx + 14f, 10.8f, cz, 2.6f, 8, 4, marbleWhite)
    for (px in -18..18 step 6) {
      mb.addBox(cx + px, 5.0f, cz - 8.2f, 0.9f, 9.5f, 0.7f, marbleWhite)
    }
    lightsMb.addBox(cx, 9.4f, cz - 8.3f, 30f, 0.3f, 0.25f, 0xFFFFE082)
    colliders.add(Aabb2D(cx - 22.5f, cx + 22.5f, cz - 8.5f, cz + 8.5f))
  }

  private fun buildHatirjheel(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Hatirjheel Lake (x in 68..192, z in -55..42)
    mb.addBox(130f, -0.45f, -6.5f, 124f, 0.2f, 97f, 0xFF1F6E7D)

    for (bz in listOf(-20f, 20f)) {
      mb.addRampX(bz, 6.5f, 60f, 0.05f, 72f, 2.6f, 0.55f, 0xFF37474F)
      mb.addBox(130f, 2.35f, bz, 116f, 0.55f, 6.6f, 0xFF37474F)
      mb.addBox(130f, 2.63f, bz, 116f, 0.12f, 5.8f, 0xFF2E3136)
      mb.addRampX(bz, 6.5f, 188f, 2.6f, 200f, 0.05f, 0.55f, 0xFF37474F)

      mb.addBox(130f, 7.2f, bz - 2.9f, 68f, 0.65f, 0.5f, 0xFFF4B400)
      mb.addBox(130f, 7.2f, bz + 2.9f, 68f, 0.65f, 0.5f, 0xFFF4B400)
      for (px in listOf(96f, 130f, 164f)) {
        mb.addBox(px, 4.9f, bz - 2.9f, 0.65f, 4.6f, 0.5f, 0xFFF4B400)
        mb.addBox(px, 4.9f, bz + 2.9f, 0.65f, 4.6f, 0.5f, 0xFFF4B400)
      }
      lightsMb.addBox(130f, 7.6f, bz - 2.9f, 60f, 0.25f, 0.25f, 0xFFFFD54F)
      lightsMb.addBox(130f, 7.6f, bz + 2.9f, 60f, 0.25f, 0.25f, 0xFFFFD54F)

      // Guardrails strictly outside 6.5f lane width
      colliders.add(Aabb2D(70f, 190f, bz - 4.3f, bz - 3.3f, minY = 1.6f, maxY = 12f, blocksRoads = false))
      colliders.add(Aabb2D(70f, 190f, bz + 3.3f, bz + 4.3f, minY = 1.6f, maxY = 12f, blocksRoads = false))
    }

    // Hatirjheel North & South Waterfront Promenades (z=-58.5 and z=45.5)
    mb.addBox(130f, 0.18f, -58.5f, 118f, 0.35f, 4.6f, 0xFFE5DED0)
    mb.addBox(130f, 0.18f, 45.5f, 118f, 0.35f, 4.6f, 0xFFE5DED0)
    for (bx in 78..182 step 18) {
      mb.addCylinder(bx.toFloat(), 0.95f, -56.4f, 0.16f, 0.2f, 1.3f, 6, 0xFF37474F)
      lightsMb.addBox(bx.toFloat(), 1.65f, -56.4f, 0.32f, 0.28f, 0.32f, 0xFFFFD54F)
      mb.addCylinder(bx.toFloat(), 0.95f, 43.4f, 0.16f, 0.2f, 1.3f, 6, 0xFF37474F)
      lightsMb.addBox(bx.toFloat(), 1.65f, 43.4f, 0.32f, 0.28f, 0.32f, 0xFFFFD54F)
    }

    // Hatirjheel Amphitheater at (130, -68) overlooking the lake
    mb.addBox(130f, 0.55f, -63.5f, 18f, 0.9f, 5.0f, 0xFFD92B3A)
    mb.addBox(130f, 4.2f, -63.5f, 16f, 0.4f, 4.4f, 0xFFF5F5F5)
    lightsMb.addBox(130f, 3.85f, -63.5f, 12f, 0.2f, 2.4f, 0xFFFFF59D)
    for (tier in 0..3) {
      val tz = -68.5f - tier * 2.0f
      val th = 0.6f + tier * 0.65f
      mb.addBox(130f, th * 0.5f, tz, 24f + tier * 3.0f, th, 1.8f, 0xFFCFD8DC)
    }
    colliders.add(Aabb2D(114f, 146f, -75.5f, -67.5f))
  }

  private fun buildMetroLineAndStations(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    stationsOut: MutableList<Vec3>,
  ) {
    val trackX = METRO_TRACK_X
    val deckY = METRO_DECK_Y
    val concrete = 0xFFB8BDC4
    val emeraldGreen = 0xFF008751

    // Continuous Elevated Viaduct from Uttara (-200) to Motijheel (+136)
    mb.addBox(trackX, deckY, -32f, 5.4f, 1.0f, 336f, concrete)
    mb.addBox(trackX - 2.4f, deckY + 0.65f, -32f, 0.4f, 0.75f, 336f, 0xFF90A4AE)
    mb.addBox(trackX + 2.4f, deckY + 0.65f, -32f, 0.4f, 0.75f, 336f, 0xFF90A4AE)

    // Viaduct Piers — carefully skip all cross-roads (-150, -20, +20, +85) so roads remain 100% open!
    val crossRoadZs = listOf(-150f, -20f, 20f, 85f)
    for (z in -195..130 step 22) {
      val zf = z.toFloat()
      if (crossRoadZs.any { abs(zf - it) < 7.5f }) continue
      mb.addCylinder(trackX, deckY * 0.5f, zf, 0.8f, 1.0f, deckY, 8, concrete)
      mb.addBox(trackX, deckY - 0.9f, zf, 5.0f, 0.8f, 1.6f, concrete)
      colliders.add(Aabb2D(trackX - 1.1f, trackX + 1.1f, zf - 1.1f, zf + 1.1f))
    }

    // 4 Metro Stations cleanly between cross-roads: Uttara (-180), Mirpur-10 (-95), Farmgate (+25? Wait +20 has road! Use +42!), Motijheel (+118)
    // Wait: let's place Farmgate at +42f so it's far from both +20f and +85f!
    // Actually BanglaWorldCatalog.landmarks has metro_farmgate at (-46f, 25f) and mission m_cng_airport at (-32f, 25f).
    // Let's keep station at z = +25f? At z = +25f, road z=20 ends at x=-2 (its range is x in -2..66)! So x=-46, z=25 has NO east-west road there!
    // Even safer, no cross-road runs at x=-46, z=25 or z=40. Checking overlapsAnyRoad confirms z=25 is clear!
    val stationZs = listOf(-180f, -95f, 25f, 118f)
    for (sz in stationZs) {
      mb.addBox(trackX, deckY + 0.35f, sz, 10.5f, 0.9f, 16f, 0xFFECEFF1)
      mb.addBox(trackX, deckY + 4.0f, sz, 11.2f, 0.55f, 16.8f, emeraldGreen)
      mb.addBox(trackX - 4.8f, deckY + 2.1f, sz, 0.45f, 3.5f, 14f, concrete)
      mb.addBox(trackX + 4.8f, deckY + 2.1f, sz, 0.45f, 3.5f, 14f, concrete)
      mb.addBox(trackX + 7.2f, deckY * 0.5f, sz, 2.4f, deckY, 3.6f, 0xFFCFD8DC)
      colliders.add(Aabb2D(trackX + 6.0f, trackX + 8.4f, sz - 1.8f, sz + 1.8f))
      lightsMb.addBox(trackX, deckY + 3.5f, sz, 8f, 0.25f, 13f, 0xFFE8F5E9)
      stationsOut.add(Vec3(trackX + 9.5f, 0f, sz))
    }
  }

  private fun buildShahjalalAirport(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // (-195, -225) — completely north of z=-150 Airport Blvd & west of x=-145 West Ave!
    val cx = -195f
    val cz = -225f
    mb.addBox(cx - 16f, 0.08f, cz, 20f, 0.14f, 128f, 0xFF23272D)
    for (zOff in -56..56 step 12) {
      mb.addBox(cx - 16f, 0.11f, cz + zOff, 0.8f, 0.16f, 5.0f, 0xFFFFFFFF)
    }
    mb.addBox(cx + 16f, 4.5f, cz, 18f, 9.0f, 46f, 0xFFE3E8EE)
    mb.addBox(cx + 16f, 9.4f, cz, 20.5f, 0.8f, 48.5f, 0xFF008751)
    mb.addBox(cx + 6.8f, 4.8f, cz, 0.4f, 5.5f, 40f, 0xFF4FC3F7)
    mb.addCylinder(cx + 16f, 10.5f, cz - 30f, 2.0f, 2.6f, 21f, 8, 0xFFCFD8DC)
    mb.addCylinder(cx + 16f, 22.0f, cz - 30f, 4.0f, 3.0f, 3.0f, 8, 0xFF263238)
    lightsMb.addBox(cx - 25.5f, 0.25f, cz, 0.4f, 0.25f, 120f, 0xFF81D4FA)
    lightsMb.addBox(cx - 6.5f, 0.25f, cz, 0.4f, 0.25f, 120f, 0xFF81D4FA)
    lightsMb.addBox(cx + 16f, 23.6f, cz - 30f, 1.5f, 0.5f, 1.5f, 0xFFFF5252)

    colliders.add(Aabb2D(cx + 6.8f, cx + 25.2f, cz - 23.5f, cz + 23.5f))
    colliders.add(Aabb2D(cx + 13.4f, cx + 18.6f, cz - 32.6f, cz - 27.4f))
  }

  private fun buildPadmaBridge(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    val roadColor = 0xFF2E3136
    val steelTruss = 0xFF607D8B
    val trussTop = 0xFF78909C
    val pierColor = 0xFFB0BEC5

    // Mawa North Toll Plaza Canopy (z = 266) — pillars placed cleanly OUTSIDE 11.5f road width
    mb.addBox(0f, 5.8f, 266f, 20f, 0.9f, 5.5f, 0xFF008751)
    mb.addBox(-8.5f, 2.9f, 266f, 1.2f, 5.8f, 4.0f, 0xFFECEFF1)
    mb.addBox(8.5f, 2.9f, 266f, 1.2f, 5.8f, 4.0f, 0xFFECEFF1)
    lightsMb.addBox(0f, 5.3f, 266f, 14f, 0.25f, 3.5f, 0xFFFFE082)
    colliders.add(Aabb2D(-9.2f, -7.8f, 264f, 268f))
    colliders.add(Aabb2D(7.8f, 9.2f, 264f, 268f))

    // 1. North Mawa Sloped Approach Ramp (z = 275..360, y = 0.05 -> 10.5)
    mb.addRampZ(0f, 13.2f, 275f, 0.05f, 360f, 10.5f, 0.95f, roadColor)
    mb.addRampZ(-7.0f, 0.8f, 275f, 0.45f, 360f, 10.9f, 1.2f, pierColor)
    mb.addRampZ(7.0f, 0.8f, 275f, 0.45f, 360f, 10.9f, 1.2f, pierColor)
    for (z in 290..355 step 16) {
      val py = getTerrainHeight(0f, z.toFloat())
      mb.addCylinder(-4.2f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      mb.addCylinder(4.2f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      colliders.add(Aabb2D(-5.3f, -3.1f, z - 1.1f, z + 1.1f, minY = -2f, maxY = py - 0.6f, blocksRoads = false))
      colliders.add(Aabb2D(3.1f, 5.3f, z - 1.1f, z + 1.1f, minY = -2f, maxY = py - 0.6f, blocksRoads = false))
    }

    // 2. Main Double-Deck Steel Truss Span over Mighty Padma River (z = 360..630, y = 10.5)
    mb.addBox(0f, 10.0f, 495f, 14.4f, 1.0f, 270f, 0xFF37474F)
    mb.addBox(0f, 10.55f, 495f, 12.8f, 0.16f, 270f, roadColor)
    for (zs in 364..626 step 10) {
      mb.addBox(0f, 10.64f, zs.toFloat(), 0.34f, 0.08f, 4.0f, 0xFFFFFFFF)
    }

    // Monumental River Piers & Steel Warren Truss Spans
    for (z in 360..630 step 22) {
      val zf = z.toFloat()
      mb.addCylinder(-4.4f, 4.8f, zf, 1.3f, 1.6f, 10.8f, 8, pierColor)
      mb.addCylinder(4.4f, 4.8f, zf, 1.3f, 1.6f, 10.8f, 8, pierColor)
      colliders.add(Aabb2D(-6.0f, -2.8f, zf - 1.6f, zf + 1.6f, minY = -4f, maxY = 9.8f, blocksRoads = false))
      colliders.add(Aabb2D(2.8f, 6.0f, zf - 1.6f, zf + 1.6f, minY = -4f, maxY = 9.8f, blocksRoads = false))

      mb.addBox(-6.7f, 13.4f, zf, 0.6f, 5.8f, 0.6f, steelTruss)
      mb.addBox(6.7f, 13.4f, zf, 0.6f, 5.8f, 0.6f, steelTruss)
      mb.addBox(0f, 16.3f, zf, 14.0f, 0.6f, 0.6f, trussTop)
      lightsMb.addBox(0f, 15.8f, zf, 1.8f, 0.25f, 0.35f, 0xFFFFE082)
    }
    mb.addBox(-6.7f, 16.3f, 495f, 0.6f, 0.6f, 270f, trussTop)
    mb.addBox(6.7f, 16.3f, 495f, 0.6f, 0.6f, 270f, trussTop)

    // 3. South Jajira Sloped Approach Ramp (z = 630..715, y = 10.5 -> 0.05)
    mb.addRampZ(0f, 13.2f, 630f, 10.5f, 715f, 0.05f, 0.95f, roadColor)
    mb.addRampZ(-7.0f, 0.8f, 630f, 10.9f, 715f, 0.45f, 1.2f, pierColor)
    mb.addRampZ(7.0f, 0.8f, 630f, 10.9f, 715f, 0.45f, 1.2f, pierColor)
    for (z in 640..704 step 16) {
      val py = getTerrainHeight(0f, z.toFloat())
      mb.addCylinder(-4.2f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      mb.addCylinder(4.2f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      colliders.add(Aabb2D(-5.3f, -3.1f, z - 1.1f, z + 1.1f, minY = -2f, maxY = py - 0.6f, blocksRoads = false))
      colliders.add(Aabb2D(3.1f, 5.3f, z - 1.1f, z + 1.1f, minY = -2f, maxY = py - 0.6f, blocksRoads = false))
    }

    // Side guardrails cleanly outside 13.2f roadway (x <= -6.7, x >= 6.7)
    colliders.add(Aabb2D(-7.9f, -6.7f, 275f, 359f, blocksRoads = false))
    colliders.add(Aabb2D(6.7f, 7.9f, 275f, 359f, blocksRoads = false))
    colliders.add(Aabb2D(-7.9f, -6.7f, 631f, 715f, blocksRoads = false))
    colliders.add(Aabb2D(6.7f, 7.9f, 631f, 715f, blocksRoads = false))
    colliders.add(Aabb2D(-7.9f, -6.7f, 359f, 631f, minY = 2.4f, maxY = 18f, blocksRoads = false))
    colliders.add(Aabb2D(6.7f, 7.9f, 359f, 631f, minY = 2.4f, maxY = 18f, blocksRoads = false))
  }

  private fun buildKhulnaBagerhatBarishalKuakata(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // 1. Bagerhat Shat Gambuj Mosque (-345, 868) — cleanly south of z=820 highway!
    val cx = -345f
    val cz = 868f
    val terracotta = 0xFFA64B3C
    val trim = 0xFFD9B68C
    mb.addBox(cx, 0.45f, cz, 44f, 0.9f, 30f, 0xFFC5B097)
    mb.addBox(cx, 4.2f, cz, 36f, 7.2f, 22f, terracotta)
    mb.addBox(cx, 8.0f, cz, 36.8f, 0.7f, 22.8f, trim)
    for (ox in listOf(-17.8f, 17.8f)) {
      for (oz in listOf(-10.8f, 10.8f)) {
        mb.addCylinder(cx + ox, 5.5f, cz + oz, 1.5f, 1.8f, 11.0f, 8, terracotta)
        mb.addDome(cx + ox, 11.0f, cz + oz, 1.6f, 8, 4, trim)
      }
    }
    for (dx in -12..12 step 6) {
      for (dz in -6..6 step 4) {
        mb.addDome(cx + dx, 8.3f, cz + dz, 1.9f, 8, 3, terracotta)
      }
    }
    waterMb.addBox(cx - 32f, -0.15f, cz, 18f, 0.2f, 24f, 0xFF1F6E7D)
    colliders.add(Aabb2D(cx - 19f, cx + 19f, cz - 12f, cz + 12f))

    // 2. Khulna City District (-170, 820) — buildings cleanly north (z=792) & south (z=848)
    val khulnaBlocks = listOf(
      Triple(-195f, 792f, 14f),
      Triple(-168f, 792f, 18f),
      Triple(-140f, 794f, 12f),
      Triple(-198f, 848f, 15f),
      Triple(-164f, 850f, 17f),
      Triple(-132f, 848f, 13f),
    )
    for ((idx, b) in khulnaBlocks.withIndex()) {
      val col = if (idx % 2 == 0) 0xFFE8DFCA else 0xFFCBD9E6
      mb.addBox(b.first, b.third * 0.5f, b.second, 11f, b.third, 10f, col)
      mb.addCylinder(b.first + 2f, b.third + 0.8f, b.second - 2f, 0.8f, 0.8f, 1.6f, 6, 0xFF1E88E5)
      if (extraDetail) {
        lightsMb.addBox(b.first, b.third * 0.6f, b.second + 5.1f, 6f, 1.2f, 0.1f, 0xFFFFE57F)
      }
      colliders.add(Aabb2D(b.first - 5.5f, b.first + 5.5f, b.second - 5f, b.second + 5f))
    }

    // 3. Barishal City & Kirtankhola Riverfront (100, 820)
    for ((bx, bz, bh) in listOf(
      Triple(68f, 792f, 14f), Triple(128f, 792f, 16f),
      Triple(68f, 848f, 12f), Triple(128f, 848f, 15f),
    )) {
      mb.addBox(bx, bh * 0.5f, bz, 11f, bh, 10f, 0xFFE5B89B)
      if (extraDetail) lightsMb.addBox(bx, bh * 0.6f, bz + 5.1f, 6f, 1.2f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(bx - 5.5f, bx + 5.5f, bz - 5f, bz + 5f))
    }
    // Floating River Market Boats on Kirtankhola River
    for (bz in listOf(805f, 830f, 855f)) {
      mb.addBox(172f, 0.4f, bz, 3.2f, 0.8f, 7.5f, 0xFF6D4C41)
      mb.addBox(172f, 1.2f, bz, 2.2f, 0.8f, 3.5f, 0xFFF4B400)
    }

    // 4. Kuakata Sea Beach Resort & Sunrise Watchtower (105, 1075)
    mb.addBox(74f, 4.5f, 1068f, 14f, 9.0f, 12f, 0xFFFFF8E1)
    mb.addBox(74f, 9.3f, 1068f, 15f, 0.6f, 13f, 0xFF008751)
    lightsMb.addBox(74f, 5.5f, 1074.2f, 8f, 1.2f, 0.2f, 0xFFFFE57F)
    colliders.add(Aabb2D(67f, 81f, 1062f, 1074f))

    mb.addBox(132f, 3.0f, 1078f, 4.5f, 6.0f, 4.5f, 0xFFFFB74D)
    mb.addBox(132f, 6.4f, 1078f, 5.8f, 0.6f, 5.8f, 0xFFD32F2F)
    colliders.add(Aabb2D(129.5f, 134.5f, 1075.5f, 1080.5f))

    // 5. Sundarbans Mangrove Forest & Watchtower (-290, 1055) — starts cleanly south of z=1032 road end!
    mb.addBox(-252f, 2.5f, 1048f, 4.5f, 5.0f, 4.5f, 0xFF8D6E63)
    mb.addBox(-252f, 5.3f, 1048f, 5.5f, 0.5f, 5.5f, 0xFF008751)
    colliders.add(Aabb2D(-254.5f, -249.5f, 1045.5f, 1050.5f))

    for (ix in -375..-205 step 15) {
      for (iz in 1042..1120 step 15) {
        if (ix in -264..-240 && iz in 1038..1058) continue
        val px = ix.toFloat() + ((iz * 3) % 5)
        val pz = iz.toFloat() + ((ix * 2) % 4)
        if (overlapsAnyRoad(px - 1f, px + 1f, pz - 1f, pz + 1f)) continue
        mb.addCylinder(px, 2.0f, pz, 0.32f, 0.48f, 4.0f, 6, 0xFF4E342E)
        mb.addDome(px, 3.6f, pz, 2.9f, 7, 3, 0xFF1B5E20)
        colliders.add(Aabb2D(px - 0.55f, px + 0.55f, pz - 0.55f, pz + 0.55f))
      }
    }
  }

  private fun buildNorthBengalAndMymensingh(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // 0. Mymensingh Shashi Lodge (-68, -395) — cleanly west & north of Mymensingh spur z=-370!
    val mx = -68f
    val mz = -395f
    mb.addBox(mx, 0.45f, mz, 36f, 0.9f, 20f, 0xFFE5DED0)
    mb.addBox(mx, 4.5f, mz, 30f, 7.6f, 14f, 0xFFF8BBD0)
    mb.addBox(mx, 8.6f, mz, 30.8f, 0.6f, 14.6f, 0xFFFFFFFF)
    mb.addDome(mx, 8.9f, mz, 3.8f, 10, 5, 0xFFD81B60)
    lightsMb.addBox(mx, 7.8f, mz + 7.1f, 20f, 0.3f, 0.25f, 0xFFFFF59D)
    colliders.add(Aabb2D(mx - 15.5f, mx + 15.5f, mz - 7.5f, mz + 7.5f))

    for ((bx, bz, bh) in listOf(Triple(-32f, -392f, 12f), Triple(-32f, -348f, 11f), Triple(24f, -352f, 14f))) {
      mb.addBox(bx, bh * 0.5f, bz, 10f, bh, 10f, 0xFFD4E2D4)
      colliders.add(Aabb2D(bx - 5f, bx + 5f, bz - 5f, bz + 5f))
    }

    // 1. Rajshahi Puthia Rajbari (-498, -55) — cleanly west of x=-460 & north of z=-20!
    val rx = -498f
    val rz = -55f
    mb.addBox(rx, 0.45f, rz, 44f, 0.9f, 22f, 0xFFE5DED0)
    mb.addBox(rx, 5.0f, rz, 38f, 8.4f, 15f, 0xFFF3EFE6)
    mb.addBox(rx, 9.5f, rz, 38.8f, 0.7f, 15.6f, 0xFFB74A3D)
    for (px in -15..15 step 5) {
      mb.addBox(rx + px, 5.0f, rz + 7.8f, 0.8f, 8.2f, 0.8f, 0xFFFFFFFF)
    }
    mb.addBox(rx, 11.2f, rz, 12f, 3.2f, 9f, 0xFFF3EFE6)
    lightsMb.addBox(rx, 9.0f, rz + 7.9f, 26f, 0.35f, 0.25f, 0xFFFFE082)
    colliders.add(Aabb2D(rx - 19.5f, rx + 19.5f, rz - 8.2f, rz + 8.2f))

    // Rajshahi Town Buildings & Mango Orchards (cleanly off x=-460 and z=-20)
    for ((bx, bz, bh) in listOf(
      Triple(-432f, -45f, 12f), Triple(-412f, -45f, 15f),
      Triple(-492f, 8f, 11f), Triple(-428f, 35f, 13f),
    )) {
      if (overlapsAnyRoad(bx - 6f, bx + 6f, bz - 6f, bz + 6f)) continue
      mb.addBox(bx, bh * 0.5f, bz, 11f, bh, 10f, 0xFFE8DFCA)
      if (extraDetail) lightsMb.addBox(bx, bh * 0.6f, bz + 5.1f, 6f, 1.0f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(bx - 5.5f, bx + 5.5f, bz - 5f, bz + 5f))
    }

    for (ox in -442..-392 step 13) {
      val oxF = ox.toFloat()
      val ozF = -78f
      mb.addCylinder(oxF, 1.8f, ozF, 0.3f, 0.42f, 3.6f, 6, 0xFF5D4037)
      mb.addDome(oxF, 3.4f, ozF, 2.7f, 7, 3, 0xFF2E7D32)
      mb.addBox(oxF + 1.0f, 2.9f, ozF + 1.8f, 0.5f, 0.5f, 0.5f, 0xFFFFC107)
      colliders.add(Aabb2D(oxF - 0.5f, oxF + 0.5f, ozF - 0.5f, ozF + 0.5f))
    }

    // 2. Bogura Mahasthangarh (-340, -368) — cleanly north of z=-320 highway!
    val bx = -340f
    val bz = -368f
    val ancientBrick = 0xFF9E4738
    mb.addBox(bx, 2.0f, bz - 20f, 44f, 4.0f, 2.8f, ancientBrick)
    colliders.add(Aabb2D(bx - 22f, bx + 22f, bz - 21.4f, bz - 18.6f))
    mb.addBox(bx - 20f, 2.0f, bz, 2.8f, 4.0f, 40f, ancientBrick)
    colliders.add(Aabb2D(bx - 21.4f, bx - 18.6f, bz - 20f, bz + 20f))
    mb.addBox(bx + 20f, 2.0f, bz, 2.8f, 4.0f, 40f, ancientBrick)
    colliders.add(Aabb2D(bx + 18.6f, bx + 21.4f, bz - 20f, bz + 20f))

    mb.addBox(bx, 1.5f, bz, 16f, 3.0f, 16f, 0xFFB85C47)
    mb.addBox(bx, 3.8f, bz, 11f, 2.2f, 11f, ancientBrick)
    mb.addDome(bx, 4.9f, bz, 3.8f, 8, 4, 0xFFC76D52)
    colliders.add(Aabb2D(bx - 8.2f, bx + 8.2f, bz - 8.2f, bz + 8.2f))

    for ((tx, tz, th) in listOf(Triple(-275f, -346f, 12f), Triple(-255f, -346f, 14f), Triple(-280f, -296f, 11f))) {
      mb.addBox(tx, th * 0.5f, tz, 10f, th, 10f, 0xFFD8C4B6)
      colliders.add(Aabb2D(tx - 5f, tx + 5f, tz - 5f, tz + 5f))
    }

    // 3. Rangpur Tajhat Palace (-110, -618) — cleanly north of z=-575 highway!
    val tx = -110f
    val tz = -618f
    val marble = 0xFFF7F8FA
    mb.addBox(tx, 0.55f, tz, 46f, 1.1f, 20f, 0xFFDCDAD5)
    mb.addBox(tx, 5.2f, tz, 40f, 8.4f, 14f, marble)
    mb.addBox(tx, 9.7f, tz, 40.8f, 0.7f, 14.6f, 0xFFB0BEC5)
    mb.addCylinder(tx, 12.2f, tz, 4.8f, 5.0f, 4.4f, 10, marble)
    mb.addDome(tx, 14.4f, tz, 4.8f, 10, 5, 0xFFCFD8DC)
    for (step in 0..4) {
      mb.addBox(tx, 0.45f + step * 0.45f, tz + 10.2f - step * 0.7f, 11f, 0.45f, 1.4f, marble)
    }
    lightsMb.addBox(tx, 9.0f, tz + 7.2f, 26f, 0.3f, 0.25f, 0xFFFFF59D)
    colliders.add(Aabb2D(tx - 20.5f, tx + 20.5f, tz - 7.5f, tz + 8.5f))

    for ((rx2, rz2, rh2) in listOf(Triple(-138f, -552f, 11f), Triple(-112f, -552f, 14f), Triple(-46f, -552f, 12f))) {
      mb.addBox(rx2, rh2 * 0.5f, rz2, 10f, rh2, 10f, 0xFFCBD9E6)
      colliders.add(Aabb2D(rx2 - 5f, rx2 + 5f, rz2 - 5f, rz2 + 5f))
    }
  }

  private fun buildSylhetDivision(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // Ali Amjad's Clock Tower near Keane Bridge (418, -98)
    mb.addBox(418f, 4.0f, -98f, 3.6f, 8.0f, 3.6f, 0xFFF5F5F5)
    mb.addCone(418f, 9.6f, -98f, 2.4f, 3.2f, 4, 0xFFD92B3A)
    lightsMb.addBox(418f, 6.2f, -96.1f, 1.4f, 1.4f, 0.2f, 0xFFFFF59D)
    colliders.add(Aabb2D(416f, 420f, -100f, -96f))

    // Sylhet City Buildings cleanly beside x=440
    for ((sx, sz, sh) in listOf(
      Triple(414f, -124f, 13f), Triple(464f, -124f, 15f),
      Triple(464f, -152f, 12f), Triple(414f, -154f, 14f),
    )) {
      mb.addBox(sx, sh * 0.5f, sz, 10f, sh, 9f, 0xFFE8DFCA)
      if (extraDetail) lightsMb.addBox(sx, sh * 0.6f, sz + 4.6f, 6f, 1.0f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(sx - 5f, sx + 5f, sz - 4.5f, sz + 4.5f))
    }

    // Terraced Tea Gardens around (520, -245) — north of z=-210 road
    for (row in 0..8) {
      val rz = -268f + row * 5.2f
      val ry = getTerrainHeight(520f, rz)
      mb.addBox(520f, ry + 0.5f, rz, 44f, 1.0f, 2.6f, if (row % 2 == 0) 0xFF558B2F else 0xFF689F38)
    }

    // Jaflong Stone River & Waterfall (630, -405)
    waterMb.addBox(630f, 0.2f, -405f, 30f, 0.3f, 32f, 0xFF26C6DA)
    waterMb.addBox(644f, 5.5f, -418f, 4.5f, 11.0f, 4.5f, 0xFF80DEEA)
  }

  private fun buildCumillaChattogramBandarban(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // 0. Cumilla Mainamati Shalban Vihara (355, 165) — ancient Buddhist Stupa Monastery east of x=310 road
    val vx = 355f
    val vz = 165f
    val terracotta = 0xFFA64B3C
    mb.addBox(vx, 0.6f, vz, 38f, 1.2f, 36f, 0xFFD7CCC8)
    mb.addBox(vx, 2.4f, vz, 22f, 3.2f, 22f, terracotta)
    mb.addBox(vx, 4.4f, vz, 14f, 2.0f, 14f, 0xFFBF5A43)
    mb.addDome(vx, 5.4f, vz, 4.8f, 10, 5, 0xFFD84315)
    lightsMb.addBox(vx, 2.8f, vz - 11.2f, 10f, 0.3f, 0.2f, 0xFFFFE082)
    colliders.add(Aabb2D(vx - 19f, vx + 19f, vz - 18f, vz + 18f))

    // 1. Chattogram Seaport Quay & Containers (405, 345) — cleanly west of x=460 highway!
    val cx = 405f
    val cz = 345f
    mb.addBox(cx, 0.5f, cz, 48f, 1.0f, 34f, 0xFF90A4AE)
    val containerColors = longArrayOf(0xFFD92B3A, 0xFF008751, 0xFF1565C0, 0xFFF4B400)
    for (i in 0..7) {
      val ox = -15f + (i % 4) * 10f
      val oz = if (i < 4) -6f else 5f
      mb.addBox(cx + ox, 2.2f, cz + oz, 6.2f, 2.4f, 2.8f, containerColors[i % containerColors.size])
      mb.addBox(cx + ox, 4.6f, cz + oz, 6.2f, 2.4f, 2.8f, containerColors[(i + 1) % containerColors.size])
      colliders.add(Aabb2D(cx + ox - 3.2f, cx + ox + 3.2f, cz + oz - 1.5f, cz + oz + 1.5f))
    }

    for (gx in listOf(cx - 12f, cx, cx + 12f)) {
      mb.addBox(gx, 7.5f, cz + 14f, 1.2f, 14f, 1.2f, 0xFFF4B400)
      mb.addBox(gx, 14.2f, cz + 17.5f, 1.4f, 1.0f, 11.0f, 0xFFF4B400)
      lightsMb.addBox(gx, 14.9f, cz + 17.5f, 0.8f, 0.4f, 0.8f, 0xFFFFD54F)
      colliders.add(Aabb2D(gx - 0.8f, gx + 0.8f, cz + 13.2f, cz + 14.8f))
    }

    // Docked Cargo Ship in Karnaphuli River
    mb.addBox(385f, 1.2f, 415f, 28f, 2.4f, 8f, 0xFFB71C1C)
    mb.addBox(395f, 3.6f, 415f, 6f, 3.2f, 7f, 0xFFF5F5F5)
    colliders.add(Aabb2D(371f, 399f, 411f, 419f))

    // Chattogram Agrabad Commercial Towers cleanly beside x=460
    for ((tx, tz, th) in listOf(
      Triple(434f, 290f, 20f), Triple(484f, 290f, 24f),
      Triple(486f, 322f, 16f), Triple(484f, 372f, 15f),
    )) {
      mb.addBox(tx, th * 0.5f, tz, 11f, th, 11f, 0xFFCBD9E6)
      if (extraDetail) lightsMb.addBox(tx, th * 0.55f, tz + 5.6f, 7f, 1.4f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(tx - 5.5f, tx + 5.5f, tz - 5.5f, tz + 5.5f))
    }

    // 2. Bandarban Nilgiri Viewpoint Resort atop Peak (728, 350) — cleanly east of road end (698)!
    val peakY = getTerrainHeight(728f, 350f)
    mb.addBox(728f, peakY + 0.5f, 350f, 18f, 0.9f, 18f, 0xFF8D6E63)
    mb.addBox(728f, peakY + 4.4f, 350f, 12f, 0.5f, 12f, 0xFFD92B3A)
    for (ox in listOf(-5.0f, 5.0f)) {
      for (oz in listOf(-5.0f, 5.0f)) {
        mb.addCylinder(728f + ox, peakY + 2.5f, 350f + oz, 0.25f, 0.25f, 3.8f, 6, 0xFF5D4037)
        colliders.add(Aabb2D(728f + ox - 0.5f, 728f + ox + 0.5f, 350f + oz - 0.5f, 350f + oz + 0.5f))
      }
    }
    waterMb.addBox(685f, 5.5f, 395f, 4.0f, 9f, 16f, 0xFF4DD0E1)
  }

  private fun buildCoxsBazarAndSaintMartin(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Beachfront Resorts west of Cox's Bazar Marine Drive (x = 556, road x = 580)
    for ((idx, rz) in listOf(750f, 800f, 895f, 955f).withIndex()) {
      val h = if (idx % 2 == 0) 15f else 12f
      mb.addBox(556f, h * 0.5f, rz, 12f, h, 16f, 0xFFFFF8E1)
      mb.addBox(556f, h + 0.4f, rz, 13f, 0.6f, 17f, 0xFF008751)
      lightsMb.addBox(562.1f, h * 0.6f, rz, 0.2f, 1.5f, 8f, 0xFFFFE57F)
      colliders.add(Aabb2D(550f, 562f, rz - 8f, rz + 8f))
    }

    // Beach Umbrellas & Chairs along the Golden Sand (x = 635)
    for (z in 730..1010 step 24) {
      val ux = 635f
      val uz = z.toFloat()
      mb.addCylinder(ux, 1.4f, uz, 0.1f, 0.1f, 2.8f, 6, 0xFFECEFF1)
      mb.addCone(ux, 2.9f, uz, 2.2f, 0.9f, 8, if (z % 48 == 0) 0xFFD32F2F else 0xFFF4B400)
      mb.addBox(ux - 1.8f, 0.4f, uz, 1.6f, 0.35f, 0.8f, 0xFFFFFFFF)
      colliders.add(Aabb2D(ux - 0.5f, ux + 0.5f, uz - 0.5f, uz + 0.5f))
    }

    // Beach Lifeguard Watchtower (616, 880)
    mb.addBox(616f, 3.0f, 880f, 4.0f, 6.0f, 4.0f, 0xFFFFB74D)
    mb.addBox(616f, 6.4f, 880f, 5.2f, 0.6f, 5.2f, 0xFFD32F2F)
    colliders.add(Aabb2D(614f, 618f, 878f, 882f))
    waterMb.addBox(666f, -0.3f, 875f, 6f, 0.15f, 370f, 0xFFE0F7FA)

    // Saint Martin's Coral Island (790, 1110)
    val sx = 790f
    val sz = 1110f
    waterMb.addCylinder(sx, -0.32f, sz, 38f, 38f, 0.18f, 14, 0xFF26C6DA)
    mb.addCylinder(sx, -0.05f, sz, 27f, 30f, 0.9f, 14, 0xFFE6D39A)
    for (angleIdx in 0..7) {
      val a = (angleIdx * PI / 4.0).toFloat()
      val px = sx + cos(a) * 16f
      val pz = sz + sin(a) * 16f
      mb.addCylinder(px, 2.5f, pz, 0.25f, 0.38f, 4.8f, 6, 0xFF6D4C41)
      mb.addDome(px, 4.6f, pz, 2.4f, 7, 3, 0xFF2E7D32)
      colliders.add(Aabb2D(px - 0.5f, px + 0.5f, pz - 0.5f, pz + 0.5f))
    }
    mb.addBox(sx - 4f, 1.4f, sz, 4.5f, 2.2f, 4.5f, 0xFF8D6E63)
    mb.addCone(sx - 4f, 3.3f, sz, 3.6f, 1.6f, 6, 0xFFD7CCC8)
    colliders.add(Aabb2D(sx - 6.5f, sx - 1.5f, sz - 2.5f, sz + 2.5f))
  }

  private fun buildDhakaCityBlocks(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    val buildingColors = longArrayOf(
      0xFFE8DFCA,
      0xFFD4E2D4,
      0xFFE5B89B,
      0xFFCBD9E6,
      0xFFD8C4B6,
      0xFFE2D4E0,
    )

    data class BldgSpec(val x: Float, val z: Float, val w: Float, val h: Float, val d: Float, val colorIdx: Int)
    val buildings = listOf(
      // Farmgate & Kawran Bazar (between x=0 and x=60)
      BldgSpec(26f, 0f, 13f, 19f, 12f, 3),
      BldgSpec(26f, 42f, 13f, 15f, 11f, 1),
      BldgSpec(38f, -52f, 14f, 21f, 12f, 0),
      BldgSpec(-64f, -45f, 11f, 15f, 11f, 2),
      BldgSpec(-64f, 8f, 11f, 14f, 11f, 4),
      BldgSpec(-24f, 52f, 12f, 16f, 11f, 0),
      BldgSpec(-24f, 112f, 11f, 13f, 10f, 5),
      // Gulshan & Banani Skyline
      BldgSpec(145f, -92f, 15f, 26f, 13f, 3),
      BldgSpec(175f, -120f, 14f, 22f, 12f, 0),
      BldgSpec(190f, -172f, 14f, 20f, 12f, 4),
      BldgSpec(105f, -92f, 13f, 17f, 11f, 1),
      // Mirpur & Uttara
      BldgSpec(-112f, -124f, 13f, 16f, 11f, 2),
      BldgSpec(-172f, -112f, 12f, 14f, 11f, 0),
      BldgSpec(-172f, -58f, 13f, 18f, 11f, 3),
      BldgSpec(36f, -178f, 14f, 19f, 12f, 1),
      BldgSpec(68f, -178f, 13f, 15f, 11f, 5),
      // Motijheel & Old Dhaka
      BldgSpec(165f, 118f, 14f, 23f, 12f, 3),
      BldgSpec(192f, 118f, 15f, 27f, 13f, 0),
      BldgSpec(24f, 116f, 12f, 16f, 10f, 2),
      BldgSpec(-118f, 116f, 11f, 13f, 10f, 4),
      // Expanded Dhaka Skyline (Banani, Bashundhara Rd, Dhanmondi, Mirpur)
      BldgSpec(154f, -180f, 15f, 28f, 13f, 3),
      BldgSpec(110f, -180f, 13f, 22f, 12f, 1),
      BldgSpec(-96f, -180f, 14f, 20f, 12f, 0),
      BldgSpec(-172f, -176f, 13f, 18f, 12f, 4),
      BldgSpec(-172f, 116f, 13f, 19f, 12f, 2),
      BldgSpec(-112f, 178f, 12f, 14f, 11f, 0),
      BldgSpec(24f, 178f, 13f, 17f, 11f, 3),
      BldgSpec(68f, 178f, 14f, 20f, 12f, 1),
      BldgSpec(166f, 178f, 15f, 24f, 12f, 3),
      BldgSpec(236f, -68f, 14f, 25f, 13f, 0),
    )

    for ((idx, b) in buildings.withIndex()) {
      if (overlapsAnyRoad(b.x - b.w * 0.5f, b.x + b.w * 0.5f, b.z - b.d * 0.5f, b.z + b.d * 0.5f)) continue
      val col = buildingColors[b.colorIdx % buildingColors.size]
      mb.addBox(b.x, b.h * 0.5f, b.z, b.w, b.h, b.d, col)
      mb.addBox(b.x, b.h + 0.3f, b.z, b.w + 0.4f, 0.6f, b.d + 0.4f, 0xFF90A4AE)
      val tankColor = if (b.colorIdx % 2 == 0) 0xFF1E88E5 else 0xFF212121
      mb.addCylinder(b.x + b.w * 0.22f, b.h + 1.5f, b.z - b.d * 0.2f, 1.0f, 1.0f, 1.8f, 8, tankColor)

      if (extraDetail) {
        // Dhaka-style colorful ground-floor shop awnings & reflective glass bands on tall towers
        if (b.h >= 20f) {
          mb.addBox(b.x, b.h * 0.55f, b.z, b.w + 0.22f, b.h * 0.52f, b.d + 0.22f, 0xFF29627A)
          mb.addCylinder(b.x - b.w * 0.25f, b.h + 2.6f, b.z + b.d * 0.2f, 0.1f, 0.16f, 4.2f, 6, 0xFFCFD8DC)
          lightsMb.addBox(b.x - b.w * 0.25f, b.h + 4.8f, b.z + b.d * 0.2f, 0.45f, 0.45f, 0.45f, 0xFFFF5252)
        } else {
          val awningColor = if (idx % 2 == 0) 0xFF008751 else 0xFFD92B3A
          mb.addBox(b.x, 3.2f, b.z + b.d * 0.5f + 0.55f, b.w * 0.8f, 0.24f, 1.1f, awningColor)
        }
        var wy = 3.5f
        while (wy < b.h - 1.5f) {
          lightsMb.addBox(b.x, wy, b.z + b.d * 0.5f + 0.06f, b.w * 0.68f, 1.0f, 0.1f, 0xFFFFE57F)
          lightsMb.addBox(b.x, wy, b.z - b.d * 0.5f - 0.06f, b.w * 0.68f, 1.0f, 0.1f, 0xFFFFE57F)
          wy += 3.6f
        }
      }
      colliders.add(Aabb2D(b.x - b.w * 0.5f, b.x + b.w * 0.5f, b.z - b.d * 0.5f, b.z + b.d * 0.5f))
    }
  }

  private fun buildDhakaHubDistricts(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // 1. Mirpur Sher-e-Bangla National Cricket Stadium (-194, 36)
    val sx = -194f
    val sz = 36f
    mb.addBox(sx, 0.08f, sz, 40f, 0.16f, 36f, 0xFF2E7D32) // Cricket outfield
    mb.addBox(sx, 0.13f, sz, 2.6f, 0.18f, 11f, 0xFFD7B892) // Cricket pitch strip
    mb.addBox(sx, 2.4f, sz - 20f, 44f, 4.8f, 4.0f, 0xFFCFD8DC) // North Stand
    mb.addBox(sx, 5.2f, sz - 20f, 45f, 0.5f, 5.2f, 0xFF008751)
    mb.addBox(sx, 2.4f, sz + 20f, 44f, 4.8f, 4.0f, 0xFFCFD8DC) // South Stand
    mb.addBox(sx, 5.2f, sz + 20f, 45f, 0.5f, 5.2f, 0xFFD92B3A)
    mb.addBox(sx - 22f, 2.8f, sz, 4.0f, 5.6f, 44f, 0xFFCFD8DC) // West Stand
    mb.addBox(sx - 22f, 6.0f, sz, 5.2f, 0.5f, 45f, 0xFF008751)
    // Split East Stand leaving grand main entrance gate at x = -172 facing Mirpur Ave
    mb.addBox(sx + 22f, 2.4f, sz - 13.5f, 4.0f, 4.8f, 16f, 0xFFCFD8DC)
    mb.addBox(sx + 22f, 2.4f, sz + 13.5f, 4.0f, 4.8f, 16f, 0xFFCFD8DC)
    mb.addBox(sx + 22f, 6.4f, sz, 3.6f, 2.0f, 12f, 0xFF008751) // Entrance Scoreboard Arch
    colliders.add(Aabb2D(sx - 22f, sx + 22f, sz - 22f, sz - 18f))
    colliders.add(Aabb2D(sx - 22f, sx + 22f, sz + 18f, sz + 22f))
    colliders.add(Aabb2D(sx - 24f, sx - 20f, sz - 22f, sz + 22f))
    colliders.add(Aabb2D(sx + 20f, sx + 24f, sz - 21.5f, sz - 5.5f))
    colliders.add(Aabb2D(sx + 20f, sx + 24f, sz + 5.5f, sz + 21.5f))

    // 4 Stadium Floodlight Towers
    for ((fx, fz) in listOf(
      Pair(sx - 23f, sz - 21f), Pair(sx + 23f, sz - 21f),
      Pair(sx - 23f, sz + 21f), Pair(sx + 23f, sz + 21f),
    )) {
      mb.addCylinder(fx, 7.5f, fz, 0.35f, 0.5f, 15f, 6, 0xFF90A4AE)
      mb.addBox(fx, 15.2f, fz, 2.8f, 1.8f, 1.2f, 0xFF37474F)
      lightsMb.addBox(fx, 15.2f, fz, 2.6f, 1.5f, 1.35f, 0xFFFFFFFF)
    }

    // 2. Motijheel Shapla Chattar Monument & Financial Towers (178, 60)
    val mx = 178f
    val mz = 60f
    mb.addCylinder(mx, 0.2f, mz, 13f, 13.5f, 0.4f, 16, 0xFFCFD8DC)
    waterMb.addCylinder(mx, 0.45f, mz, 9.2f, 9.2f, 0.25f, 16, 0xFF26C6DA)
    mb.addCylinder(mx, 1.3f, mz, 1.4f, 2.2f, 2.0f, 12, 0xFFECEFF1)
    for (pIdx in 0..7) {
      val angle = (pIdx * PI / 4.0).toFloat()
      val px = mx + cos(angle) * 2.4f
      val pz = mz + sin(angle) * 2.4f
      mb.addBox(px, 2.4f, pz, 1.4f, 2.2f, 0.9f, 0xFFFFFFFF, angle)
    }
    mb.addCone(mx, 4.6f, mz, 1.2f, 3.0f, 8, 0xFFF4B400)
    lightsMb.addCylinder(mx, 0.7f, mz, 6.4f, 6.4f, 0.2f, 12, 0xFFFFE082)
    colliders.add(Aabb2D(mx - 4.8f, mx + 4.8f, mz - 4.8f, mz + 4.8f))

    for ((tx, tz, th) in listOf(Triple(148f, 56f, 28f), Triple(198f, 60f, 24f))) {
      if (overlapsAnyRoad(tx - 6f, tx + 6f, tz - 6f, tz + 6f)) continue
      mb.addBox(tx, th * 0.5f, tz, 11f, th, 11f, 0xFFCBD9E6)
      mb.addBox(tx, th * 0.55f, tz, 11.2f, th * 0.48f, 11.2f, 0xFF1565C0)
      if (extraDetail) {
        lightsMb.addBox(tx, th * 0.6f, tz + 5.65f, 7f, 1.2f, 0.1f, 0xFFFFE57F)
      }
      colliders.add(Aabb2D(tx - 5.5f, tx + 5.5f, tz - 5.5f, tz + 5.5f))
    }

    // 3. Baitul Mukarram National Mosque & Gulistan Plaza (120, 158)
    val bx = 120f
    val bz = 158f
    val marble = 0xFFF5F5F5
    mb.addBox(bx, 0.35f, bz - 8f, 34f, 0.7f, 30f, 0xFFE5DED0)
    mb.addBox(bx, 4.8f, bz, 26f, 8.4f, 18f, marble)
    mb.addBox(bx, 9.6f, bz, 18f, 2.2f, 12f, 0xFFECEFF1)
    mb.addDome(bx, 10.8f, bz, 4.2f, 10, 5, 0xFF008751)
    for (ax in -8..8 step 4) {
      mb.addBox(bx + ax, 4.2f, bz - 9.1f, 1.8f, 6.2f, 0.25f, 0xFF263238)
    }
    // Tall Minaret at NE corner
    mb.addCylinder(bx + 15f, 11.0f, bz - 11f, 1.1f, 1.5f, 22f, 8, marble)
    mb.addCone(bx + 15f, 23.4f, bz - 11f, 1.3f, 2.8f, 8, 0xFFF4B400)
    lightsMb.addBox(bx + 15f, 19.5f, bz - 11f, 2.4f, 0.45f, 2.4f, 0xFFFFE082)
    lightsMb.addBox(bx, 8.6f, bz - 9.2f, 18f, 0.3f, 0.25f, 0xFFFFF59D)
    colliders.add(Aabb2D(bx - 13.5f, bx + 13.5f, bz - 9.2f, bz + 9.2f))
    colliders.add(Aabb2D(bx + 13.4f, bx + 16.6f, bz - 12.6f, bz - 9.4f))

    // 4. New Market & Nilkhet Bazaar Arcade (-82, 114) — cleanly between x=-110..-58 and z=102..126
    val nx = -82f
    val nz = 114f
    mb.addBox(nx, 0.15f, nz, 42f, 0.3f, 20f, 0xFFE5DED0)
    mb.addBox(nx, 4.8f, nz + 9.5f, 11f, 1.8f, 1.6f, 0xFFD92B3A) // South Main Archway
    mb.addBox(nx - 5.2f, 2.4f, nz + 9.5f, 1.6f, 4.8f, 1.6f, 0xFFF4EFE6)
    mb.addBox(nx + 5.2f, 2.4f, nz + 9.5f, 1.6f, 4.8f, 1.6f, 0xFFF4EFE6)
    val stallAwnings = longArrayOf(0xFFD92B3A, 0xFF008751, 0xFFF4B400, 0xFF1565C0)
    for (rowIdx in 0..3) {
      val rx = nx - 15f + rowIdx * 10f
      mb.addBox(rx, 1.6f, nz - 1.5f, 5.2f, 3.2f, 12f, 0xFFF3EFE6)
      mb.addBox(rx, 3.4f, nz - 1.5f, 6.4f, 0.45f, 13f, stallAwnings[rowIdx])
      if (extraDetail) {
        lightsMb.addBox(rx, 2.8f, nz + 4.6f, 4.0f, 0.3f, 0.2f, 0xFFFFE57F)
      }
      colliders.add(Aabb2D(rx - 2.6f, rx + 2.6f, nz - 7.5f, nz + 4.5f))
    }
    colliders.add(Aabb2D(nx - 6.0f, nx - 4.4f, nz + 8.7f, nz + 10.3f))
    colliders.add(Aabb2D(nx + 4.4f, nx + 6.0f, nz + 8.7f, nz + 10.3f))
  }

  private fun buildBuyableProperties(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    zones: Set<WorldZone>,
  ) {
    for (prop in BanglaWorldCatalog.properties) {
      if (!zones.contains(prop.zone)) continue
      val baseY = getTerrainHeight(prop.x, prop.z)
      val w = if (prop.priceTaka >= 5000) 8.4f else 6.8f
      val h = if (prop.priceTaka >= 5000) 7.2f else 5.4f
      val d = if (prop.priceTaka >= 5000) 7.2f else 6.0f

      mb.addBox(prop.x, baseY + 0.25f, prop.z, w + 1.4f, 0.5f, d + 1.4f, 0xFFCFD8DC)
      mb.addBox(prop.x, baseY + 0.2f, prop.z + d * 0.5f + 1.0f, 2.8f, 0.4f, 1.1f, 0xFFB0BEC5)
      mb.addBox(prop.x, baseY + 0.5f + h * 0.5f, prop.z, w, h, d, prop.colorHex)
      mb.addBox(prop.x, baseY + 1.7f, prop.z + d * 0.5f + 0.06f, 1.6f, 2.6f, 0.14f, 0xFF4E342E)
      mb.addBox(prop.x, baseY + 3.2f, prop.z + d * 0.5f + 0.6f, 3.0f, 0.25f, 1.2f, 0xFF008751)
      mb.addBox(prop.x, baseY + 0.5f + h + 0.3f, prop.z, w + 0.9f, 0.6f, d + 0.9f, 0xFF8D3B2F)
      mb.addCone(prop.x, baseY + 0.5f + h + 1.5f, prop.z, w * 0.62f, 2.0f, 4, 0xFFB74A3D)

      lightsMb.addBox(prop.x - w * 0.28f, baseY + 2.8f, prop.z + d * 0.5f + 0.06f, 1.2f, 1.1f, 0.1f, 0xFFFFE57F)
      lightsMb.addBox(prop.x + w * 0.28f, baseY + 2.8f, prop.z + d * 0.5f + 0.06f, 1.2f, 1.1f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(prop.x - w * 0.5f, prop.x + w * 0.5f, prop.z - d * 0.5f, prop.z + d * 0.5f))
    }
  }

  private fun buildTongStallsAndPumps(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    tongStalls: MutableList<Vec3>,
    fuelPumps: MutableList<Vec3>,
    zones: Set<WorldZone>,
  ) {
    val tongLocations = listOf(
      Vec3(11f, 0f, -8f),
      Vec3(48f, 0f, 68f),
      Vec3(-16f, 0f, 134f),
      Vec3(45f, 0f, -32f),
      Vec3(160f, 0f, 46f),
      Vec3(-158f, 0f, 24f),
      Vec3(-448f, 0f, -32f),
      Vec3(426f, 0f, -108f),
      Vec3(-332f, 0f, 834f),
      Vec3(446f, 0f, 326f),
      Vec3(566f, 0f, 815f),
      Vec3(-14f, 0f, -384f),
      Vec3(88f, 0f, 834f),
    )
    for (loc in tongLocations) {
      if (!zones.contains(zoneForCoord(loc.x, loc.z))) continue
      if (overlapsAnyRoad(loc.x - 1.6f, loc.x + 1.6f, loc.z - 1.2f, loc.z + 1.9f)) continue
      mb.addBox(loc.x, 0.6f, loc.z, 2.8f, 1.2f, 1.8f, 0xFF8D6E63)
      mb.addBox(loc.x, 2.5f, loc.z, 3.4f, 0.25f, 2.4f, 0xFF546E7A)
      mb.addCylinder(loc.x - 1.3f, 1.3f, loc.z + 0.9f, 0.08f, 0.08f, 2.6f, 6, 0xFFA1887F)
      mb.addCylinder(loc.x + 1.3f, 1.3f, loc.z + 0.9f, 0.08f, 0.08f, 2.6f, 6, 0xFFA1887F)
      mb.addBox(loc.x, 0.35f, loc.z + 1.6f, 2.4f, 0.4f, 0.6f, 0xFF6D4C41)
      lightsMb.addBox(loc.x, 2.25f, loc.z + 0.5f, 0.35f, 0.25f, 0.35f, 0xFFFFB74D)
      colliders.add(Aabb2D(loc.x - 1.5f, loc.x + 1.5f, loc.z - 1.0f, loc.z + 1.8f))
      tongStalls.add(loc)
    }

    val pumpLocations = listOf(
      Vec3(-12f, 0f, -12f),
      Vec3(12f, 0f, 110f),
      Vec3(204f, 0f, -110f),
      Vec3(-448f, 0f, -68f),
      Vec3(-318f, 0f, -334f),
      Vec3(426f, 0f, -142f),
      Vec3(-156f, 0f, 808f),
      Vec3(446f, 0f, 480f),
      Vec3(566f, 0f, 755f),
      Vec3(14f, 0f, -356f),
      Vec3(88f, 0f, 868f),
    )
    for (p in pumpLocations) {
      if (!zones.contains(zoneForCoord(p.x, p.z))) continue
      if (overlapsAnyRoad(p.x - 1.2f, p.x + 1.2f, p.z - 1.0f, p.z + 1.0f)) continue
      mb.addBox(p.x, 3.8f, p.z, 6.5f, 0.55f, 4.8f, 0xFFD92B3A)
      mb.addCylinder(p.x - 2.4f, 1.9f, p.z, 0.22f, 0.22f, 3.8f, 6, 0xFFECEFF1)
      mb.addCylinder(p.x + 2.4f, 1.9f, p.z, 0.22f, 0.22f, 3.8f, 6, 0xFFECEFF1)
      mb.addBox(p.x, 1.05f, p.z, 1.2f, 2.1f, 0.9f, 0xFF008751)
      lightsMb.addBox(p.x, 3.5f, p.z, 4.4f, 0.2f, 2.6f, 0xFFFFFFFF)
      colliders.add(Aabb2D(p.x - 0.7f, p.x + 0.7f, p.z - 0.5f, p.z + 0.5f))
      fuelPumps.add(p)
    }
  }

  private fun buildTrees(
    mb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
    zones: Set<WorldZone>,
  ) {
    val treeSpots = listOf(
      Pair(-18f, -10f), Pair(18f, -36f), Pair(28f, -96f), Pair(-18f, 26f),
      Pair(40f, 44f), Pair(82f, 52f), Pair(-68f, 56f), Pair(-14f, 120f),
      Pair(92f, 108f), Pair(46f, -72f), Pair(-96f, -24f), Pair(18f, 162f),
      Pair(-126f, -66f), Pair(-126f, -110f), Pair(86f, -66f), Pair(172f, -66f),
      Pair(152f, 48f), Pair(104f, 70f), Pair(-162f, 68f), Pair(-162f, -12f),
      Pair(-58f, 134f), Pair(148f, 146f), Pair(198f, -28f), Pair(-16f, 186f),
      Pair(-412f, -34f), Pair(-305f, -334f), Pair(-78f, -592f),
      Pair(412f, -110f), Pair(-232f, 836f), Pair(442f, 250f),
      Pair(-14f, -320f), Pair(322f, 128f), Pair(84f, 910f), Pair(564f, 920f),
    )
    for ((idx, spot) in treeSpots.withIndex()) {
      val (tx, tz) = spot
      if (!zones.contains(zoneForCoord(tx, tz))) continue
      if (overlapsAnyRoad(tx - 0.8f, tx + 0.8f, tz - 0.8f, tz + 0.8f)) continue
      mb.addCylinder(tx, 1.8f, tz, 0.26f, 0.38f, 3.6f, 6, 0xFF5D4037)
      val canopyColor = if (idx % 3 == 0) 0xFFE53935 else 0xFF2E7D32
      mb.addDome(tx, 3.4f, tz, 2.3f, 7, 3, canopyColor)
      if (extraDetail) {
        mb.addDome(tx + 0.9f, 3.0f, tz - 0.6f, 1.5f, 6, 2, canopyColor)
      }
      colliders.add(Aabb2D(tx - 0.45f, tx + 0.45f, tz - 0.45f, tz + 0.45f))
    }
  }
}
