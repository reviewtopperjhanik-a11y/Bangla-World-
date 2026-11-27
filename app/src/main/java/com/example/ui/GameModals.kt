package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.BanglaWorldCatalog
import com.example.game.GameUiState
import com.example.game.GraphicsQuality
import com.example.game.HudModal
import com.example.game.MissionDefinition
import com.example.game.OutfitType
import com.example.game.PropertyDefinition
import com.example.game.VehicleType
import com.example.game.WeatherMode
import com.example.game.WorldZone
import com.example.ui.theme.BanglaCrimson
import com.example.ui.theme.BanglaEmerald
import com.example.ui.theme.BanglaGold
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary

@Composable
fun ModalContainer(
  title: String,
  onClose: () -> Unit,
  content: @Composable () -> Unit,
) {
  BackHandler { onClose() }
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xB3000000))
      .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = HudSurfaceElevated,
      border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
      modifier = Modifier
        .widthIn(max = 620.dp)
        .fillMaxWidth()
        .fillMaxHeight(0.90f),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
          IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("close_modal_button")) {
            Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
          }
        }
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.weight(1f)) {
          content()
        }
      }
    }
  }
}

@Composable
fun MissionsModal(
  state: GameUiState,
  onStartMission: (MissionDefinition) -> Unit,
  onCancelMission: () -> Unit,
  onClose: () -> Unit,
) {
  ModalContainer(title = "মিশন বোর্ড (${state.completedMissionIds.size}/${BanglaWorldCatalog.missions.size})", onClose = onClose) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(BanglaWorldCatalog.missions) { mission ->
        val completed = state.completedMissionIds.contains(mission.id)
        val isActive = state.activeMission?.id == mission.id
        val zoneLocked = !state.unlockedZones.contains(mission.zone)

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1E2D26),
          border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isActive) BanglaGold else HudBorder,
          ),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (completed) {
                  Icon(Icons.Default.CheckCircle, contentDescription = "সম্পন্ন", tint = BanglaEmerald, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                }
                Text(mission.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
              }
              Text(
                "+৳${mission.rewardTaka} • +${mission.rewardCoins}\uD83E\uDE99 • +${mission.rewardGems}\uD83D\uDC8E",
                style = MaterialTheme.typography.labelMedium,
                color = BanglaGold,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(mission.descriptionBn, style = MaterialTheme.typography.bodyMedium, color = HudTextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val reqLabel = mission.requiredVehicle?.titleBn ?: "যেকোনো যানবাহন"
              Text(
                "$reqLabel • ${mission.timeLimitSec} সেকেন্ড",
                style = MaterialTheme.typography.labelSmall,
                color = HudTextSecondary,
              )
              when {
                isActive -> {
                  OutlinedButton(onClick = onCancelMission, modifier = Modifier.height(40.dp)) {
                    Text("বাতিল", color = BanglaCrimson)
                  }
                }
                zoneLocked -> {
                  Text("জোন লকড (${mission.zone.titleBn})", style = MaterialTheme.typography.labelSmall, color = BanglaCrimson)
                }
                else -> {
                  Button(
                    onClick = { onStartMission(mission) },
                    colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
                    modifier = Modifier.height(40.dp).testTag("start_mission_${mission.id}"),
                  ) {
                    Text(if (completed) "আবার খেলুন" else "শুরু করুন")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun GarageAndOutfitModal(
  state: GameUiState,
  onBuyOrSpawnVehicle: (VehicleType, Boolean) -> Unit,
  onUpgradeSpeed: () -> Unit,
  onPropertyAction: (PropertyDefinition, Boolean) -> Unit,
  onBuyOrEquipOutfit: (OutfitType) -> Unit,
  onClose: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  ModalContainer(
    title = "গ্যারেজ, বাড়ি ও পোশাক • ৳${state.taka} | \uD83E\uDE99${state.coins} | \uD83D\uDC8E${state.gems}",
    onClose = onClose,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      TabRow(
        selectedTabIndex = selectedTab,
        containerColor = Color(0xFF15211C),
        contentColor = BanglaGold,
      ) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("যানবাহন") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("বাড়ি ও রিসোর্ট") })
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("পোশাক") })
      }
      Spacer(Modifier.height(10.dp))
      when (selectedTab) {
        0 -> {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
              val isMax = state.vehicleSpeedLevel >= 3
              val coinCost = if (state.vehicleSpeedLevel == 1) 80 else 160
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF182C23),
                border = androidx.compose.foundation.BorderStroke(1.dp, BanglaGold.copy(alpha = 0.65f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = BanglaGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                      Text("গাড়ির স্পিড আপগ্রেড (Lv.${state.vehicleSpeedLevel}/3)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                      Text("সব যানবাহনের গতি +২২% বাড়ান", style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                    }
                  }
                  Button(
                    onClick = onUpgradeSpeed,
                    enabled = !isMax,
                    colors = ButtonDefaults.buttonColors(containerColor = BanglaGold, contentColor = Color.Black),
                    modifier = Modifier.height(44.dp).testTag("upgrade_speed_button"),
                  ) {
                    Text(if (isMax) "সর্বোচ্চ" else "$coinCost কয়েন", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
            items(VehicleType.entries) { vehicle ->
              val owned = state.unlockedVehicles.contains(vehicle)
              Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF1E2D26)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      imageVector = if (vehicle.isAircraft) Icons.Default.Flight else Icons.Default.DirectionsBike,
                      contentDescription = vehicle.titleBn,
                      tint = if (owned) BanglaEmerald else BanglaGold,
                      modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                      Text(vehicle.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                      Text(vehicle.subtitleBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!owned && vehicle.priceGems > 0) {
                      Button(
                        onClick = { onBuyOrSpawnVehicle(vehicle, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)),
                        modifier = Modifier.height(44.dp).testTag("vehicle_gem_btn_${vehicle.name}"),
                      ) {
                        Text("${vehicle.priceGems}\uD83D\uDC8E")
                      }
                    }
                    Button(
                      onClick = { onBuyOrSpawnVehicle(vehicle, false) },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (owned) BanglaEmerald else Color(0xFF2F3E37),
                      ),
                      modifier = Modifier.height(44.dp).testTag("vehicle_btn_${vehicle.name}"),
                    ) {
                      Text(if (owned) "আনুন" else "৳${vehicle.priceTaka}")
                    }
                  }
                }
              }
            }
          }
        }
        1 -> {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF182C23),
                border = androidx.compose.foundation.BorderStroke(1.dp, BanglaEmerald.copy(alpha = 0.65f)),
              ) {
                Text(
                  text = "মালিকানাধীন বাড়ি: ${state.ownedProperties.size}টি • প্রতি ২৫ সেকেন্ডে অটো ভাড়া আয়: +৳${state.totalPassiveRentPerTick}",
                  style = MaterialTheme.typography.labelMedium,
                  color = BanglaGold,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
              }
            }
            items(BanglaWorldCatalog.properties) { prop ->
              val owned = state.ownedProperties.contains(prop.id)
              Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF1E2D26)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      imageVector = Icons.Default.Home,
                      contentDescription = prop.nameBn,
                      tint = if (owned) BanglaEmerald else BanglaGold,
                      modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                      Text(prop.nameBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                      Text("${prop.locationBn} • ভাড়া আয়: +৳${prop.rentPerTickTaka}", style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!owned && prop.priceGems > 0) {
                      Button(
                        onClick = { onPropertyAction(prop, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)),
                        modifier = Modifier.height(44.dp).testTag("prop_gem_btn_${prop.id}"),
                      ) {
                        Text("${prop.priceGems}\uD83D\uDC8E")
                      }
                    }
                    Button(
                      onClick = { onPropertyAction(prop, false) },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (owned) BanglaEmerald else Color(0xFF2F3E37),
                      ),
                      modifier = Modifier.height(44.dp).testTag("prop_btn_${prop.id}"),
                    ) {
                      Text(if (owned) "বাড়িতে যান" else "৳${prop.priceTaka}")
                    }
                  }
                }
              }
            }
          }
        }
        else -> {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(OutfitType.entries) { outfit ->
              val owned = state.unlockedOutfits.contains(outfit)
              val equipped = state.equippedOutfit == outfit
              Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF1E2D26)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(outfit.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(outfit.subtitleBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                  }
                  Button(
                    onClick = { onBuyOrEquipOutfit(outfit) },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = when {
                        equipped -> BanglaGold
                        owned -> BanglaEmerald
                        else -> Color(0xFF2F3E37)
                      },
                      contentColor = if (equipped) Color.Black else Color.White,
                    ),
                    modifier = Modifier.height(44.dp).testTag("outfit_btn_${outfit.name}"),
                  ) {
                    Text(
                      when {
                        equipped -> "পরা আছে"
                        owned -> "পরুন"
                        else -> "৳${outfit.priceTaka}"
                      }
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun MapAndZonesModal(
  state: GameUiState,
  onSelectZone: (WorldZone) -> Unit,
  onClose: () -> Unit,
) {
  ModalContainer(
    title = "বাংলাদেশ ম্যাপ (${state.discoveredLandmarkIds.size}/${BanglaWorldCatalog.landmarks.size} স্থান)",
    onClose = onClose,
  ) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(WorldZone.entries) { zone ->
        val unlocked = state.unlockedZones.contains(zone)
        val isHere = state.currentZone == zone
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1E2D26),
          border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isHere) BanglaEmerald else HudBorder,
          ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = if (unlocked) Icons.Default.Map else Icons.Default.Lock,
                contentDescription = zone.titleBn,
                tint = if (unlocked) BanglaEmerald else BanglaGold,
              )
              Spacer(Modifier.width(12.dp))
              Column {
                Text(zone.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(zone.subtitleBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                if (!unlocked) {
                  Text(
                    "আনলক শর্ত: ${zone.requiredMissions}টি মিশন অথবা ৳${zone.unlockTaka}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BanglaGold,
                  )
                }
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { onSelectZone(zone) },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (unlocked) BanglaEmerald else Color(0xFF39463F),
              ),
              modifier = Modifier.height(44.dp).testTag("zone_btn_${zone.name}"),
            ) {
              Text(if (unlocked) "যান" else "আনলক")
            }
          }
        }
      }
    }
  }
}

@Composable
fun SettingsAndUpdaterModal(
  state: GameUiState,
  onSetQuality: (GraphicsQuality) -> Unit,
  onToggleWeather: () -> Unit,
  onToggleDayNight: () -> Unit,
  onToggleSound: () -> Unit,
  onRepoChange: (String) -> Unit,
  onCheckUpdate: () -> Unit,
  onDownloadUpdate: () -> Unit,
  onOpenReleasePage: () -> Unit,
  onClose: () -> Unit,
) {
  ModalContainer(title = "সেটিংস ও GitHub আপডেটার", onClose = onClose) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF1E2D26)) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("গ্রাফিক্স কোয়ালিটি", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              GraphicsQuality.entries.forEach { q ->
                FilterChip(
                  selected = state.graphicsQuality == q,
                  onClick = { onSetQuality(q) },
                  label = { Text(q.labelBn) },
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("আবহাওয়া: ${state.weather.labelBn}", color = HudTextPrimary)
              Switch(checked = state.weather == WeatherMode.RAIN, onCheckedChange = { onToggleWeather() })
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val isNight = state.timeOfDayHours < 6f || state.timeOfDayHours > 18.5f
              Text("সময়: ${if (isNight) "রাতের ঢাকা" else "দিনের আলো"}", color = HudTextPrimary)
              Switch(checked = isNight, onCheckedChange = { onToggleDayNight() })
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("গেম সাউন্ড (বেল ও হর্ন)", color = HudTextPrimary)
              Switch(checked = state.soundEnabled, onCheckedChange = { onToggleSound() })
            }
          }
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF172620),
          border = androidx.compose.foundation.BorderStroke(1.dp, BanglaEmerald.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.CloudDownload, contentDescription = null, tint = BanglaGold)
              Spacer(Modifier.width(8.dp))
              Text("GitHub রিলিজ অটো-আপডেটার", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            Text(
              "বর্তমান ভার্সন: v${state.updateState.currentVersion}" +
                (state.updateState.latestVersion?.let { " • সর্বশেষ: v$it" } ?: ""),
              style = MaterialTheme.typography.labelSmall,
              color = HudTextSecondary,
            )
            OutlinedTextField(
              value = state.githubRepo,
              onValueChange = onRepoChange,
              label = { Text("GitHub Repo (owner/repo)") },
              placeholder = { Text("যেমন: yourname/bangla-world") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("github_repo_input"),
            )
            Text(state.updateState.statusMessage, style = MaterialTheme.typography.bodyMedium, color = BanglaGold)
            if (state.updateState.releaseNotes.isNotBlank()) {
              Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF101C17)) {
                Text(
                  text = state.updateState.releaseNotes,
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextPrimary,
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = onCheckUpdate,
                enabled = !state.updateState.isChecking,
                colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
                modifier = Modifier.height(48.dp).testTag("check_update_button"),
              ) {
                if (state.updateState.isChecking) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("আপডেট চেক করুন")
              }
              if (state.updateState.hasUpdate && state.updateState.downloadUrl.isNotBlank()) {
                val dlLabel = if (state.updateState.apkSizeLabel.isNotBlank()) {
                  "APK (${state.updateState.apkSizeLabel})"
                } else {
                  "ডাউনলোড"
                }
                Button(
                  onClick = onDownloadUpdate,
                  colors = ButtonDefaults.buttonColors(containerColor = BanglaGold, contentColor = Color.Black),
                  modifier = Modifier.height(48.dp).testTag("download_update_button"),
                ) {
                  Text(dlLabel, fontWeight = FontWeight.Bold)
                }
              }
              if (state.updateState.releasePageUrl.isNotBlank()) {
                OutlinedButton(
                  onClick = onOpenReleasePage,
                  modifier = Modifier.height(48.dp).testTag("release_page_button"),
                ) {
                  Text("রিলিজ পেজ", color = HudTextPrimary)
                }
              }
            }
          }
        }
      }
    }
  }
}
