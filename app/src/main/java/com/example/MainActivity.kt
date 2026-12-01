package com.example

import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.HudModal
import com.example.game.RadioStation
import com.example.game.VehicleType
import com.example.game.WeaponType
import com.example.game.WeatherMode
import com.example.ui.ArmoryModal
import com.example.ui.BangladeshMinimap
import com.example.ui.BossHealthBanner
import com.example.ui.CinematicIntroOverlay
import com.example.ui.GameActionCluster
import com.example.ui.GameLobbyOverlay
import com.example.ui.GarageAndOutfitModal
import com.example.ui.MapAndZonesModal
import com.example.ui.MissionsModal
import com.example.ui.PhoneModal
import com.example.ui.RaceAndRideShareBanner
import com.example.ui.RewardsAndProfileModal
import com.example.ui.SettingsAndUpdaterModal
import com.example.ui.SniperScopeOverlay
import com.example.ui.TargetCrosshairOverlay
import com.example.ui.VehicleSteerPad
import com.example.ui.VirtualJoystick
import com.example.ui.WastedOverlay
import com.example.ui.theme.BanglaCrimson
import com.example.ui.theme.BanglaEmerald
import com.example.ui.theme.BanglaGold
import com.example.ui.theme.BanglaWorldTheme
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurfaceDark
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  private val viewModel: GameViewModel by viewModels()
  private var glSurfaceView: GLSurfaceView? = null

  private val pressedKeys = mutableSetOf<Int>()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes.layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
    hideSystemBars()
    setContent {
      BanglaWorldTheme {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        BanglaWorldScreen(
          state = state,
          viewModel = viewModel,
          onSurfaceCreated = { glSurfaceView = it },
        )
      }
    }
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) hideSystemBars()
  }

  private fun hideSystemBars() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }

  override fun onResume() {
    super.onResume()
    hideSystemBars()
    glSurfaceView?.onResume()
  }

  override fun onPause() {
    super.onPause()
    glSurfaceView?.onPause()
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    if (pressedKeys.add(keyCode)) {
      when (keyCode) {
        KeyEvent.KEYCODE_F, KeyEvent.KEYCODE_E -> viewModel.toggleVehicleOrMetro()
        KeyEvent.KEYCODE_SPACE -> viewModel.jump()
        KeyEvent.KEYCODE_H -> viewModel.triggerHornOrBell()
        KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_CTRL_LEFT -> viewModel.setFiring(true)
        KeyEvent.KEYCODE_Q -> viewModel.cycleWeapon()
        KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_Z -> viewModel.toggleAimMode()
        KeyEvent.KEYCODE_TAB -> viewModel.cycleTargetLock()
        KeyEvent.KEYCODE_R -> viewModel.reloadWeapon()
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> viewModel.setSprintMode(true)
      }
      updateKeyboardAxes()
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    pressedKeys.remove(keyCode)
    if (keyCode == KeyEvent.KEYCODE_J || keyCode == KeyEvent.KEYCODE_CTRL_LEFT) {
      viewModel.setFiring(false)
    }
    if (keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
      viewModel.setSprintMode(false)
    }
    updateKeyboardAxes()
    return super.onKeyUp(keyCode, event)
  }

  private fun updateKeyboardAxes() {
    var x = 0f
    var y = 0f
    if (pressedKeys.contains(KeyEvent.KEYCODE_A) || pressedKeys.contains(KeyEvent.KEYCODE_DPAD_LEFT)) x -= 1f
    if (pressedKeys.contains(KeyEvent.KEYCODE_D) || pressedKeys.contains(KeyEvent.KEYCODE_DPAD_RIGHT)) x += 1f
    if (pressedKeys.contains(KeyEvent.KEYCODE_W) || pressedKeys.contains(KeyEvent.KEYCODE_DPAD_UP)) y -= 1f
    if (pressedKeys.contains(KeyEvent.KEYCODE_S) || pressedKeys.contains(KeyEvent.KEYCODE_DPAD_DOWN)) y += 1f
    viewModel.setJoystick(x, y)
  }
}

@Composable
fun BanglaWorldScreen(
  state: GameUiState,
  viewModel: GameViewModel,
  onSurfaceCreated: (GLSurfaceView) -> Unit,
) {
  var garageInitialTab by remember { mutableIntStateOf(0) }
  var mapInitialTab by remember { mutableIntStateOf(0) }

  LaunchedEffect(state.toastMessage) {
    if (state.toastMessage != null) {
      delay(3200L)
      viewModel.clearToast()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // 1. Hardware-Accelerated 3D OpenGL Viewport
    AndroidView(
      factory = { ctx ->
        GLSurfaceView(ctx).apply {
          setEGLContextClientVersion(2)
          setEGLConfigChooser(8, 8, 8, 8, 16, 0)
          setRenderer(viewModel.renderer)
          renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
          onSurfaceCreated(this)
        }
      },
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            viewModel.addCameraDelta(dragAmount.x, dragAmount.y)
          }
        },
    )

    // 1B. Center Screen Sniper Scope OR GTA/Free-Fire Crosshair & Target Lock Reticle (non-blocking)
    val inActiveGameplay = !state.showIntroOverlay &&
      !state.showWelcomeOverlay &&
      !state.isWasted &&
      state.activeModal == HudModal.NONE
    val showSniperScope = inActiveGameplay &&
      state.currentVehicle == null &&
      !state.ridingMetro &&
      state.equippedWeapon == WeaponType.SNIPER &&
      state.isAiming
    val showCrosshair = inActiveGameplay &&
      !showSniperScope &&
      (state.currentVehicle?.isTank == true ||
        (state.currentVehicle == null && !state.ridingMetro &&
          (state.equippedWeapon != WeaponType.FIST || state.isAiming)))

    if (showSniperScope) {
      SniperScopeOverlay()
    } else if (showCrosshair) {
      TargetCrosshairOverlay(
        state = state,
        modifier = Modifier.align(Alignment.Center),
      )
    }

    if (inActiveGameplay && state.activeBossName != null && state.activeBossHp > 0f) {
      BossHealthBanner(
        bossName = state.activeBossName,
        hp = state.activeBossHp,
        maxHp = state.activeBossMaxHp,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(top = 8.dp),
      )
    }

    // 2. Active Gaming HUD
    if (!state.showIntroOverlay && !state.showWelcomeOverlay) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Top HUD Row: Minimap + Economy/Bars + Quick Action Pills
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            BangladeshMinimap(
              state = state,
              onOpenFullMap = {
                mapInitialTab = 0
                viewModel.openModal(HudModal.MAP_ZONES)
              },
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              // Taka, Speed & Landmark Card
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = HudSurfaceDark,
                border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
              ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                      text = "৳${state.taka}",
                      style = MaterialTheme.typography.titleSmall,
                      color = BanglaGold,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "\uD83E\uDE99${state.coins}",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color(0xFFFFE082),
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "\uD83D\uDC8E${state.gems}",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color(0xFF4FC3F7),
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                      text = "Lv.${state.level}",
                      style = MaterialTheme.typography.labelSmall,
                      color = BanglaEmerald,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${state.currentSpeedKmh} km/h",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                    )
                    if (state.wantedStars > 0) {
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BanglaCrimson.copy(alpha = 0.25f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BanglaCrimson),
                      ) {
                        Text(
                          text = "★".repeat(state.wantedStars) + "☆".repeat((5 - state.wantedStars).coerceAtLeast(0)),
                          style = MaterialTheme.typography.labelSmall,
                          color = Color(0xFFFCA5A5),
                          fontWeight = FontWeight.ExtraBold,
                          modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                      }
                    }
                  }
                  Spacer(Modifier.height(4.dp))
                  // Health Bar
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = "স্বাস্থ্য",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (state.health > 35f) Color(0xFF4ADE80) else Color(0xFFFCA5A5),
                      modifier = Modifier.width(38.dp),
                    )
                    LinearProgressIndicator(
                      progress = { (state.health / state.maxHealth).coerceIn(0f, 1f) },
                      color = if (state.health > 35f) Color(0xFF22C55E) else BanglaCrimson,
                      trackColor = Color(0x40FFFFFF),
                      modifier = Modifier.width(74.dp).height(6.dp),
                    )
                  }
                  Spacer(Modifier.height(3.dp))
                  // Stamina Bar
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("শক্তি", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BE7B0), modifier = Modifier.width(38.dp))
                    LinearProgressIndicator(
                      progress = { (state.stamina / 100f).coerceIn(0f, 1f) },
                      color = BanglaEmerald,
                      trackColor = Color(0x40FFFFFF),
                      modifier = Modifier.width(74.dp).height(6.dp),
                    )
                  }
                  if (state.currentVehicle != null && state.vehicleMaxHp > 0f) {
                    Spacer(Modifier.height(3.dp))
                    val vehRatio = (state.vehicleHp / state.vehicleMaxHp).coerceIn(0f, 1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = "গাড়ি",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (vehRatio < 0.45f) BanglaCrimson else Color(0xFF38BDF8),
                        modifier = Modifier.width(38.dp),
                      )
                      LinearProgressIndicator(
                        progress = { vehRatio },
                        color = if (vehRatio < 0.45f) BanglaCrimson else Color(0xFF38BDF8),
                        trackColor = Color(0x40FFFFFF),
                        modifier = Modifier.width(74.dp).height(6.dp),
                      )
                    }
                  }
                  if (state.currentVehicle?.usesFuel == true) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text("তেল", style = MaterialTheme.typography.labelSmall, color = BanglaGold, modifier = Modifier.width(38.dp))
                      LinearProgressIndicator(
                        progress = { (state.fuel / 100f).coerceIn(0f, 1f) },
                        color = BanglaGold,
                        trackColor = Color(0x40FFFFFF),
                        modifier = Modifier.width(74.dp).height(6.dp),
                      )
                    }
                  }
                  Spacer(Modifier.height(3.dp))
                  val weaponHudText = when {
                    state.currentVehicle?.isTank == true -> "🛡️ ট্যাংক ১২০মিমি"
                    state.equippedWeapon.magSize > 0 && state.reloadProgress > 0f ->
                      "🔄 রিলোড হচ্ছে..."
                    state.equippedWeapon.magSize > 0 ->
                      "🔫 ${state.equippedWeapon.shortLabelBn} ${state.currentAmmoInMag}/${state.currentAmmoReserve}"
                    else -> "🔫 ${state.equippedWeapon.shortLabelBn}"
                  }
                  Text(
                    text = weaponHudText,
                    style = MaterialTheme.typography.labelSmall,
                    color = BanglaGold,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              // Current Landmark Banner
              state.nearestLandmarkName?.let { lmName ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = BanglaEmerald.copy(alpha = 0.88f),
                ) {
                  Text(
                    text = "📍 $lmName",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              // Active GPS Waypoint Banner
              if (state.gpsWaypointX != null && state.gpsWaypointZ != null) {
                val distM = kotlin.math.hypot(
                  (state.gpsWaypointX - state.playerX).toDouble(),
                  (state.gpsWaypointZ - state.playerZ).toDouble(),
                ).toInt()
                Surface(
                  onClick = { viewModel.clearGpsWaypoint() },
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xCC0E7490),
                  border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF22D3EE)),
                ) {
                  Text(
                    text = "🧭 ${state.gpsWaypointLabel ?: "GPS"} • ${distM}m (✕)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }

          // Top-Right Quick Menu Pills
          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              HudPillButton(
                icon = Icons.Default.Phone,
                label = "ফোন",
                tint = Color(0xFF34D399),
                testTag = "open_phone_button",
                onClick = { viewModel.openModal(HudModal.PHONE) },
              )
              HudPillButton(
                icon = Icons.Default.Flag,
                label = "মিশন",
                tint = BanglaGold,
                testTag = "open_missions_button",
                onClick = { viewModel.openModal(HudModal.MISSIONS) },
              )
              HudPillButton(
                icon = Icons.Default.Security,
                label = "অস্ত্র",
                tint = BanglaCrimson,
                testTag = "open_armory_button",
                onClick = { viewModel.openModal(HudModal.ARMORY) },
              )
              HudPillButton(
                icon = Icons.Default.DirectionsCar,
                label = "গ্যারেজ",
                tint = Color(0xFF60A5FA),
                testTag = "open_garage_button",
                onClick = {
                  garageInitialTab = 0
                  viewModel.openModal(HudModal.GARAGE)
                },
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              HudPillButton(
                icon = Icons.Default.Map,
                label = "ম্যাপ",
                tint = BanglaEmerald,
                testTag = "open_map_button",
                onClick = {
                  mapInitialTab = 0
                  viewModel.openModal(HudModal.MAP_ZONES)
                },
              )
              HudPillButton(
                icon = Icons.Default.EmojiEvents,
                label = if (state.dailyClaimAvailable) "রিওয়ার্ড!" else "রিওয়ার্ড",
                tint = if (state.dailyClaimAvailable) BanglaCrimson else BanglaGold,
                testTag = "open_rewards_button",
                onClick = { viewModel.openModal(HudModal.REWARDS_PROFILE) },
              )
              HudPillButton(
                icon = Icons.Default.Settings,
                label = if (state.updateState.hasUpdate) "আপডেট!" else "সেটিংস",
                tint = if (state.updateState.hasUpdate) BanglaGold else Color.White,
                testTag = "open_settings_button",
                onClick = { viewModel.openModal(HudModal.SETTINGS_UPDATER) },
              )
              HudPillButton(
                icon = Icons.Default.Home,
                label = "লবি",
                tint = BanglaGold,
                testTag = "open_lobby_button",
                onClick = { viewModel.returnToLobby() },
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              HudPillButton(
                icon = Icons.Default.CenterFocusStrong,
                label = "ক্যামেরা",
                tint = Color(0xFF93C5FD),
                testTag = "reset_camera_button",
                onClick = { viewModel.resetCamera() },
              )
              HudPillButton(
                icon = Icons.Default.MusicNote,
                label = if (state.radioStation == RadioStation.OFF) "রেডিও" else state.radioStation.freqLabel,
                tint = BanglaGold,
                testTag = "cycle_radio_button",
                onClick = { viewModel.cycleRadioStation() },
              )
              HudPillButton(
                icon = if (state.weather == WeatherMode.RAIN) Icons.Default.WaterDrop else Icons.Default.WbSunny,
                label = if (state.weather == WeatherMode.RAIN) "বৃষ্টি" else "আবহাওয়া",
                tint = Color(0xFF38BDF8),
                testTag = "quick_weather_button",
                onClick = { viewModel.toggleWeather() },
              )
            }

            // Active Mission Objective Card
            state.activeMission?.let { m ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = HudSurfaceDark,
                border = androidx.compose.foundation.BorderStroke(1.dp, BanglaGold),
              ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                  Text(
                    text = "${m.titleBn} (${state.missionTimeLeftSec}s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = BanglaGold,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = if (!state.missionPickedUp) "সবুজ মার্কার থেকে পিকআপ করুন" else "লাল মার্কারে পৌঁছে দিন",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                  )
                }
              }
            }

            // Active Street/Aerial Race or Ride-Share HUD Card
            RaceAndRideShareBanner(
              state = state,
              onCancelRace = { viewModel.cancelRace() },
              onCancelRideShare = { viewModel.cancelRideShare() },
            )
          }
        }

        // Bottom Controls Row: Auto-Switch (4-Button Vehicle Steer Pad OR Foot Virtual Joystick) + Contextual Action Cluster
        Row(
          modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          if (state.currentVehicle != null) {
            VehicleSteerPad(onSteer = { viewModel.setSteer(it) })
          } else {
            VirtualJoystick(onMove = { x, y -> viewModel.setJoystick(x, y) })
          }

          GameActionCluster(
            state = state,
            onEnterExit = { viewModel.toggleVehicleOrMetro() },
            onHorn = { viewModel.triggerHornOrBell() },
            onJump = { viewModel.jump() },
            onFireChange = { viewModel.setFiring(it) },
            onCycleWeapon = { viewModel.cycleWeapon() },
            onReload = { viewModel.reloadWeapon() },
            onRepairVehicle = { viewModel.repairCurrentVehicle() },
            onStartHeist = { viewModel.startNearbyHeist() },
            onToggleAim = { viewModel.toggleAimMode() },
            onCycleTarget = { viewModel.cycleTargetLock() },
            onDodge = { viewModel.dodgeRoll() },
            onToggleSprint = { viewModel.toggleSprintMode() },
            onQuickMedkit = { viewModel.buyMedkit() },
            onThrottle = { viewModel.setThrottle(it) },
            onNitroBoost = { viewModel.setNitroBoost(it) },
            onAscend = { viewModel.setAscend(it) },
            onDrinkTea = { viewModel.drinkTeaAtTong() },
            onRefuel = { viewModel.refuelVehicle() },
          )
        }
      }
    }

    // 3. Cinematic 3D Intro Flyover
    if (state.showIntroOverlay && state.activeModal == HudModal.NONE) {
      CinematicIntroOverlay(
        onIntroComplete = { viewModel.finishIntro() },
      )
    }

    // 4. Full Free Fire / GTA Style Lobby
    if (!state.showIntroOverlay && state.showWelcomeOverlay && state.activeModal == HudModal.NONE) {
      GameLobbyOverlay(
        state = state,
        onStartGame = { viewModel.dismissWelcome() },
        onOpenCharacter = {
          garageInitialTab = 2
          viewModel.openModal(HudModal.GARAGE)
        },
        onSelectCharacterHero = { viewModel.selectCharacterHero(it) },
        onRotateLobbyCamera = { dx, dy -> viewModel.addCameraDelta(dx, dy) },
        onOpenGarage = {
          garageInitialTab = 0
          viewModel.openModal(HudModal.GARAGE)
        },
        onOpenArmory = { viewModel.openModal(HudModal.ARMORY) },
        onOpenMissions = { viewModel.openModal(HudModal.MISSIONS) },
        onOpenMap = {
          mapInitialTab = 0
          viewModel.openModal(HudModal.MAP_ZONES)
        },
        onOpenMapDownloads = {
          mapInitialTab = 2
          viewModel.openModal(HudModal.MAP_ZONES)
        },
        onOpenRewards = { viewModel.openModal(HudModal.REWARDS_PROFILE) },
        onOpenSettings = { viewModel.openModal(HudModal.SETTINGS_UPDATER) },
        onReplayIntro = { viewModel.replayIntro() },
      )
    }

    // Global Toast Feedback Banner (works in Lobby & Gameplay)
    AnimatedVisibility(
      visible = state.toastMessage != null && !state.showIntroOverlay,
      modifier = Modifier
        .align(Alignment.TopCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(top = 56.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xE60B2B1E),
        border = androidx.compose.foundation.BorderStroke(1.dp, BanglaEmerald),
      ) {
        Text(
          text = state.toastMessage.orEmpty(),
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
    }

    // 5. Modals
    when (state.activeModal) {
      HudModal.MISSIONS -> MissionsModal(
        state = state,
        onStartMission = { viewModel.startMission(it) },
        onCancelMission = { viewModel.cancelMission() },
        onStartRace = { viewModel.startRace(it) },
        onCancelRace = { viewModel.cancelRace() },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.GARAGE -> GarageAndOutfitModal(
        state = state,
        initialTab = garageInitialTab,
        onBuyOrSpawnVehicle = { type, useGems -> viewModel.buyOrSpawnVehicle(type, useGems) },
        onUpgradeSpeed = { viewModel.upgradeVehicleSpeed() },
        onPropertyAction = { prop, useGems -> viewModel.buyOrTravelToProperty(prop, useGems) },
        onSelectCharacterHero = { viewModel.selectCharacterHero(it) },
        onBuyOrEquipOutfit = { viewModel.buyOrEquipOutfit(it) },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.ARMORY -> ArmoryModal(
        state = state,
        onBuyOrEquipWeapon = { viewModel.buyOrEquipWeapon(it) },
        onBuyMedkit = { viewModel.buyMedkit() },
        onBuyAmmoRefill = { viewModel.buyAmmoRefill() },
        onBuyOrSpawnTank = { viewModel.buyOrSpawnVehicle(VehicleType.TANK) },
        onClearWanted = { viewModel.clearWantedWithBail() },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.MAP_ZONES -> MapAndZonesModal(
        state = state,
        initialTab = mapInitialTab,
        onSelectZone = { viewModel.unlockOrTravelToZone(it) },
        onSetGpsWaypoint = { x, z, label -> viewModel.setGpsWaypoint(x, z, label) },
        onClearGpsWaypoint = { viewModel.clearGpsWaypoint() },
        onTravelToLandmark = { viewModel.travelToLandmark(it) },
        onRefreshManifest = { viewModel.refreshMapManifest() },
        onDownloadPack = { viewModel.downloadMapPack(it) },
        onCancelPackDownload = { viewModel.cancelMapPackDownload(it) },
        onDeletePack = { viewModel.deleteMapPack(it) },
        onTravelToPack = { viewModel.travelToMapPack(it) },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.REWARDS_PROFILE -> RewardsAndProfileModal(
        state = state,
        isAchievementReady = { ach -> viewModel.isAchievementReady(ach, state) },
        onClaimDaily = { viewModel.claimDailyReward() },
        onClaimAchievement = { viewModel.claimAchievement(it) },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.SETTINGS_UPDATER -> SettingsAndUpdaterModal(
        state = state,
        isInGameplay = !state.showWelcomeOverlay && !state.showIntroOverlay,
        onReplayIntro = { viewModel.replayIntro() },
        onReturnToLobby = { viewModel.returnToLobby() },
        onSetQuality = { viewModel.setGraphicsQuality(it) },
        onToggleWeather = { viewModel.toggleWeather() },
        onToggleDayNight = { viewModel.toggleDayNightMode() },
        onToggleSound = { viewModel.toggleSound() },
        onRepoChange = { viewModel.updateGithubRepo(it) },
        onCheckUpdate = { viewModel.checkForGithubUpdate() },
        onDownloadUpdate = { viewModel.openUpdateDownload() },
        onOpenReleasePage = { viewModel.openReleasePage() },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.PHONE -> PhoneModal(
        state = state,
        onCallContact = { viewModel.callPhoneContact(it) },
        onDismissCall = { viewModel.dismissCallDialogue() },
        onAcceptCallMission = { viewModel.acceptMissionFromCall(it) },
        onStartRideShare = { viewModel.startRideShare() },
        onCancelRideShare = { viewModel.cancelRideShare() },
        onSelectRadio = { viewModel.setRadioStation(it) },
        onTrackGangCamp = { camp ->
          viewModel.setGpsWaypoint(camp.x, camp.z, camp.nameBn)
          viewModel.openModal(HudModal.NONE)
        },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.NONE -> Unit
    }

    // 6. GTA-style WASTED Death Overlay & 20% Taka Penalty
    if (state.isWasted) {
      WastedOverlay(
        state = state,
        onRespawn = { viewModel.respawnAfterWasted() },
      )
    }
  }
}

@Composable
private fun HudPillButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = HudSurfaceDark,
    border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
    modifier = Modifier.height(48.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
    }
  }
}
