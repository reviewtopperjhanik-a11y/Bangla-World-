package com.example.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.BanglaWorldCatalog
import com.example.game.GameUiState
import com.example.game.UpdateCheckState
import com.example.game.WeaponType
import com.example.ui.theme.BanglaCrimson
import com.example.ui.theme.BanglaEmerald
import com.example.ui.theme.BanglaGold
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurfaceDark
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun BangladeshMinimap(
  state: GameUiState,
  onOpenFullMap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sirenTransition = rememberInfiniteTransition(label = "minimapSiren")
  val sirenColor by sirenTransition.animateColor(
    initialValue = BanglaCrimson,
    targetValue = Color(0xFF2563EB),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 420),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "minimapSirenColor",
  )
  val borderColor = if (state.wantedStars > 0) sirenColor else HudBorder

  Surface(
    onClick = onOpenFullMap,
    modifier = modifier.size(120.dp).testTag("minimap_card"),
    shape = RoundedCornerShape(18.dp),
    color = HudSurfaceDark,
    border = androidx.compose.foundation.BorderStroke(if (state.wantedStars > 0) 2.dp else 1.5.dp, borderColor),
  ) {
    Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val spanX = BanglaWorldCatalog.WORLD_MAX_X - BanglaWorldCatalog.WORLD_MIN_X
        val spanZ = BanglaWorldCatalog.WORLD_MAX_Z - BanglaWorldCatalog.WORLD_MIN_Z

        fun toMapX(worldX: Float): Float = ((worldX - BanglaWorldCatalog.WORLD_MIN_X) / spanX).coerceIn(0.03f, 0.97f) * w
        fun toMapY(worldZ: Float): Float = ((worldZ - BanglaWorldCatalog.WORLD_MIN_Z) / spanZ).coerceIn(0.03f, 0.97f) * h

        // Stylized Bangladesh terrain silhouette inside radar
        val bdPath = Path().apply {
          moveTo(toMapX(-120f), toMapY(-680f)) // Rangpur North
          lineTo(toMapX(60f), toMapY(-460f))   // Mymensingh
          lineTo(toMapX(650f), toMapY(-440f))  // Sylhet Jaflong
          lineTo(toMapX(510f), toMapY(40f))
          lineTo(toMapX(760f), toMapY(360f))   // Bandarban
          lineTo(toMapX(820f), toMapY(1150f))  // Cox's Bazar / Saint Martin
          lineTo(toMapX(540f), toMapY(1080f))
          lineTo(toMapX(140f), toMapY(1090f))  // Kuakata
          lineTo(toMapX(-360f), toMapY(1090f)) // Sundarbans
          lineTo(toMapX(-530f), toMapY(20f))   // Rajshahi West
          close()
        }
        drawPath(bdPath, color = Color(0xFF1A4331))
        drawPath(bdPath, color = BanglaEmerald.copy(alpha = 0.7f), style = Stroke(width = 2f))

        // Padma & Surma Rivers
        drawLine(
          color = Color(0xFF2196F3).copy(alpha = 0.65f),
          start = Offset(toMapX(-520f), toMapY(495f)),
          end = Offset(toMapX(260f), toMapY(495f)),
          strokeWidth = 5f,
        )
        drawLine(
          color = Color(0xFF2196F3).copy(alpha = 0.5f),
          start = Offset(toMapX(310f), toMapY(-68f)),
          end = Offset(toMapX(620f), toMapY(-68f)),
          strokeWidth = 2.5f,
        )

        // Real Highway Network Lines + Dhaka Alleys + Custom City Pack Roads
        for (r in BanglaWorldCatalog.roadNetwork) {
          val isAlley = r.width < 7.0f
          drawLine(
            color = if (isAlley) Color(0x44D1D5DB) else Color(0x78D1D5DB),
            start = Offset(toMapX(if (r.alongZ) r.cx else r.minX), toMapY(if (r.alongZ) r.minZ else r.cz)),
            end = Offset(toMapX(if (r.alongZ) r.cx else r.maxX), toMapY(if (r.alongZ) r.maxZ else r.cz)),
            strokeWidth = if (isAlley) 0.75f else 1.4f,
          )
        }
        for (pack in state.customPacks) {
          for (r in pack.roads) {
            drawLine(
              color = Color(0x8834D399),
              start = Offset(toMapX(if (r.alongZ) r.cx else r.minX), toMapY(if (r.alongZ) r.minZ else r.cz)),
              end = Offset(toMapX(if (r.alongZ) r.cx else r.maxX), toMapY(if (r.alongZ) r.maxZ else r.cz)),
              strokeWidth = 1.4f,
            )
          }
        }
        for (b in BanglaWorldCatalog.bridgeSpans) {
          drawLine(
            color = BanglaGold.copy(alpha = 0.7f),
            start = Offset(toMapX(if (b.alongZ) b.cx else b.minX), toMapY(if (b.alongZ) b.minZ else b.cz)),
            end = Offset(toMapX(if (b.alongZ) b.cx else b.maxX), toMapY(if (b.alongZ) b.maxZ else b.cz)),
            strokeWidth = 1.8f,
          )
        }

        // Expanded 3-Line Dhaka Mega Metro (MRT-6, MRT-1, MRT-5)
        drawLine(Color(0xFF10B981), Offset(toMapX(-46f), toMapY(-270f)), Offset(toMapX(-46f), toMapY(200f)), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(Color(0xFF38BDF8), Offset(toMapX(-236f), toMapY(-138f)), Offset(toMapX(270f), toMapY(-138f)), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(Color(0xFFF59E0B), Offset(toMapX(228f), toMapY(-142f)), Offset(toMapX(228f), toMapY(196f)), strokeWidth = 2.4f, cap = StrokeCap.Round)

        // Active Gang Camps
        for (camp in BanglaWorldCatalog.gangCamps) {
          if (!state.clearedGangCampIds.contains(camp.id)) {
            drawCircle(color = Color(0xFFEF4444), radius = 3.2f, center = Offset(toMapX(camp.x), toMapY(camp.z)))
          }
        }

        // Landmarks (built-in + custom downloaded cities)
        for (lm in state.allLandmarks) {
          val lx = toMapX(lm.x)
          val ly = toMapY(lm.z)
          val installed = lm.customPackId != null || state.installedZones.contains(lm.zone)
          val discovered = state.discoveredLandmarkIds.contains(lm.id)
          drawCircle(
            color = when {
              !installed -> Color.White.copy(alpha = 0.2f)
              discovered -> BanglaGold
              else -> Color.White.copy(alpha = 0.55f)
            },
            radius = if (discovered) 2.8f else 1.8f,
            center = Offset(lx, ly),
          )
        }

        val px = toMapX(state.playerX)
        val py = toMapY(state.playerZ)

        // Custom GPS Waypoint route
        if (state.gpsWaypointX != null && state.gpsWaypointZ != null) {
          val gx = toMapX(state.gpsWaypointX)
          val gy = toMapY(state.gpsWaypointZ)
          drawLine(
            color = Color(0xFF22D3EE).copy(alpha = 0.85f),
            start = Offset(px, py),
            end = Offset(gx, gy),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
          )
          drawCircle(color = Color(0xFF22D3EE), radius = 4.8f, center = Offset(gx, gy))
        }

        // Active Mission Target line & marker
        state.activeMission?.let { m ->
          val tx = toMapX(if (!state.missionPickedUp) m.pickupX else m.dropX)
          val ty = toMapY(if (!state.missionPickedUp) m.pickupZ else m.dropZ)
          val targetColor = if (!state.missionPickedUp) Color(0xFF4ADE80) else BanglaCrimson
          drawLine(
            color = targetColor.copy(alpha = 0.85f),
            start = Offset(px, py),
            end = Offset(tx, ty),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round,
          )
          drawCircle(color = targetColor, radius = 5.5f, center = Offset(tx, ty))
          drawCircle(color = Color.White, radius = 2.2f, center = Offset(tx, ty))
        }

        // Police Radar Blips (Red/Blue flashing dots)
        state.policePositions.forEachIndexed { idx, (polX, polZ) ->
          val rx = toMapX(polX)
          val ry = toMapY(polZ)
          val blipColor = if (idx % 2 == 0) sirenColor else Color(0xFF60A5FA)
          drawCircle(color = blipColor.copy(alpha = 0.45f), radius = 6.2f, center = Offset(rx, ry))
          drawCircle(color = blipColor, radius = 3.6f, center = Offset(rx, ry))
        }

        // Player arrow
        val dirX = sin(state.playerYawRad)
        val dirY = cos(state.playerYawRad)
        drawCircle(color = Color.White, radius = 5.2f, center = Offset(px, py))
        drawLine(
          color = BanglaCrimson,
          start = Offset(px, py),
          end = Offset(px + dirX * 9f, py + dirY * 9f),
          strokeWidth = 3f,
          cap = StrokeCap.Round,
        )
      }
      if (state.wantedStars > 0) {
        Text(
          text = "🚨 ★${state.wantedStars}",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.ExtraBold,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .background(sirenColor.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        )
      }
      Text(
        text = "🗺️ ${state.currentZone.titleBn}",
        style = MaterialTheme.typography.labelSmall,
        color = HudTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .background(Color(0xAA000000), RoundedCornerShape(6.dp))
          .padding(horizontal = 5.dp, vertical = 1.dp),
      )
    }
  }
}

@Composable
fun VirtualJoystick(
  onMove: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  var knobOffset by remember { mutableStateOf(Offset.Zero) }
  var isActive by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose { onMove(0f, 0f) }
  }

  Box(
    modifier = modifier
      .size(142.dp)
      .clip(CircleShape)
      .background(HudSurfaceDark.copy(alpha = if (isActive) 0.92f else 0.78f))
      .border(if (isActive) 2.dp else 1.5.dp, if (isActive) BanglaGold else HudBorder, CircleShape)
      .testTag("virtual_joystick")
      .pointerInput(Unit) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          down.consume()
          isActive = true
          val maxRadiusPx = size.width * 0.36f
          val center = Offset(size.width / 2f, size.height / 2f)

          fun updateFromPointer(pos: Offset) {
            val delta = pos - center
            val dist = hypot(delta.x, delta.y)
            val clamped = if (dist > maxRadiusPx && dist > 0.001f) {
              Offset(delta.x / dist * maxRadiusPx, delta.y / dist * maxRadiusPx)
            } else {
              delta
            }
            knobOffset = clamped
            onMove(
              (clamped.x / maxRadiusPx).coerceIn(-1f, 1f),
              (clamped.y / maxRadiusPx).coerceIn(-1f, 1f),
            )
          }

          updateFromPointer(down.position)
          while (true) {
            val event = awaitPointerEvent()
            val activeChange = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
            if (activeChange == null || !activeChange.pressed) break
            activeChange.consume()
            updateFromPointer(activeChange.position)
          }
          isActive = false
          knobOffset = Offset.Zero
          onMove(0f, 0f)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val maxR = size.minDimension * 0.36f
      val knobDist = hypot(knobOffset.x, knobOffset.y) / maxR.coerceAtLeast(1f)
      val inSprintZone = knobDist >= 0.72f

      // Inner walk ring & outer sprint ring
      drawCircle(color = Color.White.copy(alpha = 0.08f), radius = maxR * 0.72f, center = center)
      drawCircle(
        color = if (inSprintZone && isActive) BanglaGold.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
        radius = maxR,
        center = center,
        style = Stroke(width = if (inSprintZone && isActive) 2.2.dp.toPx() else 1.dp.toPx()),
      )
      // Subtle cardinal ticks
      val tickR = size.minDimension * 0.43f
      val tickColor = Color.White.copy(alpha = 0.25f)
      drawCircle(tickColor, radius = 2.dp.toPx(), center = Offset(center.x, center.y - tickR))
      drawCircle(tickColor, radius = 2.dp.toPx(), center = Offset(center.x, center.y + tickR))
      drawCircle(tickColor, radius = 2.dp.toPx(), center = Offset(center.x - tickR, center.y))
      drawCircle(tickColor, radius = 2.dp.toPx(), center = Offset(center.x + tickR, center.y))

      // Knob
      drawCircle(
        color = (if (inSprintZone && isActive) BanglaGold else BanglaEmerald).copy(alpha = 0.92f),
        radius = 25.dp.toPx(),
        center = center + knobOffset,
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = 25.dp.toPx(),
        center = center + knobOffset,
        style = Stroke(width = 2.dp.toPx()),
      )
    }
  }
}

@Composable
fun VehicleSteerPad(
  onSteer: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  var leftDown by remember { mutableStateOf(false) }
  var rightDown by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose { onSteer(0f) }
  }

  fun syncSteer() {
    val dir = when {
      leftDown && !rightDown -> -1f
      rightDown && !leftDown -> 1f
      else -> 0f
    }
    onSteer(dir)
  }

  Row(
    modifier = modifier
      .background(HudSurfaceDark.copy(alpha = 0.78f), RoundedCornerShape(22.dp))
      .border(1.2.dp, HudBorder, RoundedCornerShape(22.dp))
      .padding(8.dp)
      .testTag("vehicle_steer_pad"),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    HoldActionCircleButton(
      label = "বাম",
      icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
      color = if (leftDown) BanglaGold else Color(0xFF1F2F28),
      contentColor = if (leftDown) Color.Black else Color.White,
      buttonWidth = 76.dp,
      buttonHeight = 64.dp,
      testTag = "steer_left_button",
      onPressChange = { pressed ->
        if (leftDown != pressed) {
          leftDown = pressed
          syncSteer()
        }
      },
    )
    HoldActionCircleButton(
      label = "ডান",
      icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      color = if (rightDown) BanglaGold else Color(0xFF1F2F28),
      contentColor = if (rightDown) Color.Black else Color.White,
      buttonWidth = 76.dp,
      buttonHeight = 64.dp,
      testTag = "steer_right_button",
      onPressChange = { pressed ->
        if (rightDown != pressed) {
          rightDown = pressed
          syncSteer()
        }
      },
    )
  }
}

@Composable
fun TargetCrosshairOverlay(
  state: GameUiState,
  modifier: Modifier = Modifier,
) {
  var showHitMarker by remember { mutableStateOf(false) }
  LaunchedEffect(state.hitMarkerTicks) {
    if (state.hitMarkerTicks > 0) {
      showHitMarker = true
      delay(190L)
      showHitMarker = false
    }
  }

  val locked = state.hasTargetLock
  val isTank = state.currentVehicle?.isTank == true
  val reticleColor = when {
    locked -> BanglaCrimson
    state.isAiming || isTank -> BanglaGold
    else -> Color.White.copy(alpha = 0.88f)
  }

  Column(
    modifier = modifier.testTag("target_crosshair_overlay"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier.size(if (state.isAiming || locked) 58.dp else 46.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * (if (state.isAiming) 0.36f else 0.42f)
        val strokePx = if (locked) 2.6.dp.toPx() else 1.8.dp.toPx()
        val gap = r * 0.48f
        val arm = r * 0.92f

        // Outer ring when aiming or locked
        if (state.isAiming || locked || isTank) {
          drawCircle(
            color = reticleColor.copy(alpha = if (locked) 0.92f else 0.55f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = if (locked) 2.dp.toPx() else 1.4.dp.toPx()),
          )
        }
        // 4 crosshair ticks
        drawLine(reticleColor, Offset(cx - arm, cy), Offset(cx - gap, cy), strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(reticleColor, Offset(cx + gap, cy), Offset(cx + arm, cy), strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(reticleColor, Offset(cx, cy - arm), Offset(cx, cy - gap), strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(reticleColor, Offset(cx, cy + gap), Offset(cx, cy + arm), strokeWidth = strokePx, cap = StrokeCap.Round)

        // Confirmed Hit-Marker diagonal X flash
        if (showHitMarker) {
          val xInner = r * 0.30f
          val xOuter = r * 0.82f
          val hitStroke = 3.dp.toPx()
          drawLine(BanglaCrimson, Offset(cx - xOuter, cy - xOuter), Offset(cx - xInner, cy - xInner), strokeWidth = hitStroke, cap = StrokeCap.Round)
          drawLine(BanglaCrimson, Offset(cx + xInner, cy - xInner), Offset(cx + xOuter, cy - xOuter), strokeWidth = hitStroke, cap = StrokeCap.Round)
          drawLine(BanglaCrimson, Offset(cx - xOuter, cy + xOuter), Offset(cx - xInner, cy + xInner), strokeWidth = hitStroke, cap = StrokeCap.Round)
          drawLine(BanglaCrimson, Offset(cx + xInner, cy + xInner), Offset(cx + xOuter, cy + xOuter), strokeWidth = hitStroke, cap = StrokeCap.Round)
          drawCircle(color = BanglaGold.copy(alpha = 0.85f), radius = r * 0.28f, center = Offset(cx, cy), style = Stroke(width = 1.6.dp.toPx()))
        }

        // Center dot
        drawCircle(
          color = if (showHitMarker || locked) BanglaCrimson else BanglaGold,
          radius = if (showHitMarker || locked) 3.6.dp.toPx() else 2.5.dp.toPx(),
          center = Offset(cx, cy),
        )
      }
    }

    if (locked && state.lockedTargetLabel != null) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = BanglaCrimson.copy(alpha = 0.88f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
      ) {
        Text(
          text = "🎯 লক: ${state.lockedTargetLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    } else if (state.isAiming || isTank) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = HudSurfaceDark.copy(alpha = 0.78f),
        border = androidx.compose.foundation.BorderStroke(1.dp, BanglaGold.copy(alpha = 0.6f)),
      ) {
        Text(
          text = if (isTank) "কামান টার্গেট রেডি" else "স্কোপ / ফ্রি এইম",
          style = MaterialTheme.typography.labelSmall,
          color = BanglaGold,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
fun GameActionCluster(
  state: GameUiState,
  onEnterExit: () -> Unit,
  onHorn: () -> Unit,
  onJump: () -> Unit,
  onFireChange: (Boolean) -> Unit,
  onCycleWeapon: () -> Unit,
  onReload: () -> Unit,
  onRepairVehicle: () -> Unit,
  onStartHeist: () -> Unit,
  onToggleAim: () -> Unit,
  onCycleTarget: () -> Unit,
  onDodge: () -> Unit,
  onToggleSprint: () -> Unit,
  onQuickMedkit: () -> Unit,
  onThrottle: (Float) -> Unit,
  onNitroBoost: (Boolean) -> Unit,
  onAscend: (Float) -> Unit,
  onDrinkTea: () -> Unit,
  onRefuel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Context interact prompts (Tong Stall / Fuel Pump / Repair Garage / Bank Vault Heist)
    if (state.nearTongStall && state.currentVehicle == null) {
      Button(
        onClick = onDrinkTea,
        colors = ButtonDefaults.buttonColors(containerColor = BanglaGold, contentColor = Color(0xFF1F1600)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.height(48.dp).testTag("tong_tea_button"),
      ) {
        Icon(Icons.Default.Coffee, contentDescription = "টং চা", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("চা খান (৳২০)", fontWeight = FontWeight.Bold)
      }
    }

    if (state.nearFuelPump && state.currentVehicle?.usesFuel == true) {
      Button(
        onClick = onRefuel,
        colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.height(48.dp).testTag("refuel_button"),
      ) {
        Icon(Icons.Default.LocalGasStation, contentDescription = "তেল রিফিল", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("তেল নিন (৳৮০)", fontWeight = FontWeight.Bold)
      }
    }

    if (state.currentVehicle != null && state.vehicleMaxHp > 0f &&
      state.vehicleHp < state.vehicleMaxHp * 0.92f &&
      (state.nearRepairGarage || state.vehicleHp < state.vehicleMaxHp * 0.45f)
    ) {
      val repairCost = if (state.nearRepairGarage) "৳১০০" else "৳১৮০"
      Button(
        onClick = onRepairVehicle,
        colors = ButtonDefaults.buttonColors(
          containerColor = if (state.nearRepairGarage) Color(0xFF0EA5E9) else Color(0xFFF59E0B),
          contentColor = Color.Black,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.height(48.dp).testTag("repair_button"),
      ) {
        Icon(Icons.Default.Build, contentDescription = "গাড়ি মেরামত", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (state.nearRepairGarage) "মেরামত ($repairCost)" else "জরুরি মেরামত ($repairCost)", fontWeight = FontWeight.ExtraBold)
      }
    }

    if (state.nearHeistSpotName != null && state.currentVehicle == null && !state.ridingMetro) {
      when {
        state.heistProgress > 0f -> {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xEE1F1600),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, BanglaGold),
            modifier = Modifier.testTag("heist_progress_pill"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).width(164.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "ভল্ট খুলছে... ${(state.heistProgress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = BanglaGold,
                fontWeight = FontWeight.ExtraBold,
              )
              LinearProgressIndicator(
                progress = { state.heistProgress.coerceIn(0f, 1f) },
                color = BanglaGold,
                trackColor = Color(0x40FFFFFF),
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
              )
            }
          }
        }
        state.heistCooldownSec > 0 -> {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudSurfaceDark,
            border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
          ) {
            Text(
              text = "⏳ ভল্ট লকড (${state.heistCooldownSec}s)",
              style = MaterialTheme.typography.labelSmall,
              color = HudTextSecondary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
          }
        }
        else -> {
          Button(
            onClick = onStartHeist,
            colors = ButtonDefaults.buttonColors(containerColor = BanglaGold, contentColor = Color(0xFF1F1600)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(48.dp).testTag("heist_button"),
          ) {
            Icon(Icons.Default.Paid, contentDescription = "ভল্ট হেইস্ট", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("ভল্ট হেইস্ট", fontWeight = FontWeight.ExtraBold)
          }
        }
      }
    }

    // Aircraft Up / Down buttons
    if (state.currentVehicle?.isAircraft == true) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HoldActionCircleButton(
          label = "উড়ুন",
          icon = Icons.Default.ArrowUpward,
          color = BanglaEmerald,
          testTag = "ascend_button",
          onPressChange = { pressed -> onAscend(if (pressed) 1f else 0f) },
        )
        HoldActionCircleButton(
          label = "নামান",
          icon = Icons.Default.ArrowDownward,
          color = BanglaCrimson,
          testTag = "descend_button",
          onPressChange = { pressed -> onAscend(if (pressed) -1f else 0f) },
        )
      }
    }

    // Enter / Exit / Metro button + Weapon Cycle + Horn
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      if (state.currentVehicle == null && !state.ridingMetro && state.unlockedWeapons.size > 1) {
        Surface(
          onClick = onCycleWeapon,
          shape = RoundedCornerShape(14.dp),
          color = HudSurfaceDark,
          border = androidx.compose.foundation.BorderStroke(1.2.dp, BanglaGold.copy(alpha = 0.8f)),
          modifier = Modifier.heightIn(min = 48.dp).testTag("cycle_weapon_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = "অস্ত্র পরিবর্তন", tint = BanglaGold, modifier = Modifier.size(18.dp))
            Text(
              text = state.equippedWeapon.shortLabelBn,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      val enterLabel = when {
        state.ridingMetro -> "মেট্রো থেকে নামুন"
        state.currentVehicle != null -> "নামুন"
        state.nearMetroStation -> "মেট্রোতে উঠুন"
        state.nearbyVehicle != null -> "${state.nearbyVehicle.titleBn} চালান"
        else -> null
      }
      if (enterLabel != null) {
        Button(
          onClick = onEnterExit,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (state.currentVehicle != null || state.ridingMetro) BanglaCrimson else BanglaEmerald,
          ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.height(50.dp).testTag("enter_exit_button"),
        ) {
          Icon(Icons.Default.DirectionsCar, contentDescription = enterLabel, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(enterLabel, fontWeight = FontWeight.Bold)
        }
      }

      Surface(
        onClick = onHorn,
        shape = CircleShape,
        color = HudSurfaceDark,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, BanglaGold.copy(alpha = 0.7f)),
        modifier = Modifier.size(52.dp).testTag("horn_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Default.NotificationsActive, contentDescription = "হর্ন বা বেল", tint = BanglaGold)
        }
      }
    }

    val inCombatMode = state.currentVehicle == null && !state.ridingMetro &&
      (state.equippedWeapon != WeaponType.FIST || state.isAiming || state.wantedStars > 0)

    // Contextual Fighting / Gun Mode Controls (Reload, Target Scope, Switch Lock, Dodge, Quick Medkit)
    if (inCombatMode) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (state.equippedWeapon.magSize > 0) {
          val isReloading = state.reloadProgress > 0f
          Surface(
            onClick = onReload,
            shape = RoundedCornerShape(14.dp),
            color = if (isReloading) Color(0xFF332700) else HudSurfaceDark,
            border = androidx.compose.foundation.BorderStroke(
              1.2.dp,
              if (state.currentAmmoInMag == 0 || isReloading) BanglaCrimson else BanglaGold.copy(alpha = 0.85f),
            ),
            modifier = Modifier.heightIn(min = 48.dp).testTag("reload_button"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = "রিলোড", tint = BanglaGold, modifier = Modifier.size(16.dp))
                Text(
                  text = if (isReloading) "রিলোড..." else "${state.currentAmmoInMag}/${state.currentAmmoReserve}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (isReloading) {
                LinearProgressIndicator(
                  progress = { state.reloadProgress.coerceIn(0f, 1f) },
                  color = BanglaGold,
                  trackColor = Color(0x40FFFFFF),
                  modifier = Modifier.width(56.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                )
              }
            }
          }
        }
        if (state.health < 65f && state.taka >= 150) {
          Surface(
            onClick = onQuickMedkit,
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF166534),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF4ADE80)),
            modifier = Modifier.heightIn(min = 48.dp).testTag("quick_medkit_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.LocalHospital, contentDescription = "কুইক মেডকিট", tint = Color.White, modifier = Modifier.size(18.dp))
              Text("মেডকিট", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }
        Surface(
          onClick = onDodge,
          shape = RoundedCornerShape(14.dp),
          color = HudSurfaceDark,
          border = androidx.compose.foundation.BorderStroke(1.2.dp, BanglaEmerald.copy(alpha = 0.8f)),
          modifier = Modifier.heightIn(min = 48.dp).testTag("dodge_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Default.DirectionsRun, contentDescription = "ডজ বা রোল", tint = BanglaEmerald, modifier = Modifier.size(18.dp))
            Text("ডজ", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
        if (state.isAiming || state.hasTargetLock || state.wantedStars > 0) {
          Surface(
            onClick = onCycleTarget,
            shape = RoundedCornerShape(14.dp),
            color = HudSurfaceDark,
            border = androidx.compose.foundation.BorderStroke(1.2.dp, BanglaCrimson.copy(alpha = 0.85f)),
            modifier = Modifier.heightIn(min = 48.dp).testTag("lock_next_target_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "টার্গেট পরিবর্তন", tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
              Text("লক বদলান", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }
        Surface(
          onClick = onToggleAim,
          shape = RoundedCornerShape(14.dp),
          color = if (state.isAiming) BanglaGold else HudSurfaceDark,
          border = androidx.compose.foundation.BorderStroke(1.4.dp, BanglaGold),
          modifier = Modifier.heightIn(min = 48.dp).testTag("aim_target_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Default.CenterFocusStrong,
              contentDescription = "টার্গেট ও স্কোপ",
              tint = if (state.isAiming) Color.Black else BanglaGold,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = when {
                state.isAiming && state.equippedWeapon == WeaponType.SNIPER -> "স্কোপ অন"
                state.isAiming -> "টার্গেট অন"
                else -> "টার্গেট"
              },
              style = MaterialTheme.typography.labelSmall,
              color = if (state.isAiming) Color.Black else Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // Driving Pedals (Tank Target + Cannon + Reverse + Boost + Forward) OR Foot Fire + Jump
    if (state.currentVehicle != null) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (state.currentVehicle.isTank) {
          Surface(
            onClick = onToggleAim,
            shape = RoundedCornerShape(14.dp),
            color = if (state.isAiming) BanglaGold else HudSurfaceDark,
            border = androidx.compose.foundation.BorderStroke(1.4.dp, BanglaGold),
            modifier = Modifier.heightIn(min = 52.dp).testTag("aim_target_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Default.CenterFocusStrong,
                contentDescription = "ট্যাংক টার্গেট",
                tint = if (state.isAiming) Color.Black else BanglaGold,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "টার্গেট",
                style = MaterialTheme.typography.labelSmall,
                color = if (state.isAiming) Color.Black else Color.White,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          if (state.isAiming || state.hasTargetLock) {
            Surface(
              onClick = onCycleTarget,
              shape = RoundedCornerShape(14.dp),
              color = HudSurfaceDark,
              border = androidx.compose.foundation.BorderStroke(1.2.dp, BanglaCrimson),
              modifier = Modifier.heightIn(min = 52.dp).testTag("lock_next_target_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = "লক বদলান", tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                Text("লক", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
              }
            }
          }
          HoldActionCircleButton(
            label = "কামান",
            icon = Icons.Default.GpsFixed,
            color = Color(0xFFB91C1C),
            testTag = "fire_button",
            onPressChange = onFireChange,
          )
        }
        HoldActionCircleButton(
          label = "পিছনে",
          icon = Icons.Default.ArrowDownward,
          color = BanglaCrimson,
          testTag = "brake_button",
          onPressChange = { pressed -> onThrottle(if (pressed) -0.85f else 0f) },
        )
        HoldActionCircleButton(
          label = "বুস্ট",
          icon = Icons.Default.Bolt,
          color = BanglaGold,
          contentColor = Color.Black,
          testTag = "nitro_button",
          onPressChange = onNitroBoost,
        )
        HoldActionCircleButton(
          label = "সামনে",
          icon = Icons.Default.ArrowUpward,
          color = BanglaEmerald,
          testTag = "gas_button",
          onPressChange = { pressed -> onThrottle(if (pressed) 1f else 0f) },
        )
      }
    } else if (!state.ridingMetro) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = onToggleSprint,
          shape = RoundedCornerShape(16.dp),
          color = if (state.sprintMode) BanglaGold else HudSurfaceDark,
          border = androidx.compose.foundation.BorderStroke(
            1.5.dp,
            if (state.sprintMode) Color.White else BanglaGold.copy(alpha = 0.7f),
          ),
          modifier = Modifier.size(width = 62.dp, height = 58.dp).testTag("sprint_button"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              Icons.Default.DirectionsRun,
              contentDescription = "দৌড় মোড",
              tint = if (state.sprintMode) Color.Black else BanglaGold,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = if (state.sprintMode) "দৌড় অন" else "দৌড়",
              style = MaterialTheme.typography.labelSmall,
              color = if (state.sprintMode) Color.Black else Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        val fireLabel = when (state.equippedWeapon) {
          WeaponType.FIST -> "ঘুষি"
          WeaponType.GRENADE -> "বোমা"
          else -> "ফায়ার"
        }
        HoldActionCircleButton(
          label = fireLabel,
          icon = Icons.Default.GpsFixed,
          color = BanglaCrimson,
          testTag = "fire_button",
          onPressChange = onFireChange,
        )
        Surface(
          onClick = onJump,
          shape = CircleShape,
          color = BanglaEmerald,
          border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
          modifier = Modifier.size(58.dp).testTag("jump_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text("লাফ", color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun HoldActionCircleButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  color: Color,
  testTag: String,
  onPressChange: (Boolean) -> Unit,
  contentColor: Color = Color.White,
  buttonWidth: androidx.compose.ui.unit.Dp = 68.dp,
  buttonHeight: androidx.compose.ui.unit.Dp = 60.dp,
) {
  var isPressed by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose {
      isPressed = false
      onPressChange(false)
    }
  }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = color.copy(alpha = if (isPressed) 1.0f else 0.90f),
    border = androidx.compose.foundation.BorderStroke(
      width = if (isPressed) 2.dp else 1.4.dp,
      color = if (isPressed) BanglaGold else Color.White.copy(alpha = 0.65f),
    ),
    modifier = Modifier
      .size(width = buttonWidth, height = buttonHeight)
      .scale(if (isPressed) 0.93f else 1f)
      .testTag(testTag)
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            val anyDown = event.changes.any { it.pressed }
            if (isPressed != anyDown) {
              isPressed = anyDown
              onPressChange(anyDown)
            }
          }
        }
      },
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
fun WelcomeSplashOverlay(
  updateState: UpdateCheckState,
  onStartGame: () -> Unit,
  onOpenUpdater: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xCC06281B), Color(0x990A1410), Color(0xE6071A12))
        )
      )
      .padding(horizontal = 24.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = HudSurfaceDark,
      border = androidx.compose.foundation.BorderStroke(1.5.dp, BanglaEmerald.copy(alpha = 0.7f)),
      modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(Brush.radialGradient(listOf(BanglaCrimson, Color(0xFF991B26)))),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Default.SportsEsports, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
          }
          Column {
            Text(
              text = "বাংলা ওয়ার্ল্ড",
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White,
            )
            Text(
              text = "মিনি ওপেন ওয়ার্ল্ড বাংলাদেশ",
              style = MaterialTheme.typography.bodyMedium,
              color = BanglaGold,
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Text(
          text = "ঢাকা থেকে শুরু করুন—ময়মনসিংহ, রাজশাহী, বগুড়া, রংপুর, খুলনা, বরিশাল, কুয়াকাটা, কুমিল্লা, চট্টগ্রাম, সিলেট, বান্দরবান ও কক্সবাজারসহ পুরো বাংলাদেশে ঘুরে বেড়ান!",
          style = MaterialTheme.typography.bodyMedium,
          color = HudTextSecondary,
        )
        if (updateState.hasUpdate && updateState.latestVersion != null) {
          Spacer(Modifier.height(10.dp))
          Surface(
            onClick = onOpenUpdater,
            shape = RoundedCornerShape(12.dp),
            color = BanglaGold.copy(alpha = 0.2f),
            border = androidx.compose.foundation.BorderStroke(1.dp, BanglaGold),
          ) {
            Text(
              text = "নতুন আপডেট v${updateState.latestVersion} এসেছে! ইনস্টল করতে এখানে চাপুন",
              style = MaterialTheme.typography.labelMedium,
              color = BanglaGold,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
        Spacer(Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onStartGame,
            colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1.4f).height(48.dp).testTag("start_game_button"),
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("খেলা শুরু করুন (Play)", style = MaterialTheme.typography.titleMedium)
          }
          Button(
            onClick = onOpenUpdater,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (updateState.hasUpdate) BanglaGold else Color(0xFF1F2F28),
              contentColor = if (updateState.hasUpdate) Color.Black else HudTextPrimary,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("splash_updater_button"),
          ) {
            Text(
              text = if (updateState.hasUpdate) "আপডেট নিন" else "আপডেটার ও সেটিংস",
              maxLines = 1,
              fontWeight = if (updateState.hasUpdate) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
      }
    }
  }
}
