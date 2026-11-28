package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameUiState
import com.example.game.VehicleType
import com.example.game.WeaponType
import com.example.ui.theme.BanglaCrimson
import com.example.ui.theme.BanglaEmerald
import com.example.ui.theme.BanglaGold
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurfaceDark
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary

@Composable
fun ArmoryModal(
  state: GameUiState,
  onBuyOrEquipWeapon: (WeaponType) -> Unit,
  onBuyMedkit: () -> Unit,
  onBuyAmmoRefill: () -> Unit,
  onBuyOrSpawnTank: () -> Unit,
  onClearWanted: () -> Unit,
  onClose: () -> Unit,
) {
  val tankUnlocked = state.unlockedVehicles.contains(VehicleType.TANK)

  ModalContainer(title = "অস্ত্র ও ট্যাংক • ৳${state.taka}", onClose = onClose) {
    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.testTag("armory_list"),
    ) {
      // Player Combat Status Header
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1A2822),
          border = BorderStroke(1.dp, HudBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "স্বাস্থ্য: ${state.health.toInt()}/${state.maxHealth.toInt()}",
                style = MaterialTheme.typography.titleSmall,
                color = if (state.health > 35f) BanglaEmerald else BanglaCrimson,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "ক্রাইম রেকর্ড: ${state.crimeCount}টি",
                style = MaterialTheme.typography.labelMedium,
                color = BanglaGold,
                fontWeight = FontWeight.Bold,
              )
            }
            LinearProgressIndicator(
              progress = { (state.health / state.maxHealth).coerceIn(0f, 1f) },
              color = if (state.health > 35f) BanglaEmerald else BanglaCrimson,
              trackColor = Color(0x33FFFFFF),
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            )
            Text(
              text = "সতর্কতা: পুলিশের গুলিতে বা বিস্ফোরণে মারা গেলে কামানো টাকার ২০% কাটা যাবে!",
              style = MaterialTheme.typography.labelSmall,
              color = HudTextSecondary,
            )
          }
        }
      }

      // Clear Wanted / Bail Card when chased by Police
      if (state.wantedStars > 0) {
        item {
          val bailCost = state.wantedStars * 250
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF2B1317),
            border = BorderStroke(1.2.dp, BanglaCrimson),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "পুলিশ অ্যালার্ট ★${state.wantedStars} সক্রিয়",
                  style = MaterialTheme.typography.titleSmall,
                  color = Color(0xFFFCA5A5),
                  fontWeight = FontWeight.ExtraBold,
                )
                Text(
                  text = "থানা জামিন ফি দিয়ে এখনই পুলিশ ধাওয়া বন্ধ করুন (অথবা নিজের বাড়িতে লুকান)",
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextSecondary,
                )
              }
              Spacer(Modifier.width(8.dp))
              Button(
                onClick = onClearWanted,
                colors = ButtonDefaults.buttonColors(containerColor = BanglaCrimson),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("clear_wanted_button"),
              ) {
                Text("জামিন ৳$bailCost", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Medkit Healing Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1B2E26),
          border = BorderStroke(1.dp, BanglaEmerald.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(BanglaEmerald.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.LocalHospital,
                  contentDescription = "মেডকিট",
                  tint = BanglaEmerald,
                )
              }
              Column {
                Text(
                  text = "মেডকিট (+১০০% স্বাস্থ্য)",
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "স্বাস্থ্য ও স্ট্যামিনা পুরোপুরি পূর্ণ করে",
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextSecondary,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onBuyMedkit,
              colors = ButtonDefaults.buttonColors(containerColor = BanglaEmerald),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("buy_medkit_button"),
            ) {
              Text("৳১৫০", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      // Full Ammo Refill Pack Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1A2632),
          border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFF38BDF8).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "সব অস্ত্রের অ্যামো রিফিল",
                  tint = Color(0xFF38BDF8),
                )
              }
              Column {
                Text(
                  text = "অ্যামো রিফিল প্যাক (সব অস্ত্র)",
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "সব আনলক করা বন্দুক ও রকেট লঞ্চারের ম্যাগাজিন ১০০% পূর্ণ করে",
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextSecondary,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onBuyAmmoRefill,
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("refill_ammo_button"),
            ) {
              Text("৳৮০", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      // Army Battle Tank Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF28221A),
          border = BorderStroke(1.2.dp, BanglaGold.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(BanglaGold.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Shield,
                  contentDescription = "আর্মি ট্যাংক",
                  tint = BanglaGold,
                )
              }
              Column {
                Text(
                  text = "আর্মি ট্যাংক (১২০মিমি কামান)",
                  style = MaterialTheme.typography.titleSmall,
                  color = BanglaGold,
                  fontWeight = FontWeight.ExtraBold,
                )
                Text(
                  text = "পুলিশের গাড়ি গুঁড়িয়ে দেয় এবং বিস্ফোরক গোলা ছোড়ে। (ক্যান্টনমেন্টেও পার্ক করা থাকে)",
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextSecondary,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onBuyOrSpawnTank,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (tankUnlocked) BanglaEmerald else BanglaGold,
                contentColor = if (tankUnlocked) Color.White else Color.Black,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("armory_tank_button"),
            ) {
              Text(
                text = if (tankUnlocked) "স্পন করুন" else "৳${VehicleType.TANK.priceTaka}",
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Weapons Catalog
      items(WeaponType.entries) { weapon ->
        val unlocked = state.unlockedWeapons.contains(weapon)
        val equipped = state.equippedWeapon == weapon

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1E2D26),
          border = BorderStroke(
            1.dp,
            when {
              equipped -> BanglaGold
              unlocked -> BanglaEmerald.copy(alpha = 0.6f)
              else -> HudBorder
            },
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (weapon.explosiveRadius > 0f) BanglaCrimson.copy(alpha = 0.25f)
                    else Color(0xFF283A31),
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Security,
                  contentDescription = weapon.titleBn,
                  tint = if (weapon.explosiveRadius > 0f) BanglaCrimson else BanglaGold,
                )
              }
              Column {
                Text(
                  text = weapon.titleBn,
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = weapon.subtitleBn,
                  style = MaterialTheme.typography.labelSmall,
                  color = HudTextSecondary,
                )
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  val dmgLabel = if (weapon.spreadCount > 1) "${weapon.damage}x${weapon.spreadCount}" else "${weapon.damage}"
                  Text(
                    text = "ক্ষতি: $dmgLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = BanglaGold,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "রেঞ্জ: ${weapon.range.toInt()}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF93C5FD),
                  )
                  if (weapon.magSize > 0) {
                    Text(
                      text = "ম্যাগ: ${weapon.magSize}/${weapon.reserveMax}",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color(0xFF86EFAC),
                    )
                  }
                  if (weapon.explosiveRadius > 0f) {
                    Text(
                      text = "বিস্ফোরক",
                      style = MaterialTheme.typography.labelSmall,
                      color = BanglaCrimson,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { onBuyOrEquipWeapon(weapon) },
              enabled = !equipped,
              colors = ButtonDefaults.buttonColors(
                containerColor = when {
                  equipped -> Color(0xFF2B3E35)
                  unlocked -> BanglaEmerald
                  else -> BanglaGold
                },
                contentColor = if (!unlocked && !equipped) Color.Black else Color.White,
                disabledContainerColor = Color(0xFF2B3E35),
                disabledContentColor = BanglaGold,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("weapon_btn_${weapon.name}"),
            ) {
              Text(
                text = when {
                  equipped -> "সজ্জিত ✓"
                  unlocked -> "ব্যবহার"
                  else -> "৳${weapon.priceTaka}"
                },
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun WastedOverlay(
  state: GameUiState,
  onRespawn: () -> Unit,
) {
  BackHandler {
    // Player must tap Respawn to return to Dhaka Hospital cleanly
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.radialGradient(
          listOf(Color(0xBB3A080C), Color(0xEB0E0405), Color(0xF5050203)),
        ),
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(20.dp)
      .testTag("wasted_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = HudSurfaceDark,
      border = BorderStroke(1.8.dp, BanglaCrimson),
      modifier = Modifier
        .widthIn(max = 460.dp)
        .fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "WASTED",
          fontSize = 36.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 4.sp,
          color = BanglaCrimson,
        )
        Text(
          text = "পুলিশের গুলিতে বা বিস্ফোরণে আপনি পরাজিত হয়েছেন",
          style = MaterialTheme.typography.titleSmall,
          color = HudTextPrimary,
          textAlign = TextAlign.Center,
          fontWeight = FontWeight.Bold,
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF261114),
          border = BorderStroke(1.dp, BanglaCrimson.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "কামানো টাকার ২০% কাটা হয়েছে: -৳${state.lastWastedPenaltyTaka}",
              style = MaterialTheme.typography.titleSmall,
              color = Color(0xFFFCA5A5),
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "অবশিষ্ট টাকা: ৳${state.taka} • ওয়ান্টেড অ্যালার্ট রিসেট",
              style = MaterialTheme.typography.labelMedium,
              color = BanglaGold,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Spacer(Modifier.height(2.dp))

        Button(
          onClick = onRespawn,
          colors = ButtonDefaults.buttonColors(
            containerColor = BanglaEmerald,
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("respawn_button"),
        ) {
          Text(
            text = "হাসপাতাল থেকে ফিরুন (Respawn)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }
  }
}
