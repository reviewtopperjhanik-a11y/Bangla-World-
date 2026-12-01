package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.CharacterHero
import com.example.game.GameUiState
import com.example.ui.theme.BanglaCrimson
import com.example.ui.theme.BanglaEmerald
import com.example.ui.theme.BanglaEmeraldDeep
import com.example.ui.theme.BanglaGold
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurfaceDark
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import kotlinx.coroutines.delay

@Composable
fun CinematicIntroOverlay(
  onIntroComplete: () -> Unit,
) {
  BackHandler { onIntroComplete() }

  var progress by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    val durationMs = 6500L
    val startMs = System.currentTimeMillis()
    while (true) {
      val elapsed = System.currentTimeMillis() - startMs
      val p = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
      progress = p
      if (p >= 1f) {
        delay(120L)
        onIntroComplete()
        break
      }
      delay(24L)
    }
  }

  val titleAlpha by animateFloatAsState(
    targetValue = if (progress > 0.06f) 1f else 0f,
    animationSpec = tween(durationMillis = 700),
    label = "introTitleAlpha",
  )

  val sceneSubtitle = when {
    progress < 0.38f -> "জাতীয় সংসদ ভবন • ঢাকা"
    progress < 0.72f -> "মেট্রোরেল ও হাতিরঝিল"
    else -> "স্বাগতম আপনার নতুন শহরে"
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .testTag("cinematic_intro_overlay"),
  ) {
    // Top & bottom cinematic letterbox bars
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(34.dp)
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            listOf(Color(0xF2040806), Color(0x88040806)),
          ),
        ),
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(42.dp)
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            listOf(Color(0x88040806), Color(0xF5040806)),
          ),
        ),
    )

    // Safe-drawing overlay HUD for Intro
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
      // Top-left live flyover chip
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xBF0B1410),
        border = BorderStroke(1.dp, BanglaGold.copy(alpha = 0.55f)),
        modifier = Modifier.align(Alignment.TopStart),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(BanglaCrimson),
          )
          Text(
            text = "সিনেমাটিক ইন্ট্রো • ৩ডি ঢাকা",
            style = MaterialTheme.typography.labelMedium,
            color = BanglaGold,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // Top-right Skip button (>= 48dp touch target)
      Surface(
        onClick = onIntroComplete,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xCC111C17),
        border = BorderStroke(1.dp, HudBorder),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .heightIn(min = 48.dp)
          .testTag("skip_intro_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "স্কিপ (Skip)",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
          Icon(
            imageVector = Icons.Default.FastForward,
            contentDescription = "ইন্ট্রো স্কিপ করুন",
            tint = BanglaGold,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Bottom Title Reveal Card & Progress
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xCC0B1611),
        border = BorderStroke(1.dp, BanglaEmerald.copy(alpha = 0.7f)),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .widthIn(max = 520.dp)
          .fillMaxWidth()
          .alpha(titleAlpha),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(BanglaCrimson, Color(0xFF7F1D1D))))
                .border(1.5.dp, BanglaGold, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.SportsEsports,
                contentDescription = "বাংলা ওয়ার্ল্ড",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "বাংলা ওয়ার্ল্ড",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
              )
              AnimatedContent(
                targetState = sceneSubtitle,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                label = "introSceneSubtitle",
              ) { subtitle ->
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = BanglaGold,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Text(
              text = "${(progress * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = HudTextSecondary,
              fontWeight = FontWeight.Bold,
            )
          }

          LinearProgressIndicator(
            progress = { progress },
            color = BanglaGold,
            trackColor = Color(0x33FFFFFF),
            modifier = Modifier
              .fillMaxWidth()
              .height(5.dp)
              .clip(RoundedCornerShape(3.dp)),
          )
        }
      }
    }
  }
}

@Composable
fun GameLobbyOverlay(
  state: GameUiState,
  onStartGame: () -> Unit,
  onOpenCharacter: () -> Unit,
  onSelectCharacterHero: (CharacterHero) -> Unit,
  onRotateLobbyCamera: (Float, Float) -> Unit,
  onOpenGarage: () -> Unit,
  onOpenArmory: () -> Unit,
  onOpenMissions: () -> Unit,
  onOpenMap: () -> Unit,
  onOpenMapDownloads: () -> Unit,
  onOpenRewards: () -> Unit,
  onOpenSettings: () -> Unit,
  onReplayIntro: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "lobbyPlayPulse")
  val playScale by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.035f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "playButtonPulse",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.horizontalGradient(
          listOf(Color(0xB806120D), Color(0x2806120D), Color(0xB806120D)),
        ),
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 12.dp, vertical = 8.dp)
      .testTag("game_lobby_overlay"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // 1. TOP BAR: Profile Summary + Quick Action Pills
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left: Player Profile & Economy Pill
        Surface(
          onClick = onOpenRewards,
          shape = RoundedCornerShape(16.dp),
          color = HudSurfaceDark,
          border = BorderStroke(1.dp, BanglaEmerald.copy(alpha = 0.7f)),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("lobby_profile_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(BanglaEmeraldDeep)
                .border(1.5.dp, BanglaGold, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "খেলোয়াড়ের প্রোফাইল",
                tint = BanglaGold,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = state.playerRankTitleBn,
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = BanglaEmeraldDeep,
                ) {
                  Text(
                    text = "Lv.${state.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BanglaGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                  )
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "৳${state.taka}",
                  style = MaterialTheme.typography.labelMedium,
                  color = BanglaGold,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "\uD83E\uDE99${state.coins}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFFE082),
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "\uD83D\uDC8E${state.gems}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF4FC3F7),
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        // Right: Top Quick Pills (Daily Bonus, Map Packs, Settings/Update)
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LobbyTopActionPill(
            icon = Icons.Default.CardGiftcard,
            label = if (state.dailyClaimAvailable) "বোনাস!" else "রিওয়ার্ড",
            tint = if (state.dailyClaimAvailable) BanglaGold else Color(0xFFCBD5E1),
            highlight = state.dailyClaimAvailable,
            testTag = "lobby_daily_button",
            onClick = onOpenRewards,
          )
          LobbyTopActionPill(
            icon = Icons.Default.CloudDownload,
            label = "প্যাক (${state.downloadedStorageLabel})",
            tint = BanglaEmerald,
            highlight = false,
            testTag = "lobby_map_packs_button",
            onClick = onOpenMapDownloads,
          )
          LobbyTopActionPill(
            icon = Icons.Default.Settings,
            label = if (state.updateState.hasUpdate) "আপডেট!" else "সেটিংস",
            tint = if (state.updateState.hasUpdate) BanglaGold else Color.White,
            highlight = state.updateState.hasUpdate,
            testTag = "lobby_settings_button",
            onClick = onOpenSettings,
          )
        }
      }

      Spacer(Modifier.height(6.dp))

      // 2. MAIN LOBBY STAGE: Left Nav Rail + Open 3D Center + Right Hero Spotlight & Play Dock
      Row(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        // Left: Vertical Free-Fire Style Navigation Menu
        Column(
          modifier = Modifier
            .widthIn(min = 165.dp, max = 205.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          LobbyMenuButton(
            icon = Icons.Default.Checkroom,
            title = "ক্যারেক্টার",
            subtitle = if (state.useGlbCharacter) state.equippedCharacter.titleBn else state.equippedOutfit.titleBn,
            accent = BanglaGold,
            testTag = "lobby_character_button",
            onClick = onOpenCharacter,
          )
          LobbyMenuButton(
            icon = Icons.Default.DirectionsCar,
            title = "গ্যারেজ ও বাড়ি",
            subtitle = "${state.unlockedVehicles.size}টি গাড়ি • ${state.ownedProperties.size}টি বাড়ি",
            accent = Color(0xFF60A5FA),
            testTag = "lobby_garage_button",
            onClick = onOpenGarage,
          )
          LobbyMenuButton(
            icon = Icons.Default.Security,
            title = "অস্ত্র ও ট্যাংক",
            subtitle = state.equippedWeapon.titleBn,
            accent = BanglaCrimson,
            testTag = "lobby_armory_button",
            onClick = onOpenArmory,
          )
          LobbyMenuButton(
            icon = Icons.Default.Flag,
            title = "মিশন বোর্ড",
            subtitle = "${state.completedMissionIds.size}/${state.allMissions.size} সম্পন্ন",
            accent = BanglaEmerald,
            testTag = "lobby_missions_button",
            onClick = onOpenMissions,
          )
          LobbyMenuButton(
            icon = Icons.Default.Map,
            title = "ম্যাপ ও শহর",
            subtitle = "${state.installedPackIds.size}টি প্যাক সক্রিয়",
            accent = Color(0xFF22D3EE),
            testTag = "lobby_map_button",
            onClick = onOpenMap,
          )
          LobbyMenuButton(
            icon = Icons.Default.Movie,
            title = "ইন্ট্রো দেখুন",
            subtitle = "৩ডি ঢাকা ফ্লাইওভার",
            accent = BanglaCrimson,
            testTag = "lobby_replay_intro_button",
            onClick = onReplayIntro,
          )
        }

        // Center: Interactive 360° 3D Character Orbit Stage (no version clutter)
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(horizontal = 8.dp)
            .testTag("lobby_3d_orbit_area")
            .pointerInput(Unit) {
              detectDragGestures { change, dragAmount ->
                change.consume()
                onRotateLobbyCamera(dragAmount.x, dragAmount.y)
              }
            },
          contentAlignment = Alignment.BottomCenter,
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0x8808140F),
            border = BorderStroke(1.dp, HudBorder),
          ) {
            Text(
              text = "↔ ড্র্যাগ করে ৩ডি হিরো ঘুরিয়ে দেখুন",
              style = MaterialTheme.typography.labelSmall,
              color = BanglaGold,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }

        // Right: Quick Hero Switcher + Active Map Pill + Play CTA Dock
        Column(
          modifier = Modifier
            .widthIn(min = 230.dp, max = 285.dp)
            .fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
        ) {
          // Quick 1-Tap Hero Switcher (3 Uploaded 3D Models)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CharacterHero.entries.forEachIndexed { idx, hero ->
              val selected = state.useGlbCharacter && state.equippedCharacter == hero
              Surface(
                onClick = { onSelectCharacterHero(hero) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) BanglaEmeraldDeep else HudSurfaceDark,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) BanglaGold else HudBorder),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("lobby_hero_${idx + 1}"),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                  Text(
                    text = "হিরো ${idx + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) BanglaGold else Color.White,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          // Active Map / Zone Selector Pill
          Surface(
            onClick = onOpenMap,
            shape = RoundedCornerShape(14.dp),
            color = HudSurfaceDark,
            border = BorderStroke(1.dp, HudBorder),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("lobby_zone_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Default.LocationOn,
                  contentDescription = null,
                  tint = BanglaEmerald,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = state.currentZone.titleBn,
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "বদলান",
                style = MaterialTheme.typography.labelSmall,
                color = BanglaGold,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          // Primary Play CTA Button (Free Fire / GTA Style)
          Button(
            onClick = onStartGame,
            colors = ButtonDefaults.buttonColors(
              containerColor = BanglaEmerald,
              contentColor = Color.White,
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, BanglaGold),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .scale(playScale)
              .testTag("start_game_button"),
          ) {
            Icon(
              imageVector = Icons.Default.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "খেলা শুরু করুন (PLAY)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LobbyTopActionPill(
  icon: ImageVector,
  label: String,
  tint: Color,
  highlight: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = if (highlight) Color(0xE62B220A) else HudSurfaceDark,
    border = BorderStroke(1.dp, if (highlight) BanglaGold else HudBorder),
    modifier = Modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = HudTextPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun LobbyMenuButton(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = HudSurfaceDark,
    border = BorderStroke(1.dp, HudBorder),
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accent.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = HudTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
