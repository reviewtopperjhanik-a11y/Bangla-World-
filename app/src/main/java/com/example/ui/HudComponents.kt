package com.example.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

        // Real Highway Network Lines + Custom City Pack Roads
        for (r in BanglaWorldCatalog.roadNetwork) {
          drawLine(
            color = Color(0x66D1D5DB),
            start = Offset(toMapX(if (r.alongZ) r.cx else r.minX), toMapY(if (r.alongZ) r.minZ else r.cz)),
            end = Offset(toMapX(if (r.alongZ) r.cx else r.maxX), toMapY(if (r.alongZ) r.maxZ else r.cz)),
            strokeWidth = 1.4f,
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
  val maxRadiusPx = 115f

  Box(
    modifier = modifier
      .size(132.dp)
      .clip(CircleShape)
      .background(HudSurfaceDark)
      .border(1.5.dp, HudBorder, CircleShape)
      .testTag("virtual_joystick")
      .pointerInput(Unit) {
        detectDragGestures(
          onDragEnd = {
            knobOffset = Offset.Zero
            onMove(0f, 0f)
          },
          onDragCancel = {
            knobOffset = Offset.Zero
            onMove(0f, 0f)
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val candidate = knobOffset + dragAmount
            val dist = hypot(candidate.x, candidate.y)
            val clamped =
              if (dist > maxRadiusPx) {
                Offset(candidate.x / dist * maxRadiusPx, candidate.y / dist * maxRadiusPx)
              } else {
                candidate
              }
            knobOffset = clamped
            onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
          },
        )
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      drawCircle(color = Color.White.copy(alpha = 0.08f), radius = size.minDimension * 0.35f, center = center)
      drawCircle(
        color = BanglaEmerald.copy(alpha = 0.9f),
        radius = 24.dp.toPx(),
        center = center + knobOffset,
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = 24.dp.toPx(),
        center = center + knobOffset,
        style = Stroke(width = 2.dp.toPx()),
      )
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
    // Context interact prompts (Tong Stall / Fuel Pump)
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

    // Driving Pedals (Tank Cannon + Brake + Turbo + Gas) OR Foot Fire + Jump
    if (state.currentVehicle != null) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (state.currentVehicle.isTank) {
          HoldActionCircleButton(
            label = "কামান",
            icon = Icons.Default.GpsFixed,
            color = Color(0xFFB91C1C),
            testTag = "fire_button",
            onPressChange = onFireChange,
          )
        }
        HoldActionCircleButton(
          label = "ব্রেক",
          icon = Icons.Default.ArrowDownward,
          color = BanglaCrimson,
          testTag = "brake_button",
          onPressChange = { pressed -> onThrottle(if (pressed) -0.8f else 0f) },
        )
        HoldActionCircleButton(
          label = "বুস্ট",
          icon = Icons.Default.Bolt,
          color = BanglaGold,
          testTag = "nitro_button",
          onPressChange = onNitroBoost,
        )
        HoldActionCircleButton(
          label = "গতি",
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
        val fireLabel = if (state.equippedWeapon == WeaponType.FIST) "ঘুষি" else "ফায়ার"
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
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = color.copy(alpha = 0.9f),
    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)),
    modifier = Modifier
      .size(width = 66.dp, height = 58.dp)
      .testTag(testTag)
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            val anyDown = event.changes.any { it.pressed }
            onPressChange(anyDown)
          }
        }
      },
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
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
              text = "মিনি ওপেন ওয়ার্ল্ড বাংলাদেশ • v${updateState.currentVersion}",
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
