package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BanglaWorldCatalog
import com.example.game.CustomCityPackData
import com.example.game.GraphicsQuality
import com.example.game.MissionDefinition
import com.example.game.OutfitType
import com.example.game.VehicleType
import com.example.game.WeatherMode
import com.example.game.WorldZone
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class ParkedVehicle(
  val type: VehicleType,
  val pos: Vec3,
  var yawRad: Float,
  var speed: Float = 0f,
)

data class AiTrafficAgent(
  val type: VehicleType,
  val pos: Vec3,
  var yawRad: Float,
  val minCoord: Float,
  val maxCoord: Float,
  var dir: Float,
  val speed: Float,
  val alongZ: Boolean = true,
)

data class NpcPedestrian(
  val pos: Vec3,
  var yawRad: Float,
  val startX: Float,
  val startZ: Float,
  val endX: Float,
  val endZ: Float,
  var forward: Boolean,
  val walkSpeed: Float,
  var walkCycle: Float,
  val shirtColor: Long,
  val pantsColor: Long,
)

data class WorldCollectible(
  val id: Int,
  val x: Float,
  val z: Float,
  val isGem: Boolean,
  var respawnTimer: Float = 0f,
)

data class EngineTelemetry(
  val playerX: Float,
  val playerY: Float,
  val playerZ: Float,
  val playerYawRad: Float,
  val speedKmh: Int,
  val currentVehicle: VehicleType?,
  val nearbyVehicle: VehicleType?,
  val nearTongStall: Boolean,
  val nearFuelPump: Boolean,
  val nearMetroStation: Boolean,
  val ridingMetro: Boolean,
  val currentZone: WorldZone,
  val nearestLandmarkName: String?,
  val nearestLandmarkId: String?,
  val timeOfDayHours: Float,
  val staminaDelta: Float,
  val fuelDelta: Float,
  val collectedCoins: Int,
  val collectedGems: Int,
  val missionEvent: MissionProgressEvent?,
  val zoneBlockedEvent: WorldZone?,
  val zoneNotDownloadedEvent: WorldZone? = null,
  val waypointReachedEvent: Boolean = false,
  val trafficHitEvent: Boolean = false,
)

enum class MissionProgressEvent {
  PICKED_UP,
  COMPLETED,
}

sealed class EngineCommand {
  data class TeleportTo(val x: Float, val z: Float) : EngineCommand()
  data class SpawnVehicle(val type: VehicleType) : EngineCommand()
  data object ToggleEnterExitVehicle : EngineCommand()
  data object JumpOrAscend : EngineCommand()
  data object DescendAircraft : EngineCommand()
  data class SetQuality(val quality: GraphicsQuality) : EngineCommand()
  data class UpdateMapPacks(
    val installedZones: Set<WorldZone>,
    val customPacks: List<CustomCityPackData>,
  ) : EngineCommand()
}

class BanglaWorldRenderer(
  private val onTelemetry: (EngineTelemetry) -> Unit,
) : GLSurfaceView.Renderer {

  private companion object {
    const val WORLD_MIN_X = BanglaWorldCatalog.WORLD_MIN_X
    const val WORLD_MAX_X = BanglaWorldCatalog.WORLD_MAX_X
    const val WORLD_MIN_Z = BanglaWorldCatalog.WORLD_MIN_Z
    const val WORLD_MAX_Z = BanglaWorldCatalog.WORLD_MAX_Z
    const val METRO_TRACK_X = -46f
    const val METRO_DECK_Y = 9.0f
    val METRO_STATIONS = listOf(-180f, -95f, 25f, 118f)
  }

  private lateinit var shader: ShaderProgram
  private var worldBuild: WorldBuildResult? = null
  private var vehicleMeshes: Map<VehicleType, VehicleMeshSet> = emptyMap()
  private var playerMeshes: PlayerMeshSet? = null
  private var metroTrainMesh: GpuMesh? = null
  private var beaconMesh: GpuMesh? = null
  private var rainDropMesh: GpuMesh? = null
  private var coinMesh: GpuMesh? = null
  private var gemMesh: GpuMesh? = null
  private var propertyMarkerMesh: GpuMesh? = null

  private val projMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)
  private val modelMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)

  @Volatile var joyX: Float = 0f
  @Volatile var joyY: Float = 0f
  @Volatile var throttleInput: Float = 0f
  @Volatile var ascendInput: Float = 0f
  @Volatile var nitroBoostActive: Boolean = false
  @Volatile var vehicleSpeedLevel: Int = 1
  @Volatile var camYawOffset: Float = PI.toFloat()
  @Volatile var camPitch: Float = 0.34f
  @Volatile var timeOfDayHours: Float = 9.5f
  @Volatile var autoDayNight: Boolean = true
  @Volatile var weatherMode: WeatherMode = WeatherMode.CLEAR
  @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
  @Volatile var equippedOutfit: OutfitType = OutfitType.CASUAL
  @Volatile var unlockedZones: Set<WorldZone> = setOf(WorldZone.DHAKA)
  @Volatile var installedZones: Set<WorldZone> = setOf(WorldZone.DHAKA)
  @Volatile var customPacks: List<CustomCityPackData> = emptyList()
  @Volatile var ownedProperties: Set<String> = emptySet()
  @Volatile var activeMission: MissionDefinition? = null
  @Volatile var missionPickedUp: Boolean = false
  @Volatile var gpsWaypointX: Float? = null
  @Volatile var gpsWaypointZ: Float? = null
  @Volatile var stamina: Float = 100f
  @Volatile var fuel: Float = 100f

  val commandQueue = ConcurrentLinkedQueue<EngineCommand>()

  // Player state (GL Thread)
  private val playerPos = Vec3(0f, 0f, 16f)
  private var playerVelY = 0f
  private var playerYaw = PI.toFloat()
  private var walkCycle = 0f
  private var currentVehicleIdx: Int? = null
  private var ridingMetro = false
  private var rotorAngle = 0f

  // MRT-6 Metro State (-180 Uttara .. +118 Motijheel)
  private var metroZ = -95f
  private var metroDir = 1f
  private var metroPauseTimer = 2.0f

  private val camPos = Vec3(0f, 4.4f, 23f)

  // Vehicles distributed cleanly along roads across all Bangladesh divisions
  private val baseWorldVehicles = listOf(
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-4.0f, 0f, 10f), 0.1f),
    ParkedVehicle(VehicleType.BICYCLE, Vec3(4.0f, 0f, 14f), -0.3f),
    ParkedVehicle(VehicleType.CNG, Vec3(-4.0f, 0f, -8f), 0f),
    ParkedVehicle(VehicleType.CAR, Vec3(4.0f, 0f, -20f), 3.14f),
    ParkedVehicle(VehicleType.BUS, Vec3(-4.0f, 0f, 68f), 0f),
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(58f, 0f, 82f), 1.2f),
    ParkedVehicle(VehicleType.BICYCLE, Vec3(54f, 0f, -16f), -1.5f),
    ParkedVehicle(VehicleType.CNG, Vec3(-156f, 0f, 34f), 1.57f),          // Mirpur Stadium gate
    ParkedVehicle(VehicleType.CAR, Vec3(178f, 0f, 80f), -1.57f),          // Motijheel Shapla Chattar
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-108f, 0f, 138f), 0.2f),     // New Market
    ParkedVehicle(VehicleType.BOAT, Vec3(-95f, -0.25f, 226f), 1.57f),    // Sadarghat Buriganga
    ParkedVehicle(VehicleType.BOAT, Vec3(-55f, -0.25f, 460f), 2.9f),     // Mighty Padma
    ParkedVehicle(VehicleType.BOAT, Vec3(690f, -0.25f, 880f), 1.2f),     // Cox's Bazar shore
    ParkedVehicle(VehicleType.BOAT, Vec3(105f, -0.25f, 1120f), 0.5f),    // Kuakata sea
    ParkedVehicle(VehicleType.HELICOPTER, Vec3(-172f, 0f, -210f), 0.3f), // Airport apron
    ParkedVehicle(VehicleType.PLANE, Vec3(-211f, 0f, -265f), 0.0f),      // Airport runway
    // Regional City Vehicles
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-456f, 0f, -26f), 1.4f),    // Rajshahi
    ParkedVehicle(VehicleType.BICYCLE, Vec3(-335f, 0f, -316f), 0.4f),    // Bogura
    ParkedVehicle(VehicleType.CAR, Vec3(-115f, 0f, -572f), 1.57f),       // Rangpur
    ParkedVehicle(VehicleType.CNG, Vec3(-12f, 0f, -370f), -1.57f),       // Mymensingh
    ParkedVehicle(VehicleType.CNG, Vec3(436f, 0f, -106f), 0.0f),         // Sylhet
    ParkedVehicle(VehicleType.CNG, Vec3(312f, 0f, 155f), 0.0f),          // Cumilla
    ParkedVehicle(VehicleType.CAR, Vec3(456f, 0f, 325f), 1.57f),         // Chattogram
    ParkedVehicle(VehicleType.CAR, Vec3(-4f, 0f, 260f), 0.0f),           // Mawa Padma Bridge entrance
    ParkedVehicle(VehicleType.CNG, Vec3(-335f, 0f, 820f), 0.8f),         // Bagerhat
    ParkedVehicle(VehicleType.CAR, Vec3(100f, 0f, 845f), 0.0f),          // Barishal
    ParkedVehicle(VehicleType.CAR, Vec3(576f, 0f, 820f), 0.0f),          // Cox's Bazar Marine Drive
  )

  private val baseCollectibles = listOf(
    WorldCollectible(1, 0f, 2f, false),
    WorldCollectible(2, 0f, -20f, false),
    WorldCollectible(3, 42f, -20f, false),
    WorldCollectible(4, 130f, -20f, true),    // Hatirjheel Bridge Gem
    WorldCollectible(5, 65f, 75f, false),
    WorldCollectible(6, 125f, 85f, false),
    WorldCollectible(7, -110f, 48f, true),    // Lalbagh Courtyard Gem
    WorldCollectible(8, -55f, 148f, false),
    WorldCollectible(9, -180f, -180f, true),  // Airport Gem
    WorldCollectible(10, -76f, -70f, false),
    WorldCollectible(29, -194f, 36f, true),   // Mirpur Stadium Center Gem
    WorldCollectible(30, 178f, 76f, false),   // Shapla Chattar Coin
    WorldCollectible(31, 120f, 146f, true),   // Baitul Mukarram Gem
    WorldCollectible(11, -35f, -370f, true),  // Mymensingh Gem
    WorldCollectible(12, -460f, -25f, false), // Rajshahi
    WorldCollectible(13, -460f, -80f, true),  // Rajshahi Gem
    WorldCollectible(14, -340f, -320f, false),
    WorldCollectible(15, -110f, -575f, true), // Rangpur Gem
    WorldCollectible(16, 440f, -68f, false),  // Sylhet Keane Bridge
    WorldCollectible(17, 580f, -350f, true),  // Jaflong Gem
    WorldCollectible(18, 0f, 420f, false),    // Padma Bridge North Span
    WorldCollectible(19, 0f, 520f, true),     // Padma Bridge Center Gem
    WorldCollectible(20, -170f, 820f, false), // Khulna
    WorldCollectible(21, -345f, 820f, true),  // Bagerhat Gem
    WorldCollectible(22, -290f, 1020f, false),// Sundarbans
    WorldCollectible(23, 100f, 1040f, true),  // Kuakata Gem
    WorldCollectible(24, 310f, 165f, false),  // Cumilla
    WorldCollectible(25, 460f, 330f, false),  // Chattogram
    WorldCollectible(26, 695f, 350f, true),   // Nilgiri Peak Gem
    WorldCollectible(27, 580f, 880f, false),  // Cox's Bazar
    WorldCollectible(28, 790f, 1110f, true),  // Saint Martin Gem
  )

  private val baseAiTraffic = listOf(
    // Dhaka Central Spine (x = 0, z = -15..200)
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-2.8f, 0f, 5f), 0f, -15f, 195f, 1f, 7.0f, alongZ = true),
    AiTrafficAgent(VehicleType.CNG, Vec3(2.8f, 0f, 120f), 3.14f, -15f, 195f, -1f, 14.5f, alongZ = true),
    AiTrafficAgent(VehicleType.BUS, Vec3(-2.8f, 0f, 65f), 0f, -15f, 195f, 1f, 11.5f, alongZ = true),
    // Dhaka West Sangsad Bypass & North Highway
    AiTrafficAgent(VehicleType.CAR, Vec3(-74f, 0f, -90f), 0f, -145f, -25f, 1f, 18f, alongZ = true),
    AiTrafficAgent(VehicleType.CNG, Vec3(2.8f, 0f, -260f), 3.14f, -660f, -155f, -1f, 20f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(-2.8f, 0f, -520f), 0f, -660f, -155f, 1f, 24f, alongZ = true),
    // Dhaka East-West Highway & Hatirjheel Bridge (z = -20)
    AiTrafficAgent(VehicleType.CAR, Vec3(10f, 0f, -22.2f), 1.57f, -135f, 430f, 1f, 22f, alongZ = false),
    AiTrafficAgent(VehicleType.CNG, Vec3(250f, 0f, -17.8f), -1.57f, -135f, 430f, -1f, 16f, alongZ = false),
    AiTrafficAgent(VehicleType.CAR, Vec3(-280f, 0f, -22.2f), 1.57f, -455f, -5f, 1f, 24f, alongZ = false),
    // DU - Shaheed Minar - Cumilla - Chattogram Road (z = 85)
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(25f, 0f, 87.2f), 1.57f, -135f, 205f, 1f, 7.2f, alongZ = false),
    AiTrafficAgent(VehicleType.BUS, Vec3(280f, 0f, 82.8f), -1.57f, 220f, 455f, -1f, 18f, alongZ = false),
    // Dhaka Mirpur West Ave (x = -145), Gulshan-Motijheel East Ave (x = 215) & Uttara Blvd (z = -150)
    AiTrafficAgent(VehicleType.BUS, Vec3(-142.8f, 0f, -80f), 0f, -140f, 140f, 1f, 13.5f, alongZ = true),
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-147.2f, 0f, 90f), 3.14f, -135f, 140f, -1f, 7.2f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(212.8f, 0f, -40f), 0f, -140f, 140f, 1f, 19.0f, alongZ = true),
    AiTrafficAgent(VehicleType.CNG, Vec3(217.2f, 0f, 110f), 3.14f, -140f, 140f, -1f, 15.5f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(-80f, 0f, -147.8f), 1.57f, -140f, 135f, 1f, 21f, alongZ = false),
    // Padma Bridge Live Highway Traffic (climbs 85u ramp -> crosses 270u span -> descends!)
    AiTrafficAgent(VehicleType.BUS, Vec3(-3.2f, 0f, 310f), 0f, 255f, 725f, 1f, 20f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(3.2f, 0f, 560f), 3.14f, 255f, 725f, -1f, 25f, alongZ = true),
    // Regional Highways
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-457.5f, 0f, -120f), 0f, -310f, -25f, 1f, 7.0f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(-310f, 0f, -322.2f), 1.57f, -450f, -165f, 1f, 22f, alongZ = false),
    AiTrafficAgent(VehicleType.CNG, Vec3(437.5f, 0f, -150f), 0f, -205f, -25f, 1f, 14f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(457.5f, 0f, 280f), 0f, 95f, 680f, 1f, 22f, alongZ = true),
    AiTrafficAgent(VehicleType.BUS, Vec3(-120f, 0f, 817.8f), 1.57f, -350f, 110f, 1f, 19f, alongZ = false),
    AiTrafficAgent(VehicleType.CAR, Vec3(577.5f, 0f, 820f), 0f, 705f, 1020f, 1f, 20f, alongZ = true),
  )

  private val basePedestrians = listOf(
    // Dhaka: Sangsad South Plaza & Manik Mia Ave
    NpcPedestrian(Vec3(-14f, 0.7f, -38f), 1.57f, -22f, -38f, 22f, -38f, true, 2.3f, 0f, 0xFF008751, 0xFF1F3A5F),
    NpcPedestrian(Vec3(16f, 0.7f, -44f), -1.57f, -18f, -44f, 20f, -44f, false, 2.1f, 1.2f, 0xFFF4EDE0, 0xFFEDE8DF),
    NpcPedestrian(Vec3(10f, 0f, 8f), 0f, 10f, -10f, 10f, 34f, true, 2.5f, 0.6f, 0xFF1976D2, 0xFF263238),
    NpcPedestrian(Vec3(-10f, 0f, 24f), 3.14f, -10f, 4f, -10f, 46f, false, 2.2f, 2.0f, 0xFFE65100, 0xFF3E2723),
    // Farmgate Metro & Kawran Bazar
    NpcPedestrian(Vec3(-33f, 0f, 12f), 0f, -33f, -6f, -33f, 38f, true, 2.6f, 0.3f, 0xFF008751, 0xFF212121),
    NpcPedestrian(Vec3(-30f, 0f, 118f), 3.14f, -30f, 98f, -30f, 134f, false, 2.4f, 1.7f, 0xFFD86C70, 0xFF4E342E),
    // Shaheed Minar & Curzon Hall (DU Students)
    NpcPedestrian(Vec3(52f, 0f, 70f), 1.57f, 45f, 70f, 84f, 70f, true, 2.4f, 2.2f, 0xFFF4B400, 0xFF1F3A5F),
    NpcPedestrian(Vec3(72f, 0f, 73f), -1.57f, 48f, 73f, 86f, 73f, false, 2.0f, 0.9f, 0xFFD92B3A, 0xFFF5F5F5),
    NpcPedestrian(Vec3(110f, 0f, 100f), 1.57f, 98f, 100f, 145f, 100f, true, 2.3f, 1.4f, 0xFF7B1FA2, 0xFFEDE8DF),
    NpcPedestrian(Vec3(138f, 0f, 102f), -1.57f, 102f, 102f, 148f, 102f, false, 2.2f, 3.0f, 0xFF00897B, 0xFF263238),
    // Lalbagh Fort Gate & Courtyard
    NpcPedestrian(Vec3(-84f, 0f, 72f), 1.57f, -95f, 72f, -68f, 72f, true, 2.1f, 0.4f, 0xFFF4EDE0, 0xFF5D4037),
    NpcPedestrian(Vec3(-110f, 0f, 34f), 0f, -110f, 26f, -110f, 40f, true, 2.3f, 1.9f, 0xFF1565C0, 0xFF212121),
    // Ahsan Manzil & Sadarghat
    NpcPedestrian(Vec3(-65f, 0f, 162f), 1.57f, -82f, 162f, -30f, 162f, true, 2.4f, 2.5f, 0xFFD86C70, 0xFF3E2723),
    NpcPedestrian(Vec3(-38f, 0f, 165f), -1.57f, -78f, 165f, -26f, 165f, false, 2.1f, 0.8f, 0xFF2E7D32, 0xFF1B6B7A),
    NpcPedestrian(Vec3(-104f, 0f, 198f), 1.57f, -118f, 198f, -92f, 198f, true, 2.5f, 1.1f, 0xFFF5F5F5, 0xFF124652),
    // Hatirjheel & Airport
    NpcPedestrian(Vec3(52f, 0f, -34f), 0f, 52f, -48f, 52f, -26f, true, 2.6f, 0.2f, 0xFFD92B3A, 0xFF212429),
    NpcPedestrian(Vec3(-164f, 0f, -205f), 0f, -164f, -238f, -164f, -185f, true, 2.5f, 1.6f, 0xFF0288D1, 0xFF263238),
    // New Market, Stadium, Shapla Chattar, Baitul Mukarram & Hatirjheel Promenade
    NpcPedestrian(Vec3(-118f, 0f, 128f), 1.57f, -132f, 128f, -92f, 128f, true, 2.2f, 0.4f, 0xFFE91E63, 0xFF1F3A5F),
    NpcPedestrian(Vec3(-98f, 0f, 131f), -1.57f, -128f, 131f, -90f, 131f, false, 2.0f, 1.8f, 0xFFF4B400, 0xFF3E2723),
    NpcPedestrian(Vec3(-162f, 0f, 24f), 0f, -162f, 12f, -162f, 56f, true, 2.4f, 0.7f, 0xFF008751, 0xFFF5F5F5),
    NpcPedestrian(Vec3(178f, 0f, 77f), 1.57f, 160f, 77f, 198f, 77f, true, 2.5f, 1.1f, 0xFF1565C0, 0xFF212121),
    NpcPedestrian(Vec3(114f, 0f, 141f), 1.57f, 98f, 141f, 138f, 141f, true, 2.1f, 0.9f, 0xFFF4EDE0, 0xFFEDE8DF),
    NpcPedestrian(Vec3(112f, 0f, -58.5f), 1.57f, 84f, -58.5f, 170f, -58.5f, true, 2.3f, 0.3f, 0xFF00ACC1, 0xFF1F3A5F),
    NpcPedestrian(Vec3(152f, 0f, 45.5f), -1.57f, 88f, 45.5f, 168f, 45.5f, false, 2.1f, 1.5f, 0xFFD92B3A, 0xFF263238),
    // Mymensingh, Rajshahi, Bogura & Rangpur
    NpcPedestrian(Vec3(-48f, 0f, -380f), 1.57f, -64f, -380f, -22f, -380f, true, 2.2f, 0.9f, 0xFFE91E63, 0xFF1F3A5F),
    NpcPedestrian(Vec3(-486f, 0f, -36f), 1.57f, -512f, -36f, -472f, -36f, true, 2.2f, 0.5f, 0xFFE65100, 0xFFEDE8DF),
    NpcPedestrian(Vec3(-445f, 0f, -36f), -1.57f, -450f, -36f, -425f, -36f, false, 2.3f, 2.1f, 0xFF008751, 0xFF1F3A5F),
    NpcPedestrian(Vec3(-340f, 0f, -336f), 1.57f, -362f, -336f, -315f, -336f, true, 2.1f, 1.3f, 0xFFAD1457, 0xFF3E2723),
    NpcPedestrian(Vec3(-110f, 0f, -595f), 1.57f, -135f, -595f, -85f, -595f, true, 2.3f, 0.7f, 0xFFF4EDE0, 0xFF1B6B7A),
    // Sylhet & Tea Gardens
    NpcPedestrian(Vec3(425f, 0f, -108f), 1.57f, 410f, -108f, 430f, -108f, true, 2.4f, 1.8f, 0xFF2E7D32, 0xFF263238),
    NpcPedestrian(Vec3(512f, 0f, -220f), 1.57f, 495f, -220f, 540f, -220f, true, 2.0f, 0.4f, 0xFFD86C70, 0xFF5D4037),
    // Khulna, Bagerhat, Barishal, Kuakata & Padma Mawa
    NpcPedestrian(Vec3(-14f, 0f, 260f), 1.57f, -22f, 260f, -10f, 260f, true, 2.3f, 1.0f, 0xFF1976D2, 0xFF212121),
    NpcPedestrian(Vec3(-345f, 0f, 842f), 1.57f, -365f, 842f, -320f, 842f, true, 2.2f, 2.4f, 0xFFF4EDE0, 0xFFEDE8DF),
    NpcPedestrian(Vec3(-170f, 0f, 808f), 1.57f, -192f, 808f, -148f, 808f, true, 2.4f, 0.9f, 0xFF008751, 0xFF1F3A5F),
    NpcPedestrian(Vec3(115f, 0f, 808f), 1.57f, 92f, 808f, 138f, 808f, true, 2.2f, 0.6f, 0xFF00ACC1, 0xFF263238),
    NpcPedestrian(Vec3(105f, 0f, 1082f), 1.57f, 85f, 1082f, 130f, 1082f, true, 2.1f, 1.3f, 0xFFFFB74D, 0xFF1F3A5F),
    // Cumilla, Chattogram & Bandarban Nilgiri
    NpcPedestrian(Vec3(328f, 0f, 152f), 1.57f, 320f, 152f, 342f, 152f, true, 2.2f, 1.1f, 0xFFD84315, 0xFFEDE8DF),
    NpcPedestrian(Vec3(446f, 0f, 315f), 0f, 446f, 295f, 446f, 345f, true, 2.5f, 1.5f, 0xFFF4B400, 0xFF212429),
    NpcPedestrian(Vec3(722f, 22f, 340f), 1.57f, 714f, 340f, 736f, 340f, true, 1.9f, 0.3f, 0xFFD92B3A, 0xFF263238),
    // Cox's Bazar Beach Tourists & Saint Martin
    NpcPedestrian(Vec3(618f, 0f, 820f), 0f, 618f, 760f, 618f, 870f, true, 2.3f, 0.7f, 0xFF00ACC1, 0xFFF5F5F5),
    NpcPedestrian(Vec3(622f, 0f, 920f), 3.14f, 622f, 890f, 622f, 980f, false, 2.1f, 2.0f, 0xFFFF7043, 0xFF1F3A5F),
    NpcPedestrian(Vec3(592f, 0f, 850f), 0f, 592f, 810f, 592f, 895f, true, 2.4f, 1.2f, 0xFFE91E63, 0xFF3E2723),
    NpcPedestrian(Vec3(792f, 0.45f, 1104f), 1.57f, 778f, 1104f, 804f, 1104f, true, 2.0f, 0.5f, 0xFFF4B400, 0xFF008751),
  )

  private val rainDrops = Array(140) {
    Vec3(
      (Random.nextFloat() - 0.5f) * 34f,
      Random.nextFloat() * 18f,
      (Random.nextFloat() - 0.5f) * 34f,
    )
  }

  private var lastFrameNs = System.nanoTime()
  private var telemetryAccum = 0f
  private var pendingCoins = 0
  private var pendingGems = 0
  private var lastBlockedNoticeTime = 0L
  private var lastTrafficHitTime = 0L

  private var worldVehicles = mutableListOf<ParkedVehicle>()
  private var collectibles = mutableListOf<WorldCollectible>()
  private var aiTraffic = listOf<AiTrafficAgent>()
  private var pedestrians = mutableListOf<NpcPedestrian>()

  private fun syncDynamicEntitiesForInstalledPacks() {
    val activeVehs = baseWorldVehicles.filter { v -> isCoordInstalled(v.pos.x, v.pos.z) }.toMutableList()
    for (pack in customPacks) {
      for (pv in pack.vehicles) {
        val py = DhakaWorldBuilder.getTerrainHeight(pv.x, pv.z)
        val yaw = Math.toRadians(pv.yawDeg.toDouble()).toFloat()
        activeVehs.add(ParkedVehicle(pv.type, Vec3(pv.x, py, pv.z), yaw))
      }
    }
    worldVehicles = activeVehs
    currentVehicleIdx = null

    val activeColls = baseCollectibles.filter { c -> isCoordInstalled(c.x, c.z) }.toMutableList()
    for (pack in customPacks) {
      for (pc in pack.collectibles) {
        activeColls.add(WorldCollectible(pc.id, pc.x, pc.z, pc.isGem))
      }
    }
    collectibles = activeColls

    aiTraffic = baseAiTraffic.filter { a -> isCoordInstalled(a.pos.x, a.pos.z) }

    val activePeds = basePedestrians.filter { p -> isCoordInstalled(p.pos.x, p.pos.z) }.toMutableList()
    for (pack in customPacks) {
      for (pn in pack.npcs) {
        val py = DhakaWorldBuilder.getTerrainHeight(pn.startX, pn.startZ)
        activePeds.add(
          NpcPedestrian(
            pos = Vec3(pn.startX, py, pn.startZ),
            yawRad = 0f,
            startX = pn.startX,
            startZ = pn.startZ,
            endX = pn.endX,
            endZ = pn.endZ,
            forward = true,
            walkSpeed = pn.walkSpeed,
            walkCycle = 0f,
            shirtColor = pn.shirtHex,
            pantsColor = pn.pantsHex,
          ),
        )
      }
    }
    pedestrians = activePeds
  }

  private fun isCoordInstalled(x: Float, z: Float): Boolean {
    if (customPacks.any { it.bounds?.contains(x, z) == true }) return true
    return installedZones.contains(zoneAt(x, z))
  }

  private fun isCoordAllowed(x: Float, z: Float): Boolean {
    if (customPacks.any { it.bounds?.contains(x, z) == true }) return true
    val zone = zoneAt(x, z)
    return installedZones.contains(zone) && unlockedZones.contains(zone)
  }

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glDisable(GLES20.GL_CULL_FACE)

    shader = ShaderProgram()
    rebuildWorldMeshes(graphicsQuality)
    syncDynamicEntitiesForInstalledPacks()
    vehicleMeshes = DynamicMeshFactory.buildAllVehicleMeshes()
    playerMeshes = DynamicMeshFactory.buildPlayerMeshSet()
    metroTrainMesh = DynamicMeshFactory.buildMetroTrainMesh()
    beaconMesh = DynamicMeshFactory.buildBeaconMesh()
    rainDropMesh = DynamicMeshFactory.buildRainDropMesh()
    coinMesh = DynamicMeshFactory.buildCoinMesh()
    gemMesh = DynamicMeshFactory.buildGemMesh()
    propertyMarkerMesh = DynamicMeshFactory.buildPropertyMarkerMesh()
    lastFrameNs = System.nanoTime()
  }

  private fun rebuildWorldMeshes(quality: GraphicsQuality) {
    worldBuild?.let {
      it.staticMesh.dispose()
      it.waterMesh.dispose()
      it.nightLightsMesh.dispose()
    }
    worldBuild = DhakaWorldBuilder.buildWorld(
      includeExtraDetail = quality != GraphicsQuality.LOW,
      installedZones = installedZones,
      customPacks = customPacks,
    )
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    GLES20.glViewport(0, 0, width, height)
    val ratio = width.toFloat() / maxOf(1, height).toFloat()
    Matrix.perspectiveM(projMatrix, 0, 56f, ratio, 0.4f, 1100f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val nowNs = System.nanoTime()
    val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastFrameNs = nowNs

    processCommands()
    val stepResult = updateSimulation(dt)
    renderScene()

    telemetryAccum += dt
    if (telemetryAccum >= 0.08f ||
      stepResult.missionEvent != null ||
      stepResult.zoneBlockedEvent != null ||
      stepResult.zoneNotDownloadedEvent != null ||
      stepResult.waypointReachedEvent ||
      stepResult.trafficHitEvent ||
      stepResult.collectedCoins > 0 ||
      stepResult.collectedGems > 0
    ) {
      telemetryAccum = 0f
      pendingCoins = 0
      pendingGems = 0
      onTelemetry(stepResult)
    }
  }

  private fun pushOutWorld(pos: Vec3, radius: Float): Boolean {
    val grid = worldBuild?.colliderGrid ?: return false
    var hit = false
    repeat(2) {
      if (grid.pushOutAll(pos, radius)) hit = true
    }
    return hit
  }

  private fun processCommands() {
    while (true) {
      val cmd = commandQueue.poll() ?: break
      when (cmd) {
        is EngineCommand.TeleportTo -> {
          currentVehicleIdx = null
          ridingMetro = false
          playerPos.x = cmd.x.coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          playerPos.z = cmd.z.coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
          if (DhakaWorldBuilder.isWaterAt(playerPos.x, playerPos.z)) {
            val dry = findNearestDrySpot(playerPos.x, playerPos.z)
            playerPos.x = dry.x
            playerPos.z = dry.z
          }
          pushOutWorld(playerPos, 0.65f)
          playerPos.y = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
          playerVelY = 0f
        }
        is EngineCommand.SpawnVehicle -> {
          currentVehicleIdx = null
          ridingMetro = false
          val sx = (playerPos.x + sin(playerYaw) * 4.2f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          val sz = (playerPos.z + cos(playerYaw) * 4.2f).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
          val sy = if (cmd.type.isWatercraft) -0.25f else DhakaWorldBuilder.getTerrainHeight(sx, sz)
          val spawnPos = Vec3(sx, sy, sz)
          if (!cmd.type.isAircraft && !cmd.type.isWatercraft) {
            pushOutWorld(spawnPos, cmd.type.collisionRadius)
            spawnPos.y = DhakaWorldBuilder.getTerrainHeight(spawnPos.x, spawnPos.z)
          }
          worldVehicles.add(ParkedVehicle(cmd.type, spawnPos, playerYaw))
          currentVehicleIdx = worldVehicles.lastIndex
        }
        is EngineCommand.ToggleEnterExitVehicle -> {
          if (ridingMetro) {
            ridingMetro = false
            playerPos.x = METRO_TRACK_X + 9.5f
            playerPos.z = metroZ.coerceIn(-182f, 120f)
            playerPos.y = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
            playerVelY = 0f
          } else if (currentVehicleIdx != null) {
            val v = worldVehicles[currentVehicleIdx!!]
            val groundAtVeh = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
            if (!v.type.isAircraft || playerPos.y <= groundAtVeh + 2.8f) {
              v.speed = 0f
              currentVehicleIdx = null
              if (v.type.isWatercraft) {
                val dryPos = findNearestDrySpot(v.pos.x, v.pos.z)
                playerPos.x = dryPos.x
                playerPos.z = dryPos.z
              } else {
                val sideX = v.pos.x + cos(v.yawRad) * (v.type.collisionRadius + 1.0f)
                val sideZ = v.pos.z - sin(v.yawRad) * (v.type.collisionRadius + 1.0f)
                if (!DhakaWorldBuilder.isWaterAt(sideX, sideZ)) {
                  playerPos.x = sideX
                  playerPos.z = sideZ
                } else {
                  val dryPos = findNearestDrySpot(v.pos.x, v.pos.z)
                  playerPos.x = dryPos.x
                  playerPos.z = dryPos.z
                }
              }
              playerPos.y = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
              pushOutWorld(playerPos, 0.65f)
              playerVelY = 0f
            }
          } else {
            val distToTrain = Math3D.dist2D(playerPos.x, playerPos.z, METRO_TRACK_X, metroZ)
            val nearestStation = worldBuild?.metroStations?.minByOrNull {
              Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z)
            }
            val distToStation = nearestStation?.let {
              Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z)
            } ?: Float.MAX_VALUE

            if (distToStation < 14f || distToTrain < 18f) {
              if (distToStation < 14f && nearestStation != null && distToTrain >= 18f) {
                metroZ = nearestStation.z
                metroPauseTimer = 2.5f
              }
              ridingMetro = true
              playerPos.x = METRO_TRACK_X
              playerPos.y = METRO_DECK_Y + 0.9f
              playerPos.z = metroZ
              playerVelY = 0f
            } else {
              var bestIdx: Int? = null
              var bestDist = Float.MAX_VALUE
              for (i in worldVehicles.indices) {
                val v = worldVehicles[i]
                val d = Math3D.dist2D(playerPos.x, playerPos.z, v.pos.x, v.pos.z)
                if (d <= v.type.boardingRadius && d < bestDist) {
                  bestDist = d
                  bestIdx = i
                }
              }
              if (bestIdx != null) {
                currentVehicleIdx = bestIdx
                worldVehicles[bestIdx].speed = 0f
                playerYaw = worldVehicles[bestIdx].yawRad
                camYawOffset = worldVehicles[bestIdx].yawRad
              }
            }
          }
        }
        is EngineCommand.JumpOrAscend -> {
          val vIdx = currentVehicleIdx
          if (vIdx == null && !ridingMetro) {
            val ground = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
            if (playerPos.y <= ground + 0.1f) {
              playerVelY = 7.4f
            }
          }
        }
        is EngineCommand.DescendAircraft -> Unit
        is EngineCommand.SetQuality -> {
          graphicsQuality = cmd.quality
          rebuildWorldMeshes(cmd.quality)
        }
        is EngineCommand.UpdateMapPacks -> {
          installedZones = cmd.installedZones + WorldZone.DHAKA
          customPacks = cmd.customPacks
          rebuildWorldMeshes(graphicsQuality)
          syncDynamicEntitiesForInstalledPacks()
          if (!isCoordInstalled(playerPos.x, playerPos.z)) {
            currentVehicleIdx = null
            ridingMetro = false
            playerPos.x = 0f
            playerPos.z = 16f
            playerPos.y = DhakaWorldBuilder.getTerrainHeight(0f, 16f)
            playerVelY = 0f
          }
        }
      }
    }
  }

  private fun updateSimulation(dt: Float): EngineTelemetry {
    if (autoDayNight) {
      timeOfDayHours = (timeOfDayHours + dt * 0.08f) % 24f
    }
    rotorAngle = (rotorAngle + dt * 16f) % (2f * PI.toFloat())

    // 1. Update MRT-6 Metro Rail (-180 Uttara, -95 Mirpur-10, +25 Farmgate, +118 Motijheel)
    if (metroPauseTimer > 0f) {
      metroPauseTimer -= dt
    } else {
      val prevZ = metroZ
      metroZ += metroDir * 20f * dt
      for (sz in METRO_STATIONS) {
        if ((prevZ < sz && metroZ >= sz) || (prevZ > sz && metroZ <= sz)) {
          metroZ = sz
          metroPauseTimer = 2.8f
          if (sz >= 118f) metroDir = -1f
          if (sz <= -180f) metroDir = 1f
          break
        }
      }
      if (metroZ > 120f) { metroZ = 120f; metroDir = -1f }
      if (metroZ < -182f) { metroZ = -182f; metroDir = 1f }
    }

    // 2. Update AI Traffic (follows bridge ramps + yields to player + spatial grid guard)
    for (agent in aiTraffic) {
      val step = agent.speed * dt
      val nextX = if (agent.alongZ) agent.pos.x else agent.pos.x + agent.dir * step
      val nextZ = if (agent.alongZ) agent.pos.z + agent.dir * step else agent.pos.z

      val distToPlayer = Math3D.dist2D(nextX, nextZ, playerPos.x, playerPos.z)
      val blockRadius = agent.type.collisionRadius + (currentVehicleIdx?.let { worldVehicles[it].type.collisionRadius } ?: 0.8f) + 1.5f
      if (distToPlayer < blockRadius && abs(agent.pos.y - playerPos.y) < 3.0f) {
        continue
      }

      if (agent.alongZ) {
        agent.pos.z = nextZ
        if (agent.pos.z > agent.maxCoord) {
          agent.pos.z = agent.maxCoord
          agent.dir = -1f
          agent.yawRad = PI.toFloat()
        } else if (agent.pos.z < agent.minCoord) {
          agent.pos.z = agent.minCoord
          agent.dir = 1f
          agent.yawRad = 0f
        }
      } else {
        agent.pos.x = nextX
        if (agent.pos.x > agent.maxCoord) {
          agent.pos.x = agent.maxCoord
          agent.dir = -1f
          agent.yawRad = -PI.toFloat() * 0.5f
        } else if (agent.pos.x < agent.minCoord) {
          agent.pos.x = agent.minCoord
          agent.dir = 1f
          agent.yawRad = PI.toFloat() * 0.5f
        }
      }
      agent.pos.y = DhakaWorldBuilder.getTerrainHeight(agent.pos.x, agent.pos.z)
      worldBuild?.colliderGrid?.pushOutAll(agent.pos, agent.type.collisionRadius * 0.9f)
    }

    // 3. Update Animated NPC Pedestrians across Bangladesh
    for (npc in pedestrians) {
      val targetX = if (npc.forward) npc.endX else npc.startX
      val targetZ = if (npc.forward) npc.endZ else npc.startZ
      val dx = targetX - npc.pos.x
      val dz = targetZ - npc.pos.z
      val dist = sqrt(dx * dx + dz * dz)
      if (dist < 0.6f) {
        npc.forward = !npc.forward
      } else {
        val dirX = dx / dist
        val dirZ = dz / dist
        val desiredYaw = kotlin.math.atan2(dirX, dirZ)
        npc.yawRad = Math3D.lerpAngle(npc.yawRad, desiredYaw, dt * 8f)

        val dPlayer = Math3D.dist2D(npc.pos.x + dirX * 1.2f, npc.pos.z + dirZ * 1.2f, playerPos.x, playerPos.z)
        if (dPlayer > 1.8f) {
          npc.pos.x += dirX * npc.walkSpeed * dt
          npc.pos.z += dirZ * npc.walkSpeed * dt
          npc.walkCycle += dt * npc.walkSpeed * 2.2f
        }
      }
      npc.pos.y = DhakaWorldBuilder.getTerrainHeight(npc.pos.x, npc.pos.z)
    }

    // 4. Update Rain particles
    if (weatherMode == WeatherMode.RAIN) {
      for (drop in rainDrops) {
        drop.y -= 26f * dt
        if (drop.y < 0f) {
          drop.y = 16f + Random.nextFloat() * 4f
          drop.x = (Random.nextFloat() - 0.5f) * 34f
          drop.z = (Random.nextFloat() - 0.5f) * 34f
        }
      }
    }

    var speedKmh = 0
    var staminaDelta = 0.8f * dt
    var fuelDelta = 0f
    var blockedZone: WorldZone? = null
    var notDownloadedZone: WorldZone? = null
    var trafficHit = false

    val vIdx = currentVehicleIdx
    if (ridingMetro) {
      playerPos.x = METRO_TRACK_X
      playerPos.y = METRO_DECK_Y + 0.9f
      playerPos.z = metroZ
      playerYaw = if (metroDir > 0) 0f else PI.toFloat()
      speedKmh = if (metroPauseTimer > 0f) 0 else 72
    } else if (vIdx != null) {
      val v = worldVehicles[vIdx]
      val forwardInput = when {
        abs(throttleInput) > 0.05f -> throttleInput
        abs(joyY) > 0.05f -> -joyY
        else -> 0f
      }
      val steerInput = joyX

      val canMove = !v.type.usesFuel || fuel > 0.5f
      val upgradeMult = 1f + (vehicleSpeedLevel - 1) * 0.22f
      val nitroMult = if (nitroBoostActive && canMove) 1.45f else 1.0f
      val baseSpd = if (canMove) v.type.maxSpeed else v.type.maxSpeed * 0.25f
      val maxSpd = baseSpd * upgradeMult * nitroMult

      val effectiveForward = if (nitroBoostActive && abs(forwardInput) < 0.05f) 1.0f else forwardInput
      if (abs(effectiveForward) > 0.05f) {
        v.speed = Math3D.lerp(v.speed, effectiveForward * maxSpd, dt * 3.4f)
        if (v.type.usesFuel && fuel > 0f) {
          fuelDelta = -dt * (if (nitroBoostActive) 2.2f else 1.1f)
        } else if (!v.type.usesFuel) {
          staminaDelta = -dt * (if (nitroBoostActive) 2.4f else 1.5f)
        }
      } else {
        v.speed = Math3D.lerp(v.speed, 0f, dt * 2.6f)
      }

      val turnFactor = if (v.type.isAircraft) 1.5f else if (abs(v.speed) > 0.4f) 1.95f else 0.7f
      v.yawRad -= steerInput * turnFactor * dt

      val totalMove = abs(v.speed) * dt
      val subSteps = ceil((totalMove / 0.45f).toDouble()).toInt().coerceIn(1, 6)
      val subDt = dt / subSteps

      if (v.type.isAircraft) {
        v.pos.x = (v.pos.x + sin(v.yawRad) * v.speed * dt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
        v.pos.z = (v.pos.z + cos(v.yawRad) * v.speed * dt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
        val ground = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
        if (abs(ascendInput) > 0.05f) {
          v.pos.y = (v.pos.y + ascendInput * 14f * dt).coerceIn(ground, 72f)
        } else if (v.type == VehicleType.PLANE && abs(v.speed) > 18f && v.pos.y < ground + 14f) {
          v.pos.y += 5.0f * dt
        }
        if (v.pos.y <= ground + 1.5f) {
          pushOutWorld(v.pos, v.type.collisionRadius)
        }
        if (v.pos.y < ground) v.pos.y = ground
      } else {
        var collidedAny = false
        for (stepIdx in 0 until subSteps) {
          val stepX = (v.pos.x + sin(v.yawRad) * v.speed * subDt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          val stepZ = (v.pos.z + cos(v.yawRad) * v.speed * subDt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)

          val inCustomPack = customPacks.any { it.bounds?.contains(stepX, stepZ) == true }
          if (!inCustomPack) {
            val candidateZone = zoneAt(stepX, stepZ)
            if (!installedZones.contains(candidateZone)) {
              v.speed = 0f
              notDownloadedZone = candidateZone
              break
            }
            if (!unlockedZones.contains(candidateZone)) {
              v.speed = 0f
              blockedZone = candidateZone
              break
            }
          }

          if (v.type.isWatercraft) {
            if (DhakaWorldBuilder.isWaterAt(stepX, stepZ)) {
              v.pos.x = stepX
              v.pos.z = stepZ
            } else {
              v.speed *= -0.25f
              collidedAny = true
              break
            }
            v.pos.y = -0.25f
          } else {
            if (!DhakaWorldBuilder.isWaterAt(stepX, stepZ)) {
              v.pos.x = stepX
              v.pos.z = stepZ
            } else {
              v.speed *= -0.25f
              collidedAny = true
              break
            }
            v.pos.y = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
          }

          // O(1) Spatial Hash Grid wall/building/bridge guardrail resolution
          if (pushOutWorld(v.pos, v.type.collisionRadius)) {
            collidedAny = true
          }

          // Solid Vehicle-to-Vehicle collisions (other parked vehicles)
          for (otherIdx in worldVehicles.indices) {
            if (otherIdx == vIdx) continue
            val other = worldVehicles[otherIdx]
            if (other.type.isAircraft && other.pos.y > 3f) continue
            if (abs(v.pos.y - other.pos.y) > 3.0f) continue
            val combined = v.type.collisionRadius + other.type.collisionRadius
            if (Math3D.pushOutCircle(v.pos, other.pos.x, other.pos.z, combined)) {
              collidedAny = true
            }
          }

          // Solid Vehicle-to-AI-Traffic collisions
          for (agent in aiTraffic) {
            if (abs(v.pos.y - agent.pos.y) > 3.0f) continue
            val combined = v.type.collisionRadius + agent.type.collisionRadius
            if (Math3D.pushOutCircle(v.pos, agent.pos.x, agent.pos.z, combined)) {
              collidedAny = true
              if (abs(v.speed) > 14f) trafficHit = true
            }
          }

          if (!v.type.isWatercraft) {
            v.pos.y = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
          }
        }
        if (collidedAny) {
          v.speed *= 0.62f
        }
      }

      playerPos.x = v.pos.x
      playerPos.y = v.pos.y
      playerPos.z = v.pos.z
      playerYaw = v.yawRad
      speedKmh = (abs(v.speed) * 3.0f).toInt()
      if (!v.type.usesFuel && abs(v.speed) > 0.6f) {
        walkCycle += dt * abs(v.speed) * 1.1f
      }
    } else {
      // On-foot Movement with camera-relative screen directions & O(1) spatial grid collision
      val mag = sqrt(joyX * joyX + joyY * joyY).coerceAtMost(1f)
      if (mag > 0.08f) {
        val sprintBoost = if (stamina > 10f) 1.0f else 0.6f
        val moveSpeed = 11.5f * mag * sprintBoost
        // Camera looks along (sin(camYawOffset), 0, cos(camYawOffset)) with up=(0,1,0).
        // Screen right is (-cos(camYawOffset), 0, +sin(camYawOffset)) = angle (camYawOffset - PI/2),
        // hence -joyX aligns joyX > 0 (right) with screen right!
        val inputAngle = kotlin.math.atan2(-joyX, -joyY)
        val worldAngle = camYawOffset + inputAngle
        playerYaw = Math3D.lerpAngle(playerYaw, worldAngle, dt * 10f)

        val totalStep = moveSpeed * dt
        val subSteps = ceil((totalStep / 0.4f).toDouble()).toInt().coerceIn(1, 3)
        val subDt = dt / subSteps

        for (s in 0 until subSteps) {
          val nextX = (playerPos.x + sin(worldAngle) * moveSpeed * subDt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          val nextZ = (playerPos.z + cos(worldAngle) * moveSpeed * subDt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
          val inCustomPack = customPacks.any { it.bounds?.contains(nextX, nextZ) == true }
          if (!inCustomPack) {
            val candidateZone = zoneAt(nextX, nextZ)
            if (!installedZones.contains(candidateZone)) {
              notDownloadedZone = candidateZone
              break
            }
            if (!unlockedZones.contains(candidateZone)) {
              blockedZone = candidateZone
              break
            }
          }
          if (!DhakaWorldBuilder.isWaterAt(nextX, nextZ)) {
            playerPos.x = nextX
            playerPos.z = nextZ
          }
          pushOutWorld(playerPos, 0.62f)
          for (v in worldVehicles) {
            if (abs(playerPos.y - v.pos.y) < 2.5f) {
              Math3D.pushOutCircle(playerPos, v.pos.x, v.pos.z, v.type.collisionRadius + 0.45f)
            }
          }
          for (agent in aiTraffic) {
            if (abs(playerPos.y - agent.pos.y) < 2.5f) {
              Math3D.pushOutCircle(playerPos, agent.pos.x, agent.pos.z, agent.type.collisionRadius + 0.45f)
            }
          }
          for (npc in pedestrians) {
            if (abs(playerPos.y - npc.pos.y) < 2.0f) {
              Math3D.pushOutCircle(playerPos, npc.pos.x, npc.pos.z, 0.72f)
            }
          }
        }
        walkCycle += dt * moveSpeed * 1.15f
        staminaDelta = -dt * 0.9f
        speedKmh = (moveSpeed * 2.1f).toInt()
      } else {
        walkCycle = 0f
      }

      val ground = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
      playerVelY -= 19f * dt
      playerPos.y += playerVelY * dt
      if (playerPos.y <= ground) {
        playerPos.y = ground
        playerVelY = 0f
      }
    }

    // 5. Smooth third-person orbit camera
    val camDist = when {
      ridingMetro -> 20f
      vIdx != null && worldVehicles[vIdx].type.isAircraft -> 16.5f
      vIdx != null -> 9.6f
      else -> 6.8f
    }
    if (vIdx != null && abs(worldVehicles[vIdx].speed) > 1.0f) {
      camYawOffset = Math3D.lerpAngle(camYawOffset, playerYaw, dt * 1.8f)
    }
    val lookAngle = camYawOffset
    val targetCamX = playerPos.x - sin(lookAngle) * cos(camPitch) * camDist
    val targetCamZ = playerPos.z - cos(lookAngle) * cos(camPitch) * camDist
    val targetCamY = playerPos.y + 2.0f + sin(camPitch) * camDist

    camPos.x = Math3D.lerp(camPos.x, targetCamX, dt * 7f)
    camPos.y = Math3D.lerp(camPos.y, targetCamY, dt * 7f)
    camPos.z = Math3D.lerp(camPos.z, targetCamZ, dt * 7f)

    // 6. Detect nearby interactables
    var nearbyVeh: VehicleType? = null
    if (vIdx == null && !ridingMetro) {
      var bestD = Float.MAX_VALUE
      for (v in worldVehicles) {
        val d = Math3D.dist2D(playerPos.x, playerPos.z, v.pos.x, v.pos.z)
        if (d <= v.type.boardingRadius && d < bestD) {
          bestD = d
          nearbyVeh = v.type
        }
      }
    }

    val nearTong = worldBuild?.tongStalls?.any { Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z) < 5.0f } ?: false
    val nearPump = worldBuild?.fuelPumps?.any { Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z) < 6.5f } ?: false
    val nearStation = worldBuild?.metroStations?.any { Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z) < 14f } ?: false

    // 7. Collectibles
    for (c in collectibles) {
      if (c.respawnTimer > 0f) {
        c.respawnTimer = (c.respawnTimer - dt).coerceAtLeast(0f)
      } else if (Math3D.dist2D(playerPos.x, playerPos.z, c.x, c.z) < 3.6f) {
        c.respawnTimer = 45f
        if (c.isGem) pendingGems += 1 else pendingCoins += 1
      }
    }

    // 8. Nearest landmark discovery (built-in + downloaded custom packs)
    var nearestLandmarkName: String? = null
    var nearestLandmarkId: String? = null
    for (lm in BanglaWorldCatalog.landmarks) {
      if (!installedZones.contains(lm.zone)) continue
      if (Math3D.dist2D(playerPos.x, playerPos.z, lm.x, lm.z) < lm.radius) {
        nearestLandmarkName = lm.nameBn
        nearestLandmarkId = lm.id
        break
      }
    }
    if (nearestLandmarkId == null) {
      for (pack in customPacks) {
        for (lm in pack.landmarks) {
          if (Math3D.dist2D(playerPos.x, playerPos.z, lm.x, lm.z) < lm.radius) {
            nearestLandmarkName = lm.nameBn
            nearestLandmarkId = lm.id
            break
          }
        }
        if (nearestLandmarkId != null) break
      }
    }

    // 9. Active Mission checkpoint evaluation
    var missionEvent: MissionProgressEvent? = null
    val mission = activeMission
    if (mission != null) {
      if (!missionPickedUp) {
        val dPick = Math3D.dist2D(playerPos.x, playerPos.z, mission.pickupX, mission.pickupZ)
        val vehicleOk = mission.requiredVehicle == null || (vIdx != null && worldVehicles[vIdx].type == mission.requiredVehicle)
        if (dPick < 7.5f && vehicleOk) {
          missionPickedUp = true
          missionEvent = MissionProgressEvent.PICKED_UP
        }
      } else {
        val dDrop = Math3D.dist2D(playerPos.x, playerPos.z, mission.dropX, mission.dropZ)
        if (dDrop < 9.0f) {
          missionEvent = MissionProgressEvent.COMPLETED
        }
      }
    }

    // 10. GPS Waypoint arrival check
    var waypointReached = false
    val gpx = gpsWaypointX
    val gpz = gpsWaypointZ
    if (gpx != null && gpz != null) {
      if (Math3D.dist2D(playerPos.x, playerPos.z, gpx, gpz) < 12f) {
        gpsWaypointX = null
        gpsWaypointZ = null
        waypointReached = true
      }
    }

    val nowMs = System.currentTimeMillis()
    val emitBlocked =
      if (blockedZone != null && nowMs - lastBlockedNoticeTime > 2500L) {
        lastBlockedNoticeTime = nowMs
        blockedZone
      } else {
        null
      }
    val emitNotDownloaded =
      if (notDownloadedZone != null && nowMs - lastBlockedNoticeTime > 2500L) {
        lastBlockedNoticeTime = nowMs
        notDownloadedZone
      } else {
        null
      }
    val emitTrafficHit =
      if (trafficHit && nowMs - lastTrafficHitTime > 2200L) {
        lastTrafficHitTime = nowMs
        true
      } else {
        false
      }

    return EngineTelemetry(
      playerX = playerPos.x,
      playerY = playerPos.y,
      playerZ = playerPos.z,
      playerYawRad = playerYaw,
      speedKmh = speedKmh,
      currentVehicle = vIdx?.let { worldVehicles[it].type },
      nearbyVehicle = nearbyVeh,
      nearTongStall = nearTong,
      nearFuelPump = nearPump,
      nearMetroStation = nearStation,
      ridingMetro = ridingMetro,
      currentZone = zoneAt(playerPos.x, playerPos.z),
      nearestLandmarkName = nearestLandmarkName,
      nearestLandmarkId = nearestLandmarkId,
      timeOfDayHours = timeOfDayHours,
      staminaDelta = staminaDelta,
      fuelDelta = fuelDelta,
      collectedCoins = pendingCoins,
      collectedGems = pendingGems,
      missionEvent = missionEvent,
      zoneBlockedEvent = emitBlocked,
      zoneNotDownloadedEvent = emitNotDownloaded,
      waypointReachedEvent = waypointReached,
      trafficHitEvent = emitTrafficHit,
    )
  }

  private fun findNearestDrySpot(x: Float, z: Float): Vec3 {
    for (r in listOf(4f, 8f, 12f, 18f, 24f, 34f)) {
      for (step in 0 until 8) {
        val angle = (step * PI / 4.0).toFloat()
        val tx = (x + cos(angle) * r).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
        val tz = (z + sin(angle) * r).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
        if (!DhakaWorldBuilder.isWaterAt(tx, tz)) {
          return Vec3(tx, 0f, tz)
        }
      }
    }
    return if (x > 450f) Vec3(580f, 0f, z.coerceIn(720f, 960f)) else Vec3(-108f, 0f, 198f)
  }

  private fun zoneAt(x: Float, z: Float): WorldZone {
    return when {
      x > 495f && z > 660f -> WorldZone.COXS_BAZAR
      x > 290f && z < 45f -> WorldZone.SYLHET
      x > 250f -> WorldZone.BANDARBAN_SYLHET
      z > 255f -> WorldZone.PADMA_SUNDARBANS
      x < -250f || z < -285f -> WorldZone.NORTH_BENGAL
      else -> WorldZone.DHAKA
    }
  }

  private fun renderScene() {
    val h = timeOfDayHours
    val isNight = h < 5.5f || h > 19.2f
    val isSunset = (h in 17.2f..19.2f) || (h in 5.5f..7.0f)

    val skyR: Float; val skyG: Float; val skyB: Float
    val sunR: Float; val sunG: Float; val sunB: Float
    val ambR: Float; val ambG: Float; val ambB: Float

    when {
      weatherMode == WeatherMode.RAIN -> {
        skyR = 0.28f; skyG = 0.36f; skyB = 0.42f
        sunR = 0.38f; sunG = 0.44f; sunB = 0.50f
        ambR = 0.42f; ambG = 0.46f; ambB = 0.52f
      }
      isNight -> {
        skyR = 0.04f; skyG = 0.07f; skyB = 0.14f
        sunR = 0.14f; sunG = 0.20f; sunB = 0.35f
        ambR = 0.20f; ambG = 0.24f; ambB = 0.36f
      }
      isSunset -> {
        skyR = 0.92f; skyG = 0.54f; skyB = 0.36f
        sunR = 1.0f; sunG = 0.65f; sunB = 0.42f
        ambR = 0.52f; ambG = 0.38f; ambB = 0.36f
      }
      else -> {
        skyR = 0.48f; skyG = 0.78f; skyB = 0.96f
        sunR = 0.98f; sunG = 0.95f; sunB = 0.88f
        ambR = 0.48f; ambG = 0.54f; ambB = 0.58f
      }
    }

    GLES20.glClearColor(skyR, skyG, skyB, 1f)
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    GLES20.glUseProgram(shader.programId)

    Matrix.setLookAtM(
      viewMatrix, 0,
      camPos.x, camPos.y, camPos.z,
      playerPos.x, playerPos.y + 1.5f, playerPos.z,
      0f, 1f, 0f,
    )
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

    val sunAngle = ((h - 6f) / 12f) * PI.toFloat()
    val lx = cos(sunAngle) * 0.65f
    val ly = abs(sin(sunAngle)).coerceAtLeast(0.25f)
    val lz = 0.52f

    GLES20.glUniform3f(shader.uLightDirLoc, lx, ly, lz)
    GLES20.glUniform3f(shader.uSunColorLoc, sunR, sunG, sunB)
    GLES20.glUniform3f(shader.uAmbientColorLoc, ambR, ambG, ambB)
    GLES20.glUniform3f(shader.uFogColorLoc, skyR, skyG, skyB)
    val fogDensity = when (graphicsQuality) {
      GraphicsQuality.LOW -> 0.0046f
      GraphicsQuality.MEDIUM -> 0.0022f
      GraphicsQuality.HIGH -> 0.0014f
    }
    GLES20.glUniform1f(shader.uFogDensityLoc, if (weatherMode == WeatherMode.RAIN) fogDensity * 1.6f else fogDensity)

    // Draw Static World
    drawAt(worldBuild?.staticMesh, 0f, 0f, 0f, 0f, emissive = 0f)
    drawAt(worldBuild?.waterMesh, 0f, sin(rotorAngle * 0.15f) * 0.05f, 0f, 0f, emissive = 0.08f)

    val nightGlow = if (isNight) 0.95f else if (isSunset) 0.45f else 0.05f
    drawAt(worldBuild?.nightLightsMesh, 0f, 0f, 0f, 0f, emissive = nightGlow)

    // Draw Moving MRT-6 Metro Train
    drawAt(metroTrainMesh, METRO_TRACK_X, METRO_DECK_Y + 0.5f, metroZ, if (metroDir > 0) 0f else PI.toFloat(), emissive = if (isNight) 0.35f else 0f)

    val cullRange = if (graphicsQuality == GraphicsQuality.LOW) 160f else 320f

    // Draw Parked/Driven Vehicles
    for (v in worldVehicles) {
      if (Math3D.dist2D(playerPos.x, playerPos.z, v.pos.x, v.pos.z) > cullRange) continue
      val meshSet = vehicleMeshes[v.type] ?: continue
      drawAt(meshSet.bodyMesh, v.pos.x, v.pos.y, v.pos.z, v.yawRad, emissive = 0f)
      meshSet.rotorMesh?.let { rotor ->
        val ry = if (v.type == VehicleType.HELICOPTER) v.pos.y + 2.35f else v.pos.y + 1.15f
        val rx = if (v.type == VehicleType.PLANE) v.pos.x + sin(v.yawRad) * 2.65f else v.pos.x
        val rz = if (v.type == VehicleType.PLANE) v.pos.z + cos(v.yawRad) * 2.65f else v.pos.z
        val spin = if (v.pos.y > 0.5f || abs(v.speed) > 1f) rotorAngle else 0.4f
        drawAt(rotor, rx, ry, rz, v.yawRad + spin, emissive = 0f)
      }
    }

    // Draw AI Traffic
    if (graphicsQuality != GraphicsQuality.LOW) {
      for (agent in aiTraffic) {
        if (Math3D.dist2D(playerPos.x, playerPos.z, agent.pos.x, agent.pos.z) > cullRange) continue
        vehicleMeshes[agent.type]?.let { meshSet ->
          drawAt(meshSet.bodyMesh, agent.pos.x, agent.pos.y, agent.pos.z, agent.yawRad, emissive = 0f)
        }
      }
    }

    // Draw Animated City Pedestrians
    val npcRange = if (graphicsQuality == GraphicsQuality.LOW) 90f else 220f
    for (npc in pedestrians) {
      if (Math3D.dist2D(playerPos.x, playerPos.z, npc.pos.x, npc.pos.z) > npcRange) continue
      drawCharacter(npc.pos.x, npc.pos.y, npc.pos.z, npc.yawRad, npc.walkCycle, npc.shirtColor, npc.pantsColor, false, seatedMode = null)
    }

    // Draw Player (on foot OR seated on Bicycle / Rickshaw)
    val currVeh = currentVehicleIdx?.let { worldVehicles[it].type }
    if (!ridingMetro && (currVeh == null || currVeh == VehicleType.BICYCLE || currVeh == VehicleType.RICKSHAW)) {
      var px = playerPos.x
      var py = playerPos.y
      var pz = playerPos.z
      if (currVeh == VehicleType.BICYCLE) {
        px += sin(playerYaw) * (-0.34f)
        pz += cos(playerYaw) * (-0.34f)
        py += 0.50f
      } else if (currVeh == VehicleType.RICKSHAW) {
        px += sin(playerYaw) * 0.34f
        pz += cos(playerYaw) * 0.34f
        py += 0.46f
      }
      drawCharacter(
        px,
        py,
        pz,
        playerYaw,
        walkCycle,
        equippedOutfit.shirtHex,
        equippedOutfit.pantsHex,
        equippedOutfit.hasHelmet,
        seatedMode = currVeh,
      )
    }

    // Draw Collectible Coins & Gems
    for (c in collectibles) {
      if (c.respawnTimer <= 0f && Math3D.dist2D(playerPos.x, playerPos.z, c.x, c.z) <= cullRange) {
        val cy = DhakaWorldBuilder.getTerrainHeight(c.x, c.z) + 1.15f + sin(rotorAngle * 0.25f + c.id) * 0.22f
        val mesh = if (c.isGem) gemMesh else coinMesh
        drawAt(mesh, c.x, cy, c.z, rotorAngle * 0.22f + c.id, emissive = 0.45f)
      }
    }

    // Draw Owned Property Floating Markers
    for (prop in BanglaWorldCatalog.properties) {
      if (ownedProperties.contains(prop.id) && Math3D.dist2D(playerPos.x, playerPos.z, prop.x, prop.z) <= cullRange) {
        val my = DhakaWorldBuilder.getTerrainHeight(prop.x, prop.z) + 9.2f + sin(rotorAngle * 0.2f) * 0.35f
        drawAt(propertyMarkerMesh, prop.x, my, prop.z, rotorAngle * 0.12f, emissive = 0.55f)
      }
    }

    // Draw Active Mission Beacon
    activeMission?.let { m ->
      val bx = if (!missionPickedUp) m.pickupX else m.dropX
      val bz = if (!missionPickedUp) m.pickupZ else m.dropZ
      val by = DhakaWorldBuilder.getTerrainHeight(bx, bz) + 0.2f + sin(rotorAngle * 0.2f) * 0.35f
      val tint = if (!missionPickedUp) floatArrayOf(0.1f, 0.95f, 0.45f) else floatArrayOf(1f, 0.25f, 0.25f)
      drawAt(beaconMesh, bx, by, bz, rotorAngle * 0.15f, emissive = 0.8f, tint = tint)
    }

    // Draw Custom GPS Waypoint Cyan Beacon
    val gpx = gpsWaypointX
    val gpz = gpsWaypointZ
    if (gpx != null && gpz != null) {
      val gy = DhakaWorldBuilder.getTerrainHeight(gpx, gpz) + 0.25f + sin(rotorAngle * 0.22f) * 0.4f
      drawAt(beaconMesh, gpx, gy, gpz, -rotorAngle * 0.18f, emissive = 0.9f, tint = floatArrayOf(0.05f, 0.85f, 1.0f))
    }

    // Draw Rain Streaks
    if (weatherMode == WeatherMode.RAIN && graphicsQuality != GraphicsQuality.LOW) {
      for (drop in rainDrops) {
        drawAt(rainDropMesh, playerPos.x + drop.x, playerPos.y + drop.y, playerPos.z + drop.z, 0f, emissive = 0.5f)
      }
    }
  }

  private fun drawCharacter(
    x: Float,
    y: Float,
    z: Float,
    yawRad: Float,
    cycle: Float,
    shirtHex: Long,
    pantsHex: Long,
    hasHelmet: Boolean,
    seatedMode: VehicleType?,
  ) {
    val pm = playerMeshes ?: return
    val shirtRgb = Math3D.colorToRgb(shirtHex)
    val pantsRgb = Math3D.colorToRgb(pantsHex)

    if (seatedMode == VehicleType.BICYCLE || seatedMode == VehicleType.RICKSHAW) {
      val torsoPitch = 14f
      val armPitch = -54f
      val pedalSwing = sin(cycle) * 24f
      val legBasePitch = -52f

      val headFwd = 0.12f
      val hx = x + sin(yawRad) * headFwd
      val hz = z + cos(yawRad) * headFwd
      drawTransformed(if (hasHelmet) pm.helmetMesh else pm.headMesh, hx, y + 1.32f, hz, yawRad, 6f, floatArrayOf(1f, 1f, 1f))
      drawTransformed(pm.torsoMesh, x, y + 0.98f, z, yawRad, torsoPitch, shirtRgb)

      val armX = cos(yawRad) * 0.36f
      val armZ = -sin(yawRad) * 0.36f
      val shFwd = 0.08f
      val sxOff = sin(yawRad) * shFwd
      val szOff = cos(yawRad) * shFwd
      drawTransformed(pm.armMesh, x + armX + sxOff, y + 1.18f, z + armZ + szOff, yawRad, armPitch, shirtRgb)
      drawTransformed(pm.armMesh, x - armX + sxOff, y + 1.18f, z - armZ + szOff, yawRad, armPitch, shirtRgb)

      val legX = cos(yawRad) * 0.17f
      val legZ = -sin(yawRad) * 0.17f
      drawTransformed(pm.legMesh, x + legX, y + 0.62f, z + legZ, yawRad, legBasePitch + pedalSwing, pantsRgb)
      drawTransformed(pm.legMesh, x - legX, y + 0.62f, z - legZ, yawRad, legBasePitch - pedalSwing, pantsRgb)
      return
    }

    val swing = sin(cycle) * 28f
    drawTransformed(if (hasHelmet) pm.helmetMesh else pm.headMesh, x, y + 1.38f, z, yawRad, 0f, floatArrayOf(1f, 1f, 1f))
    drawTransformed(pm.torsoMesh, x, y + 1.02f, z, yawRad, 0f, shirtRgb)

    val armX = cos(yawRad) * 0.38f
    val armZ = -sin(yawRad) * 0.38f
    drawTransformed(pm.armMesh, x + armX, y + 1.28f, z + armZ, yawRad, swing, shirtRgb)
    drawTransformed(pm.armMesh, x - armX, y + 1.28f, z - armZ, yawRad, -swing, shirtRgb)

    val legX = cos(yawRad) * 0.16f
    val legZ = -sin(yawRad) * 0.16f
    drawTransformed(pm.legMesh, x + legX, y + 0.68f, z + legZ, yawRad, -swing, pantsRgb)
    drawTransformed(pm.legMesh, x - legX, y + 0.68f, z - legZ, yawRad, swing, pantsRgb)
  }

  private fun drawTransformed(
    mesh: GpuMesh?,
    x: Float,
    y: Float,
    z: Float,
    yawRad: Float,
    pitchDeg: Float,
    tint: FloatArray,
  ) {
    if (mesh == null) return
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    Matrix.rotateM(modelMatrix, 0, Math.toDegrees(yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
    if (abs(pitchDeg) > 0.01f) {
      Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
    }
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMatrix, 0)
    GLES20.glUniform1f(shader.uEmissiveLoc, 0f)
    GLES20.glUniform3f(shader.uTintLoc, tint[0], tint[1], tint[2])
    mesh.draw(shader)
  }

  private fun drawAt(
    mesh: GpuMesh?,
    x: Float,
    y: Float,
    z: Float,
    yawRad: Float,
    emissive: Float,
    tint: FloatArray = floatArrayOf(1f, 1f, 1f),
  ) {
    if (mesh == null) return
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    if (abs(yawRad) > 0.0001f) {
      Matrix.rotateM(modelMatrix, 0, Math.toDegrees(yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
    }
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMatrix, 0)
    GLES20.glUniform1f(shader.uEmissiveLoc, emissive)
    GLES20.glUniform3f(shader.uTintLoc, tint[0], tint[1], tint[2])
    mesh.draw(shader)
  }
}
