package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.BanglaWorldCatalog
import com.example.game.GameUiState
import com.example.game.GangCampInfo
import com.example.game.PhoneContact
import com.example.game.RadioStation
import com.example.ui.theme.BanglaCrimson
import com.example.ui.theme.BanglaEmerald
import com.example.ui.theme.BanglaGold
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurfaceDark
import com.example.ui.theme.HudTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneModal(
  state: GameUiState,
  onCallContact: (PhoneContact) -> Unit,
  onDismissCall: () -> Unit,
  onAcceptCallMission: (PhoneContact) -> Unit,
  onStartRideShare: () -> Unit,
  onCancelRideShare: () -> Unit,
  onSelectRadio: (RadioStation) -> Unit,
  onTrackGangCamp: (GangCampInfo) -> Unit,
  onClose: () -> Unit,
) {
  ModalContainer(
    title = "স্মার্টফোন • ${state.radioStation.freqLabel}",
    onClose = onClose,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("phone_modal_list"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Active Call Overlay Card
      state.activeCallContact?.let { caller ->
        item {
          val accent = Color(caller.accentHex)
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF132C21),
            border = BorderStroke(2.dp, accent),
            modifier = Modifier.fillMaxWidth().testTag("active_call_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.25f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Default.Phone, contentDescription = caller.nameBn, tint = accent)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text("ইনকামিং কল • ${caller.nameBn}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                  Text(caller.roleBn, style = MaterialTheme.typography.labelSmall, color = BanglaGold)
                }
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0C1B14),
              ) {
                Text(
                  text = "\"${caller.callGreetingBn}\"",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                  modifier = Modifier.padding(10.dp),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = { onAcceptCallMission(caller) },
                  colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
                  modifier = Modifier.weight(1.3f).height(48.dp).testTag("accept_call_mission_button"),
                ) {
                  Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("মিশন গ্রহণ করুন", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                  onClick = onDismissCall,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("dismiss_call_button"),
                ) {
                  Icon(Icons.Default.CallEnd, contentDescription = null, tint = BanglaCrimson, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("কাটুন", color = BanglaCrimson, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // Ride-Share Dispatch App Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1A2B24),
          border = BorderStroke(1.dp, if (state.rideShareActive) BanglaGold else HudBorder),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.DirectionsCar, contentDescription = "রাইড শেয়ার", tint = BanglaGold, modifier = Modifier.size(28.dp))
              Column {
                Text("ঢাকা রাইড-শেয়ার অ্যাপ", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                  text = if (state.rideShareActive) {
                    "চলমান রাইড • গন্তব্য: ${state.rideShareTargetLabel ?: "যাত্রী পিকআপ"}"
                  } else {
                    "বাইক, সিএনজি, কার বা রিকশায় যাত্রী নামিয়ে +৳৬৫০ আয় করুন"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextSecondary,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            if (state.rideShareActive) {
              OutlinedButton(
                onClick = onCancelRideShare,
                modifier = Modifier.height(48.dp).testTag("cancel_rideshare_button"),
              ) {
                Text("বাতিল", color = BanglaCrimson, fontWeight = FontWeight.Bold)
              }
            } else {
              Button(
                onClick = onStartRideShare,
                colors = ButtonDefaults.buttonColors(containerColor = BanglaGold, contentColor = Color.Black),
                modifier = Modifier.height(48.dp).testTag("start_rideshare_button"),
              ) {
                Text("ট্রিপ নিন", fontWeight = FontWeight.ExtraBold)
              }
            }
          }
        }
      }

      // Dhaka FM Radio Tuner Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1A2B24),
          border = BorderStroke(1.dp, HudBorder),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.MusicNote, contentDescription = "ঢাকা FM রেডিও", tint = BanglaGold)
              Column {
                Text("ঢাকা FM রেডিও (লাইভ সিন্থ মিউজিক)", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                  text = if (state.soundEnabled) "যেকোনো স্টেশন বেছে নিন" else "সাউন্ড বন্ধ আছে—সেটিংস থেকে চালু করুন",
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextSecondary,
                )
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              RadioStation.entries.forEach { station ->
                FilterChip(
                  selected = state.radioStation == station,
                  onClick = { onSelectRadio(station) },
                  label = { Text("${station.titleBn} (${station.freqLabel})") },
                  modifier = Modifier.testTag("radio_chip_${station.name}"),
                )
              }
            }
          }
        }
      }

      // Story Contacts Header + Cards
      item {
        Text(
          text = "কন্টাক্টস ও স্টোরি কল (${BanglaWorldCatalog.phoneContacts.size})",
          style = MaterialTheme.typography.titleSmall,
          color = BanglaGold,
          fontWeight = FontWeight.Bold,
        )
      }
      items(BanglaWorldCatalog.phoneContacts, key = { it.id }) { contact ->
        val missionDone = state.completedMissionIds.contains(contact.storyMissionId)
        val accent = Color(contact.accentHex)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1E2D26),
          border = BorderStroke(1.dp, HudBorder),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(contact.nameBn, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                if (missionDone) {
                  Icon(Icons.Default.CheckCircle, contentDescription = "সম্পন্ন", tint = BanglaEmerald, modifier = Modifier.size(16.dp))
                }
              }
              Text(contact.roleBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { onCallContact(contact) },
              colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
              modifier = Modifier.height(48.dp).testTag("call_contact_${contact.id}"),
            ) {
              Icon(Icons.Default.Call, contentDescription = "${contact.nameBn}-কে কল করুন", modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("কল", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      // Gang Camps & Boss Tracker
      item {
        Spacer(Modifier.height(2.dp))
        Text(
          text = "গ্যাং আস্তানা ও বস ফাইট (${state.clearedGangCampIds.size}/${BanglaWorldCatalog.gangCamps.size} ক্লিয়ার)",
          style = MaterialTheme.typography.titleSmall,
          color = BanglaCrimson,
          fontWeight = FontWeight.Bold,
        )
      }
      items(BanglaWorldCatalog.gangCamps, key = { it.id }) { camp ->
        val cleared = state.clearedGangCampIds.contains(camp.id)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = if (cleared) Color(0xFF172720) else Color(0xFF28191C),
          border = BorderStroke(1.dp, if (cleared) BanglaEmerald.copy(alpha = 0.6f) else BanglaCrimson.copy(alpha = 0.7f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(camp.nameBn, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
              Text(
                text = if (cleared) {
                  "ক্লিয়ার সম্পন্ন • ${camp.bossNameBn} পরাজিত"
                } else {
                  "বস: ${camp.bossNameBn} • ${camp.guardCount} গার্ড • +৳${camp.rewardTaka}, +${camp.rewardGems}💎"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (cleared) BanglaEmerald else Color(0xFFFCA5A5),
              )
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { onTrackGangCamp(camp) },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (cleared) BanglaEmerald else BanglaCrimson,
              ),
              modifier = Modifier.height(48.dp).testTag("track_camp_${camp.id}"),
            ) {
              Icon(Icons.Default.GpsFixed, contentDescription = "GPS সেট করুন", modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("GPS", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun SniperScopeOverlay(
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize().testTag("sniper_scope_overlay")) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val scopeRadius = size.minDimension * 0.42f

      // Heavy peripheral optical vignette around circular sniper lens
      drawCircle(
        brush = Brush.radialGradient(
          0.0f to Color.Transparent,
          0.72f to Color.Transparent,
          0.77f to Color(0xE8040806),
          1.0f to Color(0xFA020403),
          center = Offset(cx, cy),
          radius = scopeRadius * 1.35f,
        ),
        radius = size.maxDimension,
        center = Offset(cx, cy),
      )

      // Outer lens housing ring
      drawCircle(
        color = Color(0xFF0A0F0D),
        radius = size.maxDimension * 0.68f,
        center = Offset(cx, cy),
        style = Stroke(width = (size.maxDimension * 0.68f - scopeRadius).coerceAtLeast(1f) * 2f),
      )
      drawCircle(
        color = BanglaGold.copy(alpha = 0.75f),
        radius = scopeRadius,
        center = Offset(cx, cy),
        style = Stroke(width = 2.5.dp.toPx()),
      )

      // Full crosshair lines
      val lineColor = Color(0xFFE5F6EA)
      val stroke = 1.4.dp.toPx()
      drawLine(lineColor, Offset(cx - scopeRadius, cy), Offset(cx - 12f, cy), strokeWidth = stroke, cap = StrokeCap.Round)
      drawLine(lineColor, Offset(cx + 12f, cy), Offset(cx + scopeRadius, cy), strokeWidth = stroke, cap = StrokeCap.Round)
      drawLine(lineColor, Offset(cx, cy - scopeRadius), Offset(cx, cy - 12f), strokeWidth = stroke, cap = StrokeCap.Round)
      drawLine(lineColor, Offset(cx, cy + 12f), Offset(cx, cy + scopeRadius), strokeWidth = stroke, cap = StrokeCap.Round)

      // Rangefinder mil-dots
      for (i in 1..4) {
        val step = scopeRadius * 0.18f * i
        drawCircle(lineColor, radius = 2.5f, center = Offset(cx + step, cy))
        drawCircle(lineColor, radius = 2.5f, center = Offset(cx - step, cy))
        drawCircle(lineColor, radius = 2.5f, center = Offset(cx, cy + step))
        drawCircle(lineColor, radius = 2.5f, center = Offset(cx, cy - step))
      }

      // Illuminated center laser dot
      drawCircle(color = BanglaCrimson, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
    }

    Surface(
      shape = RoundedCornerShape(10.dp),
      color = Color(0xCC0B1410),
      border = BorderStroke(1.dp, BanglaGold.copy(alpha = 0.7f)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 140.dp),
    ) {
      Text(
        text = "8x স্নাইপার স্কোপ • ২৪° জুম",
        style = MaterialTheme.typography.labelSmall,
        color = BanglaGold,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      )
    }
  }
}

@Composable
fun BossHealthBanner(
  bossName: String,
  hp: Float,
  maxHp: Float,
  modifier: Modifier = Modifier,
) {
  val ratio = if (maxHp > 0f) (hp / maxHp).coerceIn(0f, 1f) else 0f
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0xE626090D),
    border = BorderStroke(1.5.dp, BanglaCrimson),
    modifier = modifier.widthIn(min = 210.dp, max = 320.dp).testTag("boss_health_banner"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
          Text(bossName, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
        }
        Text("${hp.toInt()} HP", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
      }
      LinearProgressIndicator(
        progress = { ratio },
        color = BanglaCrimson,
        trackColor = Color(0x40FFFFFF),
        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
      )
    }
  }
}

@Composable
fun RaceAndRideShareBanner(
  state: GameUiState,
  onCancelRace: () -> Unit,
  onCancelRideShare: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    state.activeRace?.let { race ->
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudSurfaceDark,
        border = BorderStroke(1.2.dp, BanglaGold),
        modifier = Modifier.testTag("active_race_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column {
            Text(
              text = "${race.titleBn} (${state.raceTimeLeftSec}s)",
              style = MaterialTheme.typography.labelSmall,
              color = BanglaGold,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "চেকপয়েন্ট: ${state.raceCheckpointIndex + 1}/${race.checkpoints.size}",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
          IconButton(
            onClick = onCancelRace,
            modifier = Modifier.size(48.dp).testTag("cancel_race_hud_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "রেস বাতিল", tint = BanglaCrimson, modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    if (state.rideShareActive) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudSurfaceDark,
        border = BorderStroke(1.2.dp, BanglaEmerald),
        modifier = Modifier.testTag("active_rideshare_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column {
            Text(
              text = "রাইড শেয়ার (+৳${state.rideShareFareTaka})",
              style = MaterialTheme.typography.labelSmall,
              color = BanglaEmerald,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = if (!state.rideSharePickedUp) {
                "সবুজ মার্কার থেকে যাত্রী তুলুন"
              } else {
                "গন্তব্য: ${state.rideShareTargetLabel ?: "নির্ধারিত স্থান"}"
              },
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
          IconButton(
            onClick = onCancelRideShare,
            modifier = Modifier.size(48.dp).testTag("cancel_rideshare_hud_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "রাইড বাতিল", tint = BanglaCrimson, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}
