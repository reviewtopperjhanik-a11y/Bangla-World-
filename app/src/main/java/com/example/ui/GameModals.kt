package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.game.BanglaWorldCatalog
import com.example.game.BuiltInMapPackCatalog
import com.example.game.CharacterHero
import com.example.game.GameUiState
import com.example.game.GraphicsQuality
import com.example.game.HudModal
import com.example.game.LandmarkInfo
import com.example.game.MapPackDownloadStatus
import com.example.game.MapPackManager
import com.example.game.MapPackUiItem
import com.example.game.MissionDefinition
import com.example.game.OutfitType
import com.example.game.PropertyDefinition
import com.example.game.RaceChallengeDefinition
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
  onStartRace: (RaceChallengeDefinition) -> Unit = {},
  onCancelRace: () -> Unit = {},
  onClose: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  ModalContainer(title = "মিশন ও রেস বোর্ড (${state.completedMissionIds.size}/${state.allMissions.size})", onClose = onClose) {
    Column(modifier = Modifier.fillMaxSize()) {
      TabRow(
        selectedTabIndex = selectedTab,
        containerColor = Color(0xFF15211C),
        contentColor = BanglaGold,
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("মিশন (${state.completedMissionIds.size}/${state.allMissions.size})") },
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("রেস ও স্টান্ট (${state.completedRaceIds.size}/${BanglaWorldCatalog.raceChallenges.size})") },
        )
      }
      Spacer(Modifier.height(10.dp))
      if (selectedTab == 0) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(state.allMissions) { mission ->
            val completed = state.completedMissionIds.contains(mission.id)
            val isActive = state.activeMission?.id == mission.id
            val zoneNotDownloaded = if (mission.customPackId != null) {
              !state.installedPackIds.contains(mission.customPackId)
            } else {
              !state.installedZones.contains(mission.zone)
            }
            val zoneLocked = mission.customPackId == null && !state.unlockedZones.contains(mission.zone)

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
                      OutlinedButton(onClick = onCancelMission, modifier = Modifier.height(48.dp)) {
                        Text("বাতিল", color = BanglaCrimson)
                      }
                    }
                    zoneNotDownloaded -> {
                      Text("ম্যাপ ডাউনলোড নেই (${mission.zone.titleBn})", style = MaterialTheme.typography.labelSmall, color = BanglaGold)
                    }
                    zoneLocked -> {
                      Text("জোন লকড (${mission.zone.titleBn})", style = MaterialTheme.typography.labelSmall, color = BanglaCrimson)
                    }
                    else -> {
                      Button(
                        onClick = { onStartMission(mission) },
                        colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
                        modifier = Modifier.height(48.dp).testTag("start_mission_${mission.id}"),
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
      } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color(0xFF182C23),
              border = androidx.compose.foundation.BorderStroke(1.dp, BanglaGold.copy(alpha = 0.65f)),
            ) {
              Text(
                text = "স্টান্ট জাম্প সম্পন্ন: ${state.stuntJumpsCompleted}টি • গ্যাং আস্তানা ক্লিয়ার: ${state.clearedGangCampIds.size}/${BanglaWorldCatalog.gangCamps.size}",
                style = MaterialTheme.typography.labelMedium,
                color = BanglaGold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
              )
            }
          }
          items(BanglaWorldCatalog.raceChallenges, key = { it.id }) { race ->
            val completed = state.completedRaceIds.contains(race.id)
            val isActive = state.activeRace?.id == race.id
            val zoneNotDownloaded = !state.installedZones.contains(race.zone)
            val zoneLocked = !state.unlockedZones.contains(race.zone)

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
                    Text(race.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                  Text(
                    "+৳${race.rewardTaka} • +${race.rewardGems}\uD83D\uDC8E",
                    style = MaterialTheme.typography.labelMedium,
                    color = BanglaGold,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Spacer(Modifier.height(4.dp))
                Text(race.subtitleBn, style = MaterialTheme.typography.bodyMedium, color = HudTextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val modeLabel = if (race.isAerialRings) "আকাশ রিং • হেলিকপ্টার/প্লেন" else "স্ট্রিট রেস • ${race.checkpoints.size} পয়েন্ট"
                  Text("$modeLabel • ${race.timeLimitSec}s", style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                  when {
                    isActive -> {
                      OutlinedButton(onClick = onCancelRace, modifier = Modifier.height(48.dp).testTag("cancel_race_${race.id}")) {
                        Text("বাতিল", color = BanglaCrimson)
                      }
                    }
                    zoneNotDownloaded -> {
                      Text("ম্যাপ ডাউনলোড নেই (${race.zone.titleBn})", style = MaterialTheme.typography.labelSmall, color = BanglaGold)
                    }
                    zoneLocked -> {
                      Text("জোন লকড (${race.zone.titleBn})", style = MaterialTheme.typography.labelSmall, color = BanglaCrimson)
                    }
                    else -> {
                      Button(
                        onClick = { onStartRace(race) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (race.isAerialRings) Color(0xFF0284C7) else BanglaEmerald),
                        modifier = Modifier.height(48.dp).testTag("start_race_${race.id}"),
                      ) {
                        Text(if (completed) "আবার রেস" else "শুরু করুন", fontWeight = FontWeight.Bold)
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
  }
}

@Composable
fun GarageAndOutfitModal(
  state: GameUiState,
  initialTab: Int = 0,
  onBuyOrSpawnVehicle: (VehicleType, Boolean) -> Unit,
  onUpgradeSpeed: () -> Unit,
  onPropertyAction: (PropertyDefinition, Boolean) -> Unit,
  onSelectCharacterHero: (CharacterHero) -> Unit,
  onBuyOrEquipOutfit: (OutfitType) -> Unit,
  onClose: () -> Unit,
) {
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
  ModalContainer(
    title = "গ্যারেজ, বাড়ি ও ক্যারেক্টার • ৳${state.taka} | \uD83E\uDE99${state.coins} | \uD83D\uDC8E${state.gems}",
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
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("ক্যারেক্টার") })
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
                      imageVector = if (vehicle.isAircraft) Icons.Default.Flight else Icons.AutoMirrored.Filled.DirectionsBike,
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
            item {
              Text(
                text = "৩ডি হিরো ক্যারেক্টার (আপনার আপলোড করা মডেল)",
                style = MaterialTheme.typography.titleSmall,
                color = BanglaGold,
                fontWeight = FontWeight.Bold,
              )
            }
            items(CharacterHero.entries) { hero ->
              val selected = state.useGlbCharacter && state.equippedCharacter == hero
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) Color(0xFF183629) else Color(0xFF1E2D26),
                border = androidx.compose.foundation.BorderStroke(
                  1.dp,
                  if (selected) BanglaGold else HudBorder,
                ),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      imageVector = Icons.Default.Person,
                      contentDescription = hero.titleBn,
                      tint = if (selected) BanglaGold else BanglaEmerald,
                      modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                      Text(hero.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                      Text(hero.subtitleBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                    }
                  }
                  Button(
                    onClick = { onSelectCharacterHero(hero) },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = if (selected) BanglaGold else BanglaEmerald,
                      contentColor = if (selected) Color.Black else Color.White,
                    ),
                    modifier = Modifier.height(48.dp).testTag("select_character_${hero.name}"),
                  ) {
                    Text(if (selected) "নির্বাচিত" else "সিলেক্ট করুন", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
            item {
              Spacer(Modifier.height(4.dp))
              Text(
                text = "ক্লাসিক পোশাক স্টাইল (বিকল্প ব্লক ক্যারেক্টার)",
                style = MaterialTheme.typography.titleSmall,
                color = HudTextSecondary,
                fontWeight = FontWeight.SemiBold,
              )
            }
            items(OutfitType.entries) { outfit ->
              val owned = state.unlockedOutfits.contains(outfit)
              val equipped = !state.useGlbCharacter && state.equippedOutfit == outfit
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
                    modifier = Modifier.height(48.dp).testTag("outfit_btn_${outfit.name}"),
                  ) {
                    Text(
                      when {
                        equipped -> "পরা আছে"
                        owned -> "পরুন"
                        else -> "৳${outfit.priceTaka}"
                      },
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
  initialTab: Int = 0,
  onSelectZone: (WorldZone) -> Unit,
  onSetGpsWaypoint: (Float, Float, String) -> Unit,
  onClearGpsWaypoint: () -> Unit,
  onTravelToLandmark: (LandmarkInfo) -> Unit,
  onRefreshManifest: () -> Unit,
  onDownloadPack: (String) -> Unit,
  onCancelPackDownload: (String) -> Unit,
  onDeletePack: (String) -> Unit,
  onTravelToPack: (String) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler { onClose() }
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
  var selectedLandmark by remember(state.allLandmarks) {
    mutableStateOf(
      state.allLandmarks.minByOrNull {
        kotlin.math.hypot((it.x - state.playerX).toDouble(), (it.z - state.playerZ).toDouble())
      },
    )
  }
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }

  val spanX = BanglaWorldCatalog.WORLD_MAX_X - BanglaWorldCatalog.WORLD_MIN_X
  val spanZ = BanglaWorldCatalog.WORLD_MAX_Z - BanglaWorldCatalog.WORLD_MIN_Z
  val downloadedCount = state.installedPackIds.size
  val totalPackCount = maxOf(1, state.mapPacks.size)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xD905120C))
      .padding(10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = HudSurfaceElevated,
      border = androidx.compose.foundation.BorderStroke(1.5.dp, BanglaEmerald.copy(alpha = 0.7f)),
      modifier = Modifier.fillMaxSize().testTag("full_map_modal"),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        // Header Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "বাংলাদেশ ফুল ম্যাপ (${state.discoveredLandmarkIds.size}/${state.allLandmarks.size} স্থান)",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "ঢাকা বেস ম্যাপ ফ্রি • অন্য শহর ও বিভাগ আলাদা ডাউনলোড বা মুছে ফেলতে পারেন",
              style = MaterialTheme.typography.labelSmall,
              color = HudTextSecondary,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (state.gpsWaypointX != null) {
              OutlinedButton(
                onClick = onClearGpsWaypoint,
                modifier = Modifier.height(48.dp).testTag("clear_gps_button"),
              ) {
                Text("GPS মুছুন", color = Color(0xFF22D3EE))
              }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("close_modal_button")) {
              Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
            }
          }
        }
        Spacer(Modifier.height(6.dp))

        // Tab Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            label = { Text("ইন্টারেক্টিভ ম্যাপ") },
            modifier = Modifier.testTag("map_tab_interactive"),
          )
          FilterChip(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            label = { Text("জোন ও আনলক") },
            modifier = Modifier.testTag("map_tab_zones"),
          )
          FilterChip(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            leadingIcon = {
              Icon(
                Icons.Default.CloudDownload,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text("ম্যাপ ডাউনলোড ($downloadedCount/$totalPackCount)") },
            modifier = Modifier.testTag("map_tab_downloads"),
          )
        }
        Spacer(Modifier.height(8.dp))

        when (selectedTab) {
          0 -> {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              // Left: Full Interactive Bangladesh Map Canvas
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF0A1D24),
                border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                Canvas(
                  modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .testTag("interactive_bangladesh_canvas")
                    .pointerInput(state.unlockedZones, state.allLandmarks) {
                      detectTapGestures { offset ->
                        if (canvasSize.width <= 0 || canvasSize.height <= 0) return@detectTapGestures
                        val w = canvasSize.width.toFloat()
                        val h = canvasSize.height.toFloat()
                        val pad = 0.04f
                        val normX = ((offset.x / w) - pad) / (1f - 2f * pad)
                        val normZ = ((offset.y / h) - pad) / (1f - 2f * pad)
                        val worldX = (BanglaWorldCatalog.WORLD_MIN_X + normX * spanX)
                          .coerceIn(BanglaWorldCatalog.WORLD_MIN_X, BanglaWorldCatalog.WORLD_MAX_X)
                        val worldZ = (BanglaWorldCatalog.WORLD_MIN_Z + normZ * spanZ)
                          .coerceIn(BanglaWorldCatalog.WORLD_MIN_Z, BanglaWorldCatalog.WORLD_MAX_Z)

                        // Check if tap hits near a landmark pin
                        val tappedLandmark = state.allLandmarks.minByOrNull { lm ->
                          val lx = (pad + ((lm.x - BanglaWorldCatalog.WORLD_MIN_X) / spanX) * (1f - 2f * pad)) * w
                          val ly = (pad + ((lm.z - BanglaWorldCatalog.WORLD_MIN_Z) / spanZ) * (1f - 2f * pad)) * h
                          kotlin.math.hypot(offset.x - lx, offset.y - ly)
                        }
                        val tappedDistPx = tappedLandmark?.let { lm ->
                          val lx = (pad + ((lm.x - BanglaWorldCatalog.WORLD_MIN_X) / spanX) * (1f - 2f * pad)) * w
                          val ly = (pad + ((lm.z - BanglaWorldCatalog.WORLD_MIN_Z) / spanZ) * (1f - 2f * pad)) * h
                          kotlin.math.hypot(offset.x - lx, offset.y - ly)
                        } ?: Float.MAX_VALUE

                        if (tappedLandmark != null && tappedDistPx < 42f) {
                          selectedLandmark = tappedLandmark
                          onSetGpsWaypoint(tappedLandmark.x, tappedLandmark.z, tappedLandmark.nameBn)
                        } else {
                          selectedLandmark = null
                          onSetGpsWaypoint(worldX, worldZ, "কাস্টম GPS (${worldX.toInt()}, ${worldZ.toInt()})")
                        }
                      }
                    },
                ) {
                  val w = size.width
                  val h = size.height
                  val pad = 0.04f
                  fun toX(wx: Float): Float = (pad + ((wx - BanglaWorldCatalog.WORLD_MIN_X) / spanX) * (1f - 2f * pad)) * w
                  fun toY(wz: Float): Float = (pad + ((wz - BanglaWorldCatalog.WORLD_MIN_Z) / spanZ) * (1f - 2f * pad)) * h

                  // Bay of Bengal sea tint
                  drawRect(color = Color(0xFF0A2A3B))

                  // Bangladesh Landmass Polygon
                  val bdPath = Path().apply {
                    moveTo(toX(-140f), toY(-690f))
                    lineTo(toX(80f), toY(-470f))
                    lineTo(toX(670f), toY(-450f))
                    lineTo(toX(530f), toY(50f))
                    lineTo(toX(780f), toY(360f))
                    lineTo(toX(720f), toY(1080f))
                    lineTo(toX(540f), toY(1060f))
                    lineTo(toX(180f), toY(1095f))
                    lineTo(toX(-390f), toY(1095f))
                    lineTo(toX(-560f), toY(40f))
                    close()
                  }
                  drawPath(bdPath, color = Color(0xFF173E2D))
                  drawPath(bdPath, color = BanglaEmerald, style = Stroke(width = 3.5f))

                  // Rivers
                  drawLine(Color(0xFF1E88E5), Offset(toX(-520f), toY(495f)), Offset(toX(260f), toY(495f)), strokeWidth = 14f)
                  drawLine(Color(0xFF1E88E5), Offset(toX(-240f), toY(227f)), Offset(toX(250f), toY(227f)), strokeWidth = 5f)
                  drawLine(Color(0xFF1E88E5), Offset(toX(310f), toY(-68f)), Offset(toX(620f), toY(-68f)), strokeWidth = 5f)
                  drawLine(Color(0xFF1E88E5), Offset(toX(310f), toY(415f)), Offset(toX(650f), toY(415f)), strokeWidth = 6f)
                  drawLine(Color(0xFF1E88E5), Offset(toX(-575f), toY(-260f)), Offset(toX(-575f), toY(240f)), strokeWidth = 8f)

                  // Saint Martin Coral Island
                  drawCircle(color = Color(0xFF2E7D32), radius = 10f, center = Offset(toX(790f), toY(1110f)))
                  drawCircle(color = Color(0xFF26C6DA), radius = 12f, center = Offset(toX(790f), toY(1110f)), style = Stroke(width = 2f))

                  // All Built-in Roads + Dhaka Alleys + Downloaded Custom City Roads
                  for (r in BanglaWorldCatalog.roadNetwork) {
                    val isAlley = r.width < 7.0f
                    drawLine(
                      color = if (isAlley) Color(0x8CD1D5DB) else Color(0xFFD1D5DB),
                      start = Offset(toX(if (r.alongZ) r.cx else r.minX), toY(if (r.alongZ) r.minZ else r.cz)),
                      end = Offset(toX(if (r.alongZ) r.cx else r.maxX), toY(if (r.alongZ) r.maxZ else r.cz)),
                      strokeWidth = if (isAlley) 1.6f else 3.4f,
                      cap = StrokeCap.Round,
                    )
                  }
                  for (pack in state.customPacks) {
                    for (r in pack.roads) {
                      drawLine(
                        color = Color(0xFF34D399),
                        start = Offset(toX(if (r.alongZ) r.cx else r.minX), toY(if (r.alongZ) r.minZ else r.cz)),
                        end = Offset(toX(if (r.alongZ) r.cx else r.maxX), toY(if (r.alongZ) r.maxZ else r.cz)),
                        strokeWidth = 3.6f,
                        cap = StrokeCap.Round,
                      )
                    }
                  }
                  // All Bridges
                  for (b in BanglaWorldCatalog.bridgeSpans) {
                    drawLine(
                      color = BanglaGold,
                      start = Offset(toX(if (b.alongZ) b.cx else b.minX), toY(if (b.alongZ) b.minZ else b.cz)),
                      end = Offset(toX(if (b.alongZ) b.cx else b.maxX), toY(if (b.alongZ) b.maxZ else b.cz)),
                      strokeWidth = 4.6f,
                      cap = StrokeCap.Round,
                    )
                  }

                  // Expanded 3-Line Dhaka Mega Metro (MRT-6, MRT-1, MRT-5)
                  drawLine(Color(0xFF10B981), Offset(toX(-46f), toY(-270f)), Offset(toX(-46f), toY(200f)), strokeWidth = 4.4f, cap = StrokeCap.Round)
                  drawLine(Color(0xFF38BDF8), Offset(toX(-236f), toY(-138f)), Offset(toX(270f), toY(-138f)), strokeWidth = 4.4f, cap = StrokeCap.Round)
                  drawLine(Color(0xFFF59E0B), Offset(toX(228f), toY(-142f)), Offset(toX(228f), toY(196f)), strokeWidth = 4.4f, cap = StrokeCap.Round)

                  // Stunt Ramps & Active Gang Camps
                  for (ramp in BanglaWorldCatalog.stuntRamps) {
                    drawCircle(color = BanglaGold, radius = 3.5f, center = Offset(toX(ramp.x), toY(ramp.z)))
                  }
                  for (camp in BanglaWorldCatalog.gangCamps) {
                    if (!state.clearedGangCampIds.contains(camp.id)) {
                      drawCircle(color = Color(0xFFEF4444), radius = 6f, center = Offset(toX(camp.x), toY(camp.z)))
                    }
                  }

                  // Buyable Properties
                  for (prop in BanglaWorldCatalog.properties) {
                    val owned = state.ownedProperties.contains(prop.id)
                    drawCircle(
                      color = if (owned) Color(0xFF4ADE80) else Color(0xFF93C5FD),
                      radius = 4.5f,
                      center = Offset(toX(prop.x), toY(prop.z)),
                    )
                  }

                  // Landmarks (built-in + downloaded custom cities)
                  for (lm in state.allLandmarks) {
                    val lx = toX(lm.x)
                    val ly = toY(lm.z)
                    val installed = lm.customPackId != null || state.installedZones.contains(lm.zone)
                    val unlocked = lm.customPackId != null || state.unlockedZones.contains(lm.zone)
                    val discovered = state.discoveredLandmarkIds.contains(lm.id)
                    val isSelected = selectedLandmark?.id == lm.id
                    if (isSelected) {
                      drawCircle(color = Color.White.copy(alpha = 0.35f), radius = 14f, center = Offset(lx, ly))
                    }
                    drawCircle(
                      color = when {
                        !installed -> Color(0xFF4B5563)
                        !unlocked -> Color(0xFF9CA3AF)
                        discovered -> BanglaGold
                        else -> Color.White
                      },
                      radius = if (isSelected) 7.5f else 5.5f,
                      center = Offset(lx, ly),
                    )
                  }

                  val px = toX(state.playerX)
                  val py = toY(state.playerZ)

                  // GPS Waypoint
                  if (state.gpsWaypointX != null && state.gpsWaypointZ != null) {
                    val gx = toX(state.gpsWaypointX)
                    val gy = toY(state.gpsWaypointZ)
                    drawLine(Color(0xFF22D3EE), Offset(px, py), Offset(gx, gy), strokeWidth = 3f, cap = StrokeCap.Round)
                    drawCircle(Color(0xFF22D3EE), radius = 9f, center = Offset(gx, gy))
                    drawCircle(Color.White, radius = 3.5f, center = Offset(gx, gy))
                  }

                  // Active Mission
                  state.activeMission?.let { m ->
                    val tx = toX(if (!state.missionPickedUp) m.pickupX else m.dropX)
                    val ty = toY(if (!state.missionPickedUp) m.pickupZ else m.dropZ)
                    val mc = if (!state.missionPickedUp) Color(0xFF4ADE80) else BanglaCrimson
                    drawLine(mc, Offset(px, py), Offset(tx, ty), strokeWidth = 3.5f, cap = StrokeCap.Round)
                    drawCircle(mc, radius = 9f, center = Offset(tx, ty))
                  }

                  // Player Arrow
                  val dirX = kotlin.math.sin(state.playerYawRad)
                  val dirY = kotlin.math.cos(state.playerYawRad)
                  drawCircle(color = Color.White, radius = 8f, center = Offset(px, py))
                  drawLine(
                    color = BanglaCrimson,
                    start = Offset(px, py),
                    end = Offset(px + dirX * 15f, py + dirY * 15f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round,
                  )
                }
              }

              // Right: Inspector & Landmark Quick Actions
              Column(
                modifier = Modifier.width(245.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = Color(0xFF1A2922),
                  border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
                ) {
                  Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val lm = selectedLandmark
                    if (lm != null) {
                      val isInstalled = lm.customPackId != null || state.installedZones.contains(lm.zone)
                      val isUnlocked = lm.customPackId != null || state.unlockedZones.contains(lm.zone)
                      val distM = kotlin.math.hypot((lm.x - state.playerX).toDouble(), (lm.z - state.playerZ).toDouble()).toInt()
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = BanglaGold, modifier = Modifier.size(18.dp))
                        Text(lm.nameBn, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                      }
                      val zoneLabel = if (lm.customPackId != null) {
                        state.customPacks.firstOrNull { it.id == lm.customPackId }?.titleBn ?: lm.zone.titleBn
                      } else {
                        lm.zone.titleBn
                      }
                      Text("$zoneLabel • দূরত্ব: ${distM}m", style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                          onClick = { onSetGpsWaypoint(lm.x, lm.z, lm.nameBn) },
                          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                          modifier = Modifier.weight(1f).height(48.dp).testTag("set_gps_landmark_button"),
                        ) {
                          Text("GPS", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                          onClick = {
                            when {
                              !isInstalled -> selectedTab = 2
                              !isUnlocked -> onSelectZone(lm.zone)
                              else -> onTravelToLandmark(lm)
                            }
                          },
                          colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                              !isInstalled -> BanglaGold
                              isUnlocked -> BanglaEmerald
                              else -> Color(0xFF39463F)
                            },
                            contentColor = if (!isInstalled) Color.Black else Color.White,
                          ),
                          modifier = Modifier.weight(1.3f).height(48.dp).testTag("travel_landmark_button"),
                        ) {
                          Text(
                            text = when {
                              !isInstalled -> "ডাউনলোড"
                              isUnlocked -> "সরাসরি যান"
                              else -> "আনলক"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                      }
                    } else {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.size(18.dp))
                        Text(state.gpsWaypointLabel ?: "কাস্টম GPS পিন", style = MaterialTheme.typography.titleSmall, color = Color.White)
                      }
                      if (state.gpsWaypointX != null && state.gpsWaypointZ != null) {
                        val distM = kotlin.math.hypot((state.gpsWaypointX - state.playerX).toDouble(), (state.gpsWaypointZ - state.playerZ).toDouble()).toInt()
                        Text("দূরত্ব: ${distM}m • ৩ডি জগতে নীল আলোর পিলার অনুসরণ করুন।", style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                      } else {
                        Text("যেকোনো শহর বা স্থানে ট্যাপ করে রুট ঠিক করুন।", style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                      }
                    }
                  }
                }

                Text("দ্রুত ভ্রমণ (বিখ্যাত স্থান)", style = MaterialTheme.typography.labelMedium, color = BanglaGold, fontWeight = FontWeight.Bold)
                LazyColumn(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  items(state.allLandmarks) { lm ->
                    val installed = lm.customPackId != null || state.installedZones.contains(lm.zone)
                    val unlocked = lm.customPackId != null || state.unlockedZones.contains(lm.zone)
                    val discovered = state.discoveredLandmarkIds.contains(lm.id)
                    val zoneSub = if (lm.customPackId != null) {
                      state.customPacks.firstOrNull { it.id == lm.customPackId }?.titleBn ?: "কাস্টম শহর"
                    } else {
                      lm.zone.titleBn
                    }
                    Surface(
                      onClick = {
                        selectedLandmark = lm
                        onSetGpsWaypoint(lm.x, lm.z, lm.nameBn)
                      },
                      shape = RoundedCornerShape(12.dp),
                      color = if (selectedLandmark?.id == lm.id) Color(0xFF243B31) else Color(0xFF17241E),
                      border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selectedLandmark?.id == lm.id) BanglaGold else HudBorder,
                      ),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(lm.nameBn, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                          Text(zoneSub, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary, maxLines = 1)
                        }
                        Text(
                          text = when {
                            !installed -> "⬇️"
                            !unlocked -> "🔒"
                            discovered -> "★"
                            else -> "📍"
                          },
                          style = MaterialTheme.typography.labelMedium,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          1 -> {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              items(WorldZone.entries) { zone ->
                val installed = state.installedZones.contains(zone)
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
                        imageVector = when {
                          !installed -> Icons.Default.CloudDownload
                          unlocked -> Icons.Default.Map
                          else -> Icons.Default.Lock
                        },
                        contentDescription = zone.titleBn,
                        tint = when {
                          !installed -> BanglaGold
                          unlocked -> BanglaEmerald
                          else -> BanglaGold
                        },
                      )
                      Spacer(Modifier.width(12.dp))
                      Column {
                        Text(zone.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(zone.subtitleBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                        when {
                          !installed -> {
                            Text(
                              "ম্যাপ প্যাক ডাউনলোড করা নেই (ফ্রি ডাউনলোড করুন)",
                              style = MaterialTheme.typography.labelSmall,
                              color = BanglaGold,
                            )
                          }
                          !unlocked -> {
                            Text(
                              "আনলক শর্ত: ${zone.requiredMissions}টি মিশন অথবা ৳${zone.unlockTaka}",
                              style = MaterialTheme.typography.labelSmall,
                              color = BanglaGold,
                            )
                          }
                        }
                      }
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                      onClick = {
                        if (!installed) {
                          selectedTab = 2
                        } else {
                          onSelectZone(zone)
                        }
                      },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                          !installed -> BanglaGold
                          unlocked -> BanglaEmerald
                          else -> Color(0xFF39463F)
                        },
                        contentColor = if (!installed) Color.Black else Color.White,
                      ),
                      modifier = Modifier.height(48.dp).testTag("zone_btn_${zone.name}"),
                    ) {
                      Text(
                        when {
                          !installed -> "ডাউনলোড"
                          unlocked -> "যান"
                          else -> "আনলক"
                        },
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }
              }
            }
          }

          else -> {
            MapPackDownloadsTab(
              state = state,
              onRefreshManifest = onRefreshManifest,
              onDownloadPack = onDownloadPack,
              onCancelPackDownload = onCancelPackDownload,
              onDeletePack = onDeletePack,
              onTravelToPack = onTravelToPack,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MapPackDownloadsTab(
  state: GameUiState,
  onRefreshManifest: () -> Unit,
  onDownloadPack: (String) -> Unit,
  onCancelPackDownload: (String) -> Unit,
  onDeletePack: (String) -> Unit,
  onTravelToPack: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF172821),
        border = androidx.compose.foundation.BorderStroke(1.dp, BanglaEmerald.copy(alpha = 0.65f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = "ফ্রি ফায়ার স্টাইল ম্যাপ ডাউনলোড সেন্টার",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "অতিরিক্ত ম্যাপ স্টোরেজ: ${state.downloadedStorageLabel} • ইনস্টলড: ${state.installedPackIds.size}টি",
              style = MaterialTheme.typography.labelMedium,
              color = BanglaGold,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = state.manifestStatusMessage,
              style = MaterialTheme.typography.labelSmall,
              color = HudTextSecondary,
            )
          }
          Spacer(Modifier.width(10.dp))
          Button(
            onClick = onRefreshManifest,
            enabled = !state.isRefreshingManifest,
            colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
            modifier = Modifier.height(48.dp).testTag("refresh_manifest_button"),
          ) {
            if (state.isRefreshingManifest) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.Refresh, contentDescription = "নতুন শহর খুঁজুন", modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("নতুন শহর খুঁজুন")
          }
        }
      }
    }

    items(state.mapPacks, key = { it.entry.id }) { item ->
      MapPackCard(
        item = item,
        onDownload = { onDownloadPack(item.entry.id) },
        onCancel = { onCancelPackDownload(item.entry.id) },
        onDelete = { onDeletePack(item.entry.id) },
        onTravel = { onTravelToPack(item.entry.id) },
      )
    }
  }
}

@Composable
private fun MapPackCard(
  item: MapPackUiItem,
  onDownload: () -> Unit,
  onCancel: () -> Unit,
  onDelete: () -> Unit,
  onTravel: () -> Unit,
) {
  val entry = item.entry
  val accentColor = Color(entry.accentHex)
  val sizeLabel = MapPackManager.formatSizeLabel(entry.sizeBytes)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = Color(0xFF1E2D26),
    border = androidx.compose.foundation.BorderStroke(
      1.dp,
      when (item.status) {
        MapPackDownloadStatus.INSTALLED, MapPackDownloadStatus.BASE_INCLUDED -> BanglaEmerald.copy(alpha = 0.65f)
        MapPackDownloadStatus.DOWNLOADING -> BanglaGold
        MapPackDownloadStatus.ERROR -> BanglaCrimson
        MapPackDownloadStatus.NOT_DOWNLOADED -> HudBorder
      },
    ),
    modifier = Modifier.fillMaxWidth().testTag("map_pack_card_${entry.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = accentColor.copy(alpha = 0.25f),
              border = androidx.compose.foundation.BorderStroke(1.dp, accentColor),
            ) {
              Text(
                text = entry.previewTagBn,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
            Text(
              text = "v${entry.version} • $sizeLabel",
              style = MaterialTheme.typography.labelSmall,
              color = HudTextSecondary,
            )
          }
          Text(entry.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
          Text(entry.subtitleBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
        }

        Spacer(Modifier.width(10.dp))

        when (item.status) {
          MapPackDownloadStatus.BASE_INCLUDED -> {
            Button(
              onClick = onTravel,
              colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
              modifier = Modifier.height(48.dp).testTag("travel_pack_${entry.id}"),
            ) {
              Text("যান", fontWeight = FontWeight.Bold)
            }
          }
          MapPackDownloadStatus.NOT_DOWNLOADED, MapPackDownloadStatus.ERROR -> {
            Button(
              onClick = onDownload,
              colors = ButtonDefaults.buttonColors(containerColor = BanglaGold, contentColor = Color.Black),
              modifier = Modifier.height(48.dp).testTag("download_pack_${entry.id}"),
            ) {
              Icon(Icons.Default.CloudDownload, contentDescription = "${entry.titleBn} ডাউনলোড", modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("ডাউনলোড", fontWeight = FontWeight.Bold)
            }
          }
          MapPackDownloadStatus.DOWNLOADING -> {
            OutlinedButton(
              onClick = onCancel,
              modifier = Modifier.height(48.dp).testTag("cancel_pack_${entry.id}"),
            ) {
              Text("বাতিল", color = BanglaCrimson, fontWeight = FontWeight.Bold)
            }
          }
          MapPackDownloadStatus.INSTALLED -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              Button(
                onClick = onTravel,
                colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
                modifier = Modifier.height(48.dp).testTag("travel_pack_${entry.id}"),
              ) {
                Text("যান", fontWeight = FontWeight.Bold)
              }
              IconButton(
                onClick = onDelete,
                modifier = Modifier
                  .size(48.dp)
                  .background(Color(0x33D92B3A), RoundedCornerShape(12.dp))
                  .testTag("delete_pack_${entry.id}"),
              ) {
                Icon(
                  Icons.Default.Delete,
                  contentDescription = "${entry.titleBn} মুছুন",
                  tint = BanglaCrimson,
                )
              }
            }
          }
        }
      }

      when (item.status) {
        MapPackDownloadStatus.DOWNLOADING -> {
          LinearProgressIndicator(
            progress = { item.progress.coerceIn(0f, 1f) },
            color = BanglaGold,
            trackColor = Color(0x33FFFFFF),
            modifier = Modifier.fillMaxWidth().height(7.dp),
          )
          Text(
            text = "ডাউনলোড হচ্ছে ${(item.progress * 100).toInt()}% (${MapPackManager.formatSizeLabel(item.downloadedBytes)} / $sizeLabel)",
            style = MaterialTheme.typography.labelSmall,
            color = BanglaGold,
          )
        }
        MapPackDownloadStatus.ERROR -> {
          Text(
            text = item.errorMessage ?: "ডাউনলোড ব্যর্থ হয়েছে। আবার চেষ্টা করুন।",
            style = MaterialTheme.typography.labelSmall,
            color = BanglaCrimson,
          )
        }
        MapPackDownloadStatus.BASE_INCLUDED -> {
          Text(
            text = "বেস ম্যাপ — সবসময় ইনস্টল ও সক্রিয়",
            style = MaterialTheme.typography.labelSmall,
            color = BanglaEmerald,
          )
        }
        MapPackDownloadStatus.INSTALLED -> {
          Text(
            text = "ডাউনলোড সম্পন্ন • ৩ডি জগতে সক্রিয় (চাইলে মুছে জায়গা খালি করতে পারবেন)",
            style = MaterialTheme.typography.labelSmall,
            color = BanglaEmerald,
          )
        }
        MapPackDownloadStatus.NOT_DOWNLOADED -> Unit
      }
    }
  }
}

@Composable
fun SettingsAndUpdaterModal(
  state: GameUiState,
  isInGameplay: Boolean = false,
  onReplayIntro: () -> Unit = {},
  onReturnToLobby: () -> Unit = {},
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
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF182A22),
          border = androidx.compose.foundation.BorderStroke(1.dp, BanglaGold.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onReplayIntro,
              modifier = Modifier.weight(1f).height(48.dp).testTag("settings_replay_intro_button"),
            ) {
              Text("ইন্ট্রো আবার দেখুন", color = BanglaGold, fontWeight = FontWeight.Bold)
            }
            if (isInGameplay) {
              Button(
                onClick = onReturnToLobby,
                colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_return_lobby_button"),
              ) {
                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("লবিতে ফিরে যান", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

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
