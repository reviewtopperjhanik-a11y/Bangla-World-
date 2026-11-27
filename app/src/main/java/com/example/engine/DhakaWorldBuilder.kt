package com.example.engine

import com.example.game.BanglaWorldCatalog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class WorldBuildResult(
  val staticMesh: GpuMesh,
  val waterMesh: GpuMesh,
  val nightLightsMesh: GpuMesh,
  val colliders: List<Aabb2D>,
  val tongStalls: List<Vec3>,
  val fuelPumps: List<Vec3>,
  val metroStations: List<Vec3>,
)

object DhakaWorldBuilder {

  fun getTerrainHeight(x: Float, z: Float): Float {
    // 1. Buriganga Bridge (x in -6..6, z in 132..158)
    if (x in -6f..6f && z in 132f..158f) {
      return when {
        z < 138f -> (z - 132f) / 6f * 3.2f
        z > 152f -> (158f - z) / 6f * 3.2f
        else -> 3.2f
      }
    }

    // 2. Monumental Padma Multi-Purpose Bridge (x in -6.5..6.5, z in 165..415)
    if (x in -6.5f..6.5f && z in 165f..415f) {
      return when {
        z < 215f -> (z - 165f) / 50f * 8.5f
        z > 365f -> (415f - z) / 50f * 8.5f
        else -> 8.5f
      }
    }

    // 3. Hatirjheel Arch Bridges (x in 40..124, at z = -15 and z = +10)
    if (x in 40f..124f && (z in -18f..-12f || z in 7f..13f)) {
      return when {
        x < 48f -> (x - 40f) / 8f * 2.4f
        x > 116f -> (124f - x) / 8f * 2.4f
        else -> 2.4f
      }
    }

    // 4. Sylhet Keane Bridge over Surma River (x in 229..241, z in -48..-14)
    if (x in 229f..241f && z in -48f..-14f) {
      return when {
        z < -40f -> (z + 48f) / 8f * 3.0f
        z > -22f -> (-14f - z) / 8f * 3.0f
        else -> 3.0f
      }
    }

    // 5. Chattogram Karnaphuli Bridge (x in 239..251, z in 218..260)
    if (x in 239f..251f && z in 218f..260f) {
      return when {
        z < 226f -> (z - 218f) / 8f * 3.2f
        z > 252f -> (260f - z) / 8f * 3.2f
        else -> 3.2f
      }
    }

    // 6. Sangsad Bhaban Red Brick South Plaza gentle steps
    if (x in -28f..28f && z in -33f..-19f) {
      return 0.7f
    }

    // 7. Sylhet Tea Hills & Jaflong Foothills (x in 250..365, z in -210..-55)
    if (x > 250f && z in -215f..-55f) {
      val hillFactor = ((x - 250f) / 60f).coerceIn(0f, 1f)
      val peakTea = maxOf(0f, 1f - Math3D.dist2D(x, z, 295f, -110f) / 48f) * 8.5f
      val peakJaflong = maxOf(0f, 1f - Math3D.dist2D(x, z, 335f, -185f) / 42f) * 11.5f
      val wave = sin((x - 240f) * 0.05f) * cos(z * 0.05f) * 1.6f
      return maxOf(0f, hillFactor * 2.2f + wave * hillFactor + peakTea + peakJaflong)
    }

    // 8. Bandarban Mountain Range & Nilgiri Peak (x > 295, z in 115..295)
    if (x > 295f && z in 115f..295f) {
      val hillFactor = ((x - 295f) / 70f).coerceIn(0f, 1f)
      val wave = sin((x - 295f) * 0.045f) * cos((z - 150f) * 0.045f) * 2.4f
      val peakNilgiri = maxOf(0f, 1f - Math3D.dist2D(x, z, 385f, 185f) / 68f) * 18.5f
      val peakBandarbanSouth = maxOf(0f, 1f - Math3D.dist2D(x, z, 365f, 250f) / 46f) * 10.0f
      return maxOf(0f, hillFactor * 3.0f + wave * hillFactor + peakNilgiri + peakBandarbanSouth)
    }

    // 9. Bay of Bengal Ocean & Saint Martin's Island (x > 330, z > 340)
    if (x > 330f && z > 340f) {
      val dSaint = Math3D.dist2D(x, z, 405f, 545f)
      if (dSaint < 27f) return 0.35f
      return -0.55f
    }

    // 10. Rivers (Buriganga, Padma, Surma, Karnaphuli)
    if (isWaterAt(x, z)) return -0.55f

    return 0f
  }

  fun isWaterAt(x: Float, z: Float): Boolean {
    // Buriganga River (Old Dhaka, z in 136..154)
    if (z in 136f..154f && x in -145f..165f) {
      return x !in -6f..6f
    }
    // Mighty Padma River (z in 215..365, x in -335..175)
    if (z in 215f..365f && x in -335f..175f) {
      return x !in -6.5f..6.5f
    }
    // Rajshahi Padma Western Channel (x < -286, z in -120..120)
    if (x in -340f..-286f && z in -130f..140f) {
      return true
    }
    // Surma River in Sylhet (x in 175..345, z in -40..-22)
    if (z in -40f..-22f && x in 175f..345f) {
      return x !in 229f..241f
    }
    // Karnaphuli River in Chattogram (x in 180..320, z in 226..252)
    if (z in 226f..252f && x in 180f..320f) {
      return x !in 239f..251f
    }
    // Hatirjheel Lake (x in 44..120, z in -42..18)
    if (x in 44f..120f && z in -42f..18f) {
      val onBridge1 = z in -18f..-12f
      val onBridge2 = z in 7f..13f
      return !onBridge1 && !onBridge2
    }
    // Sangsad Crescent Lake (x in -44..44, z in -92..-76)
    if (x in -44f..44f && z in -92f..-76f) {
      return x !in -4.5f..4.5f
    }
    // Bay of Bengal at Cox's Bazar & Saint Martin's Island
    if (x > 330f && z > 340f) {
      return Math3D.dist2D(x, z, 405f, 545f) >= 26f
    }
    return false
  }

  fun buildWorld(includeExtraDetail: Boolean): WorldBuildResult {
    val staticMb = MeshBuilder(131072)
    val waterMb = MeshBuilder(16384)
    val lightsMb = MeshBuilder(16384)
    val colliders = mutableListOf<Aabb2D>()
    val tongStalls = mutableListOf<Vec3>()
    val fuelPumps = mutableListOf<Vec3>()
    val metroStations = mutableListOf<Vec3>()

    // 1. Base Geography (North Bengal, Dhaka, Sylhet, Padma/Khulna, Chattogram/Bandarban, Cox's Bazar)
    buildTerrainAndWater(staticMb, waterMb)

    // 2. National Highways, City Boulevards & Ramped Bridges
    buildRoadsAndBridges(staticMb, lightsMb, colliders, includeExtraDetail)

    // 3. Grand Dhaka Landmarks
    buildSangsadBhaban(staticMb, waterMb, lightsMb, colliders)
    buildAhsanManzilAndSadarghat(staticMb, lightsMb, colliders)
    buildLalbaghFort(staticMb, waterMb, colliders)
    buildShaheedMinarAndCurzonHall(staticMb, lightsMb, colliders)
    buildHatirjheel(staticMb, lightsMb, colliders)
    buildMetroLineAndStations(staticMb, lightsMb, colliders, metroStations)
    buildShahjalalAirport(staticMb, lightsMb, colliders)

    // 4. Regional Divisions (Accurate Real Bangladesh Geography)
    buildPadmaBridge(staticMb, lightsMb, colliders)
    buildKhulnaBagerhatSundarbans(staticMb, waterMb, lightsMb, colliders, includeExtraDetail)
    buildNorthBengalCities(staticMb, lightsMb, colliders, includeExtraDetail)
    buildSylhetDivision(staticMb, waterMb, lightsMb, colliders, includeExtraDetail)
    buildChattogramAndBandarban(staticMb, waterMb, lightsMb, colliders, includeExtraDetail)
    buildCoxsBazarAndSaintMartin(staticMb, waterMb, lightsMb, colliders)

    // 5. Dhaka Neighborhoods, Buyable Properties, Tong Stalls, Fuel Pumps & Trees
    buildDhakaCityBlocks(staticMb, lightsMb, colliders, includeExtraDetail)
    buildBuyableProperties(staticMb, lightsMb, colliders)
    buildTongStallsAndPumps(staticMb, lightsMb, colliders, tongStalls, fuelPumps)
    buildTrees(staticMb, colliders, includeExtraDetail)

    return WorldBuildResult(
      staticMesh = staticMb.buildGpuMesh(),
      waterMesh = waterMb.buildGpuMesh(),
      nightLightsMesh = lightsMb.buildGpuMesh(),
      colliders = colliders,
      tongStalls = tongStalls,
      fuelPumps = fuelPumps,
      metroStations = metroStations,
    )
  }

  private fun buildTerrainAndWater(mb: MeshBuilder, waterMb: MeshBuilder) {
    // Northern & Central Mainland (North Bengal, Dhaka, Sylhet)
    mb.addBox(15f, -0.5f, -65f, 650f, 1f, 540f, 0xFF4A7C44)
    // South Mainland (Khulna, Bagerhat, Sundarbans, Barishal-side south of Padma)
    mb.addBox(-80f, -0.5f, 480f, 490f, 1f, 240f, 0xFF3E7040)
    // Sundarbans muddy delta edge
    mb.addBox(-145f, -0.25f, 535f, 140f, 0.55f, 90f, 0xFF3A5A35)
    // Eastern Coastal & Hill Corridor (Chattogram, Bandarban, Cox's Bazar mainland)
    mb.addBox(275f, -0.5f, 345f, 210f, 1f, 390f, 0xFF4F8245)

    // Buriganga River (Old Dhaka -> South)
    waterMb.addBox(10f, -0.45f, 145f, 310f, 0.3f, 18f, 0xFF1F6E7D)
    // Mighty Padma River
    waterMb.addBox(-80f, -0.45f, 290f, 510f, 0.3f, 150f, 0xFF1B6475)
    // Rajshahi Padma Riverbank Channel
    waterMb.addBox(-313f, -0.45f, 5f, 54f, 0.3f, 270f, 0xFF1F6E7D)
    // Sylhet Surma River
    waterMb.addBox(260f, -0.45f, -31f, 170f, 0.3f, 18f, 0xFF217A8A)
    // Chattogram Karnaphuli River
    waterMb.addBox(250f, -0.45f, 239f, 140f, 0.3f, 26f, 0xFF1D6B7D)

    // Cox's Bazar Long Golden Sandy Beach
    mb.addBox(305f, -0.35f, 445f, 52f, 0.85f, 200f, 0xFFE6C88A)
    // Bay of Bengal Ocean (South-East)
    waterMb.addBox(410f, -0.45f, 475f, 160f, 0.3f, 270f, 0xFF0E7490)

    // Sylhet Tea Hills
    buildHillCluster(mb, 295f, -110f, 9.5f, 40f, 0xFF689F38)
    buildHillCluster(mb, 335f, -185f, 12.5f, 36f, 0xFF4E8C38)
    buildHillCluster(mb, 345f, -85f, 7.5f, 28f, 0xFF7CB342)

    // Bandarban Mountain Ranges
    buildHillCluster(mb, 385f, 185f, 19.5f, 56f, 0xFF3E783B) // Nilgiri Peak
    buildHillCluster(mb, 365f, 250f, 11.5f, 40f, 0xFF356A33)
    buildHillCluster(mb, 415f, 140f, 14f, 36f, 0xFF2E612D)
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
  ) {
    val roadColor = 0xFF2E3136
    val stripeColor = 0xFFEAECEF
    val curbColor = 0xFFB8C0C8

    fun addRoadSegment(cx: Float, cz: Float, len: Float, width: Float, alongZ: Boolean) {
      if (alongZ) {
        mb.addBox(cx, 0.03f, cz, width + 1.4f, 0.06f, len, curbColor)
        mb.addBox(cx, 0.05f, cz, width, 0.08f, len, roadColor)
        if (extraDetail) {
          var z = cz - len * 0.5f + 3f
          while (z < cz + len * 0.5f - 3f) {
            mb.addBox(cx, 0.07f, z, 0.30f, 0.08f, 2.8f, stripeColor)
            z += 7.0f
          }
        }
      } else {
        mb.addBox(cx, 0.03f, cz, len, 0.06f, width + 1.4f, curbColor)
        mb.addBox(cx, 0.05f, cz, len, 0.08f, width, roadColor)
        if (extraDetail) {
          var x = cx - len * 0.5f + 3f
          while (x < cx + len * 0.5f - 3f) {
            mb.addBox(x, 0.07f, cz, 2.8f, 0.08f, 0.30f, stripeColor)
            x += 7.0f
          }
        }
      }
    }

    // 1. Central National Highway:
    // North Spine (Rangpur -> Airport/Uttara bypass) + West Sangsad Bypass (x = -44) -> Manik Mia -> Old Dhaka -> Buriganga Bridge
    addRoadSegment(0f, -205f, 205f, 10.5f, alongZ = true)
    addRoadSegment(-43f, -68f, 118f, 8.0f, alongZ = true)
    addRoadSegment(-41f, -108f, 88f, 9.0f, alongZ = false)
    addRoadSegment(0f, 60f, 154f, 10.5f, alongZ = true)
    addRoadSegment(0f, 161.5f, 12f, 11.5f, alongZ = true) // Buriganga <-> Padma Bridge connector
    // Southern Khulna-Bagerhat Highway (South of Padma Bridge -> Khulna -> Bagerhat)
    addRoadSegment(0f, 430f, 34f, 10.5f, alongZ = true)
    addRoadSegment(-90f, 445f, 195f, 9.5f, alongZ = false)
    addRoadSegment(-145f, 495f, 100f, 8.0f, alongZ = true)

    // Buriganga Bridge (x = 0, z = 132..158) with true sloped ramps
    mb.addRampZ(0f, 11.5f, 132f, 0.06f, 138f, 3.2f, 0.7f, roadColor)
    mb.addBox(0f, 2.9f, 145f, 12.2f, 0.7f, 14f, curbColor)
    mb.addBox(0f, 3.22f, 145f, 10.8f, 0.14f, 14f, roadColor)
    mb.addRampZ(0f, 11.5f, 152f, 3.2f, 158f, 0.06f, 0.7f, roadColor)
    colliders.add(Aabb2D(-6.8f, -5.8f, 135f, 155f, minY = 2.0f, maxY = 12f))
    colliders.add(Aabb2D(5.8f, 6.8f, 135f, 155f, minY = 2.0f, maxY = 12f))

    // 2. Grand East-West Highway (Rajshahi -> Dhaka -> Hatirjheel -> Sylhet)
    addRoadSegment(-120f, -15f, 330f, 9.5f, alongZ = false) // Rajshahi <-> Dhaka
    addRoadSegment(195f, -15f, 142f, 9.5f, alongZ = false)  // Hatirjheel <-> Sylhet

    // 3. Old Dhaka (Lalbagh East Gate) - DU - Chattogram Highway
    addRoadSegment(106f, 70f, 326f, 9.0f, alongZ = false)

    // 4. Dhaka Inner Grid Boulevards
    addRoadSegment(-30f, -125f, 185f, 8.5f, alongZ = false) // Uttara-Airport Blvd
    addRoadSegment(-25f, 122f, 150f, 8.5f, alongZ = false)  // Sadarghat Riverfront Road
    addRoadSegment(-90f, -5f, 260f, 8.0f, alongZ = true)    // Mirpur - Lalbagh West Ave
    addRoadSegment(130f, -5f, 260f, 8.0f, alongZ = true)    // Gulshan - Motijheel East Ave

    // 5. North Bengal Highway Loop (Rajshahi -> Bogura -> Rangpur)
    addRoadSegment(-245f, -95f, 210f, 8.5f, alongZ = true)
    addRoadSegment(-175f, -200f, 150f, 8.5f, alongZ = false)
    addRoadSegment(-88f, -275f, 178f, 8.5f, alongZ = false)
    addRoadSegment(-175f, -240f, 85f, 8.0f, alongZ = true)

    // 6. Sylhet Division Roads & Keane Bridge
    addRoadSegment(235f, -95f, 100f, 8.5f, alongZ = true)
    addRoadSegment(280f, -110f, 95f, 7.5f, alongZ = false)
    addRoadSegment(318f, -150f, 85f, 7.5f, alongZ = true)
    // Keane Bridge over Surma River (x = 235, z = -48..-14)
    mb.addRampZ(235f, 11.2f, -48f, 0.06f, -40f, 3.0f, 0.65f, roadColor)
    mb.addBox(235f, 2.75f, -31f, 11.8f, 0.6f, 18f, curbColor)
    mb.addBox(235f, 3.04f, -31f, 10.6f, 0.12f, 18f, roadColor)
    mb.addRampZ(235f, 11.2f, -22f, 3.0f, -14f, 0.06f, 0.65f, roadColor)
    // Iconic red-steel parabolic arch feel on Keane Bridge
    mb.addBox(229.6f, 4.8f, -31f, 0.5f, 3.6f, 16f, 0xFFB71C1C)
    mb.addBox(240.4f, 4.8f, -31f, 0.5f, 3.6f, 16f, 0xFFB71C1C)
    colliders.add(Aabb2D(228.5f, 229.9f, -45f, -17f, minY = 2.0f, maxY = 12f))
    colliders.add(Aabb2D(240.1f, 241.5f, -45f, -17f, minY = 2.0f, maxY = 12f))

    // 7. Chattogram, Bandarban & Cox's Bazar Marine Drive
    addRoadSegment(245f, 145f, 150f, 9.0f, alongZ = true)
    addRoadSegment(245f, 335f, 155f, 9.0f, alongZ = true)
    // Karnaphuli Bridge (x = 245, z = 218..260)
    mb.addRampZ(245f, 11.5f, 218f, 0.06f, 226f, 3.2f, 0.7f, roadColor)
    mb.addBox(245f, 2.9f, 239f, 12.2f, 0.65f, 26f, curbColor)
    mb.addBox(245f, 3.24f, 239f, 10.8f, 0.14f, 26f, roadColor)
    mb.addRampZ(245f, 11.5f, 252f, 3.2f, 260f, 0.06f, 0.7f, roadColor)
    colliders.add(Aabb2D(238.5f, 239.8f, 222f, 256f, minY = 2.0f, maxY = 12f))
    colliders.add(Aabb2D(250.2f, 251.5f, 222f, 256f, minY = 2.0f, maxY = 12f))

    // Chattogram -> Bandarban Hill Road (terrain-following segments!)
    var hx = 250f
    while (hx < 382f) {
      val nextHx = hx + 12f
      val y0 = getTerrainHeight(hx, 185f) + 0.06f
      val y1 = getTerrainHeight(nextHx, 185f) + 0.06f
      mb.addRampX(185f, 7.2f, hx, y0, nextHx, y1, 0.35f, roadColor)
      hx = nextHx
    }

    // Cox's Bazar Marine Drive along the beach
    addRoadSegment(275f, 445f, 190f, 8.5f, alongZ = true)
    addRoadSegment(260f, 355f, 40f, 8.5f, alongZ = false)

    // Street Lamps in Dhaka Central Spine
    if (extraDetail) {
      for (z in -110..120 step 25) {
        mb.addCylinder(6.2f, 2.7f, z.toFloat(), 0.14f, 0.18f, 5.4f, 6, 0xFF455A64)
        mb.addBox(5.5f, 5.3f, z.toFloat(), 1.4f, 0.16f, 0.22f, 0xFF455A64)
        lightsMb.addBox(5.0f, 5.2f, z.toFloat(), 0.6f, 0.2f, 0.35f, 0xFFFFE082)
      }
    }
  }

  private fun buildSangsadBhaban(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Huge Real-Scale National Parliament Complex at (0, -55)
    val cx = 0f
    val cz = -55f
    val concrete = 0xFFDCDAD5
    val darkRecess = 0xFF2D333B
    val redPlaza = 0xFFA85442

    // Crescent Lake & Chandrima Udyan Arch Bridge (north)
    waterMb.addBox(cx, -0.05f, cz - 29f, 88f, 0.22f, 16f, 0xFF2A7B88)
    mb.addBox(cx, 0.35f, cz - 29f, 9f, 0.6f, 18f, concrete) // North bridge walkway

    // Grand Red Brick South Plaza (walkable platform)
    mb.addBox(cx, 0.35f, cz + 29f, 56f, 0.7f, 14f, redPlaza)
    mb.addRampZ(cx, 16f, cz + 36f, 0.7f, cz + 40f, 0.05f, 0.5f, redPlaza)
    mb.addBox(cx, 0.8f, cz, 48f, 1.6f, 38f, concrete)

    // Iconic Massive Octagonal Core & Roof Crown
    mb.addCylinder(cx, 11.5f, cz, 14.5f, 14.5f, 22f, 8, concrete)
    mb.addCylinder(cx, 23.5f, cz, 12.2f, 13.8f, 2.8f, 8, 0xFFC5C2BC)

    // Surrounding 8 monumental geometric blocks with dark architectural cutouts
    val offsets = listOf(
      Pair(-18f, 0f), Pair(18f, 0f), Pair(0f, 18f), Pair(0f, -18f),
      Pair(-13.5f, -13.5f), Pair(13.5f, -13.5f), Pair(-13.5f, 13.5f), Pair(13.5f, 13.5f),
    )
    for ((ox, oz) in offsets) {
      mb.addBox(cx + ox, 9.5f, cz + oz, 10.5f, 18f, 10.5f, concrete)
      mb.addBox(cx + ox, 10.2f, cz + oz + (if (oz >= 0) 5.3f else -5.3f), 4.2f, 8.2f, 0.3f, darkRecess)
      mb.addBox(cx + ox + (if (ox >= 0) 5.3f else -5.3f), 10.2f, cz + oz, 0.3f, 8.2f, 4.2f, darkRecess)
    }
    // Night Uplights on South Plaza
    for (lx in listOf(-18f, -6f, 6f, 18f)) {
      lightsMb.addBox(cx + lx, 1.0f, cz + 23f, 2.0f, 0.3f, 0.5f, 0xFFFFF1A8)
    }

    colliders.add(Aabb2D(cx - 24f, cx + 24f, cz - 23f, cz + 22f))
  }

  private fun buildAhsanManzilAndSadarghat(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Grand Pink Palace at (-28, 118) facing Buriganga River
    val cx = -28f
    val cz = 114f
    val rosePink = 0xFFD86C70
    val whiteTrim = 0xFFF4F2EE
    val domeGrey = 0xFFCFD8DC

    // Expansive manicured palace lawn & raised marble plinth
    mb.addBox(cx, 0.25f, cz - 14f, 58f, 0.5f, 12f, 0xFF3E7A3E)
    mb.addBox(cx, 0.75f, cz, 56f, 1.5f, 20f, whiteTrim)
    // Two-story Monumental Pastel Pink Palace Body (52 units wide!)
    mb.addBox(cx, 5.8f, cz, 52f, 9.2f, 16f, rosePink)
    // Crisp White Horizontal Cornices & Roof Parapet
    mb.addBox(cx, 5.8f, cz, 52.8f, 0.55f, 16.6f, whiteTrim)
    mb.addBox(cx, 10.6f, cz, 53.2f, 0.7f, 16.8f, whiteTrim)

    // Front Colonnade Arched Pillars facing River (+Z) & North Garden (-Z)
    for (px in -22..22 step 4) {
      mb.addBox(cx + px, 5.8f, cz + 8.3f, 0.9f, 9.0f, 0.85f, whiteTrim)
      mb.addBox(cx + px, 5.8f, cz - 8.3f, 0.8f, 9.0f, 0.8f, whiteTrim)
    }
    // Iconic Central Pediment & Grand Stepped Lotus Dome
    mb.addBox(cx, 12.6f, cz, 14f, 3.6f, 12f, rosePink)
    mb.addCylinder(cx, 16.2f, cz, 5.6f, 6.0f, 4.2f, 10, whiteTrim)
    mb.addDome(cx, 18.2f, cz, 5.8f, 12, 6, domeGrey)
    mb.addCone(cx, 25.0f, cz, 0.6f, 3.0f, 6, 0xFFF4B400)

    // Ceremonial Front Grand Staircase toward Buriganga
    for (step in 0..5) {
      mb.addBox(cx, 0.35f + step * 0.55f, cz + 12.2f - step * 0.7f, 12f, 0.55f, 1.4f, whiteTrim)
    }
    lightsMb.addBox(cx, 11.4f, cz + 8.6f, 12f, 0.4f, 0.3f, 0xFFFFD54F)
    colliders.add(Aabb2D(cx - 27f, cx + 27f, cz - 9f, cz + 11.5f))

    // Sadarghat Boat Terminal Pier (-72, 134)
    mb.addBox(-72f, 0.45f, 133f, 18f, 0.9f, 7f, 0xFF90A4AE)
    mb.addBox(-72f, 3.0f, 133f, 16f, 0.35f, 6f, 0xFF008751)
    colliders.add(Aabb2D(-81f, -63f, 129.5f, 136.5f))
  }

  private fun buildLalbaghFort(mb: MeshBuilder, waterMb: MeshBuilder, colliders: MutableList<Aabb2D>) {
    // Huge Walled Mughal Fortress at (-84, 68) — open gates on East & South!
    val cx = -84f
    val cz = 68f
    val brickRed = 0xFFA44A3F
    val sandBeige = 0xFFE0C097
    val copperDome = 0xFF4DB6AC

    // North Wall (solid)
    mb.addBox(cx, 3.0f, cz - 26f, 54f, 6.0f, 2.2f, brickRed)
    colliders.add(Aabb2D(cx - 27f, cx + 27f, cz - 27.1f, cz - 24.9f))

    // West Wall (solid)
    mb.addBox(cx - 26f, 3.0f, cz, 2.2f, 6.0f, 54f, brickRed)
    colliders.add(Aabb2D(cx - 27.1f, cx - 24.9f, cz - 27f, cz + 27f))

    // East Wall (with wide 10-unit open gate at cz)
    mb.addBox(cx + 26f, 3.0f, cz - 16f, 2.2f, 6.0f, 22f, brickRed)
    mb.addBox(cx + 26f, 3.0f, cz + 16f, 2.2f, 6.0f, 22f, brickRed)
    mb.addBox(cx + 26f, 6.5f, cz, 2.6f, 1.8f, 11f, brickRed) // Archway overhead
    colliders.add(Aabb2D(cx + 24.9f, cx + 27.1f, cz - 27f, cz - 5f))
    colliders.add(Aabb2D(cx + 24.9f, cx + 27.1f, cz + 5f, cz + 27f))

    // South Grand Gatehouse (wide 12-unit open portal at cx)
    mb.addBox(cx - 16.5f, 3.5f, cz + 26f, 21f, 7.0f, 2.8f, brickRed)
    mb.addBox(cx + 16.5f, 3.5f, cz + 26f, 21f, 7.0f, 2.8f, brickRed)
    mb.addBox(cx, 7.2f, cz + 26f, 13f, 2.4f, 3.2f, brickRed) // Gate arch lintel
    colliders.add(Aabb2D(cx - 27f, cx - 6f, cz + 24.5f, cz + 27.5f))
    colliders.add(Aabb2D(cx + 6f, cx + 27f, cz + 24.5f, cz + 27.5f))

    // Pari Bibi's Tomb (Center Monument)
    mb.addBox(cx, 0.5f, cz, 16f, 1.0f, 16f, sandBeige)
    mb.addBox(cx, 3.4f, cz, 11.5f, 4.8f, 11.5f, sandBeige)
    mb.addDome(cx, 5.8f, cz, 3.8f, 10, 5, copperDome)
    colliders.add(Aabb2D(cx - 6.2f, cx + 6.2f, cz - 6.2f, cz + 6.2f))

    // Lalbagh Mosque (West inside courtyard)
    mb.addBox(cx - 15f, 2.6f, cz - 10f, 7f, 5.2f, 13f, 0xFFEDE7DC)
    for (dz in listOf(-4f, 0f, 4f)) {
      mb.addDome(cx - 15f, 5.2f, cz - 10f + dz, 1.9f, 8, 4, 0xFFF5F5F5)
    }
    colliders.add(Aabb2D(cx - 18.8f, cx - 11.2f, cz - 16.8f, cz - 3.2f))

    // Diwan-i-Aam (East-South inside courtyard)
    mb.addBox(cx + 14f, 2.4f, cz + 12f, 12f, 4.8f, 7f, brickRed)
    colliders.add(Aabb2D(cx + 8f, cx + 20f, cz + 8.5f, cz + 15.5f))

    // Reflecting Pool
    waterMb.addBox(cx + 12f, 0.1f, cz - 8f, 7f, 0.18f, 14f, 0xFF2A7B88)
  }

  private fun buildShaheedMinarAndCurzonHall(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Central Shaheed Minar (42, 52)
    val sx = 42f
    val sz = 52f
    val marbleWhite = 0xFFF8F9FA
    val crimsonSun = 0xFFD32F2F

    mb.addBox(sx, 0.4f, sz, 24f, 0.8f, 16f, 0xFFB71C1C)
    mb.addBox(sx, 1.0f, sz, 21f, 0.45f, 13f, marbleWhite)

    // Crimson Sun Disk behind columns
    mb.addBox(sx, 6.8f, sz - 2.6f, 7.2f, 7.2f, 0.45f, crimsonSun)
    mb.addBox(sx, 6.8f, sz - 2.6f, 8.6f, 4.6f, 0.42f, crimsonSun)
    mb.addBox(sx, 6.8f, sz - 2.6f, 4.6f, 8.6f, 0.42f, crimsonSun)

    // Five Iconic White Columns
    mb.addBox(sx, 6.8f, sz, 1.8f, 11.5f, 0.65f, marbleWhite)
    mb.addBox(sx, 12.8f, sz + 1.0f, 1.8f, 0.65f, 2.4f, marbleWhite)
    mb.addBox(sx - 3.3f, 5.4f, sz + 0.3f, 1.35f, 8.6f, 0.55f, marbleWhite)
    mb.addBox(sx + 3.3f, 5.4f, sz + 0.3f, 1.35f, 8.6f, 0.55f, marbleWhite)
    mb.addBox(sx - 6.3f, 4.1f, sz + 0.6f, 1.2f, 6.2f, 0.5f, marbleWhite)
    mb.addBox(sx + 6.3f, 4.1f, sz + 0.6f, 1.2f, 6.2f, 0.5f, marbleWhite)
    lightsMb.addBox(sx, 1.3f, sz + 4.2f, 14f, 0.25f, 0.35f, 0xFFFFF59D)
    colliders.add(Aabb2D(sx - 8f, sx + 8f, sz - 4f, sz + 3f))

    // Curzon Hall, University of Dhaka (84, 86) — Grand Mughal Red Complex just south of z=70 road
    val cx = 84f
    val cz = 86f
    val mughalRed = 0xFF8E2E2B
    mb.addBox(cx, 0.4f, cz - 10f, 46f, 0.8f, 8f, 0xFF3E7A3E) // Front DU lawn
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
    // Winding Lake (x in 44..120, z in -42..18)
    mb.addBox(82f, -0.45f, -12f, 76f, 0.2f, 60f, 0xFF1F6E7D)

    // Two Iconic Yellow-Gold Steel Arch Bridges with Ramps
    for (bz in listOf(-15f, 10f)) {
      mb.addRampX(bz, 6.0f, 40f, 0.05f, 48f, 2.4f, 0.55f, 0xFF37474F)
      mb.addBox(82f, 2.15f, bz, 68f, 0.55f, 6.2f, 0xFF37474F)
      mb.addBox(82f, 2.43f, bz, 68f, 0.12f, 5.4f, 0xFF2E3136)
      mb.addRampX(bz, 6.0f, 116f, 2.4f, 124f, 0.05f, 0.55f, 0xFF37474F)

      // Yellow Arch Ribs
      mb.addBox(82f, 6.5f, bz - 2.7f, 42f, 0.65f, 0.5f, 0xFFF4B400)
      mb.addBox(82f, 6.5f, bz + 2.7f, 42f, 0.65f, 0.5f, 0xFFF4B400)
      for (px in listOf(61f, 82f, 103f)) {
        mb.addBox(px, 4.4f, bz - 2.7f, 0.65f, 4.2f, 0.5f, 0xFFF4B400)
        mb.addBox(px, 4.4f, bz + 2.7f, 0.65f, 4.2f, 0.5f, 0xFFF4B400)
      }
      lightsMb.addBox(82f, 6.9f, bz - 2.7f, 36f, 0.25f, 0.25f, 0xFFFFD54F)
      lightsMb.addBox(82f, 6.9f, bz + 2.7f, 36f, 0.25f, 0.25f, 0xFFFFD54F)

      // Bridge guardrails so cars don't fall off into Hatirjheel
      colliders.add(Aabb2D(46f, 118f, bz - 3.6f, bz - 2.6f, minY = 1.6f, maxY = 12f))
      colliders.add(Aabb2D(46f, 118f, bz + 2.6f, bz + 3.6f, minY = 1.6f, maxY = 12f))
    }
  }

  private fun buildMetroLineAndStations(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    stationsOut: MutableList<Vec3>,
  ) {
    val trackX = -34f
    val deckY = 8.5f
    val concrete = 0xFFB8BDC4
    val emeraldGreen = 0xFF008751

    // Continuous Elevated Viaduct from Uttara (-142) to Motijheel (+108)
    mb.addBox(trackX, deckY, -17f, 5.4f, 1.0f, 252f, concrete)
    mb.addBox(trackX - 2.4f, deckY + 0.65f, -17f, 0.4f, 0.75f, 252f, 0xFF90A4AE)
    mb.addBox(trackX + 2.4f, deckY + 0.65f, -17f, 0.4f, 0.75f, 252f, 0xFF90A4AE)

    // Viaduct Piers with real ground colliders
    for (z in -135..100 step 18) {
      mb.addCylinder(trackX, deckY * 0.5f, z.toFloat(), 0.8f, 1.0f, deckY, 8, concrete)
      mb.addBox(trackX, deckY - 0.9f, z.toFloat(), 5.0f, 0.8f, 1.6f, concrete)
      colliders.add(Aabb2D(trackX - 1.1f, trackX + 1.1f, z - 1.1f, z + 1.1f))
    }

    // 4 Metro Stations: Uttara (-125), Mirpur-10 (-65), Farmgate (-5), Motijheel (95)
    val stationZs = listOf(-125f, -65f, -5f, 95f)
    for (sz in stationZs) {
      mb.addBox(trackX, deckY + 0.35f, sz, 10.5f, 0.9f, 16f, 0xFFECEFF1)
      mb.addBox(trackX, deckY + 4.0f, sz, 11.2f, 0.55f, 16.8f, emeraldGreen)
      mb.addBox(trackX - 4.8f, deckY + 2.1f, sz, 0.45f, 3.5f, 14f, concrete)
      mb.addBox(trackX + 4.8f, deckY + 2.1f, sz, 0.45f, 3.5f, 14f, concrete)
      // Access staircase structure on east side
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
    val cx = -82f
    val cz = -145f
    // Long Runway (110 units)
    mb.addBox(cx - 14f, 0.08f, cz, 18f, 0.14f, 110f, 0xFF23272D)
    for (zOff in -48..48 step 10) {
      mb.addBox(cx - 14f, 0.11f, cz + zOff, 0.8f, 0.16f, 4.5f, 0xFFFFFFFF)
    }
    // Terminal 3 Building (massive curved emerald-and-glass terminal)
    mb.addBox(cx + 16f, 4.5f, cz, 18f, 9.0f, 44f, 0xFFE3E8EE)
    mb.addBox(cx + 16f, 9.4f, cz, 20.5f, 0.8f, 46.5f, 0xFF008751)
    mb.addBox(cx + 6.8f, 4.8f, cz, 0.4f, 5.5f, 38f, 0xFF4FC3F7) // Glass front
    // ATC Control Tower
    mb.addCylinder(cx + 16f, 10.5f, cz - 28f, 2.0f, 2.6f, 21f, 8, 0xFFCFD8DC)
    mb.addCylinder(cx + 16f, 22.0f, cz - 28f, 4.0f, 3.0f, 3.0f, 8, 0xFF263238)
    lightsMb.addBox(cx - 22.5f, 0.25f, cz, 0.4f, 0.25f, 104f, 0xFF81D4FA)
    lightsMb.addBox(cx - 5.5f, 0.25f, cz, 0.4f, 0.25f, 104f, 0xFF81D4FA)
    lightsMb.addBox(cx + 16f, 23.6f, cz - 28f, 1.5f, 0.5f, 1.5f, 0xFFFF5252)

    colliders.add(Aabb2D(cx + 6.8f, cx + 25.2f, cz - 22.5f, cz + 22.5f))
    colliders.add(Aabb2D(cx + 13.4f, cx + 18.6f, cz - 30.6f, cz - 25.4f))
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

    // Mawa North Toll Plaza Canopy (z = 158)
    mb.addBox(0f, 5.6f, 158f, 18f, 0.9f, 5.5f, 0xFF008751)
    mb.addBox(-8.5f, 2.8f, 158f, 1.2f, 5.6f, 4.0f, 0xFFECEFF1)
    mb.addBox(8.5f, 2.8f, 158f, 1.2f, 5.6f, 4.0f, 0xFFECEFF1)
    lightsMb.addBox(0f, 5.1f, 158f, 14f, 0.25f, 3.5f, 0xFFFFE082)
    colliders.add(Aabb2D(-9.2f, -7.8f, 156f, 160f))
    colliders.add(Aabb2D(7.8f, 9.2f, 156f, 160f))

    // 1. North Mawa Sloped Approach Ramp (z = 165..215, y = 0.05 -> 8.5)
    mb.addRampZ(0f, 13.0f, 165f, 0.05f, 215f, 8.5f, 0.9f, roadColor)
    mb.addRampZ(-6.9f, 0.8f, 165f, 0.45f, 215f, 8.9f, 1.2f, pierColor)
    mb.addRampZ(6.9f, 0.8f, 165f, 0.45f, 215f, 8.9f, 1.2f, pierColor)
    for (z in 175..210 step 12) {
      val py = getTerrainHeight(0f, z.toFloat())
      mb.addCylinder(-4.0f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      mb.addCylinder(4.0f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      colliders.add(Aabb2D(-5.1f, -2.9f, z - 1.1f, z + 1.1f))
      colliders.add(Aabb2D(2.9f, 5.1f, z - 1.1f, z + 1.1f))
    }

    // 2. Main Double-Deck Steel Truss Span over Mighty Padma River (z = 215..365, y = 8.5)
    mb.addBox(0f, 8.0f, 290f, 14.2f, 1.0f, 150f, 0xFF37474F)
    mb.addBox(0f, 8.55f, 290f, 12.6f, 0.16f, 150f, roadColor)
    for (zs in 219..361 step 8) {
      mb.addBox(0f, 8.64f, zs.toFloat(), 0.32f, 0.08f, 3.5f, 0xFFFFFFFF)
    }

    // Monumental River Piers & Steel Warren Truss Spans
    for (z in 215..365 step 15) {
      val zf = z.toFloat()
      mb.addCylinder(-4.2f, 3.8f, zf, 1.3f, 1.6f, 8.8f, 8, pierColor)
      mb.addCylinder(4.2f, 3.8f, zf, 1.3f, 1.6f, 8.8f, 8, pierColor)
      // Pier colliders in water so boats steer around piers!
      colliders.add(Aabb2D(-5.8f, -2.6f, zf - 1.6f, zf + 1.6f, minY = -4f, maxY = 8.2f))
      colliders.add(Aabb2D(2.6f, 5.8f, zf - 1.6f, zf + 1.6f, minY = -4f, maxY = 8.2f))

      // Steel Truss Frame Pillars & Overhead Crossbeams
      mb.addBox(-6.6f, 11.4f, zf, 0.6f, 5.8f, 0.6f, steelTruss)
      mb.addBox(6.6f, 11.4f, zf, 0.6f, 5.8f, 0.6f, steelTruss)
      mb.addBox(0f, 14.3f, zf, 13.8f, 0.6f, 0.6f, trussTop)
      lightsMb.addBox(0f, 13.8f, zf, 1.8f, 0.25f, 0.35f, 0xFFFFE082)
    }
    // Top longitudinal steel chords
    mb.addBox(-6.6f, 14.3f, 290f, 0.6f, 0.6f, 150f, trussTop)
    mb.addBox(6.6f, 14.3f, 290f, 0.6f, 0.6f, 150f, trussTop)

    // 3. South Jajira Sloped Approach Ramp (z = 365..415, y = 8.5 -> 0.05)
    mb.addRampZ(0f, 13.0f, 365f, 8.5f, 415f, 0.05f, 0.9f, roadColor)
    mb.addRampZ(-6.9f, 0.8f, 365f, 8.9f, 415f, 0.45f, 1.2f, pierColor)
    mb.addRampZ(6.9f, 0.8f, 365f, 8.9f, 415f, 0.45f, 1.2f, pierColor)
    for (z in 372..408 step 12) {
      val py = getTerrainHeight(0f, z.toFloat())
      mb.addCylinder(-4.0f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      mb.addCylinder(4.0f, py * 0.5f, z.toFloat(), 0.9f, 1.1f, py, 8, pierColor)
      colliders.add(Aabb2D(-5.1f, -2.9f, z - 1.1f, z + 1.1f))
      colliders.add(Aabb2D(2.9f, 5.1f, z - 1.1f, z + 1.1f))
    }

    // Bridge side guardrail colliders:
    // Ground-touching approach ends (outside Padma River)
    colliders.add(Aabb2D(-7.8f, -6.4f, 165f, 214f))
    colliders.add(Aabb2D(6.4f, 7.8f, 165f, 214f))
    colliders.add(Aabb2D(-7.8f, -6.4f, 366f, 415f))
    colliders.add(Aabb2D(6.4f, 7.8f, 366f, 415f))
    // Elevated span guardrails over river (minY = 2.4f so boats pass freely beneath!)
    colliders.add(Aabb2D(-7.8f, -6.4f, 214f, 366f, minY = 2.4f, maxY = 16f))
    colliders.add(Aabb2D(6.4f, 7.8f, 214f, 366f, minY = 2.4f, maxY = 16f))
  }

  private fun buildKhulnaBagerhatSundarbans(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // 1. Bagerhat Shat Gambuj Mosque (-165, 455) — Grand Sultanate Complex
    val cx = -165f
    val cz = 455f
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
    waterMb.addBox(cx + 32f, -0.15f, cz, 18f, 0.2f, 24f, 0xFF1F6E7D)
    colliders.add(Aabb2D(cx - 19f, cx + 19f, cz - 12f, cz + 12f))

    // 2. Khulna City District (-90, 445)
    val khulnaBlocks = listOf(
      Triple(-105f, 422f, 12f),
      Triple(-82f, 422f, 15f),
      Triple(-62f, 426f, 10f),
      Triple(-112f, 468f, 13f),
      Triple(-78f, 470f, 16f),
      Triple(-45f, 466f, 11f),
    )
    for ((idx, b) in khulnaBlocks.withIndex()) {
      val col = if (idx % 2 == 0) 0xFFE8DFCA else 0xFFCBD9E6
      mb.addBox(b.first, b.third * 0.5f, b.second, 10f, b.third, 10f, col)
      mb.addCylinder(b.first + 2f, b.third + 0.8f, b.second - 2f, 0.8f, 0.8f, 1.6f, 6, 0xFF1E88E5)
      if (extraDetail) {
        lightsMb.addBox(b.first, b.third * 0.6f, b.second + 5.1f, 6f, 1.2f, 0.1f, 0xFFFFE57F)
      }
      colliders.add(Aabb2D(b.first - 5f, b.first + 5f, b.second - 5f, b.second + 5f))
    }

    // 3. Sundarbans Mangrove Forest & Watchtower (-145, 535)
    mb.addBox(-118f, 2.5f, 520f, 4.5f, 5.0f, 4.5f, 0xFF8D6E63)
    mb.addBox(-118f, 5.3f, 520f, 5.5f, 0.5f, 5.5f, 0xFF008751)
    colliders.add(Aabb2D(-120.5f, -115.5f, 517.5f, 522.5f))

    for (ix in -195..-95 step 13) {
      for (iz in 505..565 step 13) {
        if (ix in -126..-110 && iz in 512..528) continue
        val px = ix.toFloat() + ((iz * 3) % 5)
        val pz = iz.toFloat() + ((ix * 2) % 4)
        mb.addCylinder(px, 2.0f, pz, 0.32f, 0.48f, 4.0f, 6, 0xFF4E342E)
        mb.addDome(px, 3.6f, pz, 2.8f, 7, 3, 0xFF1B5E20)
        colliders.add(Aabb2D(px - 0.55f, px + 0.55f, pz - 0.55f, pz + 0.55f))
      }
    }
  }

  private fun buildNorthBengalCities(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // 1. Rajshahi City, Puthia Rajbari (-245, -25) & Mango Orchards
    val rx = -245f
    val rz = -25f
    mb.addBox(rx, 0.45f, rz, 44f, 0.9f, 22f, 0xFFE5DED0)
    mb.addBox(rx, 5.0f, rz, 38f, 8.4f, 15f, 0xFFF3EFE6)
    mb.addBox(rx, 9.5f, rz, 38.8f, 0.7f, 15.6f, 0xFFB74A3D)
    for (px in -15..15 step 5) {
      mb.addBox(rx + px, 5.0f, rz + 7.8f, 0.8f, 8.2f, 0.8f, 0xFFFFFFFF)
    }
    mb.addBox(rx, 11.2f, rz, 12f, 3.2f, 9f, 0xFFF3EFE6)
    lightsMb.addBox(rx, 9.0f, rz + 7.9f, 26f, 0.35f, 0.25f, 0xFFFFE082)
    colliders.add(Aabb2D(rx - 19.5f, rx + 19.5f, rz - 8.2f, rz + 8.2f))

    // Rajshahi Town Buildings
    for ((bx, bz, bh) in listOf(
      Triple(-220f, 8f, 11f), Triple(-202f, 8f, 14f),
      Triple(-268f, 12f, 10f), Triple(-224f, -44f, 13f),
    )) {
      mb.addBox(bx, bh * 0.5f, bz, 11f, bh, 10f, 0xFFE8DFCA)
      if (extraDetail) lightsMb.addBox(bx, bh * 0.6f, bz + 5.1f, 6f, 1.0f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(bx - 5.5f, bx + 5.5f, bz - 5f, bz + 5f))
    }

    // Rajshahi Mango Orchards
    for (mx in -275..-215 step 13) {
      mb.addCylinder(mx.toFloat(), 1.8f, rz - 32f, 0.3f, 0.42f, 3.6f, 6, 0xFF5D4037)
      mb.addDome(mx.toFloat(), 3.4f, rz - 32f, 2.7f, 7, 3, 0xFF2E7D32)
      mb.addBox(mx.toFloat() + 1.0f, 2.9f, rz - 30.2f, 0.5f, 0.5f, 0.5f, 0xFFFFC107)
      colliders.add(Aabb2D(mx - 0.5f, mx + 0.5f, rz - 32.5f, rz - 31.5f))
    }

    // 2. Bogura Mahasthangarh (-175, -200) — Walled Ancient Terracotta Citadel + Open Gate
    val bx = -175f
    val bz = -200f
    val ancientBrick = 0xFF9E4738
    mb.addBox(bx, 2.0f, bz - 20f, 44f, 4.0f, 2.8f, ancientBrick)
    colliders.add(Aabb2D(bx - 22f, bx + 22f, bz - 21.4f, bz - 18.6f))
    mb.addBox(bx - 20f, 2.0f, bz, 2.8f, 4.0f, 40f, ancientBrick)
    colliders.add(Aabb2D(bx - 21.4f, bx - 18.6f, bz - 20f, bz + 20f))
    mb.addBox(bx + 20f, 2.0f, bz, 2.8f, 4.0f, 40f, ancientBrick)
    colliders.add(Aabb2D(bx + 18.6f, bx + 21.4f, bz - 20f, bz + 20f))

    // Stupa mound inside
    mb.addBox(bx, 1.5f, bz, 16f, 3.0f, 16f, 0xFFB85C47)
    mb.addBox(bx, 3.8f, bz, 11f, 2.2f, 11f, ancientBrick)
    mb.addDome(bx, 4.9f, bz, 3.8f, 8, 4, 0xFFC76D52)
    colliders.add(Aabb2D(bx - 8.2f, bx + 8.2f, bz - 8.2f, bz + 8.2f))

    // Bogura Town Blocks
    for ((tx, tz, th) in listOf(Triple(-135f, -182f, 11f), Triple(-118f, -182f, 14f), Triple(-138f, -218f, 10f))) {
      mb.addBox(tx, th * 0.5f, tz, 10f, th, 10f, 0xFFD8C4B6)
      colliders.add(Aabb2D(tx - 5f, tx + 5f, tz - 5f, tz + 5f))
    }

    // 3. Rangpur Tajhat Palace (-45, -275) — Grand White Neoclassical Palace + Town
    val tx = -45f
    val tz = -275f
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

    for ((rx2, rz2, rh2) in listOf(Triple(-82f, -258f, 10f), Triple(-102f, -258f, 13f), Triple(-18f, -256f, 12f))) {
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
    // Ali Amjad's Clock Tower near Surma River (220, -48)
    mb.addBox(220f, 4.0f, -48f, 3.6f, 8.0f, 3.6f, 0xFFF5F5F5)
    mb.addCone(220f, 9.6f, -48f, 2.4f, 3.2f, 4, 0xFFD92B3A)
    lightsMb.addBox(220f, 6.2f, -46.1f, 1.4f, 1.4f, 0.2f, 0xFFFFF59D)
    colliders.add(Aabb2D(218f, 222f, -50f, -46f))

    // Sylhet City Buildings (210..260, -85..-52)
    for ((sx, sz, sh) in listOf(
      Triple(212f, -66f, 12f), Triple(252f, -64f, 14f),
      Triple(256f, -88f, 10f), Triple(216f, -92f, 13f),
    )) {
      mb.addBox(sx, sh * 0.5f, sz, 10f, sh, 9f, 0xFFE8DFCA)
      if (extraDetail) lightsMb.addBox(sx, sh * 0.6f, sz + 4.6f, 6f, 1.0f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(sx - 5f, sx + 5f, sz - 4.5f, sz + 4.5f))
    }

    // Terraced Sylhet Tea Garden Rows around (295, -110)
    for (row in 0..7) {
      val rz = -124f + row * 4.5f
      val ry = getTerrainHeight(295f, rz)
      mb.addBox(295f, ry + 0.5f, rz, 34f, 1.0f, 2.4f, if (row % 2 == 0) 0xFF558B2F else 0xFF689F38)
    }

    // Jaflong Stone River & Waterfall (325, -185)
    waterMb.addBox(325f, 0.2f, -185f, 24f, 0.3f, 26f, 0xFF26C6DA)
    waterMb.addBox(335f, 4.5f, -196f, 4.0f, 9.0f, 4.0f, 0xFF80DEEA)
  }

  private fun buildChattogramAndBandarban(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    // 1. Chattogram Seaport Quay & Containers (212, 195) west of x=245 highway
    val cx = 212f
    val cz = 195f
    mb.addBox(cx, 0.5f, cz, 46f, 1.0f, 32f, 0xFF90A4AE)
    val containerColors = longArrayOf(0xFFD92B3A, 0xFF008751, 0xFF1565C0, 0xFFF4B400)
    for (i in 0..7) {
      val ox = -15f + (i % 4) * 10f
      val oz = if (i < 4) -6f else 5f
      mb.addBox(cx + ox, 2.2f, cz + oz, 6.2f, 2.4f, 2.8f, containerColors[i % containerColors.size])
      mb.addBox(cx + ox, 4.6f, cz + oz, 6.2f, 2.4f, 2.8f, containerColors[(i + 1) % containerColors.size])
      colliders.add(Aabb2D(cx + ox - 3.2f, cx + ox + 3.2f, cz + oz - 1.5f, cz + oz + 1.5f))
    }

    // Towering Yellow Port Gantry Cranes with colliders
    for (gx in listOf(cx - 12f, cx, cx + 12f)) {
      mb.addBox(gx, 7.5f, cz + 13f, 1.2f, 14f, 1.2f, 0xFFF4B400)
      mb.addBox(gx, 14.2f, cz + 16.5f, 1.4f, 1.0f, 11.0f, 0xFFF4B400)
      lightsMb.addBox(gx, 14.9f, cz + 16.5f, 0.8f, 0.4f, 0.8f, 0xFFFFD54F)
      colliders.add(Aabb2D(gx - 0.8f, gx + 0.8f, cz + 12.2f, cz + 13.8f))
    }

    // Docked Cargo Ship in Karnaphuli River (196, 238)
    mb.addBox(196f, 1.2f, 238f, 24f, 2.4f, 7f, 0xFFB71C1C)
    mb.addBox(204f, 3.6f, 238f, 5f, 3.2f, 6f, 0xFFF5F5F5)
    colliders.add(Aabb2D(184f, 208f, 234.5f, 241.5f))

    // Chattogram Agrabad Commercial Towers (straddling east/west of x=245 cleanly)
    for ((tx, tz, th) in listOf(
      Triple(222f, 155f, 18f), Triple(264f, 150f, 22f),
      Triple(282f, 158f, 15f), Triple(268f, 205f, 14f),
    )) {
      mb.addBox(tx, th * 0.5f, tz, 11f, th, 11f, 0xFFCBD9E6)
      if (extraDetail) lightsMb.addBox(tx, th * 0.55f, tz + 5.6f, 7f, 1.4f, 0.1f, 0xFFFFE57F)
      colliders.add(Aabb2D(tx - 5.5f, tx + 5.5f, tz - 5.5f, tz + 5.5f))
    }

    // 2. Bandarban Nilgiri Viewpoint Resort atop Peak (385, 185)
    val peakY = getTerrainHeight(385f, 185f)
    mb.addBox(385f, peakY + 0.5f, 185f, 16f, 0.8f, 16f, 0xFF8D6E63)
    mb.addBox(385f, peakY + 4.2f, 185f, 11f, 0.5f, 11f, 0xFFD92B3A)
    for (ox in listOf(-4.5f, 4.5f)) {
      for (oz in listOf(-4.5f, 4.5f)) {
        mb.addCylinder(385f + ox, peakY + 2.4f, 185f + oz, 0.25f, 0.25f, 3.6f, 6, 0xFF5D4037)
        colliders.add(Aabb2D(385f + ox - 0.5f, 385f + ox + 0.5f, 185f + oz - 0.5f, 185f + oz + 0.5f))
      }
    }
    // Hill Waterfall Stream
    waterMb.addBox(362f, 4.5f, 212f, 3.5f, 8f, 14f, 0xFF4DD0E1)
  }

  private fun buildCoxsBazarAndSaintMartin(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Beachfront Resorts along Cox's Bazar Marine Drive (x = 258, z = 390..500)
    for ((idx, rz) in listOf(395f, 425f, 465f, 495f).withIndex()) {
      val h = if (idx % 2 == 0) 14f else 11f
      mb.addBox(258f, h * 0.5f, rz, 12f, h, 14f, 0xFFFFF8E1)
      mb.addBox(258f, h + 0.4f, rz, 13f, 0.6f, 15f, 0xFF008751)
      lightsMb.addBox(264.1f, h * 0.6f, rz, 0.2f, 1.5f, 8f, 0xFFFFE57F)
      colliders.add(Aabb2D(252f, 264f, rz - 7f, rz + 7f))
    }

    // Beach Umbrellas & Chairs along the Golden Sand (x = 305)
    for (z in 370..520 step 18) {
      val ux = 308f
      val uz = z.toFloat()
      mb.addCylinder(ux, 1.4f, uz, 0.1f, 0.1f, 2.8f, 6, 0xFFECEFF1)
      mb.addCone(ux, 2.9f, uz, 2.2f, 0.9f, 8, if (z % 36 == 0) 0xFFD32F2F else 0xFFF4B400)
      mb.addBox(ux - 1.8f, 0.4f, uz, 1.6f, 0.35f, 0.8f, 0xFFFFFFFF)
      colliders.add(Aabb2D(ux - 0.5f, ux + 0.5f, uz - 0.5f, uz + 0.5f))
    }

    // Beach Lifeguard Watchtower
    mb.addBox(294f, 3.0f, 445f, 4.0f, 6.0f, 4.0f, 0xFFFFB74D)
    mb.addBox(294f, 6.4f, 445f, 5.2f, 0.6f, 5.2f, 0xFFD32F2F)
    colliders.add(Aabb2D(292f, 296f, 443f, 447f))
    waterMb.addBox(334f, -0.3f, 445f, 5f, 0.15f, 190f, 0xFFE0F7FA)

    // Saint Martin's Coral Island (405, 545)
    val sx = 405f
    val sz = 545f
    waterMb.addCylinder(sx, -0.32f, sz, 34f, 34f, 0.18f, 14, 0xFF26C6DA)
    mb.addCylinder(sx, -0.05f, sz, 24f, 27f, 0.9f, 14, 0xFFE6D39A)
    for (angleIdx in 0..7) {
      val a = (angleIdx * PI / 4.0).toFloat()
      val px = sx + cos(a) * 14f
      val pz = sz + sin(a) * 14f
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
      // Farmgate & Kawran Bazar
      BldgSpec(22f, 6f, 12f, 18f, 11f, 3),
      BldgSpec(22f, 28f, 12f, 14f, 10f, 1),
      BldgSpec(24f, -34f, 13f, 20f, 12f, 0),
      BldgSpec(-56f, -38f, 12f, 15f, 11f, 2),
      BldgSpec(-56f, 12f, 11f, 13f, 12f, 4),
      BldgSpec(-56f, 36f, 11f, 16f, 10f, 0),
      BldgSpec(-18f, 38f, 10f, 11f, 9f, 5),
      // Gulshan & Banani Skyline
      BldgSpec(145f, -58f, 14f, 24f, 12f, 3),
      BldgSpec(145f, -32f, 13f, 19f, 12f, 0),
      BldgSpec(145f, 4f, 14f, 22f, 12f, 4),
      BldgSpec(102f, -58f, 12f, 16f, 10f, 1),
      // Mirpur & Uttara
      BldgSpec(-74f, -86f, 12f, 15f, 11f, 2),
      BldgSpec(-112f, -86f, 11f, 13f, 11f, 0),
      BldgSpec(-112f, -40f, 12f, 17f, 10f, 3),
      BldgSpec(24f, -108f, 13f, 18f, 11f, 1),
      BldgSpec(48f, -108f, 12f, 14f, 11f, 5),
      // Motijheel & Old Dhaka
      BldgSpec(112f, 92f, 13f, 21f, 12f, 3),
      BldgSpec(142f, 92f, 14f, 25f, 12f, 0),
      BldgSpec(20f, 96f, 11f, 15f, 10f, 2),
      BldgSpec(-64f, 106f, 10f, 12f, 10f, 4),
    )

    for (b in buildings) {
      val col = buildingColors[b.colorIdx % buildingColors.size]
      mb.addBox(b.x, b.h * 0.5f, b.z, b.w, b.h, b.d, col)
      mb.addBox(b.x, b.h + 0.3f, b.z, b.w + 0.4f, 0.6f, b.d + 0.4f, 0xFF90A4AE)
      // Dhaka Rooftop Water Tank
      val tankColor = if (b.colorIdx % 2 == 0) 0xFF1E88E5 else 0xFF212121
      mb.addCylinder(b.x + b.w * 0.22f, b.h + 1.5f, b.z - b.d * 0.2f, 1.0f, 1.0f, 1.8f, 8, tankColor)

      if (extraDetail) {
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

  private fun buildBuyableProperties(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    for (prop in BanglaWorldCatalog.properties) {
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
  ) {
    val tongLocations = listOf(
      Vec3(9.5f, 0f, -8f),
      Vec3(32f, 0f, 56f),
      Vec3(-16f, 0f, 102f),
      Vec3(38f, 0f, -19f),
      Vec3(-232f, 0f, -6f),
      Vec3(228f, 0f, -58f),
      Vec3(-152f, 0f, 440f),
      Vec3(236f, 0f, 176f),
      Vec3(270f, 0f, 415f),
    )
    for (loc in tongLocations) {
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
      Vec3(-11f, 0f, -32f),
      Vec3(11f, 0f, 84f),
      Vec3(-236f, 0f, -45f),
      Vec3(-158f, 0f, -182f),
      Vec3(224f, 0f, -82f),
      Vec3(-76f, 0f, 432f),
      Vec3(234f, 0f, 282f),
      Vec3(266f, 0f, 382f),
    )
    for (p in pumpLocations) {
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
  ) {
    val treeSpots = listOf(
      Pair(-16f, -10f), Pair(16f, -38f), Pair(14f, -72f), Pair(-18f, 22f),
      Pair(28f, 32f), Pair(58f, 44f), Pair(-48f, 52f), Pair(-14f, 84f),
      Pair(66f, 80f), Pair(36f, -44f), Pair(-68f, -24f), Pair(18f, 108f),
      Pair(-205f, -32f), Pair(-160f, -165f), Pair(-20f, -248f),
      Pair(208f, -50f), Pair(-130f, 440f), Pair(225f, 175f),
    )
    for ((idx, spot) in treeSpots.withIndex()) {
      val (tx, tz) = spot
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
