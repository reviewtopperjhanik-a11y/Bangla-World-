package com.example.engine

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BanglaWorldCatalog
import com.example.game.CameraShowcaseMode
import com.example.game.CharacterHero
import com.example.game.CustomCityPackData
import com.example.game.GangCampInfo
import com.example.game.GraphicsQuality
import com.example.game.MissionDefinition
import com.example.game.OutfitType
import com.example.game.RaceChallengeDefinition
import com.example.game.VehicleType
import com.example.game.WeaponType
import com.example.game.WeatherMode
import com.example.game.WorldZone
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

fun maxHpForVehicle(type: VehicleType): Float = when (type) {
  VehicleType.TANK -> 600f
  VehicleType.BUS -> 360f
  VehicleType.CAR, VehicleType.HELICOPTER, VehicleType.PLANE -> 220f
  VehicleType.BOAT -> 200f
  VehicleType.CNG -> 160f
  VehicleType.MOTORBIKE -> 145f
  VehicleType.RICKSHAW, VehicleType.BICYCLE -> 110f
}

data class ParkedVehicle(
  val type: VehicleType,
  val pos: Vec3,
  var yawRad: Float,
  var speed: Float = 0f,
  val maxHp: Float = maxHpForVehicle(type),
  var hp: Float = maxHp,
  var wheelSpinDeg: Float = 0f,
  var steerDeg: Float = 0f,
)

data class SmokeParticle(
  val x: Float,
  var y: Float,
  val z: Float,
  var ageSec: Float,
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
  var hp: Float = 160f,
  var respawnTimer: Float = 0f,
  var hornPauseTimer: Float = 0f,
  var wheelSpinDeg: Float = 0f,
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
  var hp: Float = 100f,
  var respawnTimer: Float = 0f,
  var fleeTimer: Float = 0f,
  var fleeDirX: Float = 0f,
  var fleeDirZ: Float = 1f,
)

data class PoliceUnit(
  val pos: Vec3,
  var yawRad: Float,
  var hp: Float,
  val isCar: Boolean,
  val isTank: Boolean = false,
  var speed: Float = 0f,
  var fireCooldown: Float = 0.9f,
  var walkCycle: Float = 0f,
)

data class GangAgent(
  val campId: String,
  val pos: Vec3,
  var yawRad: Float,
  var hp: Float,
  val maxHp: Float,
  val isBoss: Boolean,
  val bossNameBn: String,
  var fireCooldown: Float = 1.1f,
  var walkCycle: Float = 0f,
)

data class MetroTrainState(
  val lineId: Int,
  val lineLabelBn: String,
  val fixedCoord: Float,
  val deckY: Float,
  val alongZ: Boolean,
  val minCoord: Float,
  val maxCoord: Float,
  val stationCoords: List<Float>,
  var pos: Float,
  var dir: Float,
  var pauseTimer: Float,
)

data class Projectile(
  val pos: Vec3,
  var dirX: Float,
  var dirY: Float,
  var dirZ: Float,
  val speed: Float,
  val damage: Int,
  val fromPlayer: Boolean,
  val explosiveRadius: Float,
  var lifeSec: Float,
  val gravity: Float = 0f,
  val isGrenade: Boolean = false,
)

data class ExplosionEffect(
  val x: Float,
  val y: Float,
  val z: Float,
  var ageSec: Float,
  val maxRadius: Float,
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
  val healthDelta: Float = 0f,
  val collectedCoins: Int,
  val collectedGems: Int,
  val crimeCommittedCount: Int = 0,
  val lootTakaEarned: Int = 0,
  val policeDownedCount: Int = 0,
  val shotFiredLight: Boolean = false,
  val shotFiredHeavy: Boolean = false,
  val explosionTriggered: Boolean = false,
  val policeNearPlayer: Boolean = false,
  val policePositions: List<Pair<Float, Float>> = emptyList(),
  val isAiming: Boolean = false,
  val hasTargetLock: Boolean = false,
  val lockedTargetLabel: String? = null,
  val ammoInMag: Int = 0,
  val ammoReserve: Int = 0,
  val reloadProgress: Float = 0f,
  val hitConfirmed: Boolean = false,
  val reloadedEvent: Boolean = false,
  val vehicleHp: Float = 0f,
  val vehicleMaxHp: Float = 0f,
  val nearRepairGarage: Boolean = false,
  val nearHeistSpotId: String? = null,
  val nearHeistSpotName: String? = null,
  val heistProgress: Float = 0f,
  val heistCooldownSec: Int = 0,
  val heistCompletedRewardTaka: Int = 0,
  val heistCompletedWantedStars: Int = 0,
  val missionEvent: MissionProgressEvent?,
  val zoneBlockedEvent: WorldZone?,
  val zoneNotDownloadedEvent: WorldZone? = null,
  val waypointReachedEvent: Boolean = false,
  val trafficHitEvent: Boolean = false,
  val ridingMetroLineName: String? = null,
  val activeBossName: String? = null,
  val activeBossHp: Float = 0f,
  val activeBossMaxHp: Float = 0f,
  val clearedCampEventId: String? = null,
  val clearedCampRewardTaka: Int = 0,
  val clearedCampRewardGems: Int = 0,
  val raceCheckpointReachedEvent: Boolean = false,
  val raceCompletedId: String? = null,
  val stuntJumpName: String? = null,
  val rideSharePickedUpEvent: Boolean = false,
  val rideShareCompletedFare: Int = 0,
  val rideShareTargetLabel: String? = null,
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
  data object CycleTargetLock : EngineCommand()
  data object DodgeRoll : EngineCommand()
  data object ReloadWeapon : EngineCommand()
  data object RepairCurrentVehicle : EngineCommand()
  data object StartHeist : EngineCommand()
  data object RefillAllAmmo : EngineCommand()
  data object RestartIntro : EngineCommand()
  data object RespawnAtHospital : EngineCommand()
  data class SetQuality(val quality: GraphicsQuality) : EngineCommand()
  data class UpdateMapPacks(
    val installedZones: Set<WorldZone>,
    val customPacks: List<CustomCityPackData>,
  ) : EngineCommand()
  data class StartRace(val race: RaceChallengeDefinition) : EngineCommand()
  data object CancelRace : EngineCommand()
  data object StartRideShare : EngineCommand()
  data object CancelRideShare : EngineCommand()
  data object TriggerHornScatter : EngineCommand()
  data class SyncClearedCamps(val clearedIds: Set<String>) : EngineCommand()
}

class BanglaWorldRenderer(
  private val context: Context? = null,
  private val onTelemetry: (EngineTelemetry) -> Unit,
) : GLSurfaceView.Renderer {

  private companion object {
    const val WORLD_MIN_X = BanglaWorldCatalog.WORLD_MIN_X
    const val WORLD_MAX_X = BanglaWorldCatalog.WORLD_MAX_X
    const val WORLD_MIN_Z = BanglaWorldCatalog.WORLD_MIN_Z
    const val WORLD_MAX_Z = BanglaWorldCatalog.WORLD_MAX_Z
  }

  private lateinit var shader: ShaderProgram
  private lateinit var texturedShader: TexturedShaderProgram
  private var streetAtlasTexId: Int = 0
  private var worldBuild: WorldBuildResult? = null
  private var worldTexturedMesh: TexturedGpuMesh? = null
  private var vehicleMeshes: Map<VehicleType, VehicleMeshSet> = emptyMap()
  private var vehicleDecalMeshes: Map<VehicleType, TexturedGpuMesh> = emptyMap()
  private var playerMeshes: PlayerMeshSet? = null
  private var metroTrainMesh: GpuMesh? = null
  private var grenadeMesh: GpuMesh? = null
  private var aerialRingMesh: GpuMesh? = null
  private var beaconMesh: GpuMesh? = null
  private var rainDropMesh: GpuMesh? = null
  private var coinMesh: GpuMesh? = null
  private var gemMesh: GpuMesh? = null
  private var propertyMarkerMesh: GpuMesh? = null
  private var skyDomeMesh: GpuMesh? = null
  private var policeCarMesh: GpuMesh? = null
  private var weaponMesh: GpuMesh? = null
  private var bulletMesh: GpuMesh? = null
  private var explosionMesh: GpuMesh? = null
  private var fanBladeMesh: GpuMesh? = null
  private var smokePuffMesh: GpuMesh? = null
  private var shaderTimeSec = 0f
  private var rainMix = 0f
  private var surfaceAspectRatio = 16f / 9f
  private var currentFovDeg = 56f

  private val projMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)
  private val modelMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)

  @Volatile var joyX: Float = 0f
  @Volatile var joyY: Float = 0f
  @Volatile var throttleInput: Float = 0f
  @Volatile var ascendInput: Float = 0f
  @Volatile var fireInput: Boolean = false
  @Volatile var nitroBoostActive: Boolean = false
  @Volatile var sprintActive: Boolean = false
  @Volatile var vehicleSpeedLevel: Int = 1
  @Volatile var camYawOffset: Float = 0.35f
  @Volatile var camPitch: Float = 0.34f
  @Volatile var timeOfDayHours: Float = 9.5f
  @Volatile var autoDayNight: Boolean = true
  @Volatile var weatherMode: WeatherMode = WeatherMode.CLEAR
  @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
  @Volatile var cameraShowcaseMode: CameraShowcaseMode = CameraShowcaseMode.INTRO_FLYOVER
  @Volatile var equippedOutfit: OutfitType = OutfitType.CASUAL
  @Volatile var equippedCharacter: CharacterHero = CharacterHero.HERO_1
  @Volatile var useGlbCharacter: Boolean = true
  @Volatile var equippedWeapon: WeaponType = WeaponType.FIST

  private var glbModel: GlbCharacterModel? = null
  private var loadedGlbHero: CharacterHero? = null
  private var loadingGlbHero: CharacterHero? = null
  private val glbLoaderExecutor = Executors.newSingleThreadExecutor()
  private val pendingGlbAsset = AtomicReference<Pair<CharacterHero, GlbPreparedAsset>?>(null)
  private var sportsCarGlb: GlbStaticModel? = null
  private var sportsCarLoading: Boolean = false
  private val pendingSportsCarAsset = AtomicReference<GlbStaticPreparedAsset?>(null)
  private var playerMoveSpeedRatio: Float = 0f
  private var playerCurrentSpeed: Float = 0f
  private var isPlayerAirborne: Boolean = false
  @Volatile var wantedStars: Int = 0
  @Volatile var isWasted: Boolean = false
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
  @Volatile var aimModeActive: Boolean = false

  val commandQueue = ConcurrentLinkedQueue<EngineCommand>()

  // Player state (GL Thread)
  private val playerPos = Vec3(0f, 0f, 16f)
  private var playerVelY = 0f
  private var playerYaw = PI.toFloat()
  private var walkCycle = 0f
  private var currentVehicleIdx: Int? = null
  private var ridingMetro = false
  private var rotorAngle = 0f
  private var introClockSec = 0f
  private var playerFireCooldown = 0f
  private var punchAnimTimer = 0f
  private var lockedTargetCycle = 0
  private var currentAimTargetPos: Vec3? = null
  private var currentAimTargetLocked = false
  private var currentAimTargetLabel: String? = null
  private var dodgeStaminaCostPending = 0f

  // Ammo, Reload, Recoil, Shake & Heist states
  private val ammoInMagMap = mutableMapOf<WeaponType, Int>()
  private val ammoReserveMap = mutableMapOf<WeaponType, Int>()
  private var lastEquippedWeapon: WeaponType = WeaponType.FIST
  private var reloadTimer = 0f
  private var reloadTotal = 0f
  private var cameraShakeMag = 0f
  private var recoilPitchKick = 0f
  private var activeHeistSpotId: String? = null
  private var heistProgressTimer = 0f
  private val heistCooldowns = mutableMapOf<String, Float>()
  private val smokeParticles = mutableListOf<SmokeParticle>()
  private var smokeEmitAccum = 0f

  init {
    for (w in WeaponType.entries) {
      if (w.magSize > 0) {
        ammoInMagMap[w] = w.magSize
        ammoReserveMap[w] = w.reserveMax
      }
    }
  }

  // 3-Line Dhaka Mega Metro Trains (MRT-6, MRT-1, MRT-5)
  private val metroTrains = listOf(
    MetroTrainState(
      lineId = 0,
      lineLabelBn = "MRT-6 (উত্তরা ↔ কমলাপুর)",
      fixedCoord = DhakaWorldBuilder.METRO_6_TRACK_X,
      deckY = DhakaWorldBuilder.METRO_6_DECK_Y,
      alongZ = true,
      minCoord = -260f,
      maxCoord = 192f,
      stationCoords = listOf(-254f, -185f, -138f, -90f, 25f, 114f, 186f),
      pos = -90f,
      dir = 1f,
      pauseTimer = 1.8f,
    ),
    MetroTrainState(
      lineId = 1,
      lineLabelBn = "MRT-1 (এয়ারপোর্ট ↔ বাড্ডা)",
      fixedCoord = DhakaWorldBuilder.METRO_1_TRACK_Z,
      deckY = DhakaWorldBuilder.METRO_1_DECK_Y,
      alongZ = false,
      minCoord = -224f,
      maxCoord = 264f,
      stationCoords = listOf(-218f, -168f, -46f, 55f, 155f, 258f),
      pos = -46f,
      dir = 1f,
      pauseTimer = 2.4f,
    ),
    MetroTrainState(
      lineId = 2,
      lineLabelBn = "MRT-5 (গুলশান ↔ যাত্রাবাড়ী)",
      fixedCoord = DhakaWorldBuilder.METRO_5_TRACK_X,
      deckY = DhakaWorldBuilder.METRO_5_DECK_Y,
      alongZ = true,
      minCoord = -142f,
      maxCoord = 176f,
      stationCoords = listOf(-138f, -80f, 10f, 98f, 170f),
      pos = 10f,
      dir = -1f,
      pauseTimer = 1.5f,
    ),
  )
  private var ridingMetroLineIdx = 0
  private var lastBoardedMetroSpot: MetroStationSpot? = null

  // Stunt ramp air physics, Gang camps, Races & Ride-Share state
  private var vehicleAirOffsetY = 0f
  private var vehicleAirVelY = 0f
  private var activeStuntRampName: String? = null
  private var vehiclePeakAirHeight = 0f
  private var pendingStuntJumpName: String? = null

  private val gangAgents = mutableListOf<GangAgent>()
  private val clearedGangCampIds = mutableSetOf<String>()
  private var pendingClearedCampEvent: GangCampInfo? = null

  private var activeRace: RaceChallengeDefinition? = null
  private var raceCheckpointIdx = 0
  private var pendingRaceCheckpoint = false
  private var pendingRaceCompletedId: String? = null

  private var rideShareActive = false
  private var rideSharePickedUp = false
  private var rideSharePickupX = 0f
  private var rideSharePickupZ = 0f
  private var rideShareDropX = 0f
  private var rideShareDropZ = 0f
  private var rideShareFare = 0
  private var rideShareTargetLabel: String? = null
  private var pendingRideSharePickedUp = false
  private var pendingRideShareCompletedFare = 0

  private val camPos = Vec3(26f, 22f, -124f)
  private val camLookAt = Vec3(0f, 8f, -80f)

  // Vehicles distributed cleanly along roads across all Bangladesh divisions
  private val baseWorldVehicles = listOf(
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-4.0f, 0f, 10f), 0.1f),
    ParkedVehicle(VehicleType.BICYCLE, Vec3(4.0f, 0f, 14f), -0.3f),
    ParkedVehicle(VehicleType.MOTORBIKE, Vec3(5.2f, 0f, 4f), -0.2f),
    ParkedVehicle(VehicleType.CNG, Vec3(-4.0f, 0f, -8f), 0f),
    ParkedVehicle(VehicleType.CAR, Vec3(4.0f, 0f, -20f), 3.14f),
    ParkedVehicle(VehicleType.BUS, Vec3(-4.0f, 0f, 68f), 0f),
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(58f, 0f, 82f), 1.2f),
    ParkedVehicle(VehicleType.BICYCLE, Vec3(54f, 0f, -16f), -1.5f),
    ParkedVehicle(VehicleType.MOTORBIKE, Vec3(198f, 0f, -22f), -1.57f),   // Hatirjheel-Gulshan superbike
    ParkedVehicle(VehicleType.MOTORBIKE, Vec3(584f, 0f, 800f), 0f),       // Cox's Bazar Marine Drive bike
    ParkedVehicle(VehicleType.CNG, Vec3(-156f, 0f, 34f), 1.57f),          // Mirpur Stadium gate
    ParkedVehicle(VehicleType.CAR, Vec3(178f, 0f, 80f), -1.57f),          // Motijheel Shapla Chattar
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-108f, 0f, 138f), 0.2f),     // New Market
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-241f, 0f, -18f), 0f),        // Mohammadpur
    ParkedVehicle(VehicleType.CNG, Vec3(-321f, 0f, -135f), 0f),            // Gabtoli Terminal
    ParkedVehicle(VehicleType.CAR, Vec3(25f, 0f, -234f), 1.57f),           // Uttara Diabari
    ParkedVehicle(VehicleType.CNG, Vec3(245f, 0f, -154f), 1.57f),          // Bashundhara / Badda
    ParkedVehicle(VehicleType.BUS, Vec3(268f, 0f, 168f), 3.14f),           // Jatrabari
    ParkedVehicle(VehicleType.BICYCLE, Vec3(-85f, 0f, 174f), 0.5f),        // Chawkbazar Old Dhaka
    ParkedVehicle(VehicleType.BOAT, Vec3(-95f, -0.25f, 226f), 1.57f),    // Sadarghat Buriganga
    ParkedVehicle(VehicleType.BOAT, Vec3(-55f, -0.25f, 460f), 2.9f),     // Mighty Padma
    ParkedVehicle(VehicleType.BOAT, Vec3(690f, -0.25f, 880f), 1.2f),     // Cox's Bazar shore
    ParkedVehicle(VehicleType.BOAT, Vec3(105f, -0.25f, 1120f), 0.5f),    // Kuakata sea
    ParkedVehicle(VehicleType.TANK, Vec3(-162f, 0f, -162f), 0.7f),       // Dhaka Cantonment / Airport apron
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
    WorldCollectible(32, -245f, -20f, true),  // Mohammadpur Town Gem
    WorldCollectible(33, -325f, -135f, false),// Gabtoli Coin
    WorldCollectible(34, 25f, -238f, true),   // Uttara Diabari Gem
    WorldCollectible(35, 244f, -150f, false), // Bashundhara Coin
    WorldCollectible(36, 272f, 178f, true),   // Jatrabari Gem
    WorldCollectible(37, -96f, 172f, false),  // Chawkbazar Alley Coin
    WorldCollectible(38, 28f, 134f, true),    // Wari Alley Gem
    WorldCollectible(39, -126f, -68f, false), // Dhanmondi Alley Coin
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
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-2.8f, 0f, 5f), 0f, -15f, 195f, 1f, 5.2f, alongZ = true),
    AiTrafficAgent(VehicleType.CNG, Vec3(2.8f, 0f, 120f), 3.14f, -15f, 195f, -1f, 9.5f, alongZ = true),
    AiTrafficAgent(VehicleType.BUS, Vec3(-2.8f, 0f, 65f), 0f, -15f, 195f, 1f, 8.2f, alongZ = true),
    // Dhaka West Sangsad Bypass & North Highway
    AiTrafficAgent(VehicleType.CAR, Vec3(-74f, 0f, -90f), 0f, -145f, -25f, 1f, 11.5f, alongZ = true),
    AiTrafficAgent(VehicleType.CNG, Vec3(2.8f, 0f, -260f), 3.14f, -660f, -155f, -1f, 11.0f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(-2.8f, 0f, -520f), 0f, -660f, -155f, 1f, 13.5f, alongZ = true),
    // Dhaka East-West Highway & Hatirjheel Bridge (z = -20)
    AiTrafficAgent(VehicleType.CAR, Vec3(10f, 0f, -22.2f), 1.57f, -135f, 430f, 1f, 12.5f, alongZ = false),
    AiTrafficAgent(VehicleType.CNG, Vec3(250f, 0f, -17.8f), -1.57f, -135f, 430f, -1f, 9.8f, alongZ = false),
    AiTrafficAgent(VehicleType.CAR, Vec3(-280f, 0f, -22.2f), 1.57f, -455f, -5f, 1f, 13.5f, alongZ = false),
    // DU - Shaheed Minar - Cumilla - Chattogram Road (z = 85)
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(25f, 0f, 87.2f), 1.57f, -135f, 205f, 1f, 5.4f, alongZ = false),
    AiTrafficAgent(VehicleType.BUS, Vec3(280f, 0f, 82.8f), -1.57f, 220f, 455f, -1f, 10.5f, alongZ = false),
    // Dhaka Mirpur West Ave (x = -145), Gulshan-Motijheel East Ave (x = 215) & Uttara Blvd (z = -150)
    AiTrafficAgent(VehicleType.BUS, Vec3(-142.8f, 0f, -80f), 0f, -140f, 140f, 1f, 9.0f, alongZ = true),
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-147.2f, 0f, 90f), 3.14f, -135f, 140f, -1f, 5.4f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(212.8f, 0f, -40f), 0f, -140f, 140f, 1f, 11.5f, alongZ = true),
    AiTrafficAgent(VehicleType.CNG, Vec3(217.2f, 0f, 110f), 3.14f, -140f, 140f, -1f, 9.5f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(-80f, 0f, -147.8f), 1.57f, -140f, 135f, 1f, 12.0f, alongZ = false),
    // Expanded Dhaka West (Mohammadpur / Gabtoli), North (Uttara / Diabari), East (Badda / Jatrabari) & Old Dhaka
    AiTrafficAgent(VehicleType.CNG, Vec3(-242.8f, 0f, -80f), 0f, -145f, 195f, 1f, 9.5f, alongZ = true),
    AiTrafficAgent(VehicleType.BUS, Vec3(-322.8f, 0f, -110f), 0f, -230f, 195f, 1f, 9.0f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(269.8f, 0f, 30f), 3.14f, -230f, 195f, -1f, 11.0f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(-40f, 0f, -235.8f), 1.57f, -138f, 268f, 1f, 11.5f, alongZ = false),
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-220f, 0f, 87.2f), 1.57f, -355f, -130f, 1f, 5.4f, alongZ = false),
    AiTrafficAgent(VehicleType.CNG, Vec3(-200f, 0f, 150.2f), 1.57f, -350f, 60f, 1f, 9.2f, alongZ = false),
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-283.5f, 0f, 10f), 0f, -225f, 190f, 1f, 5.2f, alongZ = true),
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(242.5f, 0f, -100f), 3.14f, -255f, 190f, -1f, 5.3f, alongZ = true),
    // Padma Bridge Live Highway Traffic (climbs 85u ramp -> crosses 270u span -> descends!)
    AiTrafficAgent(VehicleType.BUS, Vec3(-3.2f, 0f, 310f), 0f, 255f, 725f, 1f, 11.5f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(3.2f, 0f, 560f), 3.14f, 255f, 725f, -1f, 14.0f, alongZ = true),
    // Regional Highways
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-457.5f, 0f, -120f), 0f, -310f, -25f, 1f, 5.3f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(-310f, 0f, -322.2f), 1.57f, -450f, -165f, 1f, 12.5f, alongZ = false),
    AiTrafficAgent(VehicleType.CNG, Vec3(437.5f, 0f, -150f), 0f, -205f, -25f, 1f, 9.5f, alongZ = true),
    AiTrafficAgent(VehicleType.CAR, Vec3(457.5f, 0f, 280f), 0f, 95f, 680f, 1f, 13.0f, alongZ = true),
    AiTrafficAgent(VehicleType.BUS, Vec3(-120f, 0f, 817.8f), 1.57f, -350f, 110f, 1f, 11.0f, alongZ = false),
    AiTrafficAgent(VehicleType.CAR, Vec3(577.5f, 0f, 820f), 0f, 705f, 1020f, 1f, 12.0f, alongZ = true),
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
    // Expanded Dhaka Alleys & Outer Districts
    NpcPedestrian(Vec3(-241f, 0f, -28f), 0f, -241f, -58f, -241f, 10f, true, 2.3f, 0.4f, 0xFFE65100, 0xFF212121),
    NpcPedestrian(Vec3(-321f, 0f, -140f), 0f, -321f, -175f, -321f, -110f, true, 2.4f, 1.2f, 0xFF1565C0, 0xFFEDE8DF),
    NpcPedestrian(Vec3(25f, 0f, -234f), 1.57f, -10f, -234f, 65f, -234f, true, 2.2f, 0.9f, 0xFF008751, 0xFF1F3A5F),
    NpcPedestrian(Vec3(240f, 0f, -146f), 1.57f, 218f, -146f, 268f, -146f, true, 2.3f, 1.7f, 0xFFD86C70, 0xFF263238),
    NpcPedestrian(Vec3(268f, 0f, 158f), 0f, 268f, 128f, 268f, 176f, true, 2.2f, 0.5f, 0xFFF4B400, 0xFF3E2723),
    NpcPedestrian(Vec3(-94f, 0f, 168f), 1.57f, -124f, 168f, -64f, 168f, true, 2.1f, 1.1f, 0xFF2E7D32, 0xFF212121),
    NpcPedestrian(Vec3(-123f, 0f, -65f), 1.57f, -140f, -65f, -96f, -65f, true, 2.0f, 0.2f, 0xFF7B1FA2, 0xFFEDE8DF),
    NpcPedestrian(Vec3(30f, 0f, 131f), 1.57f, 6f, 131f, 56f, 131f, true, 2.2f, 1.4f, 0xFF00897B, 0xFF263238),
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
  private var pendingHealthDelta = 0f
  private var pendingCrimes = 0
  private var pendingLootTaka = 0
  private var pendingPoliceDowned = 0
  private var pendingShotLight = false
  private var pendingShotHeavy = false
  private var pendingExplosion = false
  private var pendingHitConfirmed = false
  private var pendingReloadedEvent = false
  private var pendingHeistRewardTaka = 0
  private var pendingHeistWantedStars = 0
  private var lastBlockedNoticeTime = 0L
  private var lastTrafficHitTime = 0L

  private var worldVehicles = mutableListOf<ParkedVehicle>()
  private var collectibles = mutableListOf<WorldCollectible>()
  private var aiTraffic = listOf<AiTrafficAgent>()
  private var pedestrians = mutableListOf<NpcPedestrian>()
  private val policeUnits = mutableListOf<PoliceUnit>()
  private val projectiles = mutableListOf<Projectile>()
  private val explosions = mutableListOf<ExplosionEffect>()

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
    syncGangAgents()
  }

  private fun syncGangAgents() {
    gangAgents.clear()
    for (camp in BanglaWorldCatalog.gangCamps) {
      if (!installedZones.contains(camp.zone)) continue
      if (clearedGangCampIds.contains(camp.id)) continue
      for (i in 0 until camp.guardCount) {
        val ang = (i * 2.0 * PI / maxOf(1, camp.guardCount)).toFloat()
        val gx = camp.x + cos(ang) * 4.8f
        val gz = camp.z + sin(ang) * 4.8f
        val gy = DhakaWorldBuilder.getTerrainHeight(gx, gz)
        gangAgents.add(
          GangAgent(
            campId = camp.id,
            pos = Vec3(gx, gy, gz),
            yawRad = ang + PI.toFloat(),
            hp = 110f,
            maxHp = 110f,
            isBoss = false,
            bossNameBn = camp.bossNameBn,
            fireCooldown = 0.8f + i * 0.25f,
          ),
        )
      }
      val bossHp = 340f
      gangAgents.add(
        GangAgent(
          campId = camp.id,
          pos = Vec3(camp.x, DhakaWorldBuilder.getTerrainHeight(camp.x, camp.z), camp.z),
          yawRad = 0f,
          hp = bossHp,
          maxHp = bossHp,
          isBoss = true,
          bossNameBn = camp.bossNameBn,
          fireCooldown = 1.0f,
        ),
      )
    }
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
    texturedShader = TexturedShaderProgram()
    streetAtlasTexId = StreetSignAtlas.createStreetAtlasTexture()
    rebuildWorldMeshes(graphicsQuality)
    syncDynamicEntitiesForInstalledPacks()
    vehicleMeshes = DynamicMeshFactory.buildAllVehicleMeshes()
    vehicleDecalMeshes = StreetSignAtlas.buildVehicleDecalMeshes()
    playerMeshes = DynamicMeshFactory.buildPlayerMeshSet()
    glbModel = null
    loadedGlbHero = null
    loadingGlbHero = null
    pendingGlbAsset.set(null)
    sportsCarGlb = null
    sportsCarLoading = false
    pendingSportsCarAsset.set(null)
    ensureGlbCharacterReady()
    metroTrainMesh = DynamicMeshFactory.buildMetroTrainMesh()
    grenadeMesh = DynamicMeshFactory.buildGrenadeMesh()
    aerialRingMesh = DynamicMeshFactory.buildAerialRingMesh()
    beaconMesh = DynamicMeshFactory.buildBeaconMesh()
    rainDropMesh = DynamicMeshFactory.buildRainDropMesh()
    coinMesh = DynamicMeshFactory.buildCoinMesh()
    gemMesh = DynamicMeshFactory.buildGemMesh()
    propertyMarkerMesh = DynamicMeshFactory.buildPropertyMarkerMesh()
    policeCarMesh = DynamicMeshFactory.buildPoliceCarMesh()
    weaponMesh = DynamicMeshFactory.buildWeaponMesh()
    bulletMesh = DynamicMeshFactory.buildBulletMesh()
    explosionMesh = DynamicMeshFactory.buildExplosionMesh()
    fanBladeMesh = MeshBuilder(512).apply {
      addCylinder(0f, 0f, 0f, 0.08f, 0.08f, 0.08f, 6, 0xFFCBD5E1)
      for (i in 0 until 3) {
        val ang = (i * 2.0 * PI / 3.0).toFloat()
        addBox(sin(ang) * 0.24f, 0f, cos(ang) * 0.24f, 0.09f, 0.025f, 0.42f, 0xFF94A3B8, yawRad = ang)
      }
    }.buildGpuMesh()
    smokePuffMesh = MeshBuilder(512).apply {
      addDome(0f, 0f, 0f, 0.45f, 7, 4, 0xFF64748B)
      addBox(0f, -0.05f, 0f, 0.56f, 0.36f, 0.56f, 0xFF475569)
    }.buildGpuMesh()
    skyDomeMesh = MeshBuilder(4096).apply {
      addDome(0f, -24f, 0f, 540f, 24, 10, 0xFFFFFFFF)
    }.buildGpuMesh()
    lastFrameNs = System.nanoTime()
  }

  private fun rebuildWorldMeshes(quality: GraphicsQuality) {
    worldBuild?.let {
      it.staticMesh.dispose()
      it.waterMesh.dispose()
      it.nightLightsMesh.dispose()
    }
    worldTexturedMesh?.dispose()
    val built = DhakaWorldBuilder.buildWorld(
      includeExtraDetail = quality != GraphicsQuality.LOW,
      installedZones = installedZones,
      customPacks = customPacks,
    )
    worldBuild = built
    worldTexturedMesh = StreetSignAtlas.buildWorldTexturedSigns(
      installedZones = installedZones,
      extraDetail = quality != GraphicsQuality.LOW,
      dynamicSigns = built.signPlacements,
    )
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    GLES20.glViewport(0, 0, width, height)
    surfaceAspectRatio = width.toFloat() / maxOf(1, height).toFloat()
    Matrix.perspectiveM(projMatrix, 0, currentFovDeg, surfaceAspectRatio, 0.4f, 1100f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val nowNs = System.nanoTime()
    val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastFrameNs = nowNs

    shaderTimeSec = (shaderTimeSec + dt) % 3600f
    val targetRain = if (weatherMode == WeatherMode.RAIN) 1f else 0f
    rainMix += (targetRain - rainMix) * minOf(1f, dt * 2.2f)

    processCommands()
    ensureGlbCharacterReady()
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
      stepResult.collectedGems > 0 ||
      stepResult.crimeCommittedCount > 0 ||
      stepResult.lootTakaEarned > 0 ||
      stepResult.policeDownedCount > 0 ||
      stepResult.healthDelta < -0.5f ||
      stepResult.shotFiredLight ||
      stepResult.shotFiredHeavy ||
      stepResult.explosionTriggered ||
      stepResult.hitConfirmed ||
      stepResult.reloadedEvent ||
      stepResult.heistCompletedRewardTaka > 0 ||
      stepResult.clearedCampEventId != null ||
      stepResult.raceCheckpointReachedEvent ||
      stepResult.raceCompletedId != null ||
      stepResult.stuntJumpName != null ||
      stepResult.rideSharePickedUpEvent ||
      stepResult.rideShareCompletedFare > 0
    ) {
      telemetryAccum = 0f
      pendingCoins = 0
      pendingGems = 0
      pendingHealthDelta = 0f
      pendingCrimes = 0
      pendingLootTaka = 0
      pendingPoliceDowned = 0
      pendingShotLight = false
      pendingShotHeavy = false
      pendingExplosion = false
      pendingHitConfirmed = false
      pendingReloadedEvent = false
      pendingHeistRewardTaka = 0
      pendingHeistWantedStars = 0
      pendingClearedCampEvent = null
      pendingRaceCheckpoint = false
      pendingRaceCompletedId = null
      pendingStuntJumpName = null
      pendingRideSharePickedUp = false
      pendingRideShareCompletedFare = 0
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
          joyX = 0f
          joyY = 0f
          throttleInput = 0f
          aimModeActive = false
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
          joyX = 0f
          joyY = 0f
          throttleInput = 0f
          aimModeActive = false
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
          joyX = 0f
          joyY = 0f
          throttleInput = 0f
          ascendInput = 0f
          nitroBoostActive = false
          fireInput = false
          aimModeActive = false
          if (ridingMetro) {
            ridingMetro = false
            val train = metroTrains[ridingMetroLineIdx]
            val exitSpot = worldBuild?.metroStationSpots
              ?.filter { it.lineId == ridingMetroLineIdx }
              ?.minByOrNull { spot ->
                val coord = if (train.alongZ) spot.trackZ else spot.trackX
                abs(coord - train.pos)
              } ?: lastBoardedMetroSpot
            if (exitSpot != null) {
              playerPos.x = exitSpot.groundX
              playerPos.z = exitSpot.groundZ
            } else if (train.alongZ) {
              playerPos.x = train.fixedCoord + 9.5f
              playerPos.z = train.pos.coerceIn(train.minCoord, train.maxCoord)
            } else {
              playerPos.x = train.pos.coerceIn(train.minCoord, train.maxCoord)
              playerPos.z = train.fixedCoord + 9.5f
            }
            pushOutWorld(playerPos, 0.65f)
            playerPos.y = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
            playerVelY = 0f
          } else if (currentVehicleIdx != null) {
            val v = worldVehicles[currentVehicleIdx!!]
            val groundAtVeh = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
            if (!v.type.isAircraft || playerPos.y <= groundAtVeh + 2.8f) {
              v.speed = 0f
              vehicleAirOffsetY = 0f
              vehicleAirVelY = 0f
              activeStuntRampName = null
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
            val nearestSpot = worldBuild?.metroStationSpots?.minByOrNull {
              Math3D.dist2D(playerPos.x, playerPos.z, it.groundX, it.groundZ)
            }
            val distToStation = nearestSpot?.let {
              Math3D.dist2D(playerPos.x, playerPos.z, it.groundX, it.groundZ)
            } ?: Float.MAX_VALUE

            val nearestTrainPair = metroTrains.mapIndexed { idx, t ->
              val tx = if (t.alongZ) t.fixedCoord else t.pos
              val tz = if (t.alongZ) t.pos else t.fixedCoord
              idx to Math3D.dist2D(playerPos.x, playerPos.z, tx, tz)
            }.minByOrNull { it.second }

            val distToTrain = nearestTrainPair?.second ?: Float.MAX_VALUE

            if (distToStation < 14.5f || distToTrain < 18.5f) {
              val lineIdx = if (distToStation < 14.5f && nearestSpot != null) {
                nearestSpot.lineId
              } else {
                nearestTrainPair?.first ?: 0
              }
              val train = metroTrains[lineIdx]
              if (distToStation < 14.5f && nearestSpot != null) {
                lastBoardedMetroSpot = nearestSpot
                val targetCoord = if (train.alongZ) nearestSpot.trackZ else nearestSpot.trackX
                if (abs(train.pos - targetCoord) > 18f) {
                  train.pos = targetCoord
                  train.pauseTimer = 2.4f
                }
              }
              ridingMetro = true
              ridingMetroLineIdx = lineIdx
              playerPos.x = if (train.alongZ) train.fixedCoord else train.pos
              playerPos.y = train.deckY + 0.9f
              playerPos.z = if (train.alongZ) train.pos else train.fixedCoord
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
                vehicleAirOffsetY = 0f
                vehicleAirVelY = 0f
                activeStuntRampName = null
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
        is EngineCommand.CycleTargetLock -> {
          lockedTargetCycle += 1
        }
        is EngineCommand.DodgeRoll -> {
          if (currentVehicleIdx == null && !ridingMetro && !isWasted && stamina >= 12f) {
            val hasJoy = sqrt(joyX * joyX + joyY * joyY) > 0.15f
            val dashAngle = if (hasJoy) {
              camYawOffset + kotlin.math.atan2(-joyX, -joyY)
            } else {
              playerYaw + PI.toFloat() * 0.5f
            }
            val dashStep = 2.8f
            val nx = (playerPos.x + sin(dashAngle) * dashStep).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
            val nz = (playerPos.z + cos(dashAngle) * dashStep).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
            if (isCoordAllowed(nx, nz) && !DhakaWorldBuilder.isWaterAt(nx, nz)) {
              playerPos.x = nx
              playerPos.z = nz
              pushOutWorld(playerPos, 0.65f)
              val ground = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
              if (playerPos.y <= ground + 0.25f) {
                playerVelY = 3.6f
              }
              dodgeStaminaCostPending += 12f
              punchAnimTimer = 0.22f
            }
          }
        }
        is EngineCommand.ReloadWeapon -> {
          val w = equippedWeapon
          if (currentVehicleIdx == null && !ridingMetro && !isWasted && w.magSize > 0 && reloadTimer <= 0f) {
            val curMag = ammoInMagMap[w] ?: w.magSize
            val curRes = ammoReserveMap[w] ?: w.reserveMax
            if (curMag < w.magSize && curRes > 0) {
              reloadTotal = w.reloadSec
              reloadTimer = w.reloadSec
              fireInput = false
            }
          }
        }
        is EngineCommand.RepairCurrentVehicle -> {
          val vIdx = currentVehicleIdx
          if (vIdx != null) {
            val v = worldVehicles[vIdx]
            v.hp = v.maxHp
          }
        }
        is EngineCommand.StartHeist -> {
          if (currentVehicleIdx == null && !ridingMetro && !isWasted && activeHeistSpotId == null) {
            val spot = worldBuild?.heistSpots?.minByOrNull {
              Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z)
            }
            if (spot != null && Math3D.dist2D(playerPos.x, playerPos.z, spot.x, spot.z) < 7.5f) {
              if ((heistCooldowns[spot.id] ?: 0f) <= 0f) {
                activeHeistSpotId = spot.id
                heistProgressTimer = 0f
              }
            }
          }
        }
        is EngineCommand.RefillAllAmmo -> {
          for (w in WeaponType.entries) {
            if (w.magSize > 0) {
              ammoInMagMap[w] = w.magSize
              ammoReserveMap[w] = w.reserveMax
            }
          }
          reloadTimer = 0f
          reloadTotal = 0f
        }
        is EngineCommand.RestartIntro -> {
          introClockSec = 0f
          aimModeActive = false
          camPos.x = 26f; camPos.y = 22f; camPos.z = -124f
          camLookAt.x = 0f; camLookAt.y = 8f; camLookAt.z = -80f
        }
        is EngineCommand.RespawnAtHospital -> {
          currentVehicleIdx = null
          ridingMetro = false
          activeHeistSpotId = null
          heistProgressTimer = 0f
          reloadTimer = 0f
          reloadTotal = 0f
          policeUnits.clear()
          projectiles.clear()
          explosions.clear()
          fireInput = false
          aimModeActive = false
          joyX = 0f
          joyY = 0f
          throttleInput = 0f
          val hospX = -24f
          val hospZ = 108f
          if (isCoordAllowed(hospX, hospZ)) {
            playerPos.x = hospX
            playerPos.z = hospZ
          } else {
            playerPos.x = 0f
            playerPos.z = 16f
          }
          pushOutWorld(playerPos, 0.65f)
          playerPos.y = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
          playerVelY = 0f
          playerYaw = PI.toFloat()
          camYawOffset = PI.toFloat()
        }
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
        is EngineCommand.StartRace -> {
          activeRace = cmd.race
          raceCheckpointIdx = 0
          val firstCp = cmd.race.checkpoints.firstOrNull()
          if (firstCp != null) {
            gpsWaypointX = firstCp.x
            gpsWaypointZ = firstCp.z
            if (Math3D.dist2D(playerPos.x, playerPos.z, firstCp.x, firstCp.z) > 120f) {
              val sx = (firstCp.x - 14f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
              val sz = (firstCp.z - 14f).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
              currentVehicleIdx?.let { vIdx ->
                val v = worldVehicles[vIdx]
                v.pos.x = sx
                v.pos.z = sz
                v.pos.y = if (cmd.race.isAerialRings) 16f else DhakaWorldBuilder.getTerrainHeight(sx, sz)
                v.speed = 0f
                playerPos.x = sx; playerPos.y = v.pos.y; playerPos.z = sz
              } ?: run {
                playerPos.x = sx; playerPos.z = sz
                playerPos.y = DhakaWorldBuilder.getTerrainHeight(sx, sz)
              }
            }
          }
        }
        is EngineCommand.CancelRace -> {
          activeRace = null
          raceCheckpointIdx = 0
        }
        is EngineCommand.StartRideShare -> {
          val playerZone = zoneAt(playerPos.x, playerPos.z)
          val zoneLandmarks = BanglaWorldCatalog.landmarks.filter { installedZones.contains(it.zone) }
          val nearRoadSpot = BanglaWorldCatalog.roadNetwork
            .filter { zoneAt(it.cx, it.cz) == playerZone }
            .minByOrNull { Math3D.dist2D(playerPos.x, playerPos.z, it.cx, it.cz) }
          val px = ((nearRoadSpot?.cx ?: playerPos.x) * 0.35f + playerPos.x * 0.65f + 12f).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          val pz = ((nearRoadSpot?.cz ?: playerPos.z) * 0.35f + playerPos.z * 0.65f + 8f).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
          val destCandidates = zoneLandmarks.filter {
            val d = Math3D.dist2D(px, pz, it.x, it.z)
            d in 95f..360f
          }.ifEmpty { zoneLandmarks.filter { Math3D.dist2D(px, pz, it.x, it.z) > 45f } }
          val dest = destCandidates.randomOrNull() ?: BanglaWorldCatalog.landmarks.first()
          val tripDist = Math3D.dist2D(px, pz, dest.x, dest.z)
          rideSharePickupX = px
          rideSharePickupZ = pz
          rideShareDropX = dest.x
          rideShareDropZ = dest.z
          rideShareFare = (320 + (tripDist * 2.4f).toInt()).coerceIn(350, 1450)
          rideShareTargetLabel = dest.nameBn
          rideSharePickedUp = false
          rideShareActive = true
        }
        is EngineCommand.CancelRideShare -> {
          rideShareActive = false
          rideSharePickedUp = false
          rideShareTargetLabel = null
        }
        is EngineCommand.TriggerHornScatter -> {
          scarePedestriansNear(playerPos.x, playerPos.z, 18f, 3.6f)
          for (agent in aiTraffic) {
            if (agent.respawnTimer > 0f) continue
            if (Math3D.dist2D(playerPos.x, playerPos.z, agent.pos.x, agent.pos.z) < 20f) {
              agent.hornPauseTimer = 1.9f
            }
          }
        }
        is EngineCommand.SyncClearedCamps -> {
          clearedGangCampIds.clear()
          clearedGangCampIds.addAll(cmd.clearedIds)
          syncGangAgents()
        }
      }
    }
  }

  private fun scarePedestriansNear(ox: Float, oz: Float, radius: Float, duration: Float) {
    for (npc in pedestrians) {
      if (npc.respawnTimer > 0f) continue
      val dx = npc.pos.x - ox
      val dz = npc.pos.z - oz
      val d = sqrt(dx * dx + dz * dz)
      if (d < radius && d > 0.05f) {
        npc.fleeTimer = maxOf(npc.fleeTimer, duration)
        npc.fleeDirX = dx / d
        npc.fleeDirZ = dz / d
      }
    }
  }

  private fun updateSimulation(dt: Float): EngineTelemetry {
    if (autoDayNight) {
      timeOfDayHours = (timeOfDayHours + dt * 0.08f) % 24f
    }
    rotorAngle = (rotorAngle + dt * 16f) % (2f * PI.toFloat())

    // 1. Update 3-Line Dhaka Mega Metro Trains (MRT-6, MRT-1, MRT-5)
    for (train in metroTrains) {
      if (train.pauseTimer > 0f) {
        train.pauseTimer -= dt
      } else {
        val prevPos = train.pos
        train.pos += train.dir * 22f * dt
        for (sc in train.stationCoords) {
          if ((prevPos < sc && train.pos >= sc) || (prevPos > sc && train.pos <= sc)) {
            train.pos = sc
            train.pauseTimer = 2.4f
            if (sc >= train.stationCoords.last() - 1f) train.dir = -1f
            if (sc <= train.stationCoords.first() + 1f) train.dir = 1f
            break
          }
        }
        if (train.pos > train.maxCoord) { train.pos = train.maxCoord; train.dir = -1f }
        if (train.pos < train.minCoord) { train.pos = train.minCoord; train.dir = 1f }
      }
    }

    // 2. Update AI Traffic (follows bridge ramps + yields to player/horn/ahead traffic)
    for (agentIdx in aiTraffic.indices) {
      val agent = aiTraffic[agentIdx]
      if (agent.respawnTimer > 0f) {
        agent.respawnTimer = (agent.respawnTimer - dt).coerceAtLeast(0f)
        if (agent.respawnTimer == 0f) agent.hp = 160f
        continue
      }
      if (agent.hornPauseTimer > 0f) {
        agent.hornPauseTimer = (agent.hornPauseTimer - dt).coerceAtLeast(0f)
        continue
      }
      val step = agent.speed * dt
      val nextX = if (agent.alongZ) agent.pos.x else agent.pos.x + agent.dir * step
      val nextZ = if (agent.alongZ) agent.pos.z + agent.dir * step else agent.pos.z

      val distToPlayer = Math3D.dist2D(nextX, nextZ, playerPos.x, playerPos.z)
      val blockRadius = agent.type.collisionRadius + (currentVehicleIdx?.let { worldVehicles[it].type.collisionRadius } ?: 0.8f) + 1.8f
      if (distToPlayer < blockRadius && abs(agent.pos.y - playerPos.y) < 3.0f) {
        continue
      }
      var trafficBlocked = false
      for (otherIdx in aiTraffic.indices) {
        if (otherIdx == agentIdx) continue
        val other = aiTraffic[otherIdx]
        if (other.respawnTimer > 0f) continue
        if (Math3D.dist2D(nextX, nextZ, other.pos.x, other.pos.z) < agent.type.collisionRadius + other.type.collisionRadius + 1.5f) {
          trafficBlocked = true
          break
        }
      }
      if (trafficBlocked) continue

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
      agent.wheelSpinDeg = (agent.wheelSpinDeg + step * 172.7f) % 360f
    }

    // 3. Update Animated NPC Pedestrians (patrol + panic flee from horn/gunfire)
    for (npc in pedestrians) {
      if (npc.respawnTimer > 0f) {
        npc.respawnTimer = (npc.respawnTimer - dt).coerceAtLeast(0f)
        if (npc.respawnTimer == 0f) {
          npc.hp = 100f
          npc.fleeTimer = 0f
        }
        continue
      }
      if (npc.fleeTimer > 0f) {
        npc.fleeTimer = (npc.fleeTimer - dt).coerceAtLeast(0f)
        val runSpeed = npc.walkSpeed * 1.85f
        val desiredYaw = kotlin.math.atan2(npc.fleeDirX, npc.fleeDirZ)
        npc.yawRad = Math3D.lerpAngle(npc.yawRad, desiredYaw, dt * 10f)
        val nx = (npc.pos.x + npc.fleeDirX * runSpeed * dt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
        val nz = (npc.pos.z + npc.fleeDirZ * runSpeed * dt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
        if (!DhakaWorldBuilder.isWaterAt(nx, nz)) {
          npc.pos.x = nx
          npc.pos.z = nz
          pushOutWorld(npc.pos, 0.55f)
        }
        npc.walkCycle += dt * runSpeed * 1.55f
        npc.pos.y = DhakaWorldBuilder.getTerrainHeight(npc.pos.x, npc.pos.z)
        continue
      }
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
          npc.walkCycle += dt * npc.walkSpeed * 1.55f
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

    val isGameplayActive = cameraShowcaseMode == CameraShowcaseMode.GAMEPLAY
    val vIdx = currentVehicleIdx
    if (!isGameplayActive || isWasted) {
      walkCycle = 0f
      playerMoveSpeedRatio = 0f
      playerCurrentSpeed = 0f
      isPlayerAirborne = false
    } else if (ridingMetro) {
      val activeTrain = metroTrains[ridingMetroLineIdx]
      playerPos.x = if (activeTrain.alongZ) activeTrain.fixedCoord else activeTrain.pos
      playerPos.y = activeTrain.deckY + 0.9f
      playerPos.z = if (activeTrain.alongZ) activeTrain.pos else activeTrain.fixedCoord
      playerYaw = if (activeTrain.alongZ) {
        if (activeTrain.dir > 0) 0f else PI.toFloat()
      } else {
        if (activeTrain.dir > 0) PI.toFloat() * 0.5f else -PI.toFloat() * 0.5f
      }
      speedKmh = if (activeTrain.pauseTimer > 0f) 0 else 65
    } else if (vIdx != null) {
      val v = worldVehicles[vIdx]
      val forwardInput = when {
        abs(throttleInput) > 0.05f -> throttleInput
        abs(joyY) > 0.05f -> -joyY
        else -> 0f
      }
      val steerInput = joyX

      val canMove = !v.type.usesFuel || fuel > 0.5f
      val upgradeMult = 1f + (vehicleSpeedLevel - 1) * 0.16f
      val nitroMult = if (nitroBoostActive && canMove) 1.38f else 1.0f
      val baseSpd = if (canMove) v.type.maxSpeed else v.type.maxSpeed * 0.28f
      val maxSpd = baseSpd * upgradeMult * nitroMult

      val effectiveForward = if (nitroBoostActive && abs(forwardInput) < 0.05f) 1.0f else forwardInput
      if (abs(effectiveForward) > 0.05f) {
        v.speed = Math3D.lerp(v.speed, effectiveForward * maxSpd, dt * 2.4f)
        if (v.type.usesFuel && fuel > 0f) {
          fuelDelta = -dt * (if (nitroBoostActive) 2.0f else 1.0f)
        } else if (!v.type.usesFuel) {
          staminaDelta = -dt * (if (nitroBoostActive) 2.0f else 1.1f)
        }
      } else {
        v.speed = Math3D.lerp(v.speed, 0f, dt * 2.2f)
      }

      val turnFactor = if (v.type.isAircraft) 1.4f else if (abs(v.speed) > 0.4f) 1.85f else 0.7f
      v.yawRad -= steerInput * turnFactor * dt
      v.steerDeg = Math3D.lerp(v.steerDeg, -steerInput * 26f, dt * 8f)
      v.wheelSpinDeg = (v.wheelSpinDeg + v.speed * dt * 172.7f) % 360f

      val totalMove = abs(v.speed) * dt
      val subSteps = ceil((totalMove / 0.45f).toDouble()).toInt().coerceIn(1, 6)
      val subDt = dt / subSteps

      if (v.type.isAircraft) {
        v.pos.x = (v.pos.x + sin(v.yawRad) * v.speed * dt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
        v.pos.z = (v.pos.z + cos(v.yawRad) * v.speed * dt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
        val ground = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
        if (abs(ascendInput) > 0.05f) {
          v.pos.y = (v.pos.y + ascendInput * 12f * dt).coerceIn(ground, 72f)
        } else if (v.type == VehicleType.PLANE && abs(v.speed) > 12f && v.pos.y < ground + 14f) {
          v.pos.y += 4.8f * dt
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
            if (agent.respawnTimer > 0f) continue
            if (abs(v.pos.y - agent.pos.y) > 3.0f) continue
            val combined = v.type.collisionRadius + agent.type.collisionRadius
            if (v.type.isTank && abs(v.speed) > 3f) {
              if (Math3D.dist2D(v.pos.x, v.pos.z, agent.pos.x, agent.pos.z) < combined + 0.5f) {
                agent.hp = 0f
                agent.respawnTimer = 32f
                explosions.add(ExplosionEffect(agent.pos.x, agent.pos.y + 1.0f, agent.pos.z, 0f, 5.2f))
                pendingExplosion = true
                pendingCrimes += 1
                pendingLootTaka += 110
              }
            } else if (Math3D.pushOutCircle(v.pos, agent.pos.x, agent.pos.z, combined)) {
              collidedAny = true
              if (abs(v.speed) > 14f) trafficHit = true
            }
          }

          if (!v.type.isWatercraft) {
            val baseTerrain = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
            var rampElevation = 0f
            for (ramp in BanglaWorldCatalog.stuntRamps) {
              val dx = v.pos.x - ramp.x
              val dz = v.pos.z - ramp.z
              val localFwd = dx * sin(ramp.yawRad) + dz * cos(ramp.yawRad)
              val localRight = dx * cos(ramp.yawRad) - dz * sin(ramp.yawRad)
              if (abs(localRight) <= 3.1f && localFwd in -4.8f..4.8f) {
                val frac = ((localFwd + 4.8f) / 9.6f).coerceIn(0f, 1f)
                val h = frac * 3.2f
                if (h > rampElevation) {
                  rampElevation = h
                  if (frac > 0.72f && abs(v.speed) >= 11f && vehicleAirOffsetY <= 0.45f) {
                    vehicleAirVelY = maxOf(vehicleAirVelY, (abs(v.speed) * 0.36f).coerceIn(7.5f, 14.5f))
                    activeStuntRampName = ramp.nameBn
                  }
                }
              }
            }
            if (vehicleAirOffsetY > 0f || vehicleAirVelY > 0f) {
              vehicleAirVelY -= 21f * subDt
              vehicleAirOffsetY += vehicleAirVelY * subDt
              vehiclePeakAirHeight = maxOf(vehiclePeakAirHeight, vehicleAirOffsetY)
              if (vehicleAirOffsetY <= rampElevation) {
                vehicleAirOffsetY = rampElevation
                if (vehicleAirVelY < -2f && vehiclePeakAirHeight > 2.3f && activeStuntRampName != null) {
                  pendingStuntJumpName = activeStuntRampName
                }
                vehicleAirVelY = 0f
                vehiclePeakAirHeight = 0f
                activeStuntRampName = null
              }
            } else {
              vehicleAirOffsetY = rampElevation
            }
            v.pos.y = baseTerrain + vehicleAirOffsetY
          }
        }
        if (collidedAny) {
          if (abs(v.speed) > 9f && !v.type.isTank) {
            v.hp = (v.hp - abs(v.speed) * 0.85f).coerceAtLeast(0f)
            cameraShakeMag = maxOf(cameraShakeMag, 0.14f)
          }
          v.speed *= if (v.type.isTank) 0.85f else 0.62f
        }
      }

      if (v.hp < v.maxHp * 0.45f && v.hp > 0f) {
        smokeEmitAccum += dt
        if (smokeEmitAccum >= 0.14f) {
          smokeEmitAccum = 0f
          smokeParticles.add(
            SmokeParticle(
              x = v.pos.x + (Random.nextFloat() - 0.5f) * 0.7f,
              y = v.pos.y + 1.15f,
              z = v.pos.z + (Random.nextFloat() - 0.5f) * 0.7f,
              ageSec = 0f,
            ),
          )
        }
      }

      if (v.hp <= 0f) {
        triggerExplosionAt(v.pos.x, v.pos.y + 1.0f, v.pos.z, 6.0f, 35, fromPlayer = false)
        cameraShakeMag = maxOf(cameraShakeMag, 0.55f)
        v.speed = 0f
        v.hp = v.maxHp
        currentVehicleIdx = null
        if (v.type.isWatercraft) {
          val dry = findNearestDrySpot(v.pos.x, v.pos.z)
          playerPos.x = dry.x
          playerPos.z = dry.z
        } else {
          playerPos.x = (v.pos.x + cos(v.yawRad) * (v.type.collisionRadius + 1.3f)).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          playerPos.z = (v.pos.z - sin(v.yawRad) * (v.type.collisionRadius + 1.3f)).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
        }
        playerPos.y = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
        pushOutWorld(playerPos, 0.65f)
        playerYaw = v.yawRad
        speedKmh = 0
      } else {
        playerPos.x = v.pos.x
        playerPos.y = v.pos.y
        playerPos.z = v.pos.z
        playerYaw = v.yawRad
        speedKmh = (abs(v.speed) * 3.2f).toInt()
        playerMoveSpeedRatio = 0f
        playerCurrentSpeed = 0f
        isPlayerAirborne = false
        if (!v.type.usesFuel && abs(v.speed) > 0.5f) {
          walkCycle += dt * abs(v.speed) * 0.95f
        }
      }
    } else {
      // On-foot Movement with camera-relative screen directions, realistic Walk vs Sprint gait & O(1) spatial grid collision
      val mag = sqrt(joyX * joyX + joyY * joyY).coerceAtMost(1f)
      if (mag > 0.08f) {
        val wantsRun = (sprintActive || mag > 0.72f) && stamina > 8f && !aimModeActive
        val walkMax = 3.05f
        val runMax = if (stamina > 8f) 5.55f else 3.25f
        val targetSpeed = if (wantsRun) {
          runMax * mag
        } else {
          val walkFrac = if (sprintActive) mag else (mag / 0.72f).coerceAtMost(1f)
          walkMax * walkFrac
        }
        playerCurrentSpeed = Math3D.lerp(playerCurrentSpeed, targetSpeed, dt * 8.5f)

        // Camera looks along (sin(camYawOffset), 0, cos(camYawOffset)) with up=(0,1,0).
        // Screen right is (-cos(camYawOffset), 0, +sin(camYawOffset)) = angle (camYawOffset - PI/2),
        // hence -joyX aligns joyX > 0 (right) with screen right!
        val inputAngle = kotlin.math.atan2(-joyX, -joyY)
        val worldAngle = camYawOffset + inputAngle
        playerYaw = Math3D.lerpAngle(playerYaw, worldAngle, dt * 9.5f)

        val totalStep = playerCurrentSpeed * dt
        val subSteps = ceil((totalStep / 0.35f).toDouble()).toInt().coerceIn(1, 3)
        val subDt = dt / subSteps

        for (s in 0 until subSteps) {
          val nextX = (playerPos.x + sin(worldAngle) * playerCurrentSpeed * subDt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          val nextZ = (playerPos.z + cos(worldAngle) * playerCurrentSpeed * subDt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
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
            if (agent.respawnTimer > 0f) continue
            if (abs(playerPos.y - agent.pos.y) < 2.5f) {
              Math3D.pushOutCircle(playerPos, agent.pos.x, agent.pos.z, agent.type.collisionRadius + 0.45f)
            }
          }
          for (npc in pedestrians) {
            if (npc.respawnTimer > 0f) continue
            if (abs(playerPos.y - npc.pos.y) < 2.0f) {
              Math3D.pushOutCircle(playerPos, npc.pos.x, npc.pos.z, 0.72f)
            }
          }
        }
        val cadenceFactor = if (playerCurrentSpeed > 3.25f) 1.62f else 1.85f
        walkCycle += dt * playerCurrentSpeed * cadenceFactor
        playerMoveSpeedRatio = if (playerCurrentSpeed <= walkMax) {
          (playerCurrentSpeed / walkMax) * 0.48f
        } else {
          0.48f + ((playerCurrentSpeed - walkMax) / (runMax - walkMax).coerceAtLeast(0.1f)).coerceIn(0f, 1f) * 0.52f
        }
        staminaDelta = if (wantsRun) -dt * 2.1f else dt * 0.45f
        speedKmh = (playerCurrentSpeed * 3.5f).toInt()
      } else {
        playerCurrentSpeed = Math3D.lerp(playerCurrentSpeed, 0f, dt * 11.5f)
        if (playerCurrentSpeed < 0.12f) {
          playerCurrentSpeed = 0f
          playerMoveSpeedRatio = 0f
        } else {
          playerMoveSpeedRatio = (playerCurrentSpeed / 3.05f * 0.48f).coerceIn(0f, 0.48f)
          walkCycle += dt * playerCurrentSpeed * 1.6f
        }
        if (aimModeActive) {
          playerYaw = Math3D.lerpAngle(playerYaw, camYawOffset, dt * 11f)
        }
      }

      if (dodgeStaminaCostPending > 0f) {
        staminaDelta -= dodgeStaminaCostPending
        dodgeStaminaCostPending = 0f
      }

      val ground = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
      playerVelY -= 19f * dt
      playerPos.y += playerVelY * dt
      if (playerPos.y <= ground) {
        playerPos.y = ground
        playerVelY = 0f
      }
      isPlayerAirborne = playerPos.y > ground + 0.22f
    }

    // 5. Camera controller: Intro Flyover, Lobby Character Orbit, or Gameplay Orbit
    when (cameraShowcaseMode) {
      CameraShowcaseMode.INTRO_FLYOVER -> {
        introClockSec += dt
        val p = (introClockSec / 6.5f).coerceIn(0f, 1f)
        val tCamX: Float; val tCamY: Float; val tCamZ: Float
        val tLookX: Float; val tLookY: Float; val tLookZ: Float
        when {
          p < 0.38f -> {
            val u = p / 0.38f
            tCamX = Math3D.lerp(28f, -26f, u)
            tCamY = Math3D.lerp(22f, 15f, u)
            tCamZ = Math3D.lerp(-128f, -54f, u)
            tLookX = Math3D.lerp(0f, 2f, u)
            tLookY = Math3D.lerp(8f, 6f, u)
            tLookZ = Math3D.lerp(-80f, -72f, u)
          }
          p < 0.72f -> {
            val u = (p - 0.38f) / 0.34f
            tCamX = Math3D.lerp(-26f, 22f, u)
            tCamY = Math3D.lerp(15f, 10.5f, u)
            tCamZ = Math3D.lerp(-54f, -14f, u)
            tLookX = Math3D.lerp(2f, 45f, u)
            tLookY = Math3D.lerp(6f, 3.5f, u)
            tLookZ = Math3D.lerp(-72f, 12f, u)
          }
          else -> {
            val u = (p - 0.72f) / 0.28f
            tCamX = Math3D.lerp(22f, playerPos.x + 3.6f, u)
            tCamY = Math3D.lerp(10.5f, playerPos.y + 2.4f, u)
            tCamZ = Math3D.lerp(-14f, playerPos.z + 4.4f, u)
            tLookX = Math3D.lerp(45f, playerPos.x, u)
            tLookY = Math3D.lerp(3.5f, playerPos.y + 1.4f, u)
            tLookZ = Math3D.lerp(12f, playerPos.z, u)
          }
        }
        camPos.x = Math3D.lerp(camPos.x, tCamX, dt * 4.5f)
        camPos.y = Math3D.lerp(camPos.y, tCamY, dt * 4.5f)
        camPos.z = Math3D.lerp(camPos.z, tCamZ, dt * 4.5f)
        camLookAt.x = Math3D.lerp(camLookAt.x, tLookX, dt * 4.5f)
        camLookAt.y = Math3D.lerp(camLookAt.y, tLookY, dt * 4.5f)
        camLookAt.z = Math3D.lerp(camLookAt.z, tLookZ, dt * 4.5f)
      }
      CameraShowcaseMode.LOBBY_ORBIT -> {
        val orbitAngle = camYawOffset + sin(shaderTimeSec * 0.35f) * 0.08f
        val orbitPitch = camPitch.coerceIn(0.10f, 0.70f)
        val orbitDist = 4.6f
        val tCamX = playerPos.x - sin(orbitAngle) * cos(orbitPitch) * orbitDist
        val tCamZ = playerPos.z - cos(orbitAngle) * cos(orbitPitch) * orbitDist
        val tCamY = playerPos.y + 1.25f + sin(orbitPitch) * orbitDist * 0.72f
        val rightX = cos(orbitAngle) * 0.45f
        val rightZ = -sin(orbitAngle) * 0.45f
        camPos.x = Math3D.lerp(camPos.x, tCamX, dt * 6.5f)
        camPos.y = Math3D.lerp(camPos.y, tCamY, dt * 6.5f)
        camPos.z = Math3D.lerp(camPos.z, tCamZ, dt * 6.5f)
        camLookAt.x = Math3D.lerp(camLookAt.x, playerPos.x + rightX, dt * 7f)
        camLookAt.y = Math3D.lerp(camLookAt.y, playerPos.y + 1.18f, dt * 7f)
        camLookAt.z = Math3D.lerp(camLookAt.z, playerPos.z + rightZ, dt * 7f)
      }
      CameraShowcaseMode.GAMEPLAY -> {
        val drivingTank = vIdx != null && worldVehicles[vIdx].type.isTank
        val footAiming = vIdx == null && !ridingMetro && aimModeActive
        val camDist = when {
          ridingMetro -> 22f
          vIdx != null && worldVehicles[vIdx].type.isAircraft -> 16.5f
          drivingTank && aimModeActive -> 7.6f
          vIdx != null && worldVehicles[vIdx].type == VehicleType.MOTORBIKE -> 6.4f
          vIdx != null -> 9.6f
          footAiming && equippedWeapon == WeaponType.SNIPER -> 1.55f
          footAiming -> 4.0f
          else -> 6.8f
        }
        if (vIdx != null && abs(worldVehicles[vIdx].speed) > 1.0f && !(drivingTank && aimModeActive)) {
          camYawOffset = Math3D.lerpAngle(camYawOffset, playerYaw, dt * 1.8f)
        }
        val lookAngle = camYawOffset
        val shoulderShift = if (footAiming && equippedWeapon == WeaponType.SNIPER) 0.15f else if (footAiming) 0.52f else 0f
        val lookOffsetX = -cos(lookAngle) * shoulderShift
        val lookOffsetZ = sin(lookAngle) * shoulderShift
        val lookHeight = when {
          footAiming -> 1.56f
          drivingTank -> 2.05f
          else -> 1.5f
        }
        val targetLookX = playerPos.x + lookOffsetX
        val targetLookY = playerPos.y + lookHeight
        val targetLookZ = playerPos.z + lookOffsetZ

        val effectivePitch = (camPitch + recoilPitchKick).coerceIn(0.08f, 1.25f)
        val targetCamX = targetLookX - sin(lookAngle) * cos(effectivePitch) * camDist
        val targetCamZ = targetLookZ - cos(lookAngle) * cos(effectivePitch) * camDist
        val targetCamY = playerPos.y + (if (footAiming) 1.75f else 2.0f) + sin(effectivePitch) * camDist

        camPos.x = Math3D.lerp(camPos.x, targetCamX, dt * 8.5f)
        camPos.y = Math3D.lerp(camPos.y, targetCamY, dt * 8.5f)
        camPos.z = Math3D.lerp(camPos.z, targetCamZ, dt * 8.5f)
        camLookAt.x = targetLookX
        camLookAt.y = targetLookY
        camLookAt.z = targetLookZ
      }
    }

    // Smooth Sniper optical scope FOV zoom
    val desiredFov = if (cameraShowcaseMode == CameraShowcaseMode.GAMEPLAY &&
      vIdx == null && !ridingMetro && aimModeActive && equippedWeapon == WeaponType.SNIPER
    ) 24f else 56f
    if (abs(currentFovDeg - desiredFov) > 0.15f) {
      currentFovDeg = Math3D.lerp(currentFovDeg, desiredFov, dt * 10f)
      Matrix.perspectiveM(projMatrix, 0, currentFovDeg, surfaceAspectRatio, 0.4f, 1100f)
    }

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
    val nearStation = worldBuild?.metroStationSpots?.any {
      Math3D.dist2D(playerPos.x, playerPos.z, it.groundX, it.groundZ) < 14.5f
    } ?: false
    val nearRepair = worldBuild?.repairGarages?.any { Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z) < 9.5f } ?: false

    // Tick heist cooldowns, smoke particles & camera shake
    cameraShakeMag = (cameraShakeMag - dt * 3.8f).coerceAtLeast(0f)
    recoilPitchKick = (recoilPitchKick - dt * 0.24f).coerceAtLeast(0f)
    val smokeIter = smokeParticles.iterator()
    while (smokeIter.hasNext()) {
      val sp = smokeIter.next()
      sp.y += dt * 2.5f
      sp.ageSec += dt
      if (sp.ageSec > 1.25f) smokeIter.remove()
    }
    val cdIter = heistCooldowns.entries.iterator()
    while (cdIter.hasNext()) {
      val entry = cdIter.next()
      val nextCd = entry.value - dt
      if (nextCd <= 0f) cdIter.remove() else entry.setValue(nextCd)
    }

    var nearHeistId: String? = null
    var nearHeistName: String? = null
    var nearHeistCdSec = 0
    if (vIdx == null && !ridingMetro && !isWasted) {
      val spot = worldBuild?.heistSpots?.minByOrNull {
        Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z)
      }
      if (spot != null && Math3D.dist2D(playerPos.x, playerPos.z, spot.x, spot.z) < 7.5f) {
        nearHeistId = spot.id
        nearHeistName = spot.nameBn
        nearHeistCdSec = ceil((heistCooldowns[spot.id] ?: 0f).toDouble()).toInt()
      }
    }

    val activeSpotId = activeHeistSpotId
    if (activeSpotId != null) {
      val activeSpot = worldBuild?.heistSpots?.firstOrNull { it.id == activeSpotId }
      if (!isGameplayActive || isWasted || vIdx != null || ridingMetro || activeSpot == null ||
        Math3D.dist2D(playerPos.x, playerPos.z, activeSpot.x, activeSpot.z) > 8.5f
      ) {
        activeHeistSpotId = null
        heistProgressTimer = 0f
      } else {
        heistProgressTimer += dt
        if (heistProgressTimer >= 3.5f) {
          heistCooldowns[activeSpot.id] = 90f
          pendingHeistRewardTaka += activeSpot.rewardTaka
          pendingHeistWantedStars = maxOf(pendingHeistWantedStars, activeSpot.wantedStars)
          pendingCrimes += 1
          cameraShakeMag = maxOf(cameraShakeMag, 0.25f)
          activeHeistSpotId = null
          heistProgressTimer = 0f
        }
      }
    }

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

    // 10B. Active Street Race / Aerial Ring Challenge check
    val race = activeRace
    if (race != null && isGameplayActive && !isWasted) {
      val cp = race.checkpoints.getOrNull(raceCheckpointIdx)
      if (cp != null) {
        val hitDist2D = Math3D.dist2D(playerPos.x, playerPos.z, cp.x, cp.z)
        val hitY = abs(playerPos.y - cp.y)
        val ok = if (race.isAerialRings) (hitDist2D < 10.5f && hitY < 9.5f) else (hitDist2D < 9.5f)
        if (ok) {
          if (raceCheckpointIdx + 1 < race.checkpoints.size) {
            raceCheckpointIdx += 1
            val nextCp = race.checkpoints[raceCheckpointIdx]
            gpsWaypointX = nextCp.x
            gpsWaypointZ = nextCp.z
            pendingRaceCheckpoint = true
          } else {
            pendingRaceCompletedId = race.id
            activeRace = null
            raceCheckpointIdx = 0
            gpsWaypointX = null
            gpsWaypointZ = null
          }
        }
      }
    }

    // 10C. Active Ride-Share Mode check
    if (rideShareActive && isGameplayActive && !isWasted) {
      if (!rideSharePickedUp) {
        val drivingPassengerVeh = vIdx != null && !worldVehicles[vIdx].type.isAircraft && !worldVehicles[vIdx].type.isWatercraft && !worldVehicles[vIdx].type.isTank
        if (drivingPassengerVeh && Math3D.dist2D(playerPos.x, playerPos.z, rideSharePickupX, rideSharePickupZ) < 8.5f) {
          rideSharePickedUp = true
          pendingRideSharePickedUp = true
        }
      } else {
        if (Math3D.dist2D(playerPos.x, playerPos.z, rideShareDropX, rideShareDropZ) < 9.5f) {
          pendingRideShareCompletedFare = rideShareFare
          rideShareActive = false
          rideSharePickedUp = false
          rideShareTargetLabel = null
        }
      }
    }

    // 5B. Combat: Player Weapons, Tank Cannon, Police Chase, Gang Camps & Projectiles
    updateCombatAndPolice(dt, isGameplayActive, vIdx)

    if (pendingShotLight || pendingShotHeavy || pendingExplosion) {
      scarePedestriansNear(playerPos.x, playerPos.z, 24f, 5.2f)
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
    val policeNearby = policeUnits.any {
      Math3D.dist2D(it.pos.x, it.pos.z, playerPos.x, playerPos.z) < 55f
    }

    val activeBoss = gangAgents
      .filter { it.isBoss && it.hp > 0f && Math3D.dist2D(it.pos.x, it.pos.z, playerPos.x, playerPos.z) < 48f }
      .minByOrNull { Math3D.dist2D(it.pos.x, it.pos.z, playerPos.x, playerPos.z) }

    val activeVehicle = currentVehicleIdx?.let { worldVehicles[it] }
    val curWeapon = equippedWeapon
    val curMag = if (curWeapon.magSize > 0) (ammoInMagMap[curWeapon] ?: curWeapon.magSize) else 0
    val curRes = if (curWeapon.magSize > 0) (ammoReserveMap[curWeapon] ?: curWeapon.reserveMax) else 0
    val reloadProg = if (reloadTotal > 0f && reloadTimer > 0f) {
      ((reloadTotal - reloadTimer) / reloadTotal).coerceIn(0f, 1f)
    } else {
      0f
    }
    val heistProg = if (activeHeistSpotId != null) (heistProgressTimer / 3.5f).coerceIn(0f, 1f) else 0f

    return EngineTelemetry(
      playerX = playerPos.x,
      playerY = playerPos.y,
      playerZ = playerPos.z,
      playerYawRad = playerYaw,
      speedKmh = speedKmh,
      currentVehicle = activeVehicle?.type,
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
      healthDelta = pendingHealthDelta,
      collectedCoins = pendingCoins,
      collectedGems = pendingGems,
      crimeCommittedCount = pendingCrimes,
      lootTakaEarned = pendingLootTaka,
      policeDownedCount = pendingPoliceDowned,
      shotFiredLight = pendingShotLight,
      shotFiredHeavy = pendingShotHeavy,
      explosionTriggered = pendingExplosion,
      policeNearPlayer = policeNearby,
      policePositions = if (policeUnits.isEmpty()) emptyList() else policeUnits.map { it.pos.x to it.pos.z },
      isAiming = aimModeActive,
      hasTargetLock = currentAimTargetLocked,
      lockedTargetLabel = currentAimTargetLabel,
      ammoInMag = curMag,
      ammoReserve = curRes,
      reloadProgress = reloadProg,
      hitConfirmed = pendingHitConfirmed,
      reloadedEvent = pendingReloadedEvent,
      vehicleHp = activeVehicle?.hp ?: 0f,
      vehicleMaxHp = activeVehicle?.maxHp ?: 0f,
      nearRepairGarage = nearRepair,
      nearHeistSpotId = nearHeistId,
      nearHeistSpotName = nearHeistName,
      heistProgress = heistProg,
      heistCooldownSec = nearHeistCdSec,
      heistCompletedRewardTaka = pendingHeistRewardTaka,
      heistCompletedWantedStars = pendingHeistWantedStars,
      missionEvent = missionEvent,
      zoneBlockedEvent = emitBlocked,
      zoneNotDownloadedEvent = emitNotDownloaded,
      waypointReachedEvent = waypointReached,
      trafficHitEvent = emitTrafficHit,
      ridingMetroLineName = if (ridingMetro) metroTrains[ridingMetroLineIdx].lineLabelBn else null,
      activeBossName = activeBoss?.bossNameBn,
      activeBossHp = activeBoss?.hp ?: 0f,
      activeBossMaxHp = activeBoss?.maxHp ?: 0f,
      clearedCampEventId = pendingClearedCampEvent?.id,
      clearedCampRewardTaka = pendingClearedCampEvent?.rewardTaka ?: 0,
      clearedCampRewardGems = pendingClearedCampEvent?.rewardGems ?: 0,
      raceCheckpointReachedEvent = pendingRaceCheckpoint,
      raceCompletedId = pendingRaceCompletedId,
      stuntJumpName = pendingStuntJumpName,
      rideSharePickedUpEvent = pendingRideSharePickedUp,
      rideShareCompletedFare = pendingRideShareCompletedFare,
      rideShareTargetLabel = if (rideShareActive) rideShareTargetLabel else null,
    )
  }

  private fun updateCombatAndPolice(dt: Float, isGameplayActive: Boolean, vIdx: Int?) {
    playerFireCooldown = (playerFireCooldown - dt).coerceAtLeast(0f)
    punchAnimTimer = (punchAnimTimer - dt).coerceAtLeast(0f)
    if (equippedWeapon != lastEquippedWeapon) {
      lastEquippedWeapon = equippedWeapon
      reloadTimer = 0f
      reloadTotal = 0f
    }
    if (reloadTimer > 0f && isGameplayActive && !isWasted) {
      reloadTimer -= dt
      if (reloadTimer <= 0f) {
        val w = equippedWeapon
        if (w.magSize > 0) {
          val curMag = ammoInMagMap[w] ?: 0
          val curRes = ammoReserveMap[w] ?: 0
          val needed = (w.magSize - curMag).coerceAtLeast(0)
          val loadCount = minOf(needed, curRes)
          ammoInMagMap[w] = curMag + loadCount
          ammoReserveMap[w] = curRes - loadCount
          pendingReloadedEvent = true
        }
        reloadTimer = 0f
        reloadTotal = 0f
      }
    }

    // Update active explosion visuals
    val expIter = explosions.iterator()
    while (expIter.hasNext()) {
      val ex = expIter.next()
      ex.ageSec += dt
      if (ex.ageSec > 0.65f) expIter.remove()
    }

    if (!isGameplayActive || isWasted) {
      currentAimTargetPos = null
      currentAimTargetLocked = false
      currentAimTargetLabel = null
      if (isWasted || wantedStars <= 0) {
        policeUnits.clear()
        projectiles.clear()
      }
      return
    }

    // 1. Live GTA/Free-Fire Crosshair Target Resolution + Player/Tank Firing
    val drivingTank = vIdx != null && worldVehicles[vIdx].type.isTank
    val combatHudActive = drivingTank || (vIdx == null && !ridingMetro && (equippedWeapon != WeaponType.FIST || aimModeActive))
    val activeRange = when {
      drivingTank -> 82f
      equippedWeapon == WeaponType.FIST -> 28f
      else -> maxOf(equippedWeapon.range, 38f)
    }
    val muzzleX: Float
    val muzzleY: Float
    val muzzleZ: Float
    if (drivingTank) {
      val tank = worldVehicles[vIdx!!]
      muzzleX = tank.pos.x + sin(camYawOffset) * 3.8f
      muzzleY = tank.pos.y + 1.68f
      muzzleZ = tank.pos.z + cos(camYawOffset) * 3.8f
    } else {
      muzzleX = playerPos.x
      muzzleY = playerPos.y + 1.28f
      muzzleZ = playerPos.z
    }

    val resolvedAim = if (combatHudActive) {
      resolveTargetAim(
        originX = muzzleX,
        originY = muzzleY,
        originZ = muzzleZ,
        maxRange = activeRange,
        includeTraffic = drivingTank || aimModeActive || equippedWeapon == WeaponType.RPG,
      ).also {
        currentAimTargetPos = it.targetPos
        currentAimTargetLocked = it.isLocked
        currentAimTargetLabel = it.label
      }
    } else {
      currentAimTargetPos = null
      currentAimTargetLocked = false
      currentAimTargetLabel = null
      null
    }

    if (fireInput && !ridingMetro && playerFireCooldown <= 0f) {
      if (drivingTank) {
        val tank = worldVehicles[vIdx!!]
        playerFireCooldown = 1.25f
        val aim = resolvedAim ?: resolveTargetAim(muzzleX, muzzleY, muzzleZ, 82f, includeTraffic = true)
        val spawnX = tank.pos.x + aim.dirX * 4.2f
        val spawnZ = tank.pos.z + aim.dirZ * 4.2f
        projectiles.add(
          Projectile(
            pos = Vec3(spawnX, tank.pos.y + 1.62f, spawnZ),
            dirX = aim.dirX,
            dirY = aim.dirY,
            dirZ = aim.dirZ,
            speed = 74f,
            damage = 200,
            fromPlayer = true,
            explosiveRadius = 8.8f,
            lifeSec = 1.5f,
          ),
        )
        pendingShotHeavy = true
        pendingCrimes += 1
        cameraShakeMag = maxOf(cameraShakeMag, 0.36f)
        recoilPitchKick = minOf(0.14f, recoilPitchKick + 0.045f)
      } else if (vIdx == null && reloadTimer <= 0f) {
        val w = equippedWeapon
        if (w == WeaponType.FIST) {
          playerFireCooldown = w.fireCooldownSec
          val aim = resolvedAim ?: resolveTargetAim(
            playerPos.x,
            playerPos.y + 1.28f,
            playerPos.z,
            maxOf(w.range, 16f),
            includeTraffic = aimModeActive,
          )
          val aimYaw = kotlin.math.atan2(aim.dirX, aim.dirZ)
          playerYaw = aimYaw
          punchAnimTimer = 0.25f
          var hitTarget = false
          val copIter = policeUnits.listIterator()
          while (copIter.hasNext()) {
            val cop = copIter.next()
            if (Math3D.dist2D(playerPos.x + aim.dirX * 1.4f, playerPos.z + aim.dirZ * 1.4f, cop.pos.x, cop.pos.z) < 2.8f) {
              cop.hp -= w.damage.toFloat()
              hitTarget = true
              if (cop.hp <= 0f) {
                copIter.remove()
                pendingPoliceDowned += 1
                pendingLootTaka += 90
              }
            }
          }
          for (npc in pedestrians) {
            if (npc.respawnTimer > 0f) continue
            if (Math3D.dist2D(playerPos.x + aim.dirX * 1.4f, playerPos.z + aim.dirZ * 1.4f, npc.pos.x, npc.pos.z) < 2.5f) {
              npc.hp -= w.damage.toFloat()
              hitTarget = true
              if (npc.hp <= 0f) {
                npc.respawnTimer = 30f
                pendingLootTaka += 75
              }
            }
          }
          if (hitTarget) {
            pendingCrimes += 1
            pendingShotLight = true
            pendingHitConfirmed = true
            cameraShakeMag = maxOf(cameraShakeMag, 0.12f)
          }
        } else {
          val curMag = ammoInMagMap[w] ?: w.magSize
          val curRes = ammoReserveMap[w] ?: w.reserveMax
          if (curMag <= 0) {
            if (curRes > 0) {
              reloadTotal = w.reloadSec
              reloadTimer = w.reloadSec
            }
          } else {
            val nextMag = curMag - 1
            ammoInMagMap[w] = nextMag
            playerFireCooldown = w.fireCooldownSec
            val aim = resolvedAim ?: resolveTargetAim(
              playerPos.x,
              playerPos.y + 1.28f,
              playerPos.z,
              maxOf(w.range, 16f),
              includeTraffic = aimModeActive || w == WeaponType.RPG,
            )
            val aimYaw = kotlin.math.atan2(aim.dirX, aim.dirZ)
            playerYaw = aimYaw
            if (wantedStars == 0 || w == WeaponType.RPG) {
              pendingCrimes += 1
            }
            if (w == WeaponType.SHOTGUN || w == WeaponType.RPG) {
              pendingShotHeavy = true
              cameraShakeMag = maxOf(cameraShakeMag, 0.28f)
              recoilPitchKick = minOf(0.14f, recoilPitchKick + 0.055f)
            } else {
              pendingShotLight = true
              cameraShakeMag = maxOf(cameraShakeMag, 0.11f)
              recoilPitchKick = minOf(0.12f, recoilPitchKick + 0.022f)
            }
            val pellets = w.spreadCount
            val horizLen = sqrt(aim.dirX * aim.dirX + aim.dirZ * aim.dirZ).coerceAtLeast(0.01f)
            val isGren = w == WeaponType.GRENADE
            for (i in 0 until pellets) {
              val spreadOffset = if (pellets == 1) 0f else ((i - (pellets - 1) * 0.5f) * 0.085f)
              val ang = aimYaw + spreadOffset
              val dx = sin(ang) * horizLen
              val dz = cos(ang) * horizLen
              val dy = if (isGren) (aim.dirY + 0.38f) else aim.dirY
              val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
              val ndx = dx / len
              val ndy = dy / len
              val ndz = dz / len
              projectiles.add(
                Projectile(
                  pos = Vec3(playerPos.x + ndx * 0.85f, playerPos.y + 1.28f, playerPos.z + ndz * 0.85f),
                  dirX = ndx,
                  dirY = ndy,
                  dirZ = ndz,
                  speed = w.projectileSpeed,
                  damage = w.damage,
                  fromPlayer = true,
                  explosiveRadius = w.explosiveRadius,
                  lifeSec = if (isGren) 2.2f else (w.range / w.projectileSpeed).coerceIn(0.45f, 2.2f),
                  gravity = if (isGren) 0.85f else 0f,
                  isGrenade = isGren,
                ),
              )
            }
            if (nextMag <= 0 && curRes > 0) {
              reloadTotal = w.reloadSec
              reloadTimer = w.reloadSec
            }
          }
        }
      }
    }

    // 2. Spawn & Update Police Chase Units based on Wanted Stars (1..5)
    if (wantedStars <= 0) {
      policeUnits.clear()
    } else {
      val desiredTanks = if (wantedStars >= 5) 1 else 0
      val desiredCars = when {
        wantedStars >= 3 -> 2
        wantedStars == 2 -> 1
        else -> 0
      }
      val desiredCops = when {
        wantedStars >= 4 -> 3
        else -> 2
      }
      val curTanks = policeUnits.count { it.isTank }
      val curCars = policeUnits.count { it.isCar }
      val curCops = policeUnits.count { !it.isCar && !it.isTank }

      if (curTanks < desiredTanks) spawnPoliceUnit(isCar = false, isTank = true)
      if (curCars < desiredCars) spawnPoliceUnit(isCar = true, isTank = false)
      if (curCops < desiredCops) spawnPoliceUnit(isCar = false, isTank = false)

      val unitIter = policeUnits.listIterator()
      while (unitIter.hasNext()) {
        val u = unitIter.next()
        val dx = playerPos.x - u.pos.x
        val dz = playerPos.z - u.pos.z
        val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        val dirX = dx / dist
        val dirZ = dz / dist
        val targetYaw = kotlin.math.atan2(dirX, dirZ)
        u.yawRad = Math3D.lerpAngle(u.yawRad, targetYaw, dt * (if (u.isTank || u.isCar) 4.2f else 7.5f))

        val stopDist = when {
          u.isTank -> 20f
          u.isCar -> 13f
          else -> 11f
        }
        val moveSpd = when {
          u.isTank -> 10.5f
          u.isCar -> 14.5f + wantedStars * 1.1f
          else -> 4.8f + wantedStars * 0.35f
        }
        if (dist > stopDist) {
          val nextX = (u.pos.x + dirX * moveSpd * dt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          val nextZ = (u.pos.z + dirZ * moveSpd * dt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
          if (!DhakaWorldBuilder.isWaterAt(nextX, nextZ)) {
            u.pos.x = nextX
            u.pos.z = nextZ
          }
          u.pos.y = DhakaWorldBuilder.getTerrainHeight(u.pos.x, u.pos.z)
          pushOutWorld(u.pos, if (u.isTank) 2.4f else if (u.isCar) 1.6f else 0.6f)
          if (!u.isCar && !u.isTank) {
            u.walkCycle += dt * moveSpd * 1.45f
          }
        }

        // Player Tank crushes Police Units on contact!
        if (drivingTank) {
          val tank = worldVehicles[vIdx!!]
          if (abs(tank.speed) > 3f && dist < 4.5f) {
            triggerExplosionAt(u.pos.x, u.pos.y + 1f, u.pos.z, 5.5f, 150, fromPlayer = true)
            unitIter.remove()
            pendingPoliceDowned += 1
            pendingLootTaka += if (u.isTank) 420 else if (u.isCar) 180 else 90
            pendingCrimes += 1
            continue
          }
        }

        // Police fire back at player!
        u.fireCooldown -= dt
        val maxFireDist = when {
          u.isTank -> 44f
          u.isCar -> 32f
          else -> 26f
        }
        if (u.fireCooldown <= 0f && dist <= maxFireDist && abs(playerPos.y - u.pos.y) < 12f) {
          u.fireCooldown = when {
            u.isTank -> 2.6f
            u.isCar -> (1.35f - wantedStars * 0.1f).coerceAtLeast(0.75f)
            else -> (1.45f - wantedStars * 0.1f).coerceAtLeast(0.85f)
          }
          val inaccuracy = (Random.nextFloat() - 0.5f) * 0.14f
          val fireAng = targetYaw + inaccuracy
          val fx = sin(fireAng)
          val fz = cos(fireAng)
          val dy = ((playerPos.y + 1.0f) - (u.pos.y + 1.25f)) / dist
          projectiles.add(
            Projectile(
              pos = Vec3(u.pos.x + fx * (if (u.isTank) 3.8f else 1.4f), u.pos.y + 1.25f, u.pos.z + fz * (if (u.isTank) 3.8f else 1.4f)),
              dirX = fx,
              dirY = dy.coerceIn(-0.4f, 0.4f),
              dirZ = fz,
              speed = if (u.isTank) 42f else 54f,
              damage = if (u.isTank) 26 else (6 + wantedStars * 2),
              fromPlayer = false,
              explosiveRadius = if (u.isTank) 4.8f else 0f,
              lifeSec = 1.15f,
            ),
          )
        }
      }
    }

    // 2B. Update Gang Camp Guards & Bosses
    val gangIter = gangAgents.listIterator()
    while (gangIter.hasNext()) {
      val g = gangIter.next()
      if (g.hp <= 0f) {
        gangIter.remove()
        continue
      }
      val dx = playerPos.x - g.pos.x
      val dz = playerPos.z - g.pos.z
      val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
      if (dist < 42f) {
        val dirX = dx / dist
        val dirZ = dz / dist
        val targetYaw = kotlin.math.atan2(dirX, dirZ)
        g.yawRad = Math3D.lerpAngle(g.yawRad, targetYaw, dt * 7f)
        val stopD = if (g.isBoss) 9.5f else 12f
        if (dist > stopD) {
          val spd = if (g.isBoss) 4.4f else 5.0f
          val nx = (g.pos.x + dirX * spd * dt).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
          val nz = (g.pos.z + dirZ * spd * dt).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
          if (!DhakaWorldBuilder.isWaterAt(nx, nz)) {
            g.pos.x = nx
            g.pos.z = nz
            pushOutWorld(g.pos, 0.6f)
            g.pos.y = DhakaWorldBuilder.getTerrainHeight(g.pos.x, g.pos.z)
            g.walkCycle += dt * spd * 1.45f
          }
        }
        if (drivingTank && dist < 4.2f) {
          g.hp = 0f
          pendingLootTaka += if (g.isBoss) 450 else 130
          onGangAgentDefeated(g.campId)
          gangIter.remove()
          continue
        }
        g.fireCooldown -= dt
        if (g.fireCooldown <= 0f && dist <= 32f && abs(playerPos.y - g.pos.y) < 10f) {
          g.fireCooldown = if (g.isBoss) 0.95f else 1.45f
          val fireAng = targetYaw + (Random.nextFloat() - 0.5f) * 0.14f
          val fx = sin(fireAng)
          val fz = cos(fireAng)
          val dy = ((playerPos.y + 1.0f) - (g.pos.y + 1.25f)) / dist
          projectiles.add(
            Projectile(
              pos = Vec3(g.pos.x + fx * 1.2f, g.pos.y + 1.25f, g.pos.z + fz * 1.2f),
              dirX = fx,
              dirY = dy.coerceIn(-0.4f, 0.4f),
              dirZ = fz,
              speed = 48f,
              damage = if (g.isBoss) 14 else 8,
              fromPlayer = false,
              explosiveRadius = 0f,
              lifeSec = 1.15f,
            ),
          )
        }
      }
    }

    // 3. Advance & Resolve Projectiles (including parabolic Hand Grenades)
    val projIter = projectiles.iterator()
    while (projIter.hasNext()) {
      val p = projIter.next()
      if (p.gravity > 0f) {
        p.dirY -= p.gravity * dt
      }
      p.pos.x += p.dirX * p.speed * dt
      p.pos.y += p.dirY * p.speed * dt
      p.pos.z += p.dirZ * p.speed * dt
      p.lifeSec -= dt

      var hitSomething = p.lifeSec <= 0f
      val terrainY = DhakaWorldBuilder.getTerrainHeight(p.pos.x, p.pos.z)
      if (p.pos.y < terrainY) {
        hitSomething = true
      }

      if (!hitSomething && p.fromPlayer) {
        // Check hit on Police
        val copIter = policeUnits.listIterator()
        while (copIter.hasNext()) {
          val u = copIter.next()
          val hitR = if (u.isTank) 2.8f else if (u.isCar) 2.1f else 1.15f
          if (Math3D.dist2D(p.pos.x, p.pos.z, u.pos.x, u.pos.z) <= hitR && abs(p.pos.y - (u.pos.y + 1.1f)) < 2.4f) {
            u.hp -= p.damage.toFloat()
            hitSomething = true
            pendingHitConfirmed = true
            pendingCrimes += 1
            if (u.hp <= 0f) {
              if (u.isCar || u.isTank) {
                triggerExplosionAt(u.pos.x, u.pos.y + 1.0f, u.pos.z, 5.5f, 60, fromPlayer = true)
              }
              copIter.remove()
              pendingPoliceDowned += 1
              pendingLootTaka += if (u.isTank) 420 else if (u.isCar) 180 else 90
              grantAmmoDrop()
            }
            break
          }
        }
        // Check hit on Gang Guards & Bosses
        if (!hitSomething) {
          val gIter = gangAgents.listIterator()
          while (gIter.hasNext()) {
            val g = gIter.next()
            val hitR = if (g.isBoss) 1.35f else 1.1f
            if (Math3D.dist2D(p.pos.x, p.pos.z, g.pos.x, g.pos.z) <= hitR && abs(p.pos.y - (g.pos.y + 1.1f)) < 2.2f) {
              g.hp -= p.damage.toFloat()
              hitSomething = true
              pendingHitConfirmed = true
              if (g.hp <= 0f) {
                pendingLootTaka += if (g.isBoss) 450 else 130
                grantAmmoDrop()
                val campId = g.campId
                gIter.remove()
                onGangAgentDefeated(campId)
              }
              break
            }
          }
        }
        // Check hit on NPC Pedestrians
        if (!hitSomething) {
          for (npc in pedestrians) {
            if (npc.respawnTimer > 0f) continue
            if (Math3D.dist2D(p.pos.x, p.pos.z, npc.pos.x, npc.pos.z) <= 1.05f && abs(p.pos.y - (npc.pos.y + 1.0f)) < 2.1f) {
              npc.hp -= p.damage.toFloat()
              hitSomething = true
              pendingHitConfirmed = true
              pendingCrimes += 1
              if (npc.hp <= 0f) {
                npc.respawnTimer = 30f
                pendingLootTaka += 85
              }
              break
            }
          }
        }
        // Check hit on AI Traffic Cars
        if (!hitSomething) {
          for (agent in aiTraffic) {
            if (agent.respawnTimer > 0f) continue
            if (Math3D.dist2D(p.pos.x, p.pos.z, agent.pos.x, agent.pos.z) <= agent.type.collisionRadius + 0.5f &&
              abs(p.pos.y - (agent.pos.y + 1.0f)) < 2.4f
            ) {
              agent.hp -= p.damage.toFloat()
              hitSomething = true
              pendingHitConfirmed = true
              pendingCrimes += 1
              if (agent.hp <= 0f) {
                agent.respawnTimer = 35f
                pendingLootTaka += 140
                triggerExplosionAt(agent.pos.x, agent.pos.y + 1.0f, agent.pos.z, 4.8f, 45, fromPlayer = true)
              }
              break
            }
          }
        }
      } else if (!hitSomething && !p.fromPlayer) {
        val playerHitRadius = vIdx?.let { worldVehicles[it].type.collisionRadius + 0.4f } ?: 1.15f
        if (Math3D.dist2D(p.pos.x, p.pos.z, playerPos.x, playerPos.z) <= playerHitRadius &&
          abs(p.pos.y - (playerPos.y + 1.1f)) < 2.6f
        ) {
          hitSomething = true
          if (vIdx != null) {
            val pv = worldVehicles[vIdx]
            pv.hp = (pv.hp - p.damage * 0.72f).coerceAtLeast(0f)
          }
          val armorFactor = when {
            vIdx == null -> 1.0f
            worldVehicles[vIdx].type.isTank -> 0.16f
            worldVehicles[vIdx].type.usesFuel -> 0.45f
            else -> 0.85f
          }
          pendingHealthDelta -= p.damage * armorFactor
        }
      }

      if (hitSomething) {
        if (p.explosiveRadius > 0f) {
          triggerExplosionAt(p.pos.x, maxOf(p.pos.y, terrainY + 0.4f), p.pos.z, p.explosiveRadius, p.damage, p.fromPlayer)
        }
        projIter.remove()
      }
    }
  }

  private fun onGangAgentDefeated(campId: String) {
    if (gangAgents.none { it.campId == campId && it.hp > 0f }) {
      clearedGangCampIds.add(campId)
      pendingClearedCampEvent = BanglaWorldCatalog.gangCamps.firstOrNull { it.id == campId }
    }
  }

  private data class TargetAimResolution(
    val dirX: Float,
    val dirY: Float,
    val dirZ: Float,
    val targetPos: Vec3,
    val isLocked: Boolean,
    val label: String?,
  )

  private data class AimCandidate(
    val x: Float,
    val y: Float,
    val z: Float,
    val score: Float,
    val label: String,
  )

  private fun resolveTargetAim(
    originX: Float,
    originY: Float,
    originZ: Float,
    maxRange: Float,
    includeTraffic: Boolean,
  ): TargetAimResolution {
    // Exact center-screen ray from active OpenGL camera
    val rawCamX = camLookAt.x - camPos.x
    val rawCamY = camLookAt.y - camPos.y
    val rawCamZ = camLookAt.z - camPos.z
    val camLen = sqrt(rawCamX * rawCamX + rawCamY * rawCamY + rawCamZ * rawCamZ).coerceAtLeast(0.01f)
    val camDirX = rawCamX / camLen
    val camDirY = rawCamY / camLen
    val camDirZ = rawCamZ / camLen

    val camHorizLen = sqrt(camDirX * camDirX + camDirZ * camDirZ).coerceAtLeast(0.01f)
    val camFwdX = camDirX / camHorizLen
    val camFwdZ = camDirZ / camHorizLen

    val minConeDot = if (aimModeActive) 0.45f else 0.70f
    val candidates = mutableListOf<AimCandidate>()

    for (u in policeUnits) {
      val dx = u.pos.x - originX
      val dz = u.pos.z - originZ
      val dist = sqrt(dx * dx + dz * dz)
      if (dist in 0.8f..maxRange) {
        val nx = dx / dist
        val nz = dz / dist
        val dot = nx * camFwdX + nz * camFwdZ
        if (dot >= minConeDot) {
          val label = when {
            u.isTank -> "পুলিশ ট্যাংক"
            u.isCar -> "পুলিশ গাড়ি"
            else -> "সশস্ত্র পুলিশ"
          }
          val score = (1f - dot) * 42f + dist * 0.55f
          candidates.add(AimCandidate(u.pos.x, u.pos.y + 1.05f, u.pos.z, score, label))
        }
      }
    }

    for (g in gangAgents) {
      if (g.hp <= 0f) continue
      val dx = g.pos.x - originX
      val dz = g.pos.z - originZ
      val dist = sqrt(dx * dx + dz * dz)
      if (dist in 0.8f..maxRange) {
        val nx = dx / dist
        val nz = dz / dist
        val dot = nx * camFwdX + nz * camFwdZ
        if (dot >= minConeDot) {
          val label = if (g.isBoss) g.bossNameBn else "গ্যাং সদস্য"
          val score = (1f - dot) * 40f + dist * 0.52f
          candidates.add(AimCandidate(g.pos.x, g.pos.y + 1.05f, g.pos.z, score, label))
        }
      }
    }

    if (includeTraffic) {
      for (agent in aiTraffic) {
        if (agent.respawnTimer > 0f) continue
        val dx = agent.pos.x - originX
        val dz = agent.pos.z - originZ
        val dist = sqrt(dx * dx + dz * dz)
        if (dist in 1.2f..maxRange) {
          val nx = dx / dist
          val nz = dz / dist
          val dot = nx * camFwdX + nz * camFwdZ
          if (dot >= minConeDot) {
            val score = (1f - dot) * 45f + dist * 0.7f + 8f
            candidates.add(AimCandidate(agent.pos.x, agent.pos.y + 0.9f, agent.pos.z, score, agent.type.titleBn))
          }
        }
      }
    }

    if (aimModeActive || wantedStars > 0) {
      for (npc in pedestrians) {
        if (npc.respawnTimer > 0f) continue
        val dx = npc.pos.x - originX
        val dz = npc.pos.z - originZ
        val dist = sqrt(dx * dx + dz * dz)
        if (dist in 0.8f..(maxRange * 0.8f)) {
          val nx = dx / dist
          val nz = dz / dist
          val dot = nx * camFwdX + nz * camFwdZ
          if (dot >= minConeDot) {
            val score = (1f - dot) * 48f + dist * 0.8f + 12f
            candidates.add(AimCandidate(npc.pos.x, npc.pos.y + 1.0f, npc.pos.z, score, "টার্গেট"))
          }
        }
      }
    }

    if (candidates.isNotEmpty()) {
      candidates.sortBy { it.score }
      val chosen = candidates[lockedTargetCycle % candidates.size]
      val tx = chosen.x - originX
      val ty = chosen.y - originY
      val tz = chosen.z - originZ
      val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.01f)
      return TargetAimResolution(
        dirX = tx / tLen,
        dirY = (ty / tLen).coerceIn(-0.6f, 0.6f),
        dirZ = tz / tLen,
        targetPos = Vec3(chosen.x, chosen.y - 0.85f, chosen.z),
        isLocked = true,
        label = chosen.label,
      )
    }

    // Free Aim: trace along exact camera crosshair ray to ground/range intersection
    val camToOriginDist = Math3D.dist2D(camPos.x, camPos.z, originX, originZ)
    var hitX = (originX + camDirX * maxRange).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
    var hitZ = (originZ + camDirZ * maxRange).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
    var hitY = DhakaWorldBuilder.getTerrainHeight(hitX, hitZ)

    val steps = 22
    val startT = camToOriginDist + 2.5f
    val endT = camToOriginDist + maxRange
    val stepT = (endT - startT) / steps
    for (s in 1..steps) {
      val t = startT + stepT * s
      val rx = (camPos.x + camDirX * t).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
      val ry = camPos.y + camDirY * t
      val rz = (camPos.z + camDirZ * t).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
      val groundY = DhakaWorldBuilder.getTerrainHeight(rx, rz)
      if (ry <= groundY + 0.35f) {
        hitX = rx
        hitY = groundY
        hitZ = rz
        break
      }
    }

    val fx = hitX - originX
    val fy = (hitY + 0.85f) - originY
    val fz = hitZ - originZ
    val fLen = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(0.01f)
    return TargetAimResolution(
      dirX = fx / fLen,
      dirY = (fy / fLen).coerceIn(-0.45f, 0.35f),
      dirZ = fz / fLen,
      targetPos = Vec3(hitX, hitY, hitZ),
      isLocked = false,
      label = null,
    )
  }

  private fun spawnPoliceUnit(isCar: Boolean, isTank: Boolean) {
    for (attempt in 0 until 8) {
      val angle = Random.nextFloat() * 2f * PI.toFloat()
      val dist = 28f + Random.nextFloat() * 16f
      val sx = (playerPos.x + sin(angle) * dist).coerceIn(WORLD_MIN_X, WORLD_MAX_X)
      val sz = (playerPos.z + cos(angle) * dist).coerceIn(WORLD_MIN_Z, WORLD_MAX_Z)
      if (!isCoordAllowed(sx, sz) || DhakaWorldBuilder.isWaterAt(sx, sz)) continue
      val pos = Vec3(sx, DhakaWorldBuilder.getTerrainHeight(sx, sz), sz)
      pushOutWorld(pos, if (isTank) 2.5f else if (isCar) 1.7f else 0.7f)
      pos.y = DhakaWorldBuilder.getTerrainHeight(pos.x, pos.z)
      val hp = when {
        isTank -> 420f
        isCar -> 190f
        else -> 95f
      }
      policeUnits.add(PoliceUnit(pos = pos, yawRad = angle + PI.toFloat(), hp = hp, isCar = isCar, isTank = isTank))
      return
    }
  }

  private fun grantAmmoDrop() {
    val w = equippedWeapon
    if (w.magSize > 0) {
      val gain = if (w == WeaponType.RPG) 1 else if (w == WeaponType.SHOTGUN) 3 else 6
      val curRes = ammoReserveMap[w] ?: 0
      ammoReserveMap[w] = (curRes + gain).coerceAtMost(w.reserveMax)
    }
  }

  private fun triggerExplosionAt(x: Float, y: Float, z: Float, radius: Float, baseDamage: Int, fromPlayer: Boolean) {
    explosions.add(ExplosionEffect(x, y, z, 0f, radius))
    pendingExplosion = true
    cameraShakeMag = maxOf(cameraShakeMag, 0.42f)
    if (fromPlayer) {
      var anyHit = false
      val copIter = policeUnits.listIterator()
      while (copIter.hasNext()) {
        val u = copIter.next()
        if (Math3D.dist2D(x, z, u.pos.x, u.pos.z) <= radius) {
          u.hp -= baseDamage.toFloat()
          anyHit = true
          if (u.hp <= 0f) {
            copIter.remove()
            pendingPoliceDowned += 1
            pendingLootTaka += if (u.isTank) 420 else if (u.isCar) 180 else 90
            grantAmmoDrop()
          }
        }
      }
      val gangIter = gangAgents.listIterator()
      while (gangIter.hasNext()) {
        val g = gangIter.next()
        if (Math3D.dist2D(x, z, g.pos.x, g.pos.z) <= radius) {
          g.hp -= baseDamage.toFloat()
          anyHit = true
          if (g.hp <= 0f) {
            pendingLootTaka += if (g.isBoss) 450 else 130
            grantAmmoDrop()
            val campId = g.campId
            gangIter.remove()
            onGangAgentDefeated(campId)
          }
        }
      }
      for (npc in pedestrians) {
        if (npc.respawnTimer > 0f) continue
        if (Math3D.dist2D(x, z, npc.pos.x, npc.pos.z) <= radius) {
          npc.respawnTimer = 30f
          pendingLootTaka += 75
          anyHit = true
        }
      }
      for (agent in aiTraffic) {
        if (agent.respawnTimer > 0f) continue
        if (Math3D.dist2D(x, z, agent.pos.x, agent.pos.z) <= radius) {
          agent.respawnTimer = 35f
          pendingLootTaka += 120
          anyHit = true
        }
      }
      if (anyHit) pendingHitConfirmed = true
    } else {
      if (Math3D.dist2D(x, z, playerPos.x, playerPos.z) <= radius) {
        currentVehicleIdx?.let { idx ->
          val pv = worldVehicles[idx]
          pv.hp = (pv.hp - baseDamage * 0.55f).coerceAtLeast(0f)
        }
        val scale = if (currentVehicleIdx != null && worldVehicles[currentVehicleIdx!!].type.isTank) 0.25f else 0.85f
        pendingHealthDelta -= baseDamage * scale
      }
    }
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

  private fun ensureGlbCharacterReady() {
    val ctx = context ?: return

    pendingSportsCarAsset.getAndSet(null)?.let { prepared ->
      sportsCarGlb?.dispose()
      sportsCarGlb = GlbStaticModel.uploadToGpu(prepared)
      sportsCarLoading = false
    }
    if (sportsCarGlb == null && !sportsCarLoading) {
      sportsCarLoading = true
      glbLoaderExecutor.execute {
        val prepared = GlbStaticModel.prepareFromAsset(
          context = ctx,
          assetPath = "vehicles/sports_car.glb",
          uniformScale = 0.74f,
          yawOffsetDeg = 0f,
          groundAlign = true,
        )
        if (prepared != null) {
          pendingSportsCarAsset.set(prepared)
        } else {
          sportsCarLoading = false
        }
      }
    }

    if (!useGlbCharacter) return

    pendingGlbAsset.getAndSet(null)?.let { (hero, prepared) ->
      glbModel?.dispose()
      glbModel = GlbCharacterModel.uploadToGpu(prepared)
      loadedGlbHero = hero
      if (loadingGlbHero == hero) {
        loadingGlbHero = null
      }
    }

    val targetHero = equippedCharacter
    if (loadedGlbHero != targetHero && loadingGlbHero != targetHero) {
      loadingGlbHero = targetHero
      glbLoaderExecutor.execute {
        val prepared = GlbCharacterModel.prepareFromAsset(ctx, targetHero.assetPath)
        if (prepared != null) {
          pendingGlbAsset.set(targetHero to prepared)
        } else if (loadingGlbHero == targetHero) {
          loadingGlbHero = null
        }
      }
    }
  }

  private fun zoneAt(x: Float, z: Float): WorldZone = DhakaWorldBuilder.zoneForCoord(x, z)

  private fun renderScene() {
    val h = timeOfDayHours
    val isNight = h < 5.5f || h > 19.2f
    val isSunset = (h in 17.2f..19.2f) || (h in 5.5f..7.0f)

    val skyR: Float; val skyG: Float; val skyB: Float
    val zenR: Float; val zenG: Float; val zenB: Float
    val sunR: Float; val sunG: Float; val sunB: Float
    val ambR: Float; val ambG: Float; val ambB: Float
    val nightFactor: Float

    when {
      weatherMode == WeatherMode.RAIN -> {
        skyR = 0.32f; skyG = 0.37f; skyB = 0.42f
        zenR = 0.20f; zenG = 0.24f; zenB = 0.29f
        sunR = 0.48f; sunG = 0.52f; sunB = 0.56f
        ambR = 0.36f; ambG = 0.39f; ambB = 0.43f
        nightFactor = if (isNight) 0.7f else 0f
      }
      isNight -> {
        skyR = 0.04f; skyG = 0.07f; skyB = 0.14f
        zenR = 0.015f; zenG = 0.025f; zenB = 0.055f
        sunR = 0.18f; sunG = 0.23f; sunB = 0.36f
        ambR = 0.16f; ambG = 0.19f; ambB = 0.28f
        nightFactor = 1.0f
      }
      isSunset -> {
        skyR = 0.84f; skyG = 0.50f; skyB = 0.34f
        zenR = 0.22f; zenG = 0.25f; zenB = 0.44f
        sunR = 1.08f; sunG = 0.68f; sunB = 0.42f
        ambR = 0.40f; ambG = 0.30f; ambB = 0.28f
        nightFactor = 0.25f
      }
      else -> {
        skyR = 0.62f; skyG = 0.75f; skyB = 0.85f
        zenR = 0.24f; zenG = 0.44f; zenB = 0.68f
        sunR = 1.12f; sunG = 1.03f; sunB = 0.90f
        ambR = 0.35f; ambG = 0.38f; ambB = 0.42f
        nightFactor = 0.0f
      }
    }

    GLES20.glClearColor(skyR, skyG, skyB, 1f)
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    GLES20.glUseProgram(shader.programId)

    val shakeX = if (cameraShakeMag > 0.002f) sin(shaderTimeSec * 47f) * cameraShakeMag else 0f
    val shakeY = if (cameraShakeMag > 0.002f) cos(shaderTimeSec * 53f) * cameraShakeMag * 0.75f else 0f

    Matrix.setLookAtM(
      viewMatrix, 0,
      camPos.x + shakeX, camPos.y + shakeY, camPos.z,
      camLookAt.x + shakeX * 0.4f, camLookAt.y + shakeY * 0.4f, camLookAt.z,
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
    GLES20.glUniform3f(shader.uSkyZenithLoc, zenR, zenG, zenB)
    GLES20.glUniform3f(shader.uCameraPosLoc, camPos.x, camPos.y, camPos.z)
    GLES20.glUniform1f(shader.uTimeLoc, shaderTimeSec)
    GLES20.glUniform1f(shader.uRainMixLoc, rainMix)
    GLES20.glUniform1f(shader.uNightFactorLoc, nightFactor)
    val fogDensity = when (graphicsQuality) {
      GraphicsQuality.LOW -> 0.0046f
      GraphicsQuality.MEDIUM -> 0.0022f
      GraphicsQuality.HIGH -> 0.0014f
    }
    val activeFogDensity = if (weatherMode == WeatherMode.RAIN) fogDensity * 1.6f else fogDensity

    // Draw Atmospheric Procedural Sky Dome centered on active camera
    GLES20.glDepthMask(false)
    GLES20.glUniform1f(shader.uFogDensityLoc, 0f)
    drawAt(skyDomeMesh, camPos.x, camPos.y, camPos.z, 0f, emissive = 0f, surfaceMode = 4f)
    GLES20.glDepthMask(true)
    GLES20.glUniform1f(shader.uFogDensityLoc, activeFogDensity)

    // Draw Static World (procedural asphalt, wet roads, grass, sand & building facades)
    drawAt(worldBuild?.staticMesh, 0f, 0f, 0f, 0f, emissive = 0f, surfaceMode = 0f)
    drawAt(worldBuild?.waterMesh, 0f, sin(shaderTimeSec * 1.1f) * 0.02f, 0f, 0f, emissive = 0.08f, surfaceMode = 1f)

    val nightGlow = if (isNight) 0.95f else if (isSunset) 0.45f else 0.05f
    drawAt(worldBuild?.nightLightsMesh, 0f, 0f, 0f, 0f, emissive = nightGlow, surfaceMode = 2f)

    val cullRange = if (graphicsQuality == GraphicsQuality.LOW) 160f else 320f

    // Draw Textured Bangladeshi Posters, Election Banners, July Graffiti, Store Signs & Vehicle "মায়ের দোয়া" Decals
    if (streetAtlasTexId != 0) {
      GLES20.glUseProgram(texturedShader.programId)
      GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, streetAtlasTexId)
      GLES20.glUniform1i(texturedShader.uTextureLoc, 0)
      GLES20.glUniform3f(texturedShader.uLightDirLoc, lx, ly, lz)
      GLES20.glUniform3f(texturedShader.uSunColorLoc, sunR, sunG, sunB)
      GLES20.glUniform3f(texturedShader.uAmbientColorLoc, ambR, ambG, ambB)
      GLES20.glUniform3f(texturedShader.uFogColorLoc, skyR, skyG, skyB)
      GLES20.glUniform1f(texturedShader.uFogDensityLoc, activeFogDensity)
      GLES20.glUniform1f(texturedShader.uEmissiveLoc, if (isNight) 0.35f else 0.06f)

      Matrix.setIdentityM(modelMatrix, 0)
      Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
      GLES20.glUniformMatrix4fv(texturedShader.uMvpLoc, 1, false, mvpMatrix, 0)
      GLES20.glUniformMatrix4fv(texturedShader.uModelLoc, 1, false, modelMatrix, 0)
      worldTexturedMesh?.draw(texturedShader)

      GLES20.glUniform1f(texturedShader.uEmissiveLoc, if (isNight) 0.16f else 0.02f)
      for (v in worldVehicles) {
        if (sportsCarGlb != null && v.type == VehicleType.CAR) continue
        if (Math3D.dist2D(playerPos.x, playerPos.z, v.pos.x, v.pos.z) > cullRange) continue
        val decal = vehicleDecalMeshes[v.type] ?: continue
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, v.pos.x, v.pos.y, v.pos.z)
        if (abs(v.yawRad) > 0.0001f) {
          Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
        }
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(texturedShader.uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(texturedShader.uModelLoc, 1, false, modelMatrix, 0)
        decal.draw(texturedShader)
      }
      if (graphicsQuality != GraphicsQuality.LOW) {
        for (agent in aiTraffic) {
          if (agent.respawnTimer > 0f) continue
          if (sportsCarGlb != null && agent.type == VehicleType.CAR) continue
          if (Math3D.dist2D(playerPos.x, playerPos.z, agent.pos.x, agent.pos.z) > cullRange) continue
          val decal = vehicleDecalMeshes[agent.type] ?: continue
          Matrix.setIdentityM(modelMatrix, 0)
          Matrix.translateM(modelMatrix, 0, agent.pos.x, agent.pos.y, agent.pos.z)
          if (abs(agent.yawRad) > 0.0001f) {
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(agent.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
          }
          Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
          GLES20.glUniformMatrix4fv(texturedShader.uMvpLoc, 1, false, mvpMatrix, 0)
          GLES20.glUniformMatrix4fv(texturedShader.uModelLoc, 1, false, modelMatrix, 0)
          decal.draw(texturedShader)
        }
      }
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
      GLES20.glUseProgram(shader.programId)
    }

    // Draw All 3 Moving Dhaka Mega Metro Trains (MRT-6, MRT-1, MRT-5)
    for (train in metroTrains) {
      val tx = if (train.alongZ) train.fixedCoord else train.pos
      val tz = if (train.alongZ) train.pos else train.fixedCoord
      val tYaw = if (train.alongZ) {
        if (train.dir > 0) 0f else PI.toFloat()
      } else {
        if (train.dir > 0) PI.toFloat() * 0.5f else -PI.toFloat() * 0.5f
      }
      drawAt(
        metroTrainMesh,
        tx,
        train.deckY + 0.5f,
        tz,
        tYaw,
        emissive = if (isNight) 0.35f else 0f,
        surfaceMode = 3f,
      )
    }

    val activeSportsCar = sportsCarGlb
    // Draw Parked/Driven Vehicles
    for (v in worldVehicles) {
      if (activeSportsCar != null && v.type == VehicleType.CAR) continue
      if (Math3D.dist2D(playerPos.x, playerPos.z, v.pos.x, v.pos.z) > cullRange) continue
      val meshSet = vehicleMeshes[v.type] ?: continue
      drawAt(meshSet.bodyMesh, v.pos.x, v.pos.y, v.pos.z, v.yawRad, emissive = 0f, surfaceMode = 3f)
      meshSet.rotorMesh?.let { rotor ->
        val ry = if (v.type == VehicleType.HELICOPTER) v.pos.y + 2.35f else v.pos.y + 1.15f
        val rx = if (v.type == VehicleType.PLANE) v.pos.x + sin(v.yawRad) * 2.65f else v.pos.x
        val rz = if (v.type == VehicleType.PLANE) v.pos.z + cos(v.yawRad) * 2.65f else v.pos.z
        val spin = if (v.pos.y > 0.5f || abs(v.speed) > 1f) rotorAngle else 0.4f
        drawAt(rotor, rx, ry, rz, v.yawRad + spin, emissive = 0f, surfaceMode = 3f)
      }
    }

    // Draw AI Traffic
    if (graphicsQuality != GraphicsQuality.LOW) {
      for (agent in aiTraffic) {
        if (agent.respawnTimer > 0f) continue
        if (activeSportsCar != null && agent.type == VehicleType.CAR) continue
        if (Math3D.dist2D(playerPos.x, playerPos.z, agent.pos.x, agent.pos.z) > cullRange) continue
        vehicleMeshes[agent.type]?.let { meshSet ->
          drawAt(meshSet.bodyMesh, agent.pos.x, agent.pos.y, agent.pos.z, agent.yawRad, emissive = 0f, surfaceMode = 3f)
        }
      }
    }

    // Draw Textured 3D GLB Sports Cars (parked, player-driven & AI traffic)
    if (activeSportsCar != null) {
      GLES20.glUseProgram(texturedShader.programId)
      GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
      GLES20.glUniform1i(texturedShader.uTextureLoc, 0)
      GLES20.glUniform3f(texturedShader.uLightDirLoc, lx, ly, lz)
      GLES20.glUniform3f(texturedShader.uSunColorLoc, sunR, sunG, sunB)
      GLES20.glUniform3f(texturedShader.uAmbientColorLoc, ambR, ambG, ambB)
      GLES20.glUniform3f(texturedShader.uFogColorLoc, skyR, skyG, skyB)
      GLES20.glUniform1f(texturedShader.uFogDensityLoc, activeFogDensity)

      val carBaseEmissive = if (isNight) 0.05f else 0.0f
      val carLightEmissive = if (isNight) 0.72f else 0.14f

      for (v in worldVehicles) {
        if (v.type != VehicleType.CAR) continue
        if (Math3D.dist2D(playerPos.x, playerPos.z, v.pos.x, v.pos.z) > cullRange) continue
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, v.pos.x, v.pos.y, v.pos.z)
        if (abs(v.yawRad) > 0.0001f) {
          Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
        }
        activeSportsCar.draw(
          shader = texturedShader,
          baseModelMatrix = modelMatrix,
          vpMatrix = vpMatrix,
          baseEmissive = carBaseEmissive,
          lightEmissive = carLightEmissive,
          wheelSpinDeg = v.wheelSpinDeg,
          frontSteerDeg = v.steerDeg,
        )
      }
      if (graphicsQuality != GraphicsQuality.LOW) {
        for (agent in aiTraffic) {
          if (agent.respawnTimer > 0f || agent.type != VehicleType.CAR) continue
          if (Math3D.dist2D(playerPos.x, playerPos.z, agent.pos.x, agent.pos.z) > cullRange) continue
          Matrix.setIdentityM(modelMatrix, 0)
          Matrix.translateM(modelMatrix, 0, agent.pos.x, agent.pos.y, agent.pos.z)
          if (abs(agent.yawRad) > 0.0001f) {
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(agent.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
          }
          activeSportsCar.draw(
            shader = texturedShader,
            baseModelMatrix = modelMatrix,
            vpMatrix = vpMatrix,
            baseEmissive = carBaseEmissive,
            lightEmissive = carLightEmissive,
            wheelSpinDeg = agent.wheelSpinDeg,
            frontSteerDeg = 0f,
          )
        }
      }
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
      GLES20.glUseProgram(shader.programId)
    }

    // Draw Animated City Pedestrians
    val npcRange = if (graphicsQuality == GraphicsQuality.LOW) 90f else 220f
    for (npc in pedestrians) {
      if (npc.respawnTimer > 0f) continue
      if (Math3D.dist2D(playerPos.x, playerPos.z, npc.pos.x, npc.pos.z) > npcRange) continue
      drawCharacter(npc.pos.x, npc.pos.y, npc.pos.z, npc.yawRad, npc.walkCycle, npc.shirtColor, npc.pantsColor, false, seatedMode = null)
    }

    // Draw Active Police Pursuit Units (Cops, Patrol Cars & 5-Star Army Tank)
    val sirenPulse = if ((shaderTimeSec * 7f).toInt() % 2 == 0) 0.25f else 0.0f
    for (u in policeUnits) {
      when {
        u.isTank -> {
          vehicleMeshes[VehicleType.TANK]?.let { meshSet ->
            drawAt(meshSet.bodyMesh, u.pos.x, u.pos.y, u.pos.z, u.yawRad, emissive = 0.08f, tint = floatArrayOf(0.88f, 0.72f, 0.72f), surfaceMode = 3f)
          }
        }
        u.isCar -> {
          drawAt(policeCarMesh, u.pos.x, u.pos.y, u.pos.z, u.yawRad, emissive = sirenPulse, surfaceMode = 3f)
        }
        else -> {
          drawCharacter(u.pos.x, u.pos.y, u.pos.z, u.yawRad, u.walkCycle, 0xFF1A2B4C, 0xFF0F172A, hasHelmet = false, seatedMode = null)
          val gx = u.pos.x + cos(u.yawRad) * 0.36f + sin(u.yawRad) * 0.25f
          val gz = u.pos.z - sin(u.yawRad) * 0.36f + cos(u.yawRad) * 0.25f
          drawAt(weaponMesh, gx, u.pos.y + 1.15f, gz, u.yawRad, emissive = 0f, surfaceMode = 3f)
        }
      }
    }

    // Draw Gang Camp Guards & Bosses
    for (g in gangAgents) {
      if (g.hp <= 0f) continue
      if (Math3D.dist2D(playerPos.x, playerPos.z, g.pos.x, g.pos.z) > npcRange) continue
      val shirt = if (g.isBoss) 0xFFD97706 else 0xFF991B1B
      val pants = if (g.isBoss) 0xFF1E293B else 0xFF111827
      drawCharacter(g.pos.x, g.pos.y, g.pos.z, g.yawRad, g.walkCycle, shirt, pants, hasHelmet = g.isBoss, seatedMode = null)
      val gx = g.pos.x + cos(g.yawRad) * 0.36f + sin(g.yawRad) * 0.25f
      val gz = g.pos.z - sin(g.yawRad) * 0.36f + cos(g.yawRad) * 0.25f
      drawAt(weaponMesh, gx, g.pos.y + 1.15f, gz, g.yawRad, emissive = 0f, surfaceMode = 3f)
    }

    // Draw Player (3D GLB Hero Character OR Fallback Procedural Outfit, on foot OR seated on Bike/Rickshaw/Motorbike)
    val currVeh = currentVehicleIdx?.let { worldVehicles[it].type }
    if (!ridingMetro && (currVeh == null || currVeh == VehicleType.BICYCLE || currVeh == VehicleType.RICKSHAW || currVeh == VehicleType.MOTORBIKE)) {
      var px = playerPos.x
      var py = playerPos.y
      var pz = playerPos.z
      val activeGlb = if (useGlbCharacter) glbModel else null
      if (currVeh == VehicleType.MOTORBIKE) {
        px += sin(playerYaw) * (-0.18f)
        pz += cos(playerYaw) * (-0.18f)
        py += if (activeGlb != null) 0.44f else 0.56f
      } else if (currVeh == VehicleType.BICYCLE) {
        px += sin(playerYaw) * (-0.34f)
        pz += cos(playerYaw) * (-0.34f)
        py += if (activeGlb != null) 0.36f else 0.50f
      } else if (currVeh == VehicleType.RICKSHAW) {
        px += sin(playerYaw) * 0.34f
        pz += cos(playerYaw) * 0.34f
        py += if (activeGlb != null) 0.32f else 0.46f
      }
      val effectiveWalk = if (punchAnimTimer > 0f) walkCycle + punchAnimTimer * 18f else walkCycle

      if (activeGlb != null) {
        activeGlb.updatePoseAndSkin(
          shaderTimeSec = shaderTimeSec,
          walkCycle = effectiveWalk,
          moveSpeedRatio = playerMoveSpeedRatio,
          isAirborne = isPlayerAirborne,
          seatedMode = currVeh,
          equippedWeapon = equippedWeapon,
          isAiming = aimModeActive,
          punchAnimTimer = punchAnimTimer,
        )
        GLES20.glUseProgram(texturedShader.programId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(texturedShader.uTextureLoc, 0)
        GLES20.glUniform3f(texturedShader.uLightDirLoc, lx, ly, lz)
        GLES20.glUniform3f(texturedShader.uSunColorLoc, sunR, sunG, sunB)
        GLES20.glUniform3f(texturedShader.uAmbientColorLoc, ambR, ambG, ambB)
        GLES20.glUniform3f(texturedShader.uFogColorLoc, skyR, skyG, skyB)
        GLES20.glUniform1f(texturedShader.uFogDensityLoc, activeFogDensity)
        GLES20.glUniform1f(texturedShader.uEmissiveLoc, if (isNight) 0.14f else 0.04f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, py, pz)
        if (abs(playerYaw) > 0.0001f) {
          Matrix.rotateM(modelMatrix, 0, Math.toDegrees(playerYaw.toDouble()).toFloat(), 0f, 1f, 0f)
        }
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(texturedShader.uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(texturedShader.uModelLoc, 1, false, modelMatrix, 0)
        activeGlb.draw(texturedShader)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glUseProgram(shader.programId)

        if (currVeh == null && equippedWeapon != WeaponType.FIST && !isWasted) {
          val lxHand = activeGlb.rightHandLocalPos.x
          val lyHand = activeGlb.rightHandLocalPos.y
          val lzHand = activeGlb.rightHandLocalPos.z
          val wx = px + lxHand * cos(playerYaw) + lzHand * sin(playerYaw)
          val wz = pz - lxHand * sin(playerYaw) + lzHand * cos(playerYaw)
          val gunScale = if (equippedWeapon == WeaponType.RPG || equippedWeapon == WeaponType.ASSAULT_RIFLE) 1.45f else 1.0f
          drawScaledAt(weaponMesh, wx, py + lyHand, wz, playerYaw, gunScale, emissive = 0f, tint = floatArrayOf(1f, 1f, 1f))
        }
      } else {
        drawCharacter(
          px,
          py,
          pz,
          playerYaw,
          effectiveWalk,
          equippedOutfit.shirtHex,
          equippedOutfit.pantsHex,
          equippedOutfit.hasHelmet,
          seatedMode = currVeh,
        )
        if (currVeh == null && equippedWeapon != WeaponType.FIST && !isWasted) {
          val wx = px + cos(playerYaw) * 0.38f + sin(playerYaw) * 0.24f
          val wz = pz - sin(playerYaw) * 0.38f + cos(playerYaw) * 0.24f
          val gunScale = if (equippedWeapon == WeaponType.RPG || equippedWeapon == WeaponType.ASSAULT_RIFLE) 1.45f else 1.0f
          drawScaledAt(weaponMesh, wx, py + 1.16f, wz, playerYaw, gunScale, emissive = 0f, tint = floatArrayOf(1f, 1f, 1f))
        }
      }
    }

    // Draw Active Bullets / Grenades / Rockets & Fireball Explosions
    for (p in projectiles) {
      if (p.isGrenade) {
        drawScaledAt(grenadeMesh, p.pos.x, p.pos.y, p.pos.z, shaderTimeSec * 8f, 1.3f, emissive = 0.25f, tint = floatArrayOf(1f, 1f, 1f))
      } else {
        val bTint = when {
          p.explosiveRadius > 0f -> floatArrayOf(1.0f, 0.55f, 0.1f)
          p.fromPlayer -> floatArrayOf(1.0f, 0.92f, 0.35f)
          else -> floatArrayOf(1.0f, 0.20f, 0.20f)
        }
        val bScale = if (p.explosiveRadius > 0f) 2.2f else 1.0f
        val bYaw = kotlin.math.atan2(p.dirX, p.dirZ)
        drawScaledAt(bulletMesh, p.pos.x, p.pos.y, p.pos.z, bYaw, bScale, emissive = 0.95f, tint = bTint)
      }
    }
    for (ex in explosions) {
      val tNorm = (ex.ageSec / 0.65f).coerceIn(0f, 1f)
      val scale = ex.maxRadius * (0.3f + tNorm * 0.85f)
      drawScaledAt(explosionMesh, ex.x, ex.y, ex.z, shaderTimeSec * 4f, scale, emissive = 1.0f, tint = floatArrayOf(1.0f, 0.65f, 0.15f))
    }

    // Draw Collectible Coins & Gems
    for (c in collectibles) {
      if (c.respawnTimer <= 0f && Math3D.dist2D(playerPos.x, playerPos.z, c.x, c.z) <= cullRange) {
        val cy = DhakaWorldBuilder.getTerrainHeight(c.x, c.z) + 1.15f + sin(rotorAngle * 0.25f + c.id) * 0.22f
        val mesh = if (c.isGem) gemMesh else coinMesh
        drawAt(mesh, c.x, cy, c.z, rotorAngle * 0.22f + c.id, emissive = 0.45f, surfaceMode = 2f)
      }
    }

    // Draw Owned Property Floating Markers
    for (prop in BanglaWorldCatalog.properties) {
      if (ownedProperties.contains(prop.id) && Math3D.dist2D(playerPos.x, playerPos.z, prop.x, prop.z) <= cullRange) {
        val my = DhakaWorldBuilder.getTerrainHeight(prop.x, prop.z) + 9.2f + sin(rotorAngle * 0.2f) * 0.35f
        drawAt(propertyMarkerMesh, prop.x, my, prop.z, rotorAngle * 0.12f, emissive = 0.55f, surfaceMode = 2f)
      }
    }

    // Draw Active Mission Beacon
    activeMission?.let { m ->
      val bx = if (!missionPickedUp) m.pickupX else m.dropX
      val bz = if (!missionPickedUp) m.pickupZ else m.dropZ
      val by = DhakaWorldBuilder.getTerrainHeight(bx, bz) + 0.2f + sin(rotorAngle * 0.2f) * 0.35f
      val tint = if (!missionPickedUp) floatArrayOf(0.1f, 0.95f, 0.45f) else floatArrayOf(1f, 0.25f, 0.25f)
      drawAt(beaconMesh, bx, by, bz, rotorAngle * 0.15f, emissive = 0.8f, tint = tint, surfaceMode = 2f)
    }

    // Draw Active Race Checkpoints or Aerial Golden Rings
    activeRace?.let { race ->
      race.checkpoints.getOrNull(raceCheckpointIdx)?.let { cp ->
        if (race.isAerialRings) {
          val nextCp = race.checkpoints.getOrNull(raceCheckpointIdx + 1)
          val ringYaw = if (nextCp != null) kotlin.math.atan2(nextCp.x - cp.x, nextCp.z - cp.z) else 0f
          drawAt(aerialRingMesh, cp.x, cp.y, cp.z, ringYaw, emissive = 0.92f, surfaceMode = 2f)
        } else {
          val cy = DhakaWorldBuilder.getTerrainHeight(cp.x, cp.z) + 0.3f + sin(rotorAngle * 0.25f) * 0.3f
          drawScaledAt(beaconMesh, cp.x, cy, cp.z, rotorAngle * 0.3f, 1.35f, emissive = 0.95f, tint = floatArrayOf(1.0f, 0.78f, 0.12f))
        }
      }
    }

    // Draw Ride-Share Pickup/Drop Beacon
    if (rideShareActive) {
      val rx = if (!rideSharePickedUp) rideSharePickupX else rideShareDropX
      val rz = if (!rideSharePickedUp) rideSharePickupZ else rideShareDropZ
      val ry = DhakaWorldBuilder.getTerrainHeight(rx, rz) + 0.25f + sin(rotorAngle * 0.2f) * 0.3f
      val rTint = if (!rideSharePickedUp) floatArrayOf(0.15f, 0.95f, 0.55f) else floatArrayOf(0.95f, 0.35f, 0.85f)
      drawAt(beaconMesh, rx, ry, rz, rotorAngle * 0.2f, emissive = 0.85f, tint = rTint, surfaceMode = 2f)
    }

    // Draw Custom GPS Waypoint Cyan Beacon
    val gpx = gpsWaypointX
    val gpz = gpsWaypointZ
    if (gpx != null && gpz != null) {
      val gy = DhakaWorldBuilder.getTerrainHeight(gpx, gpz) + 0.25f + sin(rotorAngle * 0.22f) * 0.4f
      drawAt(beaconMesh, gpx, gy, gpz, -rotorAngle * 0.18f, emissive = 0.9f, tint = floatArrayOf(0.05f, 0.85f, 1.0f), surfaceMode = 2f)
    }

    // Draw Live 3D Crosshair / Target Lock Marker on World Target
    val aimTarget = currentAimTargetPos
    if (aimTarget != null && cameraShowcaseMode == CameraShowcaseMode.GAMEPLAY && !isWasted) {
      val aimTint = if (currentAimTargetLocked) {
        floatArrayOf(1.0f, 0.16f, 0.18f)
      } else {
        floatArrayOf(0.98f, 0.84f, 0.18f)
      }
      val aimScale = if (currentAimTargetLocked) 0.58f else 0.38f
      val ay = aimTarget.y + 0.25f + sin(rotorAngle * 0.45f) * 0.18f
      drawScaledAt(beaconMesh, aimTarget.x, ay, aimTarget.z, shaderTimeSec * 3.5f, aimScale, emissive = 0.95f, tint = aimTint)
    }

    // Draw Spinning Ceiling & Desk Fans inside Garages, Tong Stalls & Hand-Fan Carts
    val fanRange = if (graphicsQuality == GraphicsQuality.LOW) 55f else 110f
    worldBuild?.fanPositions?.forEach { fp ->
      if (Math3D.dist2D(playerPos.x, playerPos.z, fp.x, fp.z) <= fanRange) {
        drawAt(fanBladeMesh, fp.x, fp.y, fp.z, rotorAngle * 1.45f, emissive = 0.05f, surfaceMode = 3f)
      }
    }

    // Draw Rising Smoke Puffs from Damaged Vehicles
    for (sp in smokeParticles) {
      val sNorm = (sp.ageSec / 1.25f).coerceIn(0f, 1f)
      val scale = 0.65f + sNorm * 1.45f
      val shade = 0.55f - sNorm * 0.25f
      drawScaledAt(smokePuffMesh, sp.x, sp.y, sp.z, sp.ageSec * 2.2f, scale, emissive = 0.1f, tint = floatArrayOf(shade, shade, shade))
    }

    // Draw Repair Garage Beacons (when driving) & Bank/Gold Vault Heist Beacons (when ready)
    if (currentVehicleIdx != null) {
      worldBuild?.repairGarages?.forEach { rg ->
        if (Math3D.dist2D(playerPos.x, playerPos.z, rg.x, rg.z) <= cullRange) {
          val ry = rg.y + 0.22f + sin(rotorAngle * 0.22f) * 0.22f
          drawScaledAt(beaconMesh, rg.x, ry, rg.z, rotorAngle * 0.2f, 0.72f, emissive = 0.75f, tint = floatArrayOf(0.15f, 0.92f, 0.45f))
        }
      }
    }
    worldBuild?.heistSpots?.forEach { hs ->
      if ((heistCooldowns[hs.id] ?: 0f) <= 0f && Math3D.dist2D(playerPos.x, playerPos.z, hs.x, hs.z) <= cullRange) {
        val hy = DhakaWorldBuilder.getTerrainHeight(hs.x, hs.z) + 0.22f + sin(rotorAngle * 0.28f) * 0.25f
        drawScaledAt(beaconMesh, hs.x, hy, hs.z, -rotorAngle * 0.25f, 0.78f, emissive = 0.9f, tint = floatArrayOf(1.0f, 0.78f, 0.12f))
      }
    }

    // Draw Rain Streaks
    if (weatherMode == WeatherMode.RAIN && graphicsQuality != GraphicsQuality.LOW) {
      for (drop in rainDrops) {
        drawAt(rainDropMesh, playerPos.x + drop.x, playerPos.y + drop.y, playerPos.z + drop.z, 0f, emissive = 0.5f, surfaceMode = 2f)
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

    if (seatedMode == VehicleType.BICYCLE || seatedMode == VehicleType.RICKSHAW || seatedMode == VehicleType.MOTORBIKE) {
      val torsoPitch = if (seatedMode == VehicleType.MOTORBIKE) 22f else 14f
      val armPitch = if (seatedMode == VehicleType.MOTORBIKE) -58f else -54f
      val pedalSwing = if (seatedMode == VehicleType.MOTORBIKE) 0f else sin(cycle) * 24f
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

    val active = abs(cycle) > 0.001f
    val swing = if (active) sin(cycle) * 24f else 0f
    val bobY = if (active) abs(cos(cycle)) * 0.035f else 0f
    val torsoLean = if (active) 4.5f else 0f
    drawTransformed(if (hasHelmet) pm.helmetMesh else pm.headMesh, x, y + 1.38f + bobY, z, yawRad, 0f, floatArrayOf(1f, 1f, 1f))
    drawTransformed(pm.torsoMesh, x, y + 1.02f + bobY, z, yawRad, torsoLean, shirtRgb)

    val armX = cos(yawRad) * 0.38f
    val armZ = -sin(yawRad) * 0.38f
    drawTransformed(pm.armMesh, x + armX, y + 1.28f + bobY, z + armZ, yawRad, swing * 0.72f, shirtRgb)
    drawTransformed(pm.armMesh, x - armX, y + 1.28f + bobY, z - armZ, yawRad, -swing * 0.72f, shirtRgb)

    val legX = cos(yawRad) * 0.16f
    val legZ = -sin(yawRad) * 0.16f
    drawTransformed(pm.legMesh, x + legX, y + 0.68f + bobY, z + legZ, yawRad, -swing, pantsRgb)
    drawTransformed(pm.legMesh, x - legX, y + 0.68f + bobY, z - legZ, yawRad, swing, pantsRgb)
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
    GLES20.glUniform1f(shader.uSurfaceModeLoc, 3f)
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
    surfaceMode: Float = 3f,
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
    GLES20.glUniform1f(shader.uSurfaceModeLoc, surfaceMode)
    GLES20.glUniform3f(shader.uTintLoc, tint[0], tint[1], tint[2])
    mesh.draw(shader)
  }

  private fun drawScaledAt(
    mesh: GpuMesh?,
    x: Float,
    y: Float,
    z: Float,
    yawRad: Float,
    scale: Float,
    emissive: Float,
    tint: FloatArray,
  ) {
    if (mesh == null) return
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    if (abs(yawRad) > 0.0001f) {
      Matrix.rotateM(modelMatrix, 0, Math.toDegrees(yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
    }
    Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMatrix, 0)
    GLES20.glUniform1f(shader.uEmissiveLoc, emissive)
    GLES20.glUniform1f(shader.uSurfaceModeLoc, 2f)
    GLES20.glUniform3f(shader.uTintLoc, tint[0], tint[1], tint[2])
    mesh.draw(shader)
  }
}
