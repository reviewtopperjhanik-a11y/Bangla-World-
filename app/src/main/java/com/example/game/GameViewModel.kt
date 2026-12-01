package com.example.game

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.BanglaWorldRenderer
import com.example.engine.EngineCommand
import com.example.engine.EngineTelemetry
import com.example.engine.MissionProgressEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val persistence = GamePersistence(application)
  private val sound = SoundEngine()
  private val updater = GitHubUpdater()
  private val mapPackManager = MapPackManager(application)
  private val downloadJobs = mutableMapOf<String, Job>()

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private var lastDailyDay: Long = -1L
  private var policeNearbyPlayer: Boolean = false
  private var lastCrimeEscalationMs: Long = 0L
  val renderer: BanglaWorldRenderer

  init {
    val saved = persistence.loadState()
    sound.enabled = saved.soundEnabled
    lastDailyDay = saved.lastDailyDay
    val todayDay = currentEpochDay()
    val dailyAvailable = saved.lastDailyDay < todayDay

    val diskPacks = mapPackManager.getInstalledPackIdsOnDisk()
    val installedPackIds = saved.installedPackIds + diskPacks + BuiltInMapPackCatalog.BASE_PACK_ID
    val installedCustomPacks = mapPackManager.loadAllInstalledCustomPacks()
    val cachedManifest = mapPackManager.loadCachedManifestEntries()
    val initialMapPacks = buildMapPackItems(cachedManifest, installedPackIds)
    val storageLabel = MapPackManager.formatSizeLabel(mapPackManager.getInstalledStorageBytes())

    _uiState.update {
      it.copy(
        taka = saved.taka,
        coins = saved.coins,
        gems = saved.gems,
        xp = saved.xp,
        level = saved.level,
        vehicleSpeedLevel = saved.vehicleSpeedLevel,
        dailyClaimAvailable = dailyAvailable,
        dailyStreak = saved.dailyStreak,
        crimeCount = saved.crimeCount,
        unlockedVehicles = saved.unlockedVehicles,
        unlockedWeapons = saved.unlockedWeapons,
        equippedWeapon = saved.equippedWeapon,
        unlockedOutfits = saved.unlockedOutfits,
        equippedOutfit = saved.equippedOutfit,
        equippedCharacter = saved.equippedCharacter,
        useGlbCharacter = saved.useGlbCharacter,
        ownedProperties = saved.ownedProperties,
        unlockedZones = saved.unlockedZones,
        installedPackIds = installedPackIds,
        mapPacks = initialMapPacks,
        downloadedStorageLabel = storageLabel,
        customPacks = installedCustomPacks,
        customLandmarks = buildCustomLandmarks(installedCustomPacks),
        customMissions = buildCustomMissions(installedCustomPacks),
        completedMissionIds = saved.completedMissionIds,
        discoveredLandmarkIds = saved.discoveredLandmarkIds,
        claimedAchievementIds = saved.claimedAchievementIds,
        clearedGangCampIds = saved.clearedGangCampIds,
        completedRaceIds = saved.completedRaceIds,
        stuntJumpsCompleted = saved.stuntJumpsCompleted,
        radioStation = saved.radioStation,
        graphicsQuality = saved.graphicsQuality,
        soundEnabled = saved.soundEnabled,
        githubRepo = saved.githubRepo,
      )
    }

    renderer = BanglaWorldRenderer(application) { telemetry ->
      handleTelemetry(telemetry)
    }
    syncRendererFromState(_uiState.value)
    syncCameraShowcaseMode(_uiState.value)
    if (saved.clearedGangCampIds.isNotEmpty()) {
      renderer.commandQueue.add(EngineCommand.SyncClearedCamps(saved.clearedGangCampIds))
    }
    if (saved.soundEnabled && saved.radioStation != RadioStation.OFF) {
      sound.setRadioStation(saved.radioStation)
    }

    if (saved.githubRepo.isNotBlank()) {
      checkForGithubUpdate(silent = true)
      refreshMapManifest(silent = true)
    }

    // Mission timer, Race timer & Wanted Stars cooldown loop (1s tick)
    viewModelScope.launch {
      while (true) {
        delay(1000L)
        val curr = _uiState.value
        val active = curr.activeMission
        var nextMission = active
        var nextPickedUp = curr.missionPickedUp
        var nextTimeLeft = curr.missionTimeLeftSec
        var nextRace = curr.activeRace
        var nextRaceCp = curr.raceCheckpointIndex
        var nextRaceTimeLeft = curr.raceTimeLeftSec
        var nextToast = curr.toastMessage
        var nextWantedStars = curr.wantedStars
        var nextWantedCd = curr.wantedCooldownSec
        var nextXp = curr.xp
        var nextLvl = curr.level
        var changed = false

        if (active != null && !curr.isWasted && !curr.showIntroOverlay && !curr.showWelcomeOverlay && curr.activeModal == HudModal.NONE) {
          val nextSec = curr.missionTimeLeftSec - 1
          changed = true
          if (nextSec <= 0) {
            nextMission = null
            nextPickedUp = false
            nextTimeLeft = 0
            nextToast = "সময় শেষ! মিশনটি আবার চেষ্টা করুন।"
            renderer.activeMission = null
            renderer.missionPickedUp = false
          } else {
            nextTimeLeft = nextSec
          }
        }

        if (nextRace != null && !curr.isWasted && !curr.showIntroOverlay && !curr.showWelcomeOverlay && curr.activeModal == HudModal.NONE) {
          val nextRSec = curr.raceTimeLeftSec - 1
          changed = true
          if (nextRSec <= 0) {
            nextRace = null
            nextRaceCp = 0
            nextRaceTimeLeft = 0
            nextToast = "রেসের সময় শেষ! আবার চেষ্টা করুন।"
            renderer.commandQueue.add(EngineCommand.CancelRace)
          } else {
            nextRaceTimeLeft = nextRSec
          }
        }

        if (curr.wantedStars > 0 && !curr.isWasted && !curr.showIntroOverlay && !curr.showWelcomeOverlay && curr.activeModal == HudModal.NONE) {
          if (policeNearbyPlayer) {
            if (curr.wantedCooldownSec < 8) {
              nextWantedCd = 8
              changed = true
            }
          } else {
            changed = true
            if (curr.wantedCooldownSec <= 1) {
              nextWantedStars = 0
              nextWantedCd = 0
              renderer.wantedStars = 0
              val (xpAfter, lvlAfter, _) = applyXpGain(nextXp, nextLvl, 20)
              nextXp = xpAfter
              nextLvl = lvlAfter
              if (nextToast == null) {
                nextToast = "পুলিশ অ্যালার্ট কমে গেছে! (+২০ XP)"
              }
            } else {
              nextWantedCd = curr.wantedCooldownSec - 1
            }
          }
        }

        if (changed) {
          _uiState.update {
            it.copy(
              activeMission = nextMission,
              missionPickedUp = nextPickedUp,
              missionTimeLeftSec = nextTimeLeft,
              activeRace = nextRace,
              raceCheckpointIndex = nextRaceCp,
              raceTimeLeftSec = nextRaceTimeLeft,
              wantedStars = nextWantedStars,
              wantedCooldownSec = nextWantedCd,
              xp = nextXp,
              level = nextLvl,
              toastMessage = nextToast,
            )
          }
        }
      }
    }

    // Passive Property Rent Collection Loop (every 25 seconds while active)
    viewModelScope.launch {
      while (true) {
        delay(25_000L)
        val curr = _uiState.value
        val rent = curr.totalPassiveRentPerTick
        if (rent > 0 && !curr.showIntroOverlay && !curr.showWelcomeOverlay) {
          _uiState.update { state ->
            val updated = state.copy(
              taka = state.taka + rent,
              toastMessage = if (state.toastMessage == null) "বাড়ি ভাড়া আয়: +৳$rent" else state.toastMessage,
            )
            persistence.saveState(updated, lastDailyDay)
            updated
          }
        }
      }
    }
  }

  override fun onCleared() {
    sound.release()
    super.onCleared()
  }

  private fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

  private fun syncRendererFromState(state: GameUiState) {
    renderer.graphicsQuality = state.graphicsQuality
    renderer.equippedOutfit = state.equippedOutfit
    renderer.equippedCharacter = state.equippedCharacter
    renderer.useGlbCharacter = state.useGlbCharacter
    renderer.equippedWeapon = state.equippedWeapon
    renderer.wantedStars = state.wantedStars
    renderer.isWasted = state.isWasted
    renderer.unlockedZones = state.unlockedZones
    renderer.installedZones = state.installedZones
    renderer.customPacks = state.customPacks
    renderer.ownedProperties = state.ownedProperties
    renderer.vehicleSpeedLevel = state.vehicleSpeedLevel
    renderer.weatherMode = state.weather
    renderer.autoDayNight = state.autoDayNight
    renderer.timeOfDayHours = state.timeOfDayHours
    renderer.activeMission = state.activeMission
    renderer.missionPickedUp = state.missionPickedUp
  }

  private fun applyXpGain(
    currXp: Int,
    currLevel: Int,
    gainedXp: Int,
  ): Triple<Int, Int, Int> {
    var xp = currXp + gainedXp
    var lvl = currLevel
    var levelUps = 0
    while (xp >= lvl * 150) {
      xp -= lvl * 150
      lvl++
      levelUps++
    }
    return Triple(xp, lvl, levelUps)
  }

  private fun handleTelemetry(t: EngineTelemetry) {
    policeNearbyPlayer = t.policeNearPlayer
    if (t.shotFiredHeavy) {
      sound.playGunshot(isHeavy = true)
    } else if (t.shotFiredLight) {
      sound.playGunshot(isHeavy = false)
    }
    if (t.explosionTriggered) {
      sound.playExplosion()
    }
    if (t.hitConfirmed) {
      sound.playHitMarker()
    }
    if (t.reloadedEvent) {
      sound.playReload()
    }
    if (t.heistCompletedRewardTaka > 0) {
      sound.playCashGrab()
      sound.playPoliceSiren()
    }

    _uiState.update { curr ->
      if (curr.isWasted) {
        return@update curr
      }

      var nextTaka = curr.taka
      var nextCoins = curr.coins
      var nextGems = curr.gems
      var gainedXp = 0
      var nextCompleted = curr.completedMissionIds
      var nextDiscovered = curr.discoveredLandmarkIds
      var nextClearedCamps = curr.clearedGangCampIds
      var nextCompletedRaces = curr.completedRaceIds
      var nextStuntJumps = curr.stuntJumpsCompleted
      var nextRace = curr.activeRace
      var nextRaceCp = curr.raceCheckpointIndex
      var nextRaceTime = curr.raceTimeLeftSec
      var nextRideActive = curr.rideShareActive
      var nextRidePicked = curr.rideSharePickedUp
      var nextMission = curr.activeMission
      var nextPickedUp = curr.missionPickedUp
      var nextTimeLeft = curr.missionTimeLeftSec
      var nextToast = curr.toastMessage

      val nextStamina = (curr.stamina + t.staminaDelta).coerceIn(0f, 100f)
      val nextFuel = (curr.fuel + t.fuelDelta).coerceIn(0f, 100f)
      renderer.stamina = nextStamina
      renderer.fuel = nextFuel

      // Collectible Coins & Gems picked up in 3D world
      if (t.collectedCoins > 0 || t.collectedGems > 0) {
        val cEarned = t.collectedCoins * 10
        nextCoins += cEarned
        nextGems += t.collectedGems
        gainedXp += t.collectedCoins * 5 + t.collectedGems * 15
        sound.playCoinOrMissionComplete()
        nextToast = when {
          t.collectedGems > 0 && t.collectedCoins > 0 -> "+$cEarned কয়েন ও +${t.collectedGems} জেমস সংগ্রহ!"
          t.collectedGems > 0 -> "+${t.collectedGems} জেমস পাওয়া গেছে!"
          else -> "+$cEarned কয়েন সংগ্রহ হয়েছে!"
        }
      }

      // Combat Loot & Police Takedowns
      if (t.lootTakaEarned > 0) {
        nextTaka += t.lootTakaEarned
      }
      if (t.policeDownedCount > 0) {
        gainedXp += t.policeDownedCount * 25
      }
      if (t.heistCompletedRewardTaka > 0) {
        nextTaka += t.heistCompletedRewardTaka
        gainedXp += 50
      }

      // Gang Camp & Boss Defeat Reward
      if (t.clearedCampEventId != null && !nextClearedCamps.contains(t.clearedCampEventId)) {
        nextClearedCamps = nextClearedCamps + t.clearedCampEventId
        nextTaka += t.clearedCampRewardTaka
        nextGems += t.clearedCampRewardGems
        gainedXp += 85
        sound.playStuntFanfare()
        nextToast = "গ্যাং আস্তানা ধ্বংস! +৳${t.clearedCampRewardTaka}, +${t.clearedCampRewardGems} জেমস!"
      }

      // Stunt Jump Landing Bonus
      if (t.stuntJumpName != null) {
        nextStuntJumps += 1
        nextTaka += 200
        nextCoins += 15
        gainedXp += 25
        sound.playStuntFanfare()
        nextToast = "সুপার স্টান্ট জাম্প (${t.stuntJumpName})! +৳২০০, +১৫ কয়েন"
      }

      // Street Race / Aerial Rings Events
      if (t.raceCheckpointReachedEvent && nextRace != null) {
        nextRaceCp += 1
        sound.playCoinOrMissionComplete()
      }
      if (t.raceCompletedId != null && nextRace != null) {
        nextTaka += nextRace.rewardTaka
        nextGems += nextRace.rewardGems
        gainedXp += 75
        nextCompletedRaces = nextCompletedRaces + t.raceCompletedId
        sound.playStuntFanfare()
        nextToast = "রেস জয়ী: ${nextRace.titleBn}! (+৳${nextRace.rewardTaka}, +${nextRace.rewardGems} জেমস)"
        nextRace = null
        nextRaceCp = 0
        nextRaceTime = 0
      }

      // Ride-Share Passenger Events
      if (t.rideSharePickedUpEvent) {
        nextRidePicked = true
        sound.playRickshawBell()
        nextToast = "যাত্রী গাড়িতে উঠেছেন! ${t.rideShareTargetLabel ?: "গন্তব্যে"} পৌঁছে দিন।"
      }
      if (t.rideShareCompletedFare > 0) {
        nextRideActive = false
        nextRidePicked = false
        nextTaka += t.rideShareCompletedFare
        nextCoins += 20
        gainedXp += 40
        sound.playCashGrab()
        nextToast = "রাইড সম্পন্ন! ভাড়া আয়: +৳${t.rideShareCompletedFare}"
      }

      // Landmark discovery bonus!
      if (t.nearestLandmarkId != null && !nextDiscovered.contains(t.nearestLandmarkId)) {
        nextDiscovered = nextDiscovered + t.nearestLandmarkId
        nextTaka += 150
        nextCoins += 10
        nextGems += 1
        gainedXp += 35
        sound.playCoinOrMissionComplete()
        nextToast = "নতুন জায়গা: ${t.nearestLandmarkName}! (+৳১৫০, +১০ কয়েন, +১ জেম)"
      }

      // Mission progress events
      if (t.missionEvent == MissionProgressEvent.PICKED_UP && nextMission != null) {
        nextPickedUp = true
        sound.playRickshawBell()
        nextToast = "প্যাসেঞ্জার/পার্সেল নেওয়া হয়েছে! লাল মার্কারের দিকে যান।"
      } else if (t.missionEvent == MissionProgressEvent.COMPLETED && nextMission != null) {
        nextTaka += nextMission.rewardTaka
        nextCoins += nextMission.rewardCoins
        nextGems += nextMission.rewardGems
        gainedXp += 60
        nextCompleted = nextCompleted + nextMission.id
        sound.playCoinOrMissionComplete()
        nextToast = "মিশন সফল: ${nextMission.titleBn}! (+৳${nextMission.rewardTaka}, +${nextMission.rewardCoins} কয়েন, +${nextMission.rewardGems} জেমস)"
        nextMission = null
        nextPickedUp = false
        nextTimeLeft = 0
        renderer.activeMission = null
        renderer.missionPickedUp = false
      }

      if (t.zoneNotDownloadedEvent != null) {
        nextToast = "${t.zoneNotDownloadedEvent.titleBn} ম্যাপ ডাউনলোড করা নেই! ম্যাপ মেনু থেকে ডাউনলোড করুন।"
      } else if (t.zoneBlockedEvent != null) {
        nextToast = "${t.zoneBlockedEvent.titleBn} লক করা আছে! ম্যাপ থেকে আনলক করুন।"
      }

      var nextGpsX = curr.gpsWaypointX
      var nextGpsZ = curr.gpsWaypointZ
      var nextGpsLabel = curr.gpsWaypointLabel
      if (t.waypointReachedEvent) {
        nextGpsX = null
        nextGpsZ = null
        nextGpsLabel = null
        gainedXp += 15
        sound.playCoinOrMissionComplete()
        nextToast = "GPS গন্তব্যে পৌঁছেছেন! (+১৫ XP)"
      }

      // Crime & 1-5 Star Wanted Level Escalation
      var nextWantedStars = curr.wantedStars
      var nextWantedCd = curr.wantedCooldownSec
      val addedCrimes = t.crimeCommittedCount + (if (t.trafficHitEvent) 1 else 0)
      val nextCrimeCount = curr.crimeCount + addedCrimes
      if (addedCrimes > 0) {
        val nowMs = System.currentTimeMillis()
        val canEscalate =
          t.heistCompletedWantedStars > 0 ||
            curr.wantedStars == 0 ||
            t.trafficHitEvent ||
            t.explosionTriggered ||
            t.policeDownedCount > 0 ||
            (nowMs - lastCrimeEscalationMs >= 950L)

        if (canEscalate) {
          lastCrimeEscalationMs = nowMs
          val stepUp = if (t.explosionTriggered || t.policeDownedCount > 0) 2 else 1
          val escalated = maxOf(
            (curr.wantedStars + stepUp).coerceAtMost(5),
            t.heistCompletedWantedStars.coerceAtMost(5),
          )
          if (escalated > nextWantedStars && t.heistCompletedRewardTaka <= 0) {
            sound.playPoliceSiren()
          } else if (t.trafficHitEvent) {
            sound.playHorn()
          }
          nextWantedStars = escalated
          nextWantedCd = 22 + nextWantedStars * 4
          renderer.wantedStars = nextWantedStars
          if (t.heistCompletedRewardTaka > 0) {
            nextToast = "ভল্ট হেইস্ট সফল! +৳${t.heistCompletedRewardTaka} (★$nextWantedStars পুলিশ সতর্কতা)"
          } else if (nextToast == null || t.trafficHitEvent || escalated > curr.wantedStars) {
            nextToast = "সতর্কতা! ★$nextWantedStars পুলিশ অ্যালার্ট!"
          }
        } else {
          nextWantedCd = maxOf(nextWantedCd, 22 + nextWantedStars * 4)
        }
      }

      // Safe House Escape: entering an owned property clears Wanted Stars
      if (nextWantedStars > 0 && curr.ownedProperties.isNotEmpty()) {
        val atSafeHouse = BanglaWorldCatalog.properties.any { prop ->
          curr.ownedProperties.contains(prop.id) &&
            kotlin.math.hypot((t.playerX - prop.x).toDouble(), (t.playerZ - prop.z).toDouble()) < 14.0
        }
        if (atSafeHouse) {
          nextWantedStars = 0
          nextWantedCd = 0
          renderer.wantedStars = 0
          sound.playCoinOrMissionComplete()
          nextToast = "নিজের বাড়ির নিরাপদ আশ্রয়ে পুলিশ অ্যালার্ট ক্লিয়ার!"
        }
      }

      val (nextXp, nextLvl, levelUps) = applyXpGain(curr.xp, curr.level, gainedXp)
      if (levelUps > 0) {
        nextTaka += 250 * levelUps
        nextGems += 5 * levelUps
        nextToast = "লেভেল আপ! Lv.$nextLvl (+৳${250 * levelUps}, +${5 * levelUps} জেমস)"
      }

      val nextHitTicks = if (t.hitConfirmed) curr.hitMarkerTicks + 1 else curr.hitMarkerTicks

      val nextHealth = (curr.health + t.healthDelta).coerceIn(0f, curr.maxHealth)
      if (nextHealth <= 0f) {
        val penalty = if (nextTaka > 0) (nextTaka * 0.20f).roundToInt().coerceIn(1, nextTaka) else 0
        nextTaka -= penalty
        renderer.wantedStars = 0
        renderer.isWasted = true
        renderer.fireInput = false
        renderer.activeMission = null
        renderer.missionPickedUp = false
        sound.playWasted()
        val wastedState = curr.copy(
          taka = nextTaka,
          coins = nextCoins,
          gems = nextGems,
          xp = nextXp,
          level = nextLvl,
          health = 0f,
          stamina = nextStamina,
          fuel = nextFuel,
          timeOfDayHours = t.timeOfDayHours,
          playerX = t.playerX,
          playerY = t.playerY,
          playerZ = t.playerZ,
          playerYawRad = t.playerYawRad,
          currentSpeedKmh = 0,
          currentZone = t.currentZone,
          nearestLandmarkName = t.nearestLandmarkName,
          currentVehicle = t.currentVehicle,
          nearbyVehicle = t.nearbyVehicle,
          nearTongStall = false,
          nearFuelPump = false,
          nearMetroStation = false,
          ridingMetro = false,
          gpsWaypointX = nextGpsX,
          gpsWaypointZ = nextGpsZ,
          gpsWaypointLabel = nextGpsLabel,
          wantedStars = 0,
          wantedCooldownSec = 0,
          crimeCount = nextCrimeCount,
          policePositions = emptyList(),
          reloadProgress = 0f,
          hitMarkerTicks = nextHitTicks,
          vehicleHp = 0f,
          vehicleMaxHp = 0f,
          nearRepairGarage = false,
          nearHeistSpotId = null,
          nearHeistSpotName = null,
          heistProgress = 0f,
          heistCooldownSec = 0,
          isWasted = true,
          lastWastedPenaltyTaka = penalty,
          completedMissionIds = nextCompleted,
          discoveredLandmarkIds = nextDiscovered,
          clearedGangCampIds = nextClearedCamps,
          completedRaceIds = nextCompletedRaces,
          stuntJumpsCompleted = nextStuntJumps,
          activeBossName = null,
          activeBossHp = 0f,
          activeBossMaxHp = 0f,
          activeRace = null,
          raceCheckpointIndex = 0,
          raceTimeLeftSec = 0,
          rideShareActive = false,
          rideSharePickedUp = false,
          activeMission = null,
          missionPickedUp = false,
          missionTimeLeftSec = 0,
          activeModal = HudModal.NONE,
          toastMessage = null,
        )
        renderer.commandQueue.add(EngineCommand.CancelRace)
        renderer.commandQueue.add(EngineCommand.CancelRideShare)
        persistence.saveState(wastedState, lastDailyDay)
        return@update wastedState
      }

      val updated = curr.copy(
        taka = nextTaka,
        coins = nextCoins,
        gems = nextGems,
        xp = nextXp,
        level = nextLvl,
        health = nextHealth,
        stamina = nextStamina,
        fuel = nextFuel,
        timeOfDayHours = t.timeOfDayHours,
        playerX = t.playerX,
        playerY = t.playerY,
        playerZ = t.playerZ,
        playerYawRad = t.playerYawRad,
        currentSpeedKmh = t.speedKmh,
        currentZone = t.currentZone,
        nearestLandmarkName = if (t.ridingMetro && t.ridingMetroLineName != null) t.ridingMetroLineName else t.nearestLandmarkName,
        currentVehicle = t.currentVehicle,
        nearbyVehicle = t.nearbyVehicle,
        nearTongStall = t.nearTongStall,
        nearFuelPump = t.nearFuelPump,
        nearMetroStation = t.nearMetroStation,
        ridingMetro = t.ridingMetro,
        gpsWaypointX = nextGpsX,
        gpsWaypointZ = nextGpsZ,
        gpsWaypointLabel = nextGpsLabel,
        wantedStars = nextWantedStars,
        wantedCooldownSec = nextWantedCd,
        crimeCount = nextCrimeCount,
        policePositions = if (nextWantedStars <= 0) emptyList() else t.policePositions,
        isAiming = t.isAiming,
        hasTargetLock = t.hasTargetLock,
        lockedTargetLabel = t.lockedTargetLabel,
        currentAmmoInMag = t.ammoInMag,
        currentAmmoReserve = t.ammoReserve,
        reloadProgress = t.reloadProgress,
        hitMarkerTicks = nextHitTicks,
        vehicleHp = t.vehicleHp,
        vehicleMaxHp = t.vehicleMaxHp,
        nearRepairGarage = t.nearRepairGarage,
        nearHeistSpotId = t.nearHeistSpotId,
        nearHeistSpotName = t.nearHeistSpotName,
        heistProgress = t.heistProgress,
        heistCooldownSec = t.heistCooldownSec,
        clearedGangCampIds = nextClearedCamps,
        activeBossName = t.activeBossName,
        activeBossHp = t.activeBossHp,
        activeBossMaxHp = t.activeBossMaxHp,
        activeRace = nextRace,
        raceCheckpointIndex = nextRaceCp,
        raceTimeLeftSec = nextRaceTime,
        completedRaceIds = nextCompletedRaces,
        rideShareActive = nextRideActive,
        rideSharePickedUp = nextRidePicked,
        rideShareTargetLabel = t.rideShareTargetLabel,
        stuntJumpsCompleted = nextStuntJumps,
        completedMissionIds = nextCompleted,
        discoveredLandmarkIds = nextDiscovered,
        activeMission = nextMission,
        missionPickedUp = nextPickedUp,
        missionTimeLeftSec = nextTimeLeft,
        toastMessage = nextToast,
      )
      if (nextTaka != curr.taka ||
        nextCoins != curr.coins ||
        nextGems != curr.gems ||
        nextLvl != curr.level ||
        nextCrimeCount != curr.crimeCount ||
        nextDiscovered != curr.discoveredLandmarkIds ||
        nextCompleted != curr.completedMissionIds ||
        nextClearedCamps != curr.clearedGangCampIds ||
        nextCompletedRaces != curr.completedRaceIds ||
        nextStuntJumps != curr.stuntJumpsCompleted
      ) {
        persistence.saveState(updated, lastDailyDay)
      }
      updated
    }
  }

  private fun syncCameraShowcaseMode(state: GameUiState) {
    renderer.cameraShowcaseMode = when {
      state.showIntroOverlay -> CameraShowcaseMode.INTRO_FLYOVER
      state.showWelcomeOverlay -> CameraShowcaseMode.LOBBY_ORBIT
      else -> CameraShowcaseMode.GAMEPLAY
    }
  }

  fun finishIntro() {
    renderer.camYawOffset = _uiState.value.playerYawRad + 0.35f
    renderer.camPitch = 0.24f
    _uiState.update { curr ->
      val updated = curr.copy(showIntroOverlay = false)
      syncCameraShowcaseMode(updated)
      updated
    }
  }

  fun dismissWelcome() {
    renderer.camYawOffset = _uiState.value.playerYawRad
    renderer.camPitch = 0.34f
    _uiState.update { curr ->
      val updated = curr.copy(
        showIntroOverlay = false,
        showWelcomeOverlay = false,
        activeModal = HudModal.NONE,
      )
      syncCameraShowcaseMode(updated)
      updated
    }
  }

  fun returnToLobby() {
    renderer.fireInput = false
    renderer.aimModeActive = false
    renderer.sprintActive = false
    renderer.camYawOffset = _uiState.value.playerYawRad + 0.35f
    renderer.camPitch = 0.24f
    _uiState.update { curr ->
      val updated = curr.copy(
        showIntroOverlay = false,
        showWelcomeOverlay = true,
        isAiming = false,
        sprintMode = false,
        activeModal = HudModal.NONE,
      )
      syncCameraShowcaseMode(updated)
      updated
    }
  }

  fun replayIntro() {
    renderer.fireInput = false
    renderer.aimModeActive = false
    renderer.sprintActive = false
    renderer.commandQueue.add(EngineCommand.RestartIntro)
    _uiState.update { curr ->
      val updated = curr.copy(
        showIntroOverlay = true,
        showWelcomeOverlay = true,
        isAiming = false,
        sprintMode = false,
        activeModal = HudModal.NONE,
      )
      syncCameraShowcaseMode(updated)
      updated
    }
  }

  fun openModal(modal: HudModal) {
    renderer.fireInput = false
    if (modal != HudModal.NONE) {
      renderer.aimModeActive = false
    }
    _uiState.update { it.copy(activeModal = modal, isAiming = if (modal != HudModal.NONE) false else it.isAiming) }
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }

  fun setJoystick(x: Float, y: Float) {
    renderer.joyX = x
    renderer.joyY = y
  }

  fun setSteer(value: Float) {
    renderer.joyX = value.coerceIn(-1f, 1f)
  }

  fun setThrottle(value: Float) {
    renderer.throttleInput = value
  }

  fun setAscend(value: Float) {
    renderer.ascendInput = value
  }

  fun setFiring(active: Boolean) {
    renderer.fireInput = if (_uiState.value.isWasted) false else active
  }

  fun setNitroBoost(active: Boolean) {
    renderer.nitroBoostActive = active
    _uiState.update { it.copy(nitroBoostActive = active) }
  }

  fun toggleSprintMode() {
    val next = !renderer.sprintActive
    renderer.sprintActive = next
    _uiState.update { it.copy(sprintMode = next) }
  }

  fun setSprintMode(active: Boolean) {
    renderer.sprintActive = active
    _uiState.update { it.copy(sprintMode = active) }
  }

  fun resetCamera() {
    renderer.camYawOffset = _uiState.value.playerYawRad
    renderer.camPitch = 0.34f
  }

  fun toggleAimMode() {
    val next = !renderer.aimModeActive
    renderer.aimModeActive = next
    _uiState.update { it.copy(isAiming = next) }
  }

  fun cycleTargetLock() {
    renderer.commandQueue.add(EngineCommand.CycleTargetLock)
  }

  fun dodgeRoll() {
    val curr = _uiState.value
    if (curr.currentVehicle == null && !curr.ridingMetro && curr.stamina >= 12f) {
      renderer.commandQueue.add(EngineCommand.DodgeRoll)
    } else if (curr.stamina < 12f) {
      _uiState.update { it.copy(toastMessage = "ডজ করার জন্য স্ট্যামিনা কম!") }
    }
  }

  fun addCameraDelta(dx: Float, dy: Float) {
    val sens = if (renderer.aimModeActive) 0.0045f else 0.0065f
    renderer.camYawOffset -= dx * sens
    renderer.camPitch = (renderer.camPitch + dy * (sens * 0.72f)).coerceIn(0.10f, 1.15f)
  }

  fun toggleVehicleOrMetro() {
    renderer.commandQueue.add(EngineCommand.ToggleEnterExitVehicle)
  }

  fun jump() {
    renderer.commandQueue.add(EngineCommand.JumpOrAscend)
  }

  fun triggerHornOrBell() {
    val v = _uiState.value.currentVehicle
    if (v == VehicleType.RICKSHAW || v == VehicleType.BICYCLE || v == null) {
      sound.playRickshawBell()
    } else {
      sound.playHorn()
    }
    renderer.commandQueue.add(EngineCommand.TriggerHornScatter)
  }

  fun setRadioStation(station: RadioStation) {
    sound.setRadioStation(station)
    _uiState.update {
      val updated = it.copy(
        radioStation = station,
        toastMessage = if (station == RadioStation.OFF) "FM রেডিও বন্ধ করা হয়েছে।" else "${station.titleBn} (${station.freqLabel}) চালু হয়েছে!",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun cycleRadioStation() {
    val stations = RadioStation.entries
    val next = stations[(stations.indexOf(_uiState.value.radioStation) + 1) % stations.size]
    setRadioStation(next)
  }

  fun callPhoneContact(contact: PhoneContact) {
    sound.playPhoneRing()
    _uiState.update { it.copy(activeCallContact = contact) }
  }

  fun dismissCallDialogue() {
    _uiState.update { it.copy(activeCallContact = null) }
  }

  fun acceptMissionFromCall(contact: PhoneContact) {
    _uiState.update { it.copy(activeCallContact = null) }
    val mission = _uiState.value.allMissions.firstOrNull { it.id == contact.storyMissionId }
    if (mission != null) {
      startMission(mission)
    }
  }

  fun startRace(race: RaceChallengeDefinition) {
    val curr = _uiState.value
    if (!curr.installedZones.contains(race.zone)) {
      _uiState.update { it.copy(toastMessage = "আগে ${race.zone.titleBn} ম্যাপ ডাউনলোড করুন!") }
      return
    }
    if (!curr.unlockedZones.contains(race.zone)) {
      _uiState.update { it.copy(toastMessage = "আগে ${race.zone.titleBn} জোন আনলক করুন!") }
      return
    }
    sound.playCoinOrMissionComplete()
    renderer.commandQueue.add(EngineCommand.StartRace(race))
    _uiState.update {
      val updated = it.copy(
        showIntroOverlay = false,
        showWelcomeOverlay = false,
        activeRace = race,
        raceCheckpointIndex = 0,
        raceTimeLeftSec = race.timeLimitSec,
        activeModal = HudModal.NONE,
        toastMessage = if (race.isAerialRings) {
          "আকাশের গোল্ডেন রিং চ্যালেঞ্জ শুরু! হেলিকপ্টার/প্লেন নিয়ে রিং ভেদ করুন!"
        } else {
          "রেস শুরু: ${race.titleBn} — গোল্ডেন চেকপয়েন্ট অনুসরণ করুন!"
        },
      )
      syncCameraShowcaseMode(updated)
      updated
    }
  }

  fun cancelRace() {
    renderer.commandQueue.add(EngineCommand.CancelRace)
    _uiState.update {
      it.copy(activeRace = null, raceCheckpointIndex = 0, raceTimeLeftSec = 0)
    }
  }

  fun startRideShare() {
    val curr = _uiState.value
    val okVehicle = curr.currentVehicle != null &&
      !curr.currentVehicle.isAircraft &&
      !curr.currentVehicle.isWatercraft &&
      !curr.currentVehicle.isTank
    if (!okVehicle) {
      _uiState.update { it.copy(toastMessage = "রাইড শেয়ার শুরু করতে আগে বাইক, সিএনজি, কার বা রিকশায় উঠুন!") }
      return
    }
    sound.playPhoneRing()
    renderer.commandQueue.add(EngineCommand.StartRideShare)
    _uiState.update {
      it.copy(
        rideShareActive = true,
        rideSharePickedUp = false,
        rideShareFareTaka = 650,
        activeModal = HudModal.NONE,
        toastMessage = "রাইড রিকোয়েস্ট পাওয়া গেছে! সবুজ মার্কার থেকে যাত্রী তুলুন।",
      )
    }
  }

  fun cancelRideShare() {
    renderer.commandQueue.add(EngineCommand.CancelRideShare)
    _uiState.update {
      it.copy(rideShareActive = false, rideSharePickedUp = false, rideShareTargetLabel = null)
    }
  }

  fun buyOrEquipWeapon(weapon: WeaponType) {
    val curr = _uiState.value
    if (curr.unlockedWeapons.contains(weapon)) {
      renderer.equippedWeapon = weapon
      _uiState.update {
        val updated = it.copy(
          equippedWeapon = weapon,
          toastMessage = "${weapon.titleBn} সজ্জিত করা হয়েছে!",
        )
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else if (curr.taka >= weapon.priceTaka) {
      sound.playCoinOrMissionComplete()
      renderer.equippedWeapon = weapon
      _uiState.update {
        val (xp, lvl, _) = applyXpGain(it.xp, it.level, 35)
        val updated = it.copy(
          taka = it.taka - weapon.priceTaka,
          xp = xp,
          level = lvl,
          unlockedWeapons = it.unlockedWeapons + weapon,
          equippedWeapon = weapon,
          toastMessage = "${weapon.titleBn} কেনা ও সজ্জিত হয়েছে!",
        )
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else {
      _uiState.update {
        it.copy(toastMessage = "${weapon.titleBn} কিনতে ৳${weapon.priceTaka} প্রয়োজন!")
      }
    }
  }

  fun cycleWeapon() {
    val curr = _uiState.value
    val unlockedOrdered = WeaponType.entries.filter { curr.unlockedWeapons.contains(it) }
    if (unlockedOrdered.size <= 1) return
    val idx = unlockedOrdered.indexOf(curr.equippedWeapon)
    val nextWeapon = unlockedOrdered[(idx + 1) % unlockedOrdered.size]
    renderer.equippedWeapon = nextWeapon
    _uiState.update {
      val updated = it.copy(
        equippedWeapon = nextWeapon,
        toastMessage = "অস্ত্র পরিবর্তন: ${nextWeapon.titleBn}",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun buyMedkit() {
    val curr = _uiState.value
    if (curr.health >= curr.maxHealth && curr.stamina >= 100f) {
      _uiState.update { it.copy(toastMessage = "আপনার স্বাস্থ্য ইতিমধ্যে ১০০% পূর্ণ আছে!") }
      return
    }
    if (curr.taka < 150) {
      _uiState.update { it.copy(toastMessage = "মেডকিটের জন্য ৳১৫০ প্রয়োজন!") }
      return
    }
    sound.playCoinOrMissionComplete()
    _uiState.update {
      val updated = it.copy(
        taka = it.taka - 150,
        health = it.maxHealth,
        stamina = 100f,
        toastMessage = "মেডকিট ব্যবহার! স্বাস্থ্য ও স্ট্যামিনা ১০০%",
      )
      renderer.stamina = 100f
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun respawnAfterWasted() {
    renderer.fireInput = false
    renderer.isWasted = false
    renderer.wantedStars = 0
    renderer.stamina = 100f
    renderer.commandQueue.add(EngineCommand.RespawnAtHospital)
    _uiState.update {
      val updated = it.copy(
        isWasted = false,
        health = it.maxHealth,
        stamina = 100f,
        wantedStars = 0,
        wantedCooldownSec = 0,
        policePositions = emptyList(),
        activeModal = HudModal.NONE,
        toastMessage = "ঢাকা মেডিকেল কলেজ হাসপাতাল থেকে সুস্থ হয়ে ফিরেছেন!",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun clearWantedWithBail() {
    val curr = _uiState.value
    if (curr.wantedStars <= 0) return
    val bailCost = curr.wantedStars * 250
    if (curr.taka < bailCost) {
      _uiState.update { it.copy(toastMessage = "থানা জামিনের জন্য ৳$bailCost প্রয়োজন!") }
      return
    }
    sound.playCoinOrMissionComplete()
    renderer.wantedStars = 0
    _uiState.update {
      val updated = it.copy(
        taka = it.taka - bailCost,
        wantedStars = 0,
        wantedCooldownSec = 0,
        policePositions = emptyList(),
        toastMessage = "৳$bailCost জামিন দিয়ে পুলিশ অ্যালার্ট ক্লিয়ার করা হয়েছে!",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun drinkTeaAtTong() {
    val curr = _uiState.value
    if (curr.taka < 20) {
      _uiState.update { it.copy(toastMessage = "চা-সিঙ্গারার জন্য ৳২০ প্রয়োজন!") }
      return
    }
    sound.playTeaSip()
    _uiState.update {
      val healedHp = (it.health + 35f).coerceAtMost(it.maxHealth)
      val updated = it.copy(
        taka = it.taka - 20,
        health = healedHp,
        stamina = 100f,
        toastMessage = "টং দোকানের গরম চা পান! (+৩৫ স্বাস্থ্য, ১০০% স্ট্যামিনা)",
      )
      renderer.stamina = 100f
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun refuelVehicle() {
    val curr = _uiState.value
    if (curr.taka < 80) {
      _uiState.update { it.copy(toastMessage = "তেল/গ্যাস নিতে ৳৮০ প্রয়োজন!") }
      return
    }
    sound.playCoinOrMissionComplete()
    _uiState.update {
      val updated = it.copy(
        taka = it.taka - 80,
        fuel = 100f,
        toastMessage = "গাড়ির ট্যাংক ফুল করা হয়েছে!",
      )
      renderer.fuel = 100f
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun reloadWeapon() {
    val curr = _uiState.value
    if (curr.currentVehicle == null && !curr.ridingMetro && !curr.isWasted && curr.equippedWeapon.magSize > 0) {
      if (curr.currentAmmoInMag < curr.equippedWeapon.magSize && curr.currentAmmoReserve > 0 && curr.reloadProgress <= 0f) {
        renderer.commandQueue.add(EngineCommand.ReloadWeapon)
      } else if (curr.currentAmmoReserve <= 0 && curr.currentAmmoInMag < curr.equippedWeapon.magSize) {
        _uiState.update { it.copy(toastMessage = "রিজার্ভ অ্যামো শেষ! অস্ত্র শপ থেকে অ্যামো কিনুন।") }
      }
    }
  }

  fun repairCurrentVehicle() {
    val curr = _uiState.value
    if (curr.currentVehicle == null || curr.vehicleMaxHp <= 0f) return
    if (curr.vehicleHp >= curr.vehicleMaxHp * 0.98f) {
      _uiState.update { it.copy(toastMessage = "গাড়িটি ইতিমধ্যে সম্পূর্ণ ভালো আছে!") }
      return
    }
    val cost = if (curr.nearRepairGarage) {
      100
    } else if (curr.vehicleHp < curr.vehicleMaxHp * 0.45f) {
      180
    } else {
      _uiState.update { it.copy(toastMessage = "গাড়ি মেরামতের জন্য রিপেয়ার গ্যারেজে যান!") }
      return
    }
    if (curr.taka < cost) {
      _uiState.update { it.copy(toastMessage = "গাড়ি মেরামতের জন্য ৳$cost প্রয়োজন!") }
      return
    }
    sound.playRepair()
    renderer.commandQueue.add(EngineCommand.RepairCurrentVehicle)
    _uiState.update {
      val updated = it.copy(
        taka = it.taka - cost,
        vehicleHp = it.vehicleMaxHp,
        toastMessage = if (curr.nearRepairGarage) {
          "গ্যারেজে গাড়ি ১০০% মেরামত সম্পন্ন! (-৳১০০)"
        } else {
          "রাস্তায় জরুরি মেরামত সম্পন্ন! (-৳১৮০)"
        },
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun startNearbyHeist() {
    val curr = _uiState.value
    if (curr.currentVehicle != null || curr.ridingMetro || curr.isWasted) return
    if (curr.nearHeistSpotId == null) return
    if (curr.heistCooldownSec > 0) {
      _uiState.update { it.copy(toastMessage = "ভল্ট লকড আছে — ${curr.heistCooldownSec}s পর আবার চেষ্টা করুন।") }
      return
    }
    if (curr.heistProgress > 0f) return
    sound.playReload()
    renderer.commandQueue.add(EngineCommand.StartHeist)
    _uiState.update {
      it.copy(toastMessage = "${curr.nearHeistSpotName ?: "ভল্ট"} ভাঙা শুরু হয়েছে! জায়গায় স্থির থাকুন...")
    }
  }

  fun buyAmmoRefill() {
    val curr = _uiState.value
    if (curr.taka < 80) {
      _uiState.update { it.copy(toastMessage = "সব অস্ত্রের অ্যামো রিফিলের জন্য ৳৮০ প্রয়োজন!") }
      return
    }
    sound.playReload()
    renderer.commandQueue.add(EngineCommand.RefillAllAmmo)
    _uiState.update {
      val w = it.equippedWeapon
      val updated = it.copy(
        taka = it.taka - 80,
        currentAmmoInMag = w.magSize,
        currentAmmoReserve = w.reserveMax,
        reloadProgress = 0f,
        toastMessage = "সব অস্ত্রের ম্যাগাজিন ও অ্যামো ১০০% রিফিল হয়েছে!",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun startMission(mission: MissionDefinition) {
    val curr = _uiState.value
    if (mission.customPackId != null) {
      if (!curr.installedPackIds.contains(mission.customPackId)) {
        _uiState.update { it.copy(toastMessage = "আগে এই শহরের ম্যাপ প্যাকটি ডাউনলোড করুন!") }
        return
      }
    } else {
      if (!curr.installedZones.contains(mission.zone)) {
        _uiState.update { it.copy(toastMessage = "আগে ${mission.zone.titleBn} ম্যাপ ডাউনলোড করুন!") }
        return
      }
      if (!curr.unlockedZones.contains(mission.zone)) {
        _uiState.update { it.copy(toastMessage = "আগে ${mission.zone.titleBn} জোন আনলক করুন!") }
        return
      }
    }
    if (mission.forceRain) {
      renderer.weatherMode = WeatherMode.RAIN
    }
    val nextWanted = maxOf(curr.wantedStars, mission.startsWantedStars).coerceAtMost(5)
    if (mission.startsWantedStars > 0) {
      renderer.wantedStars = nextWanted
      sound.playPoliceSiren()
    }
    renderer.activeMission = mission
    renderer.missionPickedUp = false
    _uiState.update {
      val updated = it.copy(
        showIntroOverlay = false,
        showWelcomeOverlay = false,
        activeMission = mission,
        missionPickedUp = false,
        missionTimeLeftSec = mission.timeLimitSec,
        wantedStars = nextWanted,
        wantedCooldownSec = if (nextWanted > 0) 26 + nextWanted * 4 else it.wantedCooldownSec,
        weather = if (mission.forceRain) WeatherMode.RAIN else it.weather,
        activeModal = HudModal.NONE,
        toastMessage = if (mission.startsWantedStars > 0) {
          "হেইস্ট/অভিযান শুরু: ${mission.titleBn} — ★$nextWanted পুলিশ সতর্কতা!"
        } else {
          "মিশন শুরু: ${mission.titleBn} — সবুজ মার্কারে যান!"
        },
      )
      syncCameraShowcaseMode(updated)
      updated
    }
  }

  fun cancelMission() {
    renderer.activeMission = null
    renderer.missionPickedUp = false
    _uiState.update {
      it.copy(activeMission = null, missionPickedUp = false, missionTimeLeftSec = 0)
    }
  }

  fun buyOrSpawnVehicle(type: VehicleType, useGems: Boolean = false) {
    val curr = _uiState.value
    if (curr.unlockedVehicles.contains(type)) {
      renderer.commandQueue.add(EngineCommand.SpawnVehicle(type))
      _uiState.update {
        val updated = it.copy(
          showIntroOverlay = false,
          showWelcomeOverlay = false,
          activeModal = HudModal.NONE,
          toastMessage = "${type.titleBn} আপনার সামনে আনা হয়েছে!",
        )
        syncCameraShowcaseMode(updated)
        updated
      }
    } else if (useGems && type.priceGems > 0 && curr.gems >= type.priceGems) {
      sound.playCoinOrMissionComplete()
      renderer.commandQueue.add(EngineCommand.SpawnVehicle(type))
      _uiState.update {
        val (xp, lvl, _) = applyXpGain(it.xp, it.level, 40)
        val updated = it.copy(
          showIntroOverlay = false,
          showWelcomeOverlay = false,
          gems = it.gems - type.priceGems,
          xp = xp,
          level = lvl,
          unlockedVehicles = it.unlockedVehicles + type,
          activeModal = HudModal.NONE,
          toastMessage = "${type.titleBn} জেমস দিয়ে কেনা হয়েছে!",
        )
        syncCameraShowcaseMode(updated)
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else if (!useGems && curr.taka >= type.priceTaka) {
      sound.playCoinOrMissionComplete()
      renderer.commandQueue.add(EngineCommand.SpawnVehicle(type))
      _uiState.update {
        val (xp, lvl, _) = applyXpGain(it.xp, it.level, 40)
        val updated = it.copy(
          showIntroOverlay = false,
          showWelcomeOverlay = false,
          taka = it.taka - type.priceTaka,
          xp = xp,
          level = lvl,
          unlockedVehicles = it.unlockedVehicles + type,
          activeModal = HudModal.NONE,
          toastMessage = "${type.titleBn} কেনা হয়েছে! এখন চালাতে পারেন।",
        )
        syncCameraShowcaseMode(updated)
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else {
      _uiState.update {
        it.copy(toastMessage = if (useGems) "পর্যাপ্ত জেমস নেই!" else "পর্যাপ্ত টাকা নেই! আরও মিশন খেলুন।")
      }
    }
  }

  fun upgradeVehicleSpeed() {
    val curr = _uiState.value
    if (curr.vehicleSpeedLevel >= 3) {
      _uiState.update { it.copy(toastMessage = "গাড়ির স্পিড ইতিমধ্যে সর্বোচ্চ লেভেলে আছে!") }
      return
    }
    val coinCost = if (curr.vehicleSpeedLevel == 1) 80 else 160
    if (curr.coins < coinCost) {
      _uiState.update { it.copy(toastMessage = "স্পিড আপগ্রেডের জন্য $coinCost কয়েন প্রয়োজন!") }
      return
    }
    sound.playCoinOrMissionComplete()
    val nextLevel = curr.vehicleSpeedLevel + 1
    renderer.vehicleSpeedLevel = nextLevel
    _uiState.update {
      val updated = it.copy(
        coins = it.coins - coinCost,
        vehicleSpeedLevel = nextLevel,
        toastMessage = "ইঞ্জিন আপগ্রেড Lv.$nextLevel সম্পন্ন! (+২২% গতি)",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun buyOrTravelToProperty(prop: PropertyDefinition, useGems: Boolean = false) {
    val curr = _uiState.value
    if (curr.ownedProperties.contains(prop.id)) {
      if (!curr.installedZones.contains(prop.zone)) {
        _uiState.update { it.copy(toastMessage = "আগে ${prop.zone.titleBn} ম্যাপ ডাউনলোড করুন!") }
        return
      }
      if (!curr.unlockedZones.contains(prop.zone)) {
        _uiState.update { it.copy(toastMessage = "আগে ${prop.zone.titleBn} জোন আনলক করুন!") }
        return
      }
      renderer.commandQueue.add(EngineCommand.TeleportTo(prop.x, prop.z + 5.5f))
      _uiState.update {
        val updated = it.copy(
          showIntroOverlay = false,
          showWelcomeOverlay = false,
          activeModal = HudModal.NONE,
          toastMessage = "${prop.nameBn}-এ পৌঁছে গেছেন!",
        )
        syncCameraShowcaseMode(updated)
        updated
      }
      return
    }

    val canBuyWithGems = useGems && prop.priceGems > 0 && curr.gems >= prop.priceGems
    val canBuyWithTaka = !useGems && curr.taka >= prop.priceTaka
    if (canBuyWithGems || canBuyWithTaka) {
      sound.playCoinOrMissionComplete()
      val nextOwned = curr.ownedProperties + prop.id
      renderer.ownedProperties = nextOwned
      _uiState.update {
        val (xp, lvl, _) = applyXpGain(it.xp, it.level, 55)
        val updated = it.copy(
          taka = if (canBuyWithTaka) it.taka - prop.priceTaka else it.taka,
          gems = if (canBuyWithGems) it.gems - prop.priceGems else it.gems,
          xp = xp,
          level = lvl,
          ownedProperties = nextOwned,
          toastMessage = "অভিনন্দন! ${prop.nameBn} আপনার মালিকানায় এসেছে (+৳${prop.rentPerTickTaka} ভাড়া)!",
        )
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else {
      _uiState.update {
        it.copy(toastMessage = if (useGems) "এই বাড়ির জন্য ${prop.priceGems} জেমস প্রয়োজন!" else "এই বাড়ির জন্য ৳${prop.priceTaka} প্রয়োজন!")
      }
    }
  }

  fun selectCharacterHero(hero: CharacterHero) {
    sound.playCoinOrMissionComplete()
    renderer.equippedCharacter = hero
    renderer.useGlbCharacter = true
    _uiState.update {
      val updated = it.copy(
        equippedCharacter = hero,
        useGlbCharacter = true,
        toastMessage = "${hero.titleBn} (৩ডি মডেল) সিলেক্ট করা হয়েছে!",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun buyOrEquipOutfit(outfit: OutfitType) {
    val curr = _uiState.value
    if (curr.unlockedOutfits.contains(outfit)) {
      renderer.equippedOutfit = outfit
      renderer.useGlbCharacter = false
      _uiState.update {
        val updated = it.copy(
          equippedOutfit = outfit,
          useGlbCharacter = false,
          toastMessage = "${outfit.titleBn} পরা হয়েছে!",
        )
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else if (curr.taka >= outfit.priceTaka) {
      sound.playCoinOrMissionComplete()
      renderer.equippedOutfit = outfit
      renderer.useGlbCharacter = false
      _uiState.update {
        val updated = it.copy(
          taka = it.taka - outfit.priceTaka,
          unlockedOutfits = it.unlockedOutfits + outfit,
          equippedOutfit = outfit,
          useGlbCharacter = false,
          toastMessage = "${outfit.titleBn} কেনা ও পরা হয়েছে!",
        )
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else {
      _uiState.update { it.copy(toastMessage = "পোশাকটির জন্য ৳${outfit.priceTaka} প্রয়োজন!") }
    }
  }

  fun claimDailyReward() {
    val curr = _uiState.value
    val today = currentEpochDay()
    if (!curr.dailyClaimAvailable && lastDailyDay >= today) {
      _uiState.update { it.copy(toastMessage = "আজকের ডেইলি বোনাস ইতিমধ্যে নেওয়া হয়েছে!") }
      return
    }
    val nextStreak = (curr.dailyStreak + 1).coerceAtMost(7)
    val bonusTaka = 200 + nextStreak * 50
    val bonusCoins = 30 + nextStreak * 10
    val bonusGems = 3 + nextStreak
    lastDailyDay = today
    sound.playCoinOrMissionComplete()
    _uiState.update {
      val (xp, lvl, _) = applyXpGain(it.xp, it.level, 40)
      val updated = it.copy(
        taka = it.taka + bonusTaka,
        coins = it.coins + bonusCoins,
        gems = it.gems + bonusGems,
        xp = xp,
        level = lvl,
        dailyStreak = nextStreak,
        dailyClaimAvailable = false,
        toastMessage = "ডেইলি বোনাস (দিন $nextStreak): +৳$bonusTaka, +$bonusCoins কয়েন, +$bonusGems জেমস!",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun isAchievementReady(ach: AchievementDefinition, state: GameUiState): Boolean {
    return when (ach.id) {
      "ach_first_mission" -> state.completedMissionIds.isNotEmpty()
      "ach_5_landmarks" -> state.discoveredLandmarkIds.size >= 5
      "ach_homeowner" -> state.ownedProperties.isNotEmpty()
      "ach_3_vehicles" -> state.unlockedVehicles.size >= 4
      "ach_rich" -> state.taka >= 5000
      "ach_pilot" -> state.unlockedVehicles.contains(VehicleType.HELICOPTER) || state.unlockedVehicles.contains(VehicleType.PLANE)
      "ach_tank_boss" -> state.unlockedVehicles.contains(VehicleType.TANK)
      "ach_street_boss" -> state.crimeCount >= 10
      else -> false
    }
  }

  fun claimAchievement(ach: AchievementDefinition) {
    val curr = _uiState.value
    if (curr.claimedAchievementIds.contains(ach.id)) return
    if (!isAchievementReady(ach, curr)) {
      _uiState.update { it.copy(toastMessage = "অর্জনটি এখনো সম্পূর্ণ হয়নি!") }
      return
    }
    sound.playCoinOrMissionComplete()
    _uiState.update {
      val (xp, lvl, _) = applyXpGain(it.xp, it.level, 50)
      val updated = it.copy(
        gems = it.gems + ach.rewardGems,
        coins = it.coins + ach.rewardCoins,
        xp = xp,
        level = lvl,
        claimedAchievementIds = it.claimedAchievementIds + ach.id,
        toastMessage = "অর্জন সংগ্রহ: ${ach.titleBn} (+${ach.rewardGems} জেমস, +${ach.rewardCoins} কয়েন)",
      )
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun unlockOrTravelToZone(zone: WorldZone) {
    val curr = _uiState.value
    if (!curr.installedZones.contains(zone)) {
      _uiState.update {
        it.copy(toastMessage = "আগে 'ম্যাপ ডাউনলোড' ট্যাব থেকে ${zone.titleBn} ডাউনলোড করুন!")
      }
      return
    }
    if (curr.unlockedZones.contains(zone)) {
      renderer.commandQueue.add(EngineCommand.TeleportTo(zone.spawnX, zone.spawnZ))
      _uiState.update {
        val updated = it.copy(
          showIntroOverlay = false,
          showWelcomeOverlay = false,
          activeModal = HudModal.NONE,
          toastMessage = "${zone.titleBn}-এ স্বাগতম!",
        )
        syncCameraShowcaseMode(updated)
        updated
      }
      return
    }
    val missionsOk = curr.completedMissionIds.size >= zone.requiredMissions
    val takaOk = curr.taka >= zone.unlockTaka
    if (missionsOk || takaOk) {
      val cost = if (missionsOk) 0 else zone.unlockTaka
      sound.playCoinOrMissionComplete()
      val nextZones = curr.unlockedZones + zone
      renderer.unlockedZones = nextZones
      renderer.commandQueue.add(EngineCommand.TeleportTo(zone.spawnX, zone.spawnZ))
      _uiState.update {
        val updated = it.copy(
          showIntroOverlay = false,
          showWelcomeOverlay = false,
          taka = it.taka - cost,
          unlockedZones = nextZones,
          activeModal = HudModal.NONE,
          toastMessage = "${zone.titleBn} আনলক হয়েছে!",
        )
        syncCameraShowcaseMode(updated)
        persistence.saveState(updated, lastDailyDay)
        updated
      }
    } else {
      _uiState.update {
        it.copy(toastMessage = "আনলক করতে ${zone.requiredMissions}টি মিশন অথবা ৳${zone.unlockTaka} লাগবে।")
      }
    }
  }

  fun setGpsWaypoint(x: Float, z: Float, label: String) {
    val cx = x.coerceIn(BanglaWorldCatalog.WORLD_MIN_X, BanglaWorldCatalog.WORLD_MAX_X)
    val cz = z.coerceIn(BanglaWorldCatalog.WORLD_MIN_Z, BanglaWorldCatalog.WORLD_MAX_Z)
    renderer.gpsWaypointX = cx
    renderer.gpsWaypointZ = cz
    _uiState.update {
      it.copy(
        gpsWaypointX = cx,
        gpsWaypointZ = cz,
        gpsWaypointLabel = label,
        toastMessage = "GPS মার্কার সেট: $label",
      )
    }
  }

  fun clearGpsWaypoint() {
    renderer.gpsWaypointX = null
    renderer.gpsWaypointZ = null
    _uiState.update {
      it.copy(
        gpsWaypointX = null,
        gpsWaypointZ = null,
        gpsWaypointLabel = null,
        toastMessage = "GPS মার্কার মুছে ফেলা হয়েছে।",
      )
    }
  }

  fun travelToLandmark(lm: LandmarkInfo) {
    val curr = _uiState.value
    if (lm.customPackId != null) {
      if (!curr.installedPackIds.contains(lm.customPackId)) {
        _uiState.update { it.copy(toastMessage = "আগে এই শহরের ম্যাপ ডাউনলোড করুন!") }
        return
      }
    } else {
      if (!curr.installedZones.contains(lm.zone)) {
        _uiState.update { it.copy(toastMessage = "আগে ${lm.zone.titleBn} ম্যাপ ডাউনলোড করুন!") }
        return
      }
      if (!curr.unlockedZones.contains(lm.zone)) {
        _uiState.update { it.copy(toastMessage = "আগে ${lm.zone.titleBn} আনলক করুন!") }
        return
      }
    }
    renderer.commandQueue.add(EngineCommand.TeleportTo(lm.x, lm.z))
    _uiState.update {
      val updated = it.copy(
        showIntroOverlay = false,
        showWelcomeOverlay = false,
        activeModal = HudModal.NONE,
        toastMessage = "${lm.nameBn}-এ পৌঁছে গেছেন!",
      )
      syncCameraShowcaseMode(updated)
      updated
    }
  }

  fun setGraphicsQuality(quality: GraphicsQuality) {
    renderer.commandQueue.add(EngineCommand.SetQuality(quality))
    _uiState.update {
      val updated = it.copy(graphicsQuality = quality)
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun toggleWeather() {
    val next = if (_uiState.value.weather == WeatherMode.CLEAR) WeatherMode.RAIN else WeatherMode.CLEAR
    renderer.weatherMode = next
    _uiState.update { it.copy(weather = next) }
  }

  fun toggleDayNightMode() {
    val nextHour = if (_uiState.value.timeOfDayHours in 6f..18f) 21.5f else 10.0f
    renderer.timeOfDayHours = nextHour
    _uiState.update { it.copy(timeOfDayHours = nextHour) }
  }

  fun toggleSound() {
    val next = !_uiState.value.soundEnabled
    sound.enabled = next
    _uiState.update {
      val updated = it.copy(soundEnabled = next)
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun updateGithubRepo(repo: String) {
    _uiState.update {
      val updated = it.copy(githubRepo = repo)
      persistence.saveState(updated, lastDailyDay)
      updated
    }
  }

  fun checkForGithubUpdate(silent: Boolean = false) {
    val rawRepo = _uiState.value.githubRepo
    val normalized = updater.normalizeRepoSlug(rawRepo)
    if (normalized.isBlank()) {
      if (!silent) {
        _uiState.update {
          it.copy(
            updateState = it.updateState.copy(
              isChecking = false,
              statusMessage = "আগে আপনার GitHub Repo লিখুন (যেমন: username/bangla-world)।",
            ),
          )
        }
      }
      return
    }
    if (!silent) {
      _uiState.update {
        it.copy(
          githubRepo = normalized,
          updateState = it.updateState.copy(isChecking = true, statusMessage = "GitHub রিলিজ চেক করা হচ্ছে..."),
        )
      }
    }
    viewModelScope.launch {
      val result = updater.checkLatestRelease(normalized)
      _uiState.update { curr ->
        if (silent && !result.hasUpdate) {
          curr
        } else {
          curr.copy(
            githubRepo = normalized,
            updateState = result,
            toastMessage = if (silent && result.hasUpdate) {
              "নতুন আপডেট v${result.latestVersion} পাওয়া গেছে!"
            } else {
              curr.toastMessage
            },
          )
        }
      }
    }
  }

  fun openUpdateDownload() {
    openExternalUrl(_uiState.value.updateState.downloadUrl)
  }

  fun openReleasePage() {
    val page = _uiState.value.updateState.releasePageUrl.ifBlank { _uiState.value.updateState.downloadUrl }
    openExternalUrl(page)
  }

  private fun openExternalUrl(url: String) {
    if (url.isBlank()) return
    runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      getApplication<Application>().startActivity(intent)
    }.onFailure {
      _uiState.update { it.copy(toastMessage = "ব্রাউজারে লিংক খোলা যায়নি।") }
    }
  }

  private fun buildCustomLandmarks(packs: List<CustomCityPackData>): List<LandmarkInfo> {
    return packs.flatMap { pack ->
      pack.landmarks.map { lm ->
        LandmarkInfo(
          id = lm.id,
          nameBn = lm.nameBn,
          zone = pack.builtInZone ?: WorldZone.DHAKA,
          x = lm.x,
          z = lm.z,
          radius = lm.radius,
          colorHex = lm.colorHex,
          customPackId = pack.id,
        )
      }
    }
  }

  private fun buildCustomMissions(packs: List<CustomCityPackData>): List<MissionDefinition> {
    return packs.flatMap { pack ->
      pack.missions.map { m ->
        MissionDefinition(
          id = m.id,
          titleBn = m.titleBn,
          descriptionBn = m.descriptionBn,
          requiredVehicle = m.requiredVehicle,
          pickupX = m.pickupX,
          pickupZ = m.pickupZ,
          dropX = m.dropX,
          dropZ = m.dropZ,
          rewardTaka = m.rewardTaka,
          rewardCoins = m.rewardCoins,
          rewardGems = m.rewardGems,
          timeLimitSec = m.timeLimitSec,
          forceRain = false,
          zone = pack.builtInZone ?: WorldZone.DHAKA,
          customPackId = pack.id,
        )
      }
    }
  }

  private fun buildMapPackItems(
    remoteEntries: List<MapPackManifestEntry>,
    installedPackIds: Set<String>,
    existingItems: List<MapPackUiItem> = emptyList(),
  ): List<MapPackUiItem> {
    val existingById = existingItems.associateBy { it.entry.id }
    val allEntries = listOf(BuiltInMapPackCatalog.baseDhakaEntry) +
      remoteEntries.filter { it.id != BuiltInMapPackCatalog.BASE_PACK_ID }

    return allEntries.map { entry ->
      val prev = existingById[entry.id]
      when {
        entry.isBaseMap -> MapPackUiItem(
          entry = entry,
          status = MapPackDownloadStatus.BASE_INCLUDED,
          progress = 1f,
        )
        prev?.status == MapPackDownloadStatus.DOWNLOADING -> prev.copy(entry = entry)
        installedPackIds.contains(entry.id) -> MapPackUiItem(
          entry = entry,
          status = MapPackDownloadStatus.INSTALLED,
          progress = 1f,
          downloadedBytes = entry.sizeBytes,
        )
        else -> MapPackUiItem(
          entry = entry,
          status = MapPackDownloadStatus.NOT_DOWNLOADED,
          progress = 0f,
          downloadedBytes = 0L,
        )
      }
    }
  }

  fun refreshMapManifest(silent: Boolean = false) {
    val repo = _uiState.value.githubRepo
    if (!silent) {
      _uiState.update {
        it.copy(
          isRefreshingManifest = true,
          manifestStatusMessage = "GitHub থেকে নতুন শহরের তালিকা খোঁজা হচ্ছে...",
        )
      }
    }
    viewModelScope.launch {
      val result = mapPackManager.fetchManifest(repo)
      _uiState.update { curr ->
        val updatedItems = buildMapPackItems(result.entries, curr.installedPackIds, curr.mapPacks)
        curr.copy(
          isRefreshingManifest = false,
          manifestStatusMessage = result.statusMessage,
          mapPacks = updatedItems,
          toastMessage = if (!silent && result.fromRemote) result.statusMessage else curr.toastMessage,
        )
      }
    }
  }

  fun downloadMapPack(packId: String) {
    if (downloadJobs[packId]?.isActive == true) return
    val curr = _uiState.value
    val targetItem = curr.mapPacks.firstOrNull { it.entry.id == packId } ?: return
    if (targetItem.entry.isBaseMap) return

    _uiState.update { state ->
      state.copy(
        mapPacks = state.mapPacks.map { item ->
          if (item.entry.id == packId) {
            item.copy(
              status = MapPackDownloadStatus.DOWNLOADING,
              progress = 0.02f,
              downloadedBytes = 0L,
              errorMessage = null,
            )
          } else {
            item
          }
        },
      )
    }

    val job = viewModelScope.launch {
      var lastReportedProgress = 0f
      val result = mapPackManager.downloadPack(_uiState.value.githubRepo, targetItem.entry) { prog, bytes ->
        if (prog - lastReportedProgress >= 0.03f || prog >= 0.99f) {
          lastReportedProgress = prog
          _uiState.update { state ->
            state.copy(
              mapPacks = state.mapPacks.map { item ->
                if (item.entry.id == packId && item.status == MapPackDownloadStatus.DOWNLOADING) {
                  item.copy(progress = prog, downloadedBytes = bytes)
                } else {
                  item
                }
              },
            )
          }
        }
      }

      downloadJobs.remove(packId)
      result.onSuccess {
        val customPacks = mapPackManager.loadAllInstalledCustomPacks()
        val customLandmarks = buildCustomLandmarks(customPacks)
        val customMissions = buildCustomMissions(customPacks)
        val storageLabel = MapPackManager.formatSizeLabel(mapPackManager.getInstalledStorageBytes())

        _uiState.update { state ->
          val nextInstalled = state.installedPackIds + packId
          val nextItems = state.mapPacks.map { item ->
            if (item.entry.id == packId) {
              item.copy(
                status = MapPackDownloadStatus.INSTALLED,
                progress = 1f,
                downloadedBytes = item.entry.sizeBytes,
                errorMessage = null,
              )
            } else {
              item
            }
          }
          val updated = state.copy(
            installedPackIds = nextInstalled,
            mapPacks = nextItems,
            downloadedStorageLabel = storageLabel,
            customPacks = customPacks,
            customLandmarks = customLandmarks,
            customMissions = customMissions,
            toastMessage = "${targetItem.entry.titleBn} ডাউনলোড ও লোড সম্পন্ন!",
          )
          persistence.saveState(updated, lastDailyDay)
          renderer.commandQueue.add(EngineCommand.UpdateMapPacks(updated.installedZones, customPacks))
          updated
        }
      }.onFailure { err ->
        if (err is CancellationException) {
          _uiState.update { state ->
            state.copy(
              mapPacks = state.mapPacks.map { item ->
                if (item.entry.id == packId) {
                  item.copy(status = MapPackDownloadStatus.NOT_DOWNLOADED, progress = 0f, downloadedBytes = 0L)
                } else {
                  item
                }
              },
            )
          }
        } else {
          val msg = err.localizedMessage ?: "ডাউনলোড ব্যর্থ হয়েছে"
          _uiState.update { state ->
            state.copy(
              mapPacks = state.mapPacks.map { item ->
                if (item.entry.id == packId) {
                  item.copy(status = MapPackDownloadStatus.ERROR, progress = 0f, errorMessage = msg)
                } else {
                  item
                }
              },
              toastMessage = "${targetItem.entry.titleBn} ডাউনলোড ব্যর্থ: $msg",
            )
          }
        }
      }
    }
    downloadJobs[packId] = job
  }

  fun cancelMapPackDownload(packId: String) {
    downloadJobs.remove(packId)?.cancel()
    _uiState.update { state ->
      state.copy(
        mapPacks = state.mapPacks.map { item ->
          if (item.entry.id == packId) {
            item.copy(
              status = MapPackDownloadStatus.NOT_DOWNLOADED,
              progress = 0f,
              downloadedBytes = 0L,
              errorMessage = null,
            )
          } else {
            item
          }
        },
        toastMessage = "ম্যাপ ডাউনলোড বাতিল করা হয়েছে।",
      )
    }
  }

  fun deleteMapPack(packId: String) {
    if (packId == BuiltInMapPackCatalog.BASE_PACK_ID) return
    downloadJobs.remove(packId)?.cancel()
    val targetEntry = _uiState.value.mapPacks.firstOrNull { it.entry.id == packId }?.entry
    mapPackManager.deletePack(packId)

    val customPacks = mapPackManager.loadAllInstalledCustomPacks()
    val customLandmarks = buildCustomLandmarks(customPacks)
    val customMissions = buildCustomMissions(customPacks)
    val storageLabel = MapPackManager.formatSizeLabel(mapPackManager.getInstalledStorageBytes())

    _uiState.update { state ->
      val nextInstalled = state.installedPackIds - packId
      val nextItems = state.mapPacks.map { item ->
        if (item.entry.id == packId) {
          item.copy(
            status = MapPackDownloadStatus.NOT_DOWNLOADED,
            progress = 0f,
            downloadedBytes = 0L,
            errorMessage = null,
          )
        } else {
          item
        }
      }
      val activeBelongsToPack = state.activeMission?.let { m ->
        m.customPackId == packId || (targetEntry?.builtInZone != null && m.customPackId == null && m.zone == targetEntry.builtInZone)
      } == true
      if (activeBelongsToPack) {
        renderer.activeMission = null
        renderer.missionPickedUp = false
      }
      val updated = state.copy(
        installedPackIds = nextInstalled,
        mapPacks = nextItems,
        downloadedStorageLabel = storageLabel,
        customPacks = customPacks,
        customLandmarks = customLandmarks,
        customMissions = customMissions,
        activeMission = if (activeBelongsToPack) null else state.activeMission,
        missionPickedUp = if (activeBelongsToPack) false else state.missionPickedUp,
        missionTimeLeftSec = if (activeBelongsToPack) 0 else state.missionTimeLeftSec,
        toastMessage = "${targetEntry?.titleBn ?: packId} ডিলিট করা হয়েছে (স্টোরেজ খালি হয়েছে)।",
      )
      persistence.saveState(updated, lastDailyDay)
      renderer.commandQueue.add(EngineCommand.UpdateMapPacks(updated.installedZones, customPacks))
      updated
    }
  }

  fun travelToMapPack(packId: String) {
    val curr = _uiState.value
    val item = curr.mapPacks.firstOrNull { it.entry.id == packId } ?: return
    val entry = item.entry
    if (entry.builtInZone != null) {
      unlockOrTravelToZone(entry.builtInZone)
      return
    }
    if (!curr.installedPackIds.contains(packId)) {
      _uiState.update { it.copy(toastMessage = "আগে ${entry.titleBn} ডাউনলোড করুন!") }
      return
    }
    renderer.commandQueue.add(EngineCommand.TeleportTo(entry.spawnX, entry.spawnZ))
    _uiState.update {
      val updated = it.copy(
        showIntroOverlay = false,
        showWelcomeOverlay = false,
        activeModal = HudModal.NONE,
        toastMessage = "${entry.titleBn}-এ স্বাগতম!",
      )
      syncCameraShowcaseMode(updated)
      updated
    }
  }
}
