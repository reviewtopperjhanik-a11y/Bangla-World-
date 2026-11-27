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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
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
import com.example.game.WeatherMode
import com.example.ui.BangladeshMinimap
import com.example.ui.GameActionCluster
import com.example.ui.GarageAndOutfitModal
import com.example.ui.MapAndZonesModal
import com.example.ui.MissionsModal
import com.example.ui.RewardsAndProfileModal
import com.example.ui.SettingsAndUpdaterModal
import com.example.ui.VirtualJoystick
import com.example.ui.WelcomeSplashOverlay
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
      }
      updateKeyboardAxes()
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    pressedKeys.remove(keyCode)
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
  LaunchedEffect(state.toastMessage) {
    if (state.toastMessage != null) {
      delay(3200L)
      viewModel.clearToast()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // 1. Hardware-Accelerated 3D OpenGL ES 3.0 Viewport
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

    // 2. Active Gaming HUD
    if (!state.showWelcomeOverlay) {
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
              onOpenFullMap = { viewModel.openModal(HudModal.MAP_ZONES) },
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
                      Text(
                        text = "★".repeat(state.wantedStars),
                        style = MaterialTheme.typography.labelSmall,
                        color = BanglaCrimson,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                  Spacer(Modifier.height(4.dp))
                  // Stamina Bar
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("শক্তি", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BE7B0), modifier = Modifier.width(34.dp))
                    LinearProgressIndicator(
                      progress = { (state.stamina / 100f).coerceIn(0f, 1f) },
                      color = BanglaEmerald,
                      trackColor = Color(0x40FFFFFF),
                      modifier = Modifier.width(74.dp).height(6.dp),
                    )
                  }
                  if (state.currentVehicle?.usesFuel == true) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text("তেল", style = MaterialTheme.typography.labelSmall, color = BanglaGold, modifier = Modifier.width(34.dp))
                      LinearProgressIndicator(
                        progress = { (state.fuel / 100f).coerceIn(0f, 1f) },
                        color = BanglaGold,
                        trackColor = Color(0x40FFFFFF),
                        modifier = Modifier.width(74.dp).height(6.dp),
                      )
                    }
                  }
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
                icon = Icons.Default.Flag,
                label = "মিশন",
                tint = BanglaGold,
                testTag = "open_missions_button",
                onClick = { viewModel.openModal(HudModal.MISSIONS) },
              )
              HudPillButton(
                icon = Icons.Default.DirectionsCar,
                label = "গ্যারেজ ও বাড়ি",
                tint = Color(0xFF60A5FA),
                testTag = "open_garage_button",
                onClick = { viewModel.openModal(HudModal.GARAGE) },
              )
              HudPillButton(
                icon = Icons.Default.EmojiEvents,
                label = if (state.dailyClaimAvailable) "রিওয়ার্ড!" else "রিওয়ার্ড",
                tint = if (state.dailyClaimAvailable) BanglaCrimson else BanglaGold,
                testTag = "open_rewards_button",
                onClick = { viewModel.openModal(HudModal.REWARDS_PROFILE) },
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              HudPillButton(
                icon = Icons.Default.Map,
                label = "ম্যাপ",
                tint = BanglaEmerald,
                testTag = "open_map_button",
                onClick = { viewModel.openModal(HudModal.MAP_ZONES) },
              )
              HudPillButton(
                icon = if (state.weather == WeatherMode.RAIN) Icons.Default.WaterDrop else Icons.Default.WbSunny,
                label = if (state.weather == WeatherMode.RAIN) "বৃষ্টি" else "আবহাওয়া",
                tint = Color(0xFF38BDF8),
                testTag = "quick_weather_button",
                onClick = { viewModel.toggleWeather() },
              )
              HudPillButton(
                icon = Icons.Default.Settings,
                label = if (state.updateState.hasUpdate) "আপডেট!" else "সেটিংস",
                tint = if (state.updateState.hasUpdate) BanglaGold else Color.White,
                testTag = "open_settings_button",
                onClick = { viewModel.openModal(HudModal.SETTINGS_UPDATER) },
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
          }
        }

        // Toast Feedback Banner
        AnimatedVisibility(
          visible = state.toastMessage != null,
          modifier = Modifier.align(Alignment.CenterHorizontally),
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

        // Bottom Controls Row: Virtual Joystick + Action Cluster
        Row(
          modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          VirtualJoystick(onMove = { x, y -> viewModel.setJoystick(x, y) })

          GameActionCluster(
            state = state,
            onEnterExit = { viewModel.toggleVehicleOrMetro() },
            onHorn = { viewModel.triggerHornOrBell() },
            onJump = { viewModel.jump() },
            onThrottle = { viewModel.setThrottle(it) },
            onNitroBoost = { viewModel.setNitroBoost(it) },
            onAscend = { viewModel.setAscend(it) },
            onDrinkTea = { viewModel.drinkTeaAtTong() },
            onRefuel = { viewModel.refuelVehicle() },
          )
        }
      }
    }

    // 3. Welcome Splash Overlay
    if (state.showWelcomeOverlay && state.activeModal == HudModal.NONE) {
      WelcomeSplashOverlay(
        updateState = state.updateState,
        onStartGame = { viewModel.dismissWelcome() },
        onOpenUpdater = { viewModel.openModal(HudModal.SETTINGS_UPDATER) },
      )
    }

    // 4. Modals
    when (state.activeModal) {
      HudModal.MISSIONS -> MissionsModal(
        state = state,
        onStartMission = { viewModel.startMission(it) },
        onCancelMission = { viewModel.cancelMission() },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.GARAGE -> GarageAndOutfitModal(
        state = state,
        onBuyOrSpawnVehicle = { type, useGems -> viewModel.buyOrSpawnVehicle(type, useGems) },
        onUpgradeSpeed = { viewModel.upgradeVehicleSpeed() },
        onPropertyAction = { prop, useGems -> viewModel.buyOrTravelToProperty(prop, useGems) },
        onBuyOrEquipOutfit = { viewModel.buyOrEquipOutfit(it) },
        onClose = { viewModel.openModal(HudModal.NONE) },
      )
      HudModal.MAP_ZONES -> MapAndZonesModal(
        state = state,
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
      HudModal.NONE -> Unit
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
