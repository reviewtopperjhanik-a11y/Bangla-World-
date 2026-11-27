package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BanglaWorldCatalog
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
  val minZ: Float,
  val maxZ: Float,
  var dir: Float,
  val speed: Float,
)

data class NpcPedestrian(
  val pos: Vec3,
  var yawRad: Float,
  val centerX: Float,
  val centerZ: Float,
  val phase: Float,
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
}

class BanglaWorldRenderer(
  private val onTelemetry: (EngineTelemetry) -> Unit,
) : GLSurfaceView.Renderer {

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

  // Input state updated from UI thread
  @Volatile var joyX: Float = 0f
  @Volatile var joyY: Float = 0f
  @Volatile var throttleInput: Float = 0f // 1 accelerate, -1 brake/reverse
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
  @Volatile var ownedProperties: Set<String> = emptySet()
  @Volatile var activeMission: MissionDefinition? = null
  @Volatile var missionPickedUp: Boolean = false
  @Volatile var stamina: Float = 100f
  @Volatile var fuel: Float = 100f

  val commandQueue = ConcurrentLinkedQueue<EngineCommand>()

  // Simulation state (GL Thread)
  private val playerPos = Vec3(0f, 0f, 16f)
  private var playerVelY = 0f
  private var playerYaw = PI.toFloat()
  private var walkCycle = 0f
  private var currentVehicleIdx: Int? = null
  private var ridingMetro = false
  private var rotorAngle = 0f

  // MRT-6 Metro State
  private var metroZ = -52f
  private var metroDir = 1f
  private var metroPauseTimer = 2.0f

  // Camera smooth position (behind player looking north toward Sangsad Bhaban)
  private val camPos = Vec3(0f, 4.4f, 23f)

  // Vehicles placed across Dhaka & Bangladesh
  private val worldVehicles = mutableListOf(
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-4.5f, 0f, 8f), 0.2f),
    ParkedVehicle(VehicleType.BICYCLE, Vec3(4.5f, 0f, 14f), -0.4f),
    ParkedVehicle(VehicleType.CNG, Vec3(-4.5f, 0f, -10f), 0f),
    ParkedVehicle(VehicleType.CAR, Vec3(4.5f, 0f, -24f), 3.14f),
    ParkedVehicle(VehicleType.BUS, Vec3(-4.5f, 0f, 34f), 0f),
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(24f, 0f, 32f), 1.2f),
    ParkedVehicle(VehicleType.BICYCLE, Vec3(42f, 0f, -15f), -1.4f),
    ParkedVehicle(VehicleType.BOAT, Vec3(-18f, -0.25f, 94.0f), 2.8f),
    ParkedVehicle(VehicleType.BOAT, Vec3(169f, -0.25f, 160f), 1.5f),
    ParkedVehicle(VehicleType.HELICOPTER, Vec3(-48f, 0f, -64f), 0.3f),
    ParkedVehicle(VehicleType.PLANE, Vec3(-63f, 0f, -84f), 0.0f),
    // Vehicles in expanded Bangladesh cities
    ParkedVehicle(VehicleType.RICKSHAW, Vec3(-108f, 0f, -20f), 1.5f),
    ParkedVehicle(VehicleType.BICYCLE, Vec3(-70f, 0f, -110f), 0.4f),
    ParkedVehicle(VehicleType.CAR, Vec3(-26f, 0f, -135f), 1.57f),
    ParkedVehicle(VehicleType.CNG, Vec3(-88f, 0f, 152f), 0.8f),
    ParkedVehicle(VehicleType.CAR, Vec3(128f, 0f, 76f), 0.0f),
  )

  private val collectibles = mutableListOf(
    // Dhaka Coins
    WorldCollectible(1, 0f, 2f, false),
    WorldCollectible(2, 0f, -18f, false),
    WorldCollectible(3, 18f, -15f, false),
    WorldCollectible(4, 48f, -15f, true),   // Hatirjheel Gem
    WorldCollectible(5, 28f, 22f, false),
    WorldCollectible(6, 46f, 42f, false),
    WorldCollectible(7, -14f, 45f, false),
    WorldCollectible(8, -42f, 42f, true),  // Lalbagh Gem
    WorldCollectible(9, -18f, 66f, false),
    WorldCollectible(10, -35f, -55f, false),
    WorldCollectible(11, -55f, -52f, true), // Airport Gem
    WorldCollectible(12, 0f, 52f, false),
    // Expanded Bangladesh Coins & Gems
    WorldCollectible(13, -112f, -34f, false),
    WorldCollectible(14, -115f, -16f, true), // Rajshahi Gem
    WorldCollectible(15, -75f, -104f, false),
    WorldCollectible(16, -30f, -132f, true), // Rangpur Gem
    WorldCollectible(17, 0f, 126f, true),    // Padma Bridge Gem
    WorldCollectible(18, -90f, 155f, false),
    WorldCollectible(19, -52f, 168f, false),
    WorldCollectible(20, 125f, 80f, false),
    WorldCollectible(21, 140f, 40f, false),
    WorldCollectible(22, 155f, -30f, true),  // Nilgiri Peak Gem
    WorldCollectible(23, 155f, 148f, false),
    WorldCollectible(24, 192f, 198f, true),  // Saint Martin Gem
  )

  private val aiTraffic = listOf(
    AiTrafficAgent(VehicleType.RICKSHAW, Vec3(-2.5f, 0f, -30f), 0f, -65f, 80f, 1f, 6.5f),
    AiTrafficAgent(VehicleType.CNG, Vec3(2.5f, 0f, 45f), 3.14f, -65f, 80f, -1f, 11f),
    AiTrafficAgent(VehicleType.CAR, Vec3(2.5f, 0f, -55f), 3.14f, -65f, 80f, -1f, 15f),
    AiTrafficAgent(VehicleType.BUS, Vec3(-2.5f, 0f, 15f), 0f, -65f, 80f, 1f, 9.5f),
  )

  private val pedestrians = listOf(
    NpcPedestrian(Vec3(8f, 0f, -15f), 0f, 8f, -15f, 0f, 0xFF008751, 0xFF1F3A5F),
    NpcPedestrian(Vec3(26f, 0f, 31f), 1.2f, 26f, 31f, 1.5f, 0xFFF4EDE0, 0xFFEDE8DF),
    NpcPedestrian(Vec3(-16f, 0f, 68f), 2.4f, -16f, 68f, 3.1f, 0xFFD86C70, 0xFF5D4037),
    NpcPedestrian(Vec3(-48f, 0f, 40f), 0.7f, -48f, 40f, 4.2f, 0xFF1976D2, 0xFF263238),
  )

  private val rainDrops = Array(140) {
    Vec3(
      (Random.nextFloat() - 0.5f) * 32f,
      Random.nextFloat() * 18f,
      (Random.nextFloat() - 0.5f) * 32f,
    )
  }

  private var lastFrameNs = System.nanoTime()
  private var telemetryAccum = 0f
  private var pendingCoins = 0
  private var pendingGems = 0
  private var lastBlockedNoticeTime = 0L

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glDisable(GLES20.GL_CULL_FACE)

    shader = ShaderProgram()
    rebuildWorldMeshes(graphicsQuality)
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
    worldBuild = DhakaWorldBuilder.buildWorld(includeExtraDetail = quality != GraphicsQuality.LOW)
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    GLES20.glViewport(0, 0, width, height)
    val ratio = width.toFloat() / maxOf(1, height).toFloat()
    Matrix.perspectiveM(projMatrix, 0, 56f, ratio, 0.4f, 380f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val nowNs = System.nanoTime()
    val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastFrameNs = nowNs

    processCommands()
    val stepResult = updateSimulation(dt)
    renderScene()

    telemetryAccum += dt
    if (telemetryAccum >= 0.08f || stepResult.missionEvent != null || stepResult.zoneBlockedEvent != null || stepResult.collectedCoins > 0 || stepResult.collectedGems > 0) {
      telemetryAccum = 0f
      pendingCoins = 0
      pendingGems = 0
      onTelemetry(stepResult)
    }
  }

  private fun processCommands() {
    while (true) {
      val cmd = commandQueue.poll() ?: break
      when (cmd) {
        is EngineCommand.TeleportTo -> {
          currentVehicleIdx = null
          ridingMetro = false
          playerPos.x = cmd.x
          playerPos.z = cmd.z
          playerPos.y = DhakaWorldBuilder.getTerrainHeight(cmd.x, cmd.z)
          playerVelY = 0f
        }
        is EngineCommand.SpawnVehicle -> {
          currentVehicleIdx = null
          ridingMetro = false
          val sx = playerPos.x + sin(playerYaw) * 3.8f
          val sz = playerPos.z + cos(playerYaw) * 3.8f
          val sy = if (cmd.type.isWatercraft) -0.25f else DhakaWorldBuilder.getTerrainHeight(sx, sz)
          worldVehicles.add(ParkedVehicle(cmd.type, Vec3(sx, sy, sz), playerYaw))
          currentVehicleIdx = worldVehicles.lastIndex
        }
        is EngineCommand.ToggleEnterExitVehicle -> {
          if (ridingMetro) {
            ridingMetro = false
            playerPos.x = -11.5f
            playerPos.z = metroZ.coerceIn(-54f, 54f)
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
                val sideX = v.pos.x + cos(v.yawRad) * 2.2f
                val sideZ = v.pos.z - sin(v.yawRad) * 2.2f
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
              playerVelY = 0f
            }
          } else {
            // 1. Check Metro station or nearby moving train first
            val distToTrain = Math3D.dist2D(playerPos.x, playerPos.z, -20f, metroZ)
            val nearestStation = worldBuild?.metroStations?.minByOrNull {
              Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z)
            }
            val distToStation = nearestStation?.let {
              Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z)
            } ?: Float.MAX_VALUE

            if (distToStation < 13.5f || distToTrain < 18f) {
              if (distToStation < 13.5f && nearestStation != null && distToTrain >= 18f) {
                // Summon MRT-6 train directly to the player's station so boarding always works
                metroZ = nearestStation.z
                metroPauseTimer = 2.5f
              }
              ridingMetro = true
              playerPos.x = -20f
              playerPos.y = 8.4f
              playerPos.z = metroZ
              playerVelY = 0f
            } else {
              // 2. Find closest vehicle within its generous boardingRadius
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
              playerVelY = 7.2f
            }
          }
        }
        is EngineCommand.DescendAircraft -> {
          // Handled continuously via ascendInput
        }
        is EngineCommand.SetQuality -> {
          graphicsQuality = cmd.quality
          rebuildWorldMeshes(cmd.quality)
        }
      }
    }
  }

  private fun updateSimulation(dt: Float): EngineTelemetry {
    if (autoDayNight) {
      timeOfDayHours = (timeOfDayHours + dt * 0.08f) % 24f
    }
    rotorAngle = (rotorAngle + dt * 16f) % (2f * PI.toFloat())

    // Update MRT-6 Metro Rail
    if (metroPauseTimer > 0f) {
      metroPauseTimer -= dt
    } else {
      val prevZ = metroZ
      metroZ += metroDir * 14f * dt
      for (sz in listOf(-52f, 5f, 52f)) {
        if ((prevZ < sz && metroZ >= sz) || (prevZ > sz && metroZ <= sz)) {
          metroZ = sz
          metroPauseTimer = 3.2f
          if (sz == 52f) metroDir = -1f
          if (sz == -52f) metroDir = 1f
          break
        }
      }
      if (metroZ > 54f) { metroZ = 54f; metroDir = -1f }
      if (metroZ < -54f) { metroZ = -54f; metroDir = 1f }
    }

    // Update AI Traffic
    for (agent in aiTraffic) {
      agent.pos.z += agent.dir * agent.speed * dt
      if (agent.pos.z > agent.maxZ) {
        agent.pos.z = agent.maxZ
        agent.dir = -1f
        agent.yawRad = PI.toFloat()
      } else if (agent.pos.z < agent.minZ) {
        agent.pos.z = agent.minZ
        agent.dir = 1f
        agent.yawRad = 0f
      }
    }

    // Update Rain particles
    if (weatherMode == WeatherMode.RAIN) {
      for (drop in rainDrops) {
        drop.y -= 26f * dt
        if (drop.y < 0f) {
          drop.y = 16f + Random.nextFloat() * 4f
          drop.x = (Random.nextFloat() - 0.5f) * 32f
          drop.z = (Random.nextFloat() - 0.5f) * 32f
        }
      }
    }

    var speedKmh = 0
    var staminaDelta = 0.8f * dt
    var fuelDelta = 0f
    var blockedZone: WorldZone? = null

    val vIdx = currentVehicleIdx
    if (ridingMetro) {
      playerPos.x = -20f
      playerPos.y = 8.4f
      playerPos.z = metroZ
      playerYaw = if (metroDir > 0) 0f else PI.toFloat()
      speedKmh = if (metroPauseTimer > 0f) 0 else 58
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
        v.speed = Math3D.lerp(v.speed, 0f, dt * 2.5f)
      }

      val turnFactor = if (v.type.isAircraft) 1.5f else if (abs(v.speed) > 0.4f) 1.9f else 0.7f
      v.yawRad -= steerInput * turnFactor * dt
      val nextX = v.pos.x + sin(v.yawRad) * v.speed * dt
      val nextZ = v.pos.z + cos(v.yawRad) * v.speed * dt

      // Zone Unlock Check
      val candidateZone = zoneAt(nextX, nextZ)
      if (!unlockedZones.contains(candidateZone) && !v.type.isAircraft) {
        v.speed = 0f
        blockedZone = candidateZone
      } else if (v.type.isWatercraft) {
        if (DhakaWorldBuilder.isWaterAt(nextX, nextZ)) {
          v.pos.x = nextX
          v.pos.z = nextZ
        } else {
          v.speed *= -0.2f
        }
        v.pos.y = -0.25f
      } else if (v.type.isAircraft) {
        v.pos.x = nextX.coerceIn(-152f, 222f)
        v.pos.z = nextZ.coerceIn(-170f, 228f)
        val ground = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
        if (abs(ascendInput) > 0.05f) {
          v.pos.y = (v.pos.y + ascendInput * 11f * dt).coerceIn(ground, 48f)
        } else if (v.type == VehicleType.PLANE && abs(v.speed) > 18f && v.pos.y < ground + 12f) {
          v.pos.y += 4.5f * dt
        }
        if (v.pos.y < ground) v.pos.y = ground
      } else {
        // Land vehicle
        if (!DhakaWorldBuilder.isWaterAt(nextX, nextZ)) {
          v.pos.x = nextX.coerceIn(-152f, 222f)
          v.pos.z = nextZ.coerceIn(-170f, 228f)
          worldBuild?.colliders?.forEach { it.pushOut(v.pos, 1.3f) }
        } else {
          v.speed = 0f
        }
        v.pos.y = DhakaWorldBuilder.getTerrainHeight(v.pos.x, v.pos.z)
      }

      playerPos.x = v.pos.x
      playerPos.y = v.pos.y + 0.5f
      playerPos.z = v.pos.z
      playerYaw = v.yawRad
      speedKmh = (abs(v.speed) * 3.2f).toInt()
      if (!v.type.usesFuel && abs(v.speed) > 1f) {
        walkCycle += dt * abs(v.speed) * 0.9f
      }
    } else {
      // On Foot Movement relative to camera yaw
      val mag = sqrt(joyX * joyX + joyY * joyY).coerceAtMost(1f)
      if (mag > 0.08f) {
        val sprintBoost = if (stamina > 10f) 1.0f else 0.6f
        val moveSpeed = 10.5f * mag * sprintBoost
        val inputAngle = kotlin.math.atan2(joyX, -joyY)
        val worldAngle = camYawOffset + inputAngle
        playerYaw = Math3D.lerpAngle(playerYaw, worldAngle, dt * 10f)

        val nextX = playerPos.x + sin(worldAngle) * moveSpeed * dt
        val nextZ = playerPos.z + cos(worldAngle) * moveSpeed * dt
        val candidateZone = zoneAt(nextX, nextZ)
        if (!unlockedZones.contains(candidateZone)) {
          blockedZone = candidateZone
        } else if (!DhakaWorldBuilder.isWaterAt(nextX, nextZ)) {
          playerPos.x = nextX.coerceIn(-152f, 222f)
          playerPos.z = nextZ.coerceIn(-170f, 228f)
          worldBuild?.colliders?.forEach { it.pushOut(playerPos, 0.65f) }
        }
        walkCycle += dt * moveSpeed * 1.1f
        staminaDelta = -dt * 0.9f
        speedKmh = (moveSpeed * 2.1f).toInt()
      } else {
        walkCycle = 0f
      }

      // Gravity & Ground clamp
      val ground = DhakaWorldBuilder.getTerrainHeight(playerPos.x, playerPos.z)
      playerVelY -= 19f * dt
      playerPos.y += playerVelY * dt
      if (playerPos.y <= ground) {
        playerPos.y = ground
        playerVelY = 0f
      }
    }

    // Smooth third-person orbit camera
    val camDist = when {
      ridingMetro -> 18f
      vIdx != null && worldVehicles[vIdx].type.isAircraft -> 14.5f
      vIdx != null -> 9.2f
      else -> 6.8f
    }
    if (vIdx != null && abs(worldVehicles[vIdx].speed) > 1.0f) {
      camYawOffset = Math3D.lerpAngle(camYawOffset, playerYaw, dt * 1.8f)
    }
    val lookAngle = camYawOffset
    val targetCamX = playerPos.x - sin(lookAngle) * cos(camPitch) * camDist
    val targetCamZ = playerPos.z - cos(lookAngle) * cos(camPitch) * camDist
    val targetCamY = playerPos.y + 1.8f + sin(camPitch) * camDist

    camPos.x = Math3D.lerp(camPos.x, targetCamX, dt * 7f)
    camPos.y = Math3D.lerp(camPos.y, targetCamY, dt * 7f)
    camPos.z = Math3D.lerp(camPos.z, targetCamZ, dt * 7f)

    // Detect nearby interactables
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
    val nearStation = worldBuild?.metroStations?.any { Math3D.dist2D(playerPos.x, playerPos.z, it.x, it.z) < 13.5f } ?: false

    // Update & detect collectible Coins & Gems
    for (c in collectibles) {
      if (c.respawnTimer > 0f) {
        c.respawnTimer = (c.respawnTimer - dt).coerceAtLeast(0f)
      } else if (Math3D.dist2D(playerPos.x, playerPos.z, c.x, c.z) < 3.4f) {
        c.respawnTimer = 45f
        if (c.isGem) pendingGems += 1 else pendingCoins += 1
      }
    }

    // Nearest landmark discovery
    var nearestLandmarkName: String? = null
    var nearestLandmarkId: String? = null
    for (lm in BanglaWorldCatalog.landmarks) {
      if (Math3D.dist2D(playerPos.x, playerPos.z, lm.x, lm.z) < lm.radius) {
        nearestLandmarkName = lm.nameBn
        nearestLandmarkId = lm.id
        break
      }
    }

    // Active Mission checkpoint evaluation
    var missionEvent: MissionProgressEvent? = null
    val mission = activeMission
    if (mission != null) {
      if (!missionPickedUp) {
        val dPick = Math3D.dist2D(playerPos.x, playerPos.z, mission.pickupX, mission.pickupZ)
        val vehicleOk = mission.requiredVehicle == null || (vIdx != null && worldVehicles[vIdx].type == mission.requiredVehicle)
        if (dPick < 6.5f && vehicleOk) {
          missionPickedUp = true
          missionEvent = MissionProgressEvent.PICKED_UP
        }
      } else {
        val dDrop = Math3D.dist2D(playerPos.x, playerPos.z, mission.dropX, mission.dropZ)
        if (dDrop < 7.5f) {
          missionEvent = MissionProgressEvent.COMPLETED
        }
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
    )
  }

  private fun findNearestDrySpot(x: Float, z: Float): Vec3 {
    for (r in listOf(3f, 6f, 9f, 12f, 15f)) {
      for (step in 0 until 8) {
        val angle = (step * PI / 4.0).toFloat()
        val tx = (x + cos(angle) * r).coerceIn(-150f, 220f)
        val tz = (z + sin(angle) * r).coerceIn(-168f, 224f)
        if (!DhakaWorldBuilder.isWaterAt(tx, tz)) {
          return Vec3(tx, 0f, tz)
        }
      }
    }
    return if (x > 130f) Vec3(156f, 0f, z.coerceIn(115f, 200f)) else Vec3(x.coerceIn(-130f, 100f), 0f, 88f)
  }

  private fun zoneAt(x: Float, z: Float): WorldZone {
    return when {
      z > 105f && x > 105f -> WorldZone.COXS_BAZAR
      z > 105f -> WorldZone.PADMA_SUNDARBANS
      x > 105f -> WorldZone.BANDARBAN_SYLHET
      x < -82f || z < -92f -> WorldZone.NORTH_BENGAL
      else -> WorldZone.DHAKA
    }
  }

  private fun renderScene() {
    // Compute Day/Night sky, sun, and fog colors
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
      playerPos.x, playerPos.y + 1.35f, playerPos.z,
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
      GraphicsQuality.LOW -> 0.008f
      GraphicsQuality.MEDIUM -> 0.0045f
      GraphicsQuality.HIGH -> 0.003f
    }
    GLES20.glUniform1f(shader.uFogDensityLoc, if (weatherMode == WeatherMode.RAIN) fogDensity * 1.7f else fogDensity)

    // Draw Static World
    drawAt(worldBuild?.staticMesh, 0f, 0f, 0f, 0f, emissive = 0f)
    drawAt(worldBuild?.waterMesh, 0f, sin(rotorAngle * 0.15f) * 0.06f, 0f, 0f, emissive = 0.08f)

    // Night lights glow strongly after dusk!
    val nightGlow = if (isNight) 0.95f else if (isSunset) 0.45f else 0.05f
    drawAt(worldBuild?.nightLightsMesh, 0f, 0f, 0f, 0f, emissive = nightGlow)

    // Draw Moving MRT-6 Metro Train
    drawAt(metroTrainMesh, -20f, 8.0f, metroZ, if (metroDir > 0) 0f else PI.toFloat(), emissive = if (isNight) 0.35f else 0f)

    // Draw Parked/Driven Vehicles
    for (v in worldVehicles) {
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
        vehicleMeshes[agent.type]?.let { meshSet ->
          drawAt(meshSet.bodyMesh, agent.pos.x, agent.pos.y, agent.pos.z, agent.yawRad, emissive = 0f)
        }
      }
      // Draw NPCs
      for (npc in pedestrians) {
        drawCharacter(npc.pos.x, npc.pos.y, npc.pos.z, npc.yawRad, 0f, npc.shirtColor, npc.pantsColor, false)
      }
    }

    // Draw Player (if not inside closed vehicle)
    val currVeh = currentVehicleIdx?.let { worldVehicles[it].type }
    if (!ridingMetro && (currVeh == null || currVeh == VehicleType.BICYCLE || currVeh == VehicleType.RICKSHAW)) {
      val py = if (currVeh != null) playerPos.y + 0.55f else playerPos.y
      drawCharacter(
        playerPos.x,
        py,
        playerPos.z,
        playerYaw,
        walkCycle,
        equippedOutfit.shirtHex,
        equippedOutfit.pantsHex,
        equippedOutfit.hasHelmet,
      )
    }

    // Draw Collectible Coins & Gems
    for (c in collectibles) {
      if (c.respawnTimer <= 0f) {
        val cy = DhakaWorldBuilder.getTerrainHeight(c.x, c.z) + 1.15f + sin(rotorAngle * 0.25f + c.id) * 0.22f
        val mesh = if (c.isGem) gemMesh else coinMesh
        drawAt(mesh, c.x, cy, c.z, rotorAngle * 0.22f + c.id, emissive = 0.45f)
      }
    }

    // Draw Owned Property Floating Markers
    for (prop in BanglaWorldCatalog.properties) {
      if (ownedProperties.contains(prop.id)) {
        val my = DhakaWorldBuilder.getTerrainHeight(prop.x, prop.z) + 8.5f + sin(rotorAngle * 0.2f) * 0.35f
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
  ) {
    val pm = playerMeshes ?: return
    val shirtRgb = Math3D.colorToRgb(shirtHex)
    val pantsRgb = Math3D.colorToRgb(pantsHex)
    val swing = sin(cycle) * 28f

    // Head / Helmet
    drawTransformed(if (hasHelmet) pm.helmetMesh else pm.headMesh, x, y + 1.38f, z, yawRad, 0f, floatArrayOf(1f, 1f, 1f))
    // Torso
    drawTransformed(pm.torsoMesh, x, y + 1.02f, z, yawRad, 0f, shirtRgb)
    // Arms
    val armX = cos(yawRad) * 0.38f
    val armZ = -sin(yawRad) * 0.38f
    drawTransformed(pm.armMesh, x + armX, y + 1.28f, z + armZ, yawRad, swing, shirtRgb)
    drawTransformed(pm.armMesh, x - armX, y + 1.28f, z - armZ, yawRad, -swing, shirtRgb)
    // Legs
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
