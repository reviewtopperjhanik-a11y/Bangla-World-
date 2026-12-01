package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.AchievementDefinition
import com.example.game.BanglaWorldCatalog
import com.example.game.GameUiState
import com.example.ui.theme.BanglaEmerald
import com.example.ui.theme.BanglaGold
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudTextSecondary

@Composable
fun RewardsAndProfileModal(
  state: GameUiState,
  isAchievementReady: (AchievementDefinition) -> Boolean,
  onClaimDaily: () -> Unit,
  onClaimAchievement: (AchievementDefinition) -> Unit,
  onClose: () -> Unit,
) {
  ModalContainer(title = "প্রোফাইল, ডেইলি বোনাস ও অর্জন", onClose = onClose) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      // 1. Player Level, XP & Assets Summary Card
      item {
        val nextLevelXp = state.level * 150
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1A2D24),
          border = androidx.compose.foundation.BorderStroke(1.dp, BanglaEmerald.copy(alpha = 0.7f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(BanglaEmerald.copy(alpha = 0.25f))
                    .border(2.dp, BanglaGold, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "খেলোয়াড়ের প্রোফাইল",
                    tint = BanglaGold,
                    modifier = Modifier.size(28.dp),
                  )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                  Text(state.playerRankTitleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                  val charName = if (state.useGlbCharacter) state.equippedCharacter.titleBn else state.equippedOutfit.titleBn
                  Text(
                    "লেভেল ${state.level} • XP ${state.xp}/$nextLevelXp • $charName",
                    style = MaterialTheme.typography.labelSmall,
                    color = BanglaGold,
                  )
                }
              }
              Text("৳${state.taka} | \uD83E\uDE99${state.coins} | \uD83D\uDC8E${state.gems}", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
              progress = { (state.xp.toFloat() / nextLevelXp.toFloat()).coerceIn(0f, 1f) },
              color = BanglaGold,
              trackColor = Color(0x33FFFFFF),
              modifier = Modifier.fillMaxWidth().height(7.dp),
            )
            Text(
              "বাড়ি: ${state.ownedProperties.size}/${BanglaWorldCatalog.properties.size} • গাড়ি: ${state.unlockedVehicles.size}/${com.example.game.VehicleType.entries.size} • ক্রাইম: ${state.crimeCount} • স্থান: ${state.discoveredLandmarkIds.size}/${state.allLandmarks.size}",
              style = MaterialTheme.typography.labelSmall,
              color = HudTextSecondary,
            )
          }
        }
      }

      // 2. Daily Login Bonus Card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF212B1E),
          border = androidx.compose.foundation.BorderStroke(1.dp, BanglaGold.copy(alpha = 0.75f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = BanglaGold, modifier = Modifier.size(28.dp))
              Spacer(Modifier.width(10.dp))
              Column {
                Text("দৈনিক লগইন বোনাস (স্ট্রিক: ${state.dailyStreak} দিন)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("প্রতিদিন টাকা, কয়েন ও জেমস উপহার পান!", style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onClaimDaily,
              enabled = state.dailyClaimAvailable,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (state.dailyClaimAvailable) BanglaGold else Color(0xFF33413B),
                contentColor = if (state.dailyClaimAvailable) Color.Black else Color.White,
              ),
              modifier = Modifier.height(44.dp).testTag("claim_daily_button"),
            ) {
              Text(if (state.dailyClaimAvailable) "সংগ্রহ করুন" else "নেওয়া হয়েছে", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      // 3. Achievements List
      item {
        Text("অর্জন ও বিশেষ রিওয়ার্ড", style = MaterialTheme.typography.titleMedium, color = Color.White)
      }

      items(BanglaWorldCatalog.achievements) { ach ->
        val claimed = state.claimedAchievementIds.contains(ach.id)
        val ready = !claimed && isAchievementReady(ach)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF1E2D26),
          border = androidx.compose.foundation.BorderStroke(1.dp, if (ready) BanglaGold else HudBorder),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = if (claimed) Icons.Default.CheckCircle else Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = if (claimed || ready) BanglaGold else HudTextSecondary,
                modifier = Modifier.size(24.dp),
              )
              Spacer(Modifier.width(10.dp))
              Column {
                Text(ach.titleBn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(ach.descriptionBn, style = MaterialTheme.typography.labelSmall, color = HudTextSecondary)
                Text("পুরস্কার: +${ach.rewardGems} জেমস • +${ach.rewardCoins} কয়েন", style = MaterialTheme.typography.labelSmall, color = BanglaGold)
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { onClaimAchievement(ach) },
              enabled = ready,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (ready) BanglaEmerald else Color(0xFF2D3A34),
              ),
              modifier = Modifier.height(44.dp).testTag("claim_ach_${ach.id}"),
            ) {
              Text(
                when {
                  claimed -> "সংগৃহীত"
                  ready -> "নিন"
                  else -> "লক"
                }
              )
            }
          }
        }
      }
    }
  }
}
