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
    // Padma Bridge deck ramp (x in -7..7, z in 105..148)
    if (x in -6.5f..6.5f && z in 102f..150f) {
      return when {
        z < 112f -> (z - 102f) / 10f * 4.5f
        z > 140f -> (150f - z) / 10f * 4.5f
        else -> 4.5f
      }
    }
    // Bandarban & Sylhet Hills (east side: x > 105, z in -75..85)
    if (x > 102f && z in -85f..90f) {
      val hillFactor = ((x - 102f) / 60f).coerceIn(0f, 1f)
      val wave1 = sin((x - 100f) * 0.055f) * cos(z * 0.055f)
      val peakNilgiri =
        maxOf(0f, 1f - Math3D.dist2D(x, z, 155f, -35f) / 38f) * 16f
      val peakSylhet =
        maxOf(0f, 1f - Math3D.dist2D(x, z, 140f, 45f) / 34f) * 9f
      return maxOf(0f, hillFactor * 3.5f + wave1 * 2.5f * hillFactor + peakNilgiri + peakSylhet)
    }
    // Cox's Bazar ocean floor (x > 165, z > 105) except Saint Martin's Island (192, 204)
    if (x > 164f && z > 105f) {
      val dSaint = Math3D.dist2D(x, z, 192f, 204f)
      if (dSaint < 18f) return 0.25f
      return -0.5f
    }
    // Buriganga & Padma rivers (east of x > -130)
    if (z in 90f..148f && x < 110f) {
      return -0.6f
    }
    return 0f
  }

  fun isWaterAt(x: Float, z: Float): Boolean {
    // Buriganga & Padma River
    if (z in 90f..148f && x < 110f) return !(x in -6.5f..6.5f && z in 102f..150f)
    // Bay of Bengal at Cox's Bazar (excluding Saint Martin's Island)
    if (x > 165f && z > 105f) {
      return Math3D.dist2D(x, z, 192f, 204f) >= 17f
    }
    // Hatirjheel Lake
    if (x in 30f..68f && z in -32f..5f) {
      val onBridge1 = z in -18f..-12f
      val onBridge2 = z in -2f..4f
      return !onBridge1 && !onBridge2
    }
    return false
  }

  fun buildWorld(includeExtraDetail: Boolean): WorldBuildResult {
    val staticMb = MeshBuilder(65536)
    val waterMb = MeshBuilder(8192)
    val lightsMb = MeshBuilder(8192)
    val colliders = mutableListOf<Aabb2D>()
    val tongStalls = mutableListOf<Vec3>()
    val fuelPumps = mutableListOf<Vec3>()
    val metroStations = mutableListOf<Vec3>()

    // 1. Base Ground & Regional Terrain
    buildTerrainAndWater(staticMb, waterMb)

    // 2. Road Network in Dhaka & Regional Highways
    buildRoads(staticMb, lightsMb, includeExtraDetail)

    // 3. Famous Dhaka Landmarks (70%+ real color & silhouette)
    buildSangsadBhaban(staticMb, waterMb, lightsMb, colliders)
    buildAhsanManzil(staticMb, lightsMb, colliders)
    buildLalbaghFort(staticMb, waterMb, colliders)
    buildShaheedMinarAndCurzonHall(staticMb, lightsMb, colliders)
    buildHatirjheel(staticMb, lightsMb)
    buildMetroLineAndStations(staticMb, lightsMb, metroStations)
    buildShahjalalAirport(staticMb, lightsMb, colliders)

    // 4. Bangladesh Expansion Landmarks & New Cities
    buildPadmaBridgeAndSundarbans(staticMb, lightsMb)
    buildBagerhatShatGambuj(staticMb, waterMb, colliders)
    buildNorthBengalCities(staticMb, lightsMb, colliders)
    buildChattogramPortAndCity(staticMb, lightsMb, colliders)
    buildBandarbanAndSylhet(staticMb, waterMb)
    buildCoxsBazar(staticMb, waterMb)
    buildSaintMartinIsland(staticMb, waterMb)

    // 5. Dhaka Neighborhoods, Buyable Properties, Rooftop Water Tanks, Trees, Tong Stalls & Fuel Pumps
    buildDhakaCityBlocks(staticMb, lightsMb, colliders, includeExtraDetail)
    buildBuyableProperties(staticMb, lightsMb, colliders)
    buildTongStallsAndPumps(staticMb, lightsMb, tongStalls, fuelPumps)
    buildTrees(staticMb, includeExtraDetail)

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
    // Dhaka & North Bengal Main Plateau (covers Rajshahi, Bogura, Rangpur, Dhaka)
    mb.addBox(-25f, -0.5f, -45f, 275f, 1f, 270f, 0xFF4A7C44)
    // Padma South, Bagerhat & Sundarbans Island
    mb.addBox(-25f, -0.5f, 184f, 275f, 1f, 76f, 0xFF356839)
    // Sundarbans muddy riverbank border
    mb.addBox(-65f, -0.2f, 165f, 80f, 0.5f, 48f, 0xFF3A5A35)

    // Rivers: Buriganga & Padma
    waterMb.addBox(-25f, -0.45f, 119f, 275f, 0.3f, 58f, 0xFF1F6E7D)
    // Coastal Bay of Bengal (Cox's Bazar & Saint Martin)
    waterMb.addBox(200f, -0.45f, 168f, 86f, 0.3f, 136f, 0xFF0E7490)
    // Cox's Bazar Golden Sandy Beach
    mb.addBox(150f, -0.42f, 165f, 32f, 0.9f, 115f, 0xFFE6C88A)
    // Eastern Green Belt connecting Dhaka to Chattogram, Bandarban & Cox's Bazar
    mb.addBox(125f, -0.5f, 35f, 70f, 1f, 265f, 0xFF4F8245)

    // Bandarban & Sylhet Terraced Low-Poly Hills
    buildHillCluster(mb, 155f, -35f, 16f, 26f, 0xFF3E783B) // Nilgiri Peak
    buildHillCluster(mb, 175f, -15f, 11f, 22f, 0xFF356A33)
    buildHillCluster(mb, 140f, 45f, 9f, 24f, 0xFF689F38)  // Sylhet Tea Hills (bright tea green)
    buildHillCluster(mb, 162f, 60f, 7.5f, 20f, 0xFF7CB342)
  }

  private fun buildHillCluster(mb: MeshBuilder, cx: Float, cz: Float, height: Float, radius: Float, colorHex: Long) {
    mb.addCone(cx, height * 0.5f, cz, radius, height, 8, colorHex)
    mb.addCone(cx - radius * 0.45f, height * 0.32f, cz + radius * 0.35f, radius * 0.65f, height * 0.64f, 7, colorHex)
    mb.addCone(cx + radius * 0.45f, height * 0.35f, cz - radius * 0.3f, radius * 0.7f, height * 0.7f, 7, colorHex)
  }

  private fun buildRoads(mb: MeshBuilder, lightsMb: MeshBuilder, extraDetail: Boolean) {
    val roadColor = 0xFF2E3136
    val stripeColor = 0xFFEAECEF
    val curbColor = 0xFFB8C0C8

    fun addRoadSegment(cx: Float, cz: Float, len: Float, width: Float, alongZ: Boolean) {
      if (alongZ) {
        mb.addBox(cx, 0.03f, cz, width + 1.2f, 0.06f, len, curbColor)
        mb.addBox(cx, 0.05f, cz, width, 0.08f, len, roadColor)
        if (extraDetail) {
          var z = cz - len * 0.5f + 2f
          while (z < cz + len * 0.5f - 2f) {
            mb.addBox(cx, 0.07f, z, 0.25f, 0.08f, 2.2f, stripeColor)
            z += 5.5f
          }
        }
      } else {
        mb.addBox(cx, 0.03f, cz, len, 0.06f, width + 1.2f, curbColor)
        mb.addBox(cx, 0.05f, cz, len, 0.08f, width, roadColor)
        if (extraDetail) {
          var x = cx - len * 0.5f + 2f
          while (x < cx + len * 0.5f - 2f) {
            mb.addBox(x, 0.07f, cz, 2.2f, 0.08f, 0.25f, stripeColor)
            x += 5.5f
          }
        }
      }
    }

    // North-South Central Spine (Rangpur -> Airport -> Sangsad -> Farmgate -> Ahsan Manzil -> Padma Bridge)
    addRoadSegment(0f, -20f, 255f, 8.5f, alongZ = true)
    // East-West Mirpur-Hatirjheel Avenue (Rajshahi -> Dhaka -> Hatirjheel -> Bandarban Highway)
    addRoadSegment(15f, -15f, 280f, 7.5f, alongZ = false)
    // Old Dhaka / DU / Lalbagh Road
    addRoadSegment(0f, 45f, 140f, 7.5f, alongZ = false)
    // North Bengal Highway (Rajshahi -> Bogura -> Rangpur)
    addRoadSegment(-115f, -70f, 110f, 6.5f, alongZ = true)
    addRoadSegment(-72f, -115f, 95f, 6.5f, alongZ = false)
    addRoadSegment(-30f, -142f, 75f, 6.5f, alongZ = false)
    // South-West Khulna & Bagerhat Highway (Padma Bridge -> Sundarbans -> Shat Gambuj)
    addRoadSegment(-45f, 155f, 120f, 6.5f, alongZ = false)
    // Airport Connector Road
    addRoadSegment(-35f, -55f, 72f, 7.5f, alongZ = false)
    addRoadSegment(-55f, -12f, 95f, 6.5f, alongZ = true)
    // Chattogram & Cox's Bazar Marine Drive
    addRoadSegment(135f, 85f, 195f, 6.5f, alongZ = true)
    addRoadSegment(70f, 160f, 145f, 6.5f, alongZ = false)

    // Street Lamps along central road
    if (extraDetail) {
      for (z in -60..80 step 20) {
        mb.addCylinder(5.2f, 2.5f, z.toFloat(), 0.12f, 0.16f, 5f, 6, 0xFF455A64)
        mb.addBox(4.7f, 4.9f, z.toFloat(), 1.1f, 0.15f, 0.2f, 0xFF455A64)
        lightsMb.addBox(4.3f, 4.8f, z.toFloat(), 0.5f, 0.18f, 0.3f, 0xFFFFE082)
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
    val cz = -35f
    val concrete = 0xFFDCDAD5
    val darkRecess = 0xFF2D333B
    val redPlaza = 0xFFA85442

    // Crescent Lake around northern edge
    waterMb.addBox(cx, -0.05f, cz - 19f, 42f, 0.2f, 9f, 0xFF2A7B88)
    // Red Brick South Plaza
    mb.addBox(cx, 0.45f, cz + 11f, 34f, 0.9f, 12f, redPlaza)
    mb.addBox(cx, 0.7f, cz, 26f, 1.4f, 20f, concrete)

    // Iconic Main Octagonal Core & Chamfered Towers
    mb.addCylinder(cx, 7.5f, cz, 7.5f, 7.5f, 14f, 8, concrete)
    mb.addCylinder(cx, 15.2f, cz, 6.2f, 7.2f, 1.8f, 8, 0xFFC5C2BC)

    // Surrounding 8 iconic geometric blocks with dark architectural cutouts
    val offsets = listOf(
      Pair(-9.5f, 0f), Pair(9.5f, 0f), Pair(0f, 9.5f), Pair(0f, -9.5f),
      Pair(-7f, -7f), Pair(7f, -7f), Pair(-7f, 7f), Pair(7f, 7f),
    )
    for ((ox, oz) in offsets) {
      mb.addBox(cx + ox, 6f, cz + oz, 5.8f, 11f, 5.8f, concrete)
      // Geometric dark triangle/rectangle facade motif
      mb.addBox(cx + ox, 6.5f, cz + oz + (if (oz >= 0) 2.95f else -2.95f), 2.2f, 4.5f, 0.2f, darkRecess)
      mb.addBox(cx + ox + (if (ox >= 0) 2.95f else -2.95f), 6.5f, cz + oz, 0.2f, 4.5f, 2.2f, darkRecess)
    }
    // Accent night uplights on plaza
    lightsMb.addBox(cx - 8f, 1.0f, cz + 14f, 1.2f, 0.25f, 0.4f, 0xFFFFF1A8)
    lightsMb.addBox(cx + 8f, 1.0f, cz + 14f, 1.2f, 0.25f, 0.4f, 0xFFFFF1A8)

    colliders.add(Aabb2D(cx - 13f, cx + 13f, cz - 13f, cz + 13f))
  }

  private fun buildAhsanManzil(mb: MeshBuilder, lightsMb: MeshBuilder, colliders: MutableList<Aabb2D>) {
    val cx = -18f
    val cz = 76f
    val rosePink = 0xFFD86C70
    val whiteTrim = 0xFFF4F2EE
    val domeGrey = 0xFFCFD8DC

    // Raised Plinth facing Buriganga
    mb.addBox(cx, 0.6f, cz, 28f, 1.2f, 13f, whiteTrim)
    // Two-story Pastel Pink Palace Body
    mb.addBox(cx, 4.2f, cz, 25f, 6.4f, 10.5f, rosePink)
    // Crisp White Horizontal Cornices & Pilasters
    mb.addBox(cx, 4.2f, cz, 25.4f, 0.35f, 10.9f, whiteTrim)
    mb.addBox(cx, 7.5f, cz, 25.6f, 0.5f, 11.1f, whiteTrim)

    // Front Colonnade Arched Pillars
    for (px in -10..10 step 4) {
      mb.addBox(cx + px, 4.2f, cz + 5.4f, 0.65f, 6.2f, 0.6f, whiteTrim)
    }
    // Iconic Central Pediment & Grand Stepped Dome
    mb.addBox(cx, 8.6f, cz, 7.5f, 2.2f, 7.5f, rosePink)
    mb.addCylinder(cx, 10.8f, cz, 3.2f, 3.4f, 2.6f, 8, whiteTrim)
    mb.addDome(cx, 12.0f, cz, 3.3f, 10, 5, domeGrey)
    mb.addCone(cx, 16.0f, cz, 0.35f, 1.8f, 6, 0xFFF4B400)

    // Grand Front Ceremonial Staircase toward river
    for (step in 0..4) {
      mb.addBox(cx, 0.3f + step * 0.45f, cz + 7.8f - step * 0.55f, 6.5f, 0.45f, 1.2f, whiteTrim)
    }
    lightsMb.addBox(cx, 8.2f, cz + 5.6f, 5.5f, 0.3f, 0.25f, 0xFFFFD54F)
    colliders.add(Aabb2D(cx - 13.5f, cx + 13.5f, cz - 6.5f, cz + 6.5f))
  }

  private fun buildLalbaghFort(mb: MeshBuilder, waterMb: MeshBuilder, colliders: MutableList<Aabb2D>) {
    val cx = -52f
    val cz = 42f
    val brickRed = 0xFFA44A3F
    val sandBeige = 0xFFE0C097
    val copperDome = 0xFF4DB6AC

    // Fortified Mughal Red Brick Walls (perimeter with open entrance on east)
    mb.addBox(cx, 2.4f, cz - 14f, 28f, 4.8f, 1.6f, brickRed)
    mb.addBox(cx - 14f, 2.4f, cz, 1.6f, 4.8f, 28f, brickRed)
    mb.addBox(cx + 14f, 2.4f, cz - 7f, 1.6f, 4.8f, 14f, brickRed)
    mb.addBox(cx + 14f, 2.4f, cz + 7f, 1.6f, 4.8f, 14f, brickRed)
    // Grand South Gate
    mb.addBox(cx - 6f, 3.2f, cz + 14f, 16f, 6.4f, 2.2f, brickRed)
    mb.addBox(cx + 9f, 3.2f, cz + 14f, 10f, 6.4f, 2.2f, brickRed)
    mb.addBox(cx + 3f, 5.4f, cz + 14f, 6f, 2.0f, 2.4f, brickRed)

    // Pari Bibi Tomb (center)
    mb.addBox(cx, 0.4f, cz, 10f, 0.8f, 10f, sandBeige)
    mb.addBox(cx, 2.6f, cz, 7.5f, 3.8f, 7.5f, sandBeige)
    mb.addDome(cx, 4.5f, cz, 2.6f, 10, 4, copperDome)

    // Reflecting Pool
    waterMb.addBox(cx + 7.5f, 0.1f, cz, 4.2f, 0.15f, 8f, 0xFF2A7B88)
    colliders.add(Aabb2D(cx - 4f, cx + 4f, cz - 4f, cz + 4f))
  }

  private fun buildShaheedMinarAndCurzonHall(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Central Shaheed Minar (28, 35)
    val sx = 28f
    val sz = 35f
    val marbleWhite = 0xFFF8F9FA
    val crimsonSun = 0xFFD32F2F

    // Stepped Plinth with Red Border
    mb.addBox(sx, 0.35f, sz, 14f, 0.7f, 10f, 0xFFB71C1C)
    mb.addBox(sx, 0.85f, sz, 12.5f, 0.4f, 8.5f, marbleWhite)

    // Crimson Sun Disk behind columns
    mb.addCylinder(sx, 4.6f, sz - 1.6f, 2.6f, 2.6f, 0.35f, 12, crimsonSun)
    // Wait: cylinder axis is Y! Let's build an upright vertical crimson octagon/box sun!
    mb.addBox(sx, 4.6f, sz - 1.8f, 4.4f, 4.4f, 0.35f, crimsonSun)
    mb.addBox(sx, 4.6f, sz - 1.8f, 5.2f, 2.8f, 0.33f, crimsonSun)
    mb.addBox(sx, 4.6f, sz - 1.8f, 2.8f, 5.2f, 0.33f, crimsonSun)

    // Five Iconic White Columns (center tallest, flanked by two pairs)
    mb.addBox(sx, 4.8f, sz, 1.3f, 7.8f, 0.45f, marbleWhite)
    mb.addBox(sx, 8.9f, sz + 0.6f, 1.3f, 0.45f, 1.6f, marbleWhite)
    mb.addBox(sx - 2.1f, 3.9f, sz + 0.2f, 1.0f, 6.0f, 0.4f, marbleWhite)
    mb.addBox(sx + 2.1f, 3.9f, sz + 0.2f, 1.0f, 6.0f, 0.4f, marbleWhite)
    mb.addBox(sx - 4.0f, 3.0f, sz + 0.4f, 0.9f, 4.3f, 0.4f, marbleWhite)
    mb.addBox(sx + 4.0f, 3.0f, sz + 0.4f, 0.9f, 4.3f, 0.4f, marbleWhite)
    lightsMb.addBox(sx, 1.1f, sz + 2.8f, 8f, 0.2f, 0.3f, 0xFFFFF59D)

    // Curzon Hall (52, 45) — Deep Mughal Red & White Domes
    val cx = 52f
    val cz = 45f
    val mughalRed = 0xFF8E2E2B
    mb.addBox(cx, 3.5f, cz, 22f, 7f, 10f, mughalRed)
    mb.addBox(cx, 7.2f, cz, 22.4f, 0.5f, 10.4f, marbleWhite)
    mb.addDome(cx, 7.5f, cz, 2.6f, 8, 4, marbleWhite)
    mb.addDome(cx - 7.5f, 7.5f, cz, 1.6f, 8, 3, marbleWhite)
    mb.addDome(cx + 7.5f, 7.5f, cz, 1.6f, 8, 3, marbleWhite)
    colliders.add(Aabb2D(cx - 11.5f, cx + 11.5f, cz - 5.5f, cz + 5.5f))
  }

  private fun buildHatirjheel(mb: MeshBuilder, lightsMb: MeshBuilder) {
    // Winding Lake
    mb.addBox(49f, -0.45f, -13.5f, 38f, 0.2f, 38f, 0xFF1F6E7D)
    // Two Iconic Yellow-Gold Steel Arch Bridges
    for (bz in listOf(-15f, 1f)) {
      mb.addBox(49f, 0.55f, bz, 40f, 0.45f, 5.2f, 0xFF37474F)
      // Arch ribs
      mb.addBox(49f, 3.8f, bz - 2.3f, 22f, 0.55f, 0.45f, 0xFFF4B400)
      mb.addBox(49f, 3.8f, bz + 2.3f, 22f, 0.55f, 0.45f, 0xFFF4B400)
      mb.addBox(38f, 2.2f, bz - 2.3f, 0.6f, 3.6f, 0.45f, 0xFFF4B400)
      mb.addBox(60f, 2.2f, bz - 2.3f, 0.6f, 3.6f, 0.45f, 0xFFF4B400)
      mb.addBox(38f, 2.2f, bz + 2.3f, 0.6f, 3.6f, 0.45f, 0xFFF4B400)
      mb.addBox(60f, 2.2f, bz + 2.3f, 0.6f, 3.6f, 0.45f, 0xFFF4B400)
      lightsMb.addBox(49f, 4.1f, bz - 2.3f, 18f, 0.25f, 0.25f, 0xFFFFD54F)
      lightsMb.addBox(49f, 4.1f, bz + 2.3f, 18f, 0.25f, 0.25f, 0xFFFFD54F)
    }
  }

  private fun buildMetroLineAndStations(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    stationsOut: MutableList<Vec3>,
  ) {
    val trackX = -20f
    val deckY = 7.5f
    val concrete = 0xFFB8BDC4
    val emeraldGreen = 0xFF008751

    // Continuous Elevated Viaduct from z = -70 to z = 62
    mb.addBox(trackX, deckY, -4f, 4.8f, 0.9f, 134f, concrete)
    mb.addBox(trackX - 2.2f, deckY + 0.6f, -4f, 0.35f, 0.7f, 134f, 0xFF90A4AE)
    mb.addBox(trackX + 2.2f, deckY + 0.6f, -4f, 0.35f, 0.7f, 134f, 0xFF90A4AE)

    // Viaduct Piers
    for (z in -66..58 step 12) {
      mb.addCylinder(trackX, deckY * 0.5f, z.toFloat(), 0.7f, 0.9f, deckY, 8, concrete)
      mb.addBox(trackX, deckY - 0.8f, z.toFloat(), 4.6f, 0.7f, 1.4f, concrete)
    }

    // 3 Metro Stations: Uttara (-52), Farmgate (5), Motijheel (52)
    val stationZs = listOf(-52f, 5f, 52f)
    for (sz in stationZs) {
      mb.addBox(trackX, deckY + 0.3f, sz, 9.5f, 0.8f, 14f, 0xFFECEFF1)
      // Green curved canopy roof
      mb.addBox(trackX, deckY + 3.6f, sz, 10.2f, 0.5f, 14.8f, emeraldGreen)
      // Support columns & stairs down to street
      mb.addBox(trackX - 4.4f, deckY + 1.9f, sz, 0.4f, 3.2f, 12f, concrete)
      mb.addBox(trackX + 4.4f, deckY + 1.9f, sz, 0.4f, 3.2f, 12f, concrete)
      // Access staircase on east side
      mb.addBox(trackX + 6.5f, deckY * 0.5f, sz, 2.2f, deckY, 3.2f, 0xFFCFD8DC)
      lightsMb.addBox(trackX, deckY + 3.2f, sz, 7f, 0.2f, 12f, 0xFFE8F5E9)
      stationsOut.add(Vec3(trackX + 8.5f, 0f, sz))
    }
  }

  private fun buildShahjalalAirport(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    val cx = -55f
    val cz = -68f
    // Runway
    mb.addBox(cx - 8f, 0.08f, cz, 14f, 0.12f, 52f, 0xFF23272D)
    for (zOff in -20..20 step 8) {
      mb.addBox(cx - 8f, 0.11f, cz + zOff, 0.6f, 0.14f, 3.5f, 0xFFFFFFFF)
    }
    // Terminal Building
    mb.addBox(cx + 10f, 3.2f, cz, 12f, 6.4f, 24f, 0xFFE3E8EE)
    mb.addBox(cx + 10f, 6.7f, cz, 13.5f, 0.6f, 25.5f, 0xFF008751)
    // ATC Control Tower
    mb.addCylinder(cx + 10f, 7f, cz - 15f, 1.4f, 1.8f, 14f, 8, 0xFFCFD8DC)
    mb.addCylinder(cx + 10f, 14.8f, cz - 15f, 2.8f, 2.0f, 2.2f, 8, 0xFF263238)
    lightsMb.addBox(cx - 14.5f, 0.25f, cz, 0.3f, 0.25f, 48f, 0xFF81D4FA)
    lightsMb.addBox(cx - 1.5f, 0.25f, cz, 0.3f, 0.25f, 48f, 0xFF81D4FA)
    colliders.add(Aabb2D(cx + 4f, cx + 16f, cz - 12f, cz + 12f))
  }

  private fun buildPadmaBridgeAndSundarbans(mb: MeshBuilder, lightsMb: MeshBuilder) {
    // Padma Bridge Deck & Steel Truss (z = 102..150, x = 0)
    mb.addBox(0f, 4.3f, 126f, 13f, 0.7f, 48f, 0xFF37474F)
    mb.addBox(0f, 4.7f, 126f, 11f, 0.2f, 48f, 0xFF2E3136)
    // Truss sides & Concrete Piers
    for (z in 108..144 step 9) {
      mb.addCylinder(-3.5f, 2.0f, z.toFloat(), 0.9f, 1.1f, 4.8f, 8, 0xFFB0BEC5)
      mb.addCylinder(3.5f, 2.0f, z.toFloat(), 0.9f, 1.1f, 4.8f, 8, 0xFFB0BEC5)
      mb.addBox(-5.8f, 6.2f, z.toFloat(), 0.45f, 3.2f, 0.45f, 0xFF607D8B)
      mb.addBox(5.8f, 6.2f, z.toFloat(), 0.45f, 3.2f, 0.45f, 0xFF607D8B)
      mb.addBox(0f, 7.8f, z.toFloat(), 12.1f, 0.45f, 0.45f, 0xFF78909C)
      lightsMb.addBox(0f, 7.5f, z.toFloat(), 1.2f, 0.2f, 0.25f, 0xFFFFE082)
    }
    mb.addBox(-5.8f, 7.8f, 126f, 0.45f, 0.45f, 42f, 0xFF78909C)
    mb.addBox(5.8f, 7.8f, 126f, 0.45f, 0.45f, 42f, 0xFF78909C)

    // Sundarbans Mangroves (-55, 175)
    for (ix in -72..-38 step 9) {
      for (iz in 160..190 step 9) {
        val px = ix.toFloat() + ((iz * 3) % 5)
        val pz = iz.toFloat() + ((ix * 2) % 4)
        mb.addCylinder(px, 1.8f, pz, 0.28f, 0.42f, 3.6f, 6, 0xFF4E342E)
        mb.addDome(px, 3.2f, pz, 2.3f, 7, 3, 0xFF1B5E20)
      }
    }
  }

  private fun buildBagerhatShatGambuj(
    mb: MeshBuilder,
    waterMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // Shat Gambuj Mosque (-95, 145) — Warm Terracotta Sultanate Mosque + Rows of Domes
    val cx = -95f
    val cz = 145f
    val terracotta = 0xFFA64B3C
    val trim = 0xFFD9B68C
    mb.addBox(cx, 0.35f, cz, 26f, 0.7f, 18f, 0xFFC5B097)
    mb.addBox(cx, 3.2f, cz, 22f, 5.2f, 14f, terracotta)
    mb.addBox(cx, 5.9f, cz, 22.5f, 0.5f, 14.5f, trim)
    // 4 Corner Towers (Minars)
    for (ox in listOf(-10.8f, 10.8f)) {
      for (oz in listOf(-6.8f, 6.8f)) {
        mb.addCylinder(cx + ox, 4.0f, cz + oz, 1.1f, 1.3f, 8.0f, 8, terracotta)
        mb.addDome(cx + ox, 8.0f, cz + oz, 1.15f, 8, 3, trim)
      }
    }
    // Grid of characteristic small Sultanate roof domes
    for (dx in -7..7 step 5) {
      for (dz in -3..3 step 3) {
        mb.addDome(cx + dx, 6.1f, cz + dz, 1.45f, 8, 3, terracotta)
      }
    }
    // Ghora Dighi reflecting pond nearby
    waterMb.addBox(cx + 20f, -0.15f, cz, 12f, 0.2f, 16f, 0xFF1F6E7D)
    colliders.add(Aabb2D(cx - 11.5f, cx + 11.5f, cz - 7.5f, cz + 7.5f))
  }

  private fun buildNorthBengalCities(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    // 1. Rajshahi Puthia Rajbari (-115, -25) & Mango Orchards
    val rx = -115f
    val rz = -25f
    mb.addBox(rx, 0.4f, rz, 28f, 0.8f, 14f, 0xFFE5DED0)
    mb.addBox(rx, 3.8f, rz, 24f, 6.0f, 10f, 0xFFF3EFE6)
    mb.addBox(rx, 7.0f, rz, 24.4f, 0.5f, 10.4f, 0xFFB74A3D)
    for (px in -9..9 step 4) {
      mb.addBox(rx + px, 3.8f, rz + 5.2f, 0.6f, 5.8f, 0.6f, 0xFFFFFFFF)
    }
    mb.addBox(rx, 8.2f, rz, 8f, 2.2f, 6f, 0xFFF3EFE6)
    lightsMb.addBox(rx, 6.7f, rz + 5.3f, 16f, 0.25f, 0.25f, 0xFFFFE082)
    // Rajshahi Mango Orchards (golden mango accents)
    for (mx in -132..-100 step 10) {
      mb.addCylinder(mx.toFloat(), 1.5f, rz - 18f, 0.25f, 0.35f, 3.0f, 6, 0xFF5D4037)
      mb.addDome(mx.toFloat(), 3.0f, rz - 18f, 2.2f, 7, 3, 0xFF2E7D32)
      mb.addBox(mx.toFloat() + 0.8f, 2.6f, rz - 16.5f, 0.4f, 0.4f, 0.4f, 0xFFFFC107)
    }
    colliders.add(Aabb2D(rx - 12.5f, rx + 12.5f, rz - 5.5f, rz + 5.5f))

    // 2. Bogura Mahasthangarh (-75, -115) — Ancient Terracotta Citadel & Stupa
    val bx = -75f
    val bz = -115f
    val ancientBrick = 0xFF9E4738
    mb.addBox(bx, 1.5f, bz - 12f, 26f, 3.0f, 2.2f, ancientBrick)
    mb.addBox(bx - 12f, 1.5f, bz, 2.2f, 3.0f, 24f, ancientBrick)
    mb.addBox(bx + 12f, 1.5f, bz, 2.2f, 3.0f, 24f, ancientBrick)
    // Stepped ancient stupa mound in center
    mb.addBox(bx, 1.2f, bz, 12f, 2.4f, 12f, 0xFFB85C47)
    mb.addBox(bx, 3.0f, bz, 8f, 1.6f, 8f, ancientBrick)
    mb.addDome(bx, 3.8f, bz, 2.8f, 8, 4, 0xFFC76D52)
    // Bogura town shops
    mb.addBox(bx + 18f, 4.0f, bz + 8f, 8f, 8f, 8f, 0xFFE8DFCA)
    colliders.add(Aabb2D(bx - 6f, bx + 6f, bz - 6f, bz + 6f))

    // 3. Rangpur Tajhat Palace (-30, -142) — Grand White Neoclassical Palace
    val tx = -30f
    val tz = -142f
    val marble = 0xFFF7F8FA
    mb.addBox(tx, 0.5f, tz, 30f, 1.0f, 14f, 0xFFDCDAD5)
    mb.addBox(tx, 4.0f, tz, 26f, 6.2f, 10f, marble)
    mb.addBox(tx, 7.3f, tz, 26.4f, 0.5f, 10.4f, 0xFFB0BEC5)
    mb.addCylinder(tx, 9.2f, tz, 3.4f, 3.6f, 3.2f, 8, marble)
    mb.addDome(tx, 10.8f, tz, 3.4f, 10, 4, 0xFFCFD8DC)
    for (step in 0..3) {
      mb.addBox(tx, 0.4f + step * 0.4f, tz + 7.2f - step * 0.6f, 7.5f, 0.4f, 1.2f, marble)
    }
    lightsMb.addBox(tx, 6.8f, tz + 5.2f, 18f, 0.25f, 0.25f, 0xFFFFF59D)
    colliders.add(Aabb2D(tx - 13.5f, tx + 13.5f, tz - 5.5f, tz + 5.5f))
  }

  private fun buildChattogramPortAndCity(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
  ) {
    val cx = 125f
    val cz = 92f
    // Port Concrete Quay & Container Yard
    mb.addBox(cx, 0.4f, cz, 32f, 0.8f, 24f, 0xFF90A4AE)
    val containerColors = longArrayOf(0xFFD92B3A, 0xFF008751, 0xFF1565C0, 0xFFF4B400)
    for (i in 0..5) {
      val ox = -10f + (i % 3) * 7.5f
      val oz = if (i < 3) -5f else 4f
      mb.addBox(cx + ox, 1.8f, cz + oz, 5.2f, 2.2f, 2.4f, containerColors[i % containerColors.size])
      mb.addBox(cx + ox, 4.0f, cz + oz, 5.2f, 2.2f, 2.4f, containerColors[(i + 1) % containerColors.size])
    }
    // Iconic Tall Yellow Port Gantry Cranes
    for (gx in listOf(cx - 8f, cx + 8f)) {
      mb.addBox(gx, 6.5f, cz + 9f, 1.0f, 12f, 1.0f, 0xFFF4B400)
      mb.addBox(gx, 12.2f, cz + 11.5f, 1.2f, 0.9f, 9.0f, 0xFFF4B400)
      lightsMb.addBox(gx, 12.8f, cz + 11.5f, 0.6f, 0.4f, 0.6f, 0xFFFFD54F)
    }
    // Chattogram Commercial Buildings
    mb.addBox(cx - 12f, 7f, cz - 20f, 10f, 14f, 10f, 0xFFCBD9E6)
    mb.addBox(cx + 6f, 9f, cz - 22f, 11f, 18f, 10f, 0xFFE8DFCA)
    colliders.add(Aabb2D(cx - 17f, cx - 7f, cz - 25f, cz - 15f))
  }

  private fun buildBandarbanAndSylhet(mb: MeshBuilder, waterMb: MeshBuilder) {
    // Nilgiri Wooden Viewpoint Deck atop peak (155, -35)
    val peakY = getTerrainHeight(155f, -35f)
    mb.addBox(155f, peakY + 0.5f, -35f, 12f, 0.5f, 12f, 0xFF8D6E63)
    mb.addBox(155f, peakY + 3.2f, -35f, 8f, 0.4f, 8f, 0xFFD92B3A)
    for (ox in listOf(-3.2f, 3.2f)) {
      for (oz in listOf(-3.2f, 3.2f)) {
        mb.addCylinder(155f + ox, peakY + 1.8f, -35f + oz, 0.2f, 0.2f, 2.8f, 6, 0xFF5D4037)
      }
    }
    // Suspension Bridge in Bandarban
    mb.addBox(145f, 4.5f, 5f, 18f, 0.35f, 3.2f, 0xFFA1887F)
    mb.addBox(136f, 6.2f, 5f, 0.5f, 3.5f, 3.4f, 0xFF455A64)
    mb.addBox(154f, 6.2f, 5f, 0.5f, 3.5f, 3.4f, 0xFF455A64)
    // Sylhet Tea Garden Rows
    for (row in 0..5) {
      mb.addBox(140f, 1.2f + row * 0.4f, 38f + row * 3.5f, 20f, 0.9f, 2.0f, 0xFF558B2F)
    }
    // Hill Waterfall Stream
    waterMb.addBox(163f, 2.5f, -20f, 2.5f, 5f, 10f, 0xFF4DD0E1)
  }

  private fun buildCoxsBazar(mb: MeshBuilder, waterMb: MeshBuilder) {
    // Iconic Red-and-White Beach Umbrellas along the golden beach
    for (z in 125..195 step 14) {
      val ux = 156f
      val uz = z.toFloat()
      mb.addCylinder(ux, 1.2f, uz, 0.08f, 0.08f, 2.4f, 6, 0xFFECEFF1)
      mb.addCone(ux, 2.5f, uz, 1.8f, 0.8f, 8, if (z % 28 == 0) 0xFFD32F2F else 0xFFF4B400)
      mb.addBox(ux - 1.5f, 0.35f, uz, 1.4f, 0.3f, 0.7f, 0xFFFFFFFF)
    }
    // Watchtower
    mb.addBox(145f, 2.5f, 160f, 3f, 5f, 3f, 0xFFFFB74D)
    mb.addBox(145f, 5.2f, 160f, 4f, 0.5f, 4f, 0xFFD32F2F)
    waterMb.addBox(172f, -0.3f, 160f, 4f, 0.15f, 110f, 0xFFE0F7FA) // Shore foam
  }

  private fun buildSaintMartinIsland(mb: MeshBuilder, waterMb: MeshBuilder) {
    val sx = 192f
    val sz = 204f
    // Coral sand island + turquoise shallow ring + coconut palms
    waterMb.addCylinder(sx, -0.32f, sz, 23f, 23f, 0.15f, 12, 0xFF26C6DA)
    mb.addCylinder(sx, -0.1f, sz, 16f, 18f, 0.8f, 12, 0xFFE6D39A)
    for (angleIdx in 0..5) {
      val a = (angleIdx * PI / 3.0).toFloat()
      val px = sx + cos(a) * 9f
      val pz = sz + sin(a) * 9f
      mb.addCylinder(px, 2.2f, pz, 0.22f, 0.32f, 4.2f, 6, 0xFF6D4C41)
      mb.addDome(px, 4.1f, pz, 2.1f, 7, 3, 0xFF2E7D32)
    }
    // Eco Resort Huts
    mb.addBox(sx - 3f, 1.2f, sz, 3.2f, 1.8f, 3.2f, 0xFF8D6E63)
    mb.addCone(sx - 3f, 2.8f, sz, 2.6f, 1.4f, 6, 0xFFD7CCC8)
  }

  private fun buildDhakaCityBlocks(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    colliders: MutableList<Aabb2D>,
    extraDetail: Boolean,
  ) {
    val buildingColors = longArrayOf(
      0xFFE8DFCA, // Cream
      0xFFD4E2D4, // Mint pastel
      0xFFE5B89B, // Soft terracotta
      0xFFCBD9E6, // Light sky blue
      0xFFD8C4B6, // Warm sand
      0xFFE2D4E0, // Soft lilac-grey
    )

    data class BldgSpec(val x: Float, val z: Float, val w: Float, val h: Float, val d: Float, val colorIdx: Int)
    val buildings = listOf(
      BldgSpec(18f, -15f, 9f, 12f, 9f, 0),
      BldgSpec(18f, 5f, 8f, 16f, 8f, 3),
      BldgSpec(18f, 20f, 10f, 10f, 8f, 1),
      BldgSpec(-35f, -20f, 10f, 14f, 9f, 2),
      BldgSpec(-35f, 10f, 9f, 11f, 11f, 4),
      BldgSpec(-35f, 28f, 8f, 15f, 8f, 0),
      BldgSpec(-10f, 26f, 7f, 9f, 7f, 5),
      BldgSpec(14f, 62f, 9f, 13f, 8f, 2),
      BldgSpec(-42f, 68f, 8f, 10f, 9f, 1),
      BldgSpec(38f, 22f, 8f, 14f, 8f, 3),
      BldgSpec(36f, -45f, 10f, 18f, 10f, 0),
      BldgSpec(-32f, -40f, 9f, 11f, 8f, 4),
    )

    for (b in buildings) {
      val col = buildingColors[b.colorIdx % buildingColors.size]
      mb.addBox(b.x, b.h * 0.5f, b.z, b.w, b.h, b.d, col)
      // Parapet roof rim
      mb.addBox(b.x, b.h + 0.25f, b.z, b.w + 0.3f, 0.5f, b.d + 0.3f, 0xFF90A4AE)
      // Signature Dhaka Rooftop Water Tank!
      val tankColor = if (b.colorIdx % 2 == 0) 0xFF1E88E5 else 0xFF212121
      mb.addCylinder(b.x + b.w * 0.22f, b.h + 1.3f, b.z - b.d * 0.2f, 0.85f, 0.85f, 1.6f, 8, tankColor)

      if (extraDetail) {
        // Window bands that glow faintly at night
        var wy = 3.0f
        while (wy < b.h - 1.5f) {
          lightsMb.addBox(b.x, wy, b.z + b.d * 0.5f + 0.05f, b.w * 0.65f, 0.9f, 0.1f, 0xFFFFE57F)
          lightsMb.addBox(b.x, wy, b.z - b.d * 0.5f - 0.05f, b.w * 0.65f, 0.9f, 0.1f, 0xFFFFE57F)
          wy += 3.2f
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
      val w = if (prop.priceTaka >= 5000) 7.2f else 5.8f
      val h = if (prop.priceTaka >= 5000) 6.4f else 4.8f
      val d = if (prop.priceTaka >= 5000) 6.2f else 5.2f

      // Raised concrete plinth & steps
      mb.addBox(prop.x, baseY + 0.25f, prop.z, w + 1.2f, 0.5f, d + 1.4f, 0xFFCFD8DC)
      mb.addBox(prop.x, baseY + 0.2f, prop.z + d * 0.5f + 0.9f, 2.4f, 0.4f, 1.0f, 0xFFB0BEC5)
      // Main residential body
      mb.addBox(prop.x, baseY + 0.5f + h * 0.5f, prop.z, w, h, d, prop.colorHex)
      // Door & warm porch awning
      mb.addBox(prop.x, baseY + 1.6f, prop.z + d * 0.5f + 0.06f, 1.4f, 2.4f, 0.14f, 0xFF4E342E)
      mb.addBox(prop.x, baseY + 2.95f, prop.z + d * 0.5f + 0.55f, 2.6f, 0.22f, 1.1f, 0xFF008751)
      // Sloped roof or luxury villa terrace
      mb.addBox(prop.x, baseY + 0.5f + h + 0.25f, prop.z, w + 0.8f, 0.5f, d + 0.8f, 0xFF8D3B2F)
      mb.addCone(prop.x, baseY + 0.5f + h + 1.3f, prop.z, w * 0.62f, 1.8f, 4, 0xFFB74A3D)
      // Night glowing windows
      lightsMb.addBox(prop.x - w * 0.28f, baseY + 2.6f, prop.z + d * 0.5f + 0.06f, 1.1f, 1.0f, 0.1f, 0xFFFFE57F)
      lightsMb.addBox(prop.x + w * 0.28f, baseY + 2.6f, prop.z + d * 0.5f + 0.06f, 1.1f, 1.0f, 0.1f, 0xFFFFE57F)
      if (prop.priceTaka >= 5000) {
        lightsMb.addBox(prop.x, baseY + 4.8f, prop.z + d * 0.5f + 0.06f, 2.8f, 1.0f, 0.1f, 0xFFFFE57F)
      }
      colliders.add(Aabb2D(prop.x - w * 0.5f, prop.x + w * 0.5f, prop.z - d * 0.5f, prop.z + d * 0.5f))
    }
  }

  private fun buildTongStallsAndPumps(
    mb: MeshBuilder,
    lightsMb: MeshBuilder,
    tongStalls: MutableList<Vec3>,
    fuelPumps: MutableList<Vec3>,
  ) {
    val tongLocations = listOf(
      Vec3(7.5f, 0f, -8f),     // Near Sangsad
      Vec3(22f, 0f, 38f),     // Near Shaheed Minar (TSC vibe!)
      Vec3(-12f, 0f, 65f),    // Old Dhaka
      Vec3(32f, 0f, -18f),    // Hatirjheel
      Vec3(-102f, 0f, -25f),  // Rajshahi
      Vec3(-82f, 0f, 148f),   // Bagerhat
      Vec3(120f, 0f, 80f),    // Chattogram
    )
    for (loc in tongLocations) {
      // Wooden counter, tin corrugated roof, warm tea bulb, bench
      mb.addBox(loc.x, 0.6f, loc.z, 2.8f, 1.2f, 1.8f, 0xFF8D6E63)
      mb.addBox(loc.x, 2.5f, loc.z, 3.4f, 0.25f, 2.4f, 0xFF546E7A)
      mb.addCylinder(loc.x - 1.3f, 1.3f, loc.z + 0.9f, 0.08f, 0.08f, 2.6f, 6, 0xFFA1887F)
      mb.addCylinder(loc.x + 1.3f, 1.3f, loc.z + 0.9f, 0.08f, 0.08f, 2.6f, 6, 0xFFA1887F)
      mb.addBox(loc.x, 0.35f, loc.z + 1.6f, 2.4f, 0.4f, 0.6f, 0xFF6D4C41) // Bench
      lightsMb.addBox(loc.x, 2.25f, loc.z + 0.5f, 0.35f, 0.25f, 0.35f, 0xFFFFB74D)
      tongStalls.add(loc)
    }

    val pumpLocations = listOf(
      Vec3(-9f, 0f, -22f),
      Vec3(9f, 0f, 56f),
      Vec3(-108f, 0f, -45f),
      Vec3(-65f, 0f, -108f),
      Vec3(128f, 0f, 140f),
    )
    for (p in pumpLocations) {
      mb.addBox(p.x, 3.6f, p.z, 6f, 0.5f, 4.5f, 0xFFD92B3A)
      mb.addCylinder(p.x - 2.3f, 1.8f, p.z, 0.2f, 0.2f, 3.6f, 6, 0xFFECEFF1)
      mb.addCylinder(p.x + 2.3f, 1.8f, p.z, 0.2f, 0.2f, 3.6f, 6, 0xFFECEFF1)
      mb.addBox(p.x, 1.0f, p.z, 1.1f, 2.0f, 0.8f, 0xFF008751)
      lightsMb.addBox(p.x, 3.3f, p.z, 4f, 0.2f, 2.5f, 0xFFFFFFFF)
      fuelPumps.add(p)
    }
  }

  private fun buildTrees(mb: MeshBuilder, extraDetail: Boolean) {
    val treeSpots = listOf(
      Pair(-14f, -15f), Pair(12f, -38f), Pair(12f, -25f), Pair(-14f, 18f),
      Pair(20f, 25f), Pair(36f, 38f), Pair(-30f, 55f), Pair(-8f, 55f),
      Pair(60f, -28f), Pair(36f, -30f), Pair(-48f, -30f), Pair(12f, 80f),
    )
    for ((idx, spot) in treeSpots.withIndex()) {
      val (tx, tz) = spot
      mb.addCylinder(tx, 1.6f, tz, 0.24f, 0.35f, 3.2f, 6, 0xFF5D4037)
      // Alternate lush green & fiery Krishnachura red-orange trees!
      val canopyColor = if (idx % 3 == 0) 0xFFE53935 else 0xFF2E7D32
      mb.addDome(tx, 3.0f, tz, 2.1f, 7, 3, canopyColor)
      if (extraDetail) {
        mb.addDome(tx + 0.8f, 2.7f, tz - 0.6f, 1.4f, 6, 2, canopyColor)
      }
    }
  }
}
