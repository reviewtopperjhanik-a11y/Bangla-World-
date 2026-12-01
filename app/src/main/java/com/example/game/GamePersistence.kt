package com.example.game

import android.content.Context
import com.example.BuildConfig

class GamePersistence(context: Context) {
  private val prefs = context.getSharedPreferences("bangla_world_save_v1", Context.MODE_PRIVATE)

  fun loadState(): SavedProgress {
    val taka = prefs.getInt("taka", 500)
    val coins = prefs.getInt("coins", 50)
    val gems = prefs.getInt("gems", 10)
    val xp = prefs.getInt("xp", 0)
    val level = prefs.getInt("level", 1)
    val speedLevel = prefs.getInt("vehicle_speed_level", 1).coerceIn(1, 3)
    val lastDailyDay = prefs.getLong("last_daily_day", -1L)
    val dailyStreak = prefs.getInt("daily_streak", 0)
    val crimeCount = prefs.getInt("crime_count", 0)

    val vehicles =
      prefs.getStringSet("unlocked_vehicles", null)
        ?.mapNotNull { runCatching { VehicleType.valueOf(it) }.getOrNull() }
        ?.toSet()
        ?: setOf(VehicleType.BICYCLE, VehicleType.RICKSHAW)

    val defaultWeapons = WeaponType.entries.filter { it.defaultUnlocked }.toSet()
    val weapons =
      (prefs.getStringSet("unlocked_weapons", null)
        ?.mapNotNull { runCatching { WeaponType.valueOf(it) }.getOrNull() }
        ?.toSet()
        ?: emptySet()) + defaultWeapons

    val equippedWeapon =
      prefs.getString("equipped_weapon", WeaponType.FIST.name)
        ?.let { runCatching { WeaponType.valueOf(it) }.getOrNull() }
        ?.let { if (weapons.contains(it)) it else WeaponType.FIST }
        ?: WeaponType.FIST

    val defaultOutfits = OutfitType.entries.filter { it.defaultUnlocked }.toSet()
    val outfits =
      (prefs.getStringSet("unlocked_outfits", null)
        ?.mapNotNull { runCatching { OutfitType.valueOf(it) }.getOrNull() }
        ?.toSet()
        ?: emptySet()) + defaultOutfits

    val equippedOutfit =
      prefs.getString("equipped_outfit", OutfitType.CASUAL.name)
        ?.let { runCatching { OutfitType.valueOf(it) }.getOrNull() }
        ?: OutfitType.CASUAL

    val equippedCharacter =
      prefs.getString("equipped_character", CharacterHero.HERO_1.name)
        ?.let { runCatching { CharacterHero.valueOf(it) }.getOrNull() }
        ?: CharacterHero.HERO_1
    val useGlbCharacter = prefs.getBoolean("use_glb_character", true)

    val zones =
      prefs.getStringSet("unlocked_zones", null)
        ?.mapNotNull { runCatching { WorldZone.valueOf(it) }.getOrNull() }
        ?.toSet()
        ?: setOf(WorldZone.DHAKA)

    val installedPackIds =
      (prefs.getStringSet("installed_pack_ids", null)?.toSet() ?: emptySet()) +
        BuiltInMapPackCatalog.BASE_PACK_ID

    val ownedProperties = prefs.getStringSet("owned_properties", emptySet()) ?: emptySet()
    val completedMissions = prefs.getStringSet("completed_missions", emptySet()) ?: emptySet()
    val discoveredLandmarks = prefs.getStringSet("discovered_landmarks", emptySet()) ?: emptySet()
    val claimedAchievements = prefs.getStringSet("claimed_achievements", emptySet()) ?: emptySet()
    val clearedGangCamps = prefs.getStringSet("cleared_gang_camps", emptySet()) ?: emptySet()
    val completedRaces = prefs.getStringSet("completed_races", emptySet()) ?: emptySet()
    val stuntJumps = prefs.getInt("stunt_jumps", 0)
    val radioStation =
      prefs.getString("radio_station", RadioStation.OFF.name)
        ?.let { runCatching { RadioStation.valueOf(it) }.getOrNull() }
        ?: RadioStation.OFF
    val graphics =
      prefs.getString("graphics", GraphicsQuality.MEDIUM.name)
        ?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() }
        ?: GraphicsQuality.MEDIUM
    val sound = prefs.getBoolean("sound", true)
    val savedRepo = prefs.getString("github_repo", null).orEmpty().trim()
    val defaultRepo = BuildConfig.DEFAULT_GITHUB_REPO.ifBlank { "reviewtopperjhanik-a11y/Bangla-World-" }
    val repo =
      if (savedRepo.isNotBlank() && savedRepo != "bangla-world/bangla-world-apk") {
        savedRepo
      } else {
        defaultRepo
      }

    return SavedProgress(
      taka = taka,
      coins = coins,
      gems = gems,
      xp = xp,
      level = level,
      vehicleSpeedLevel = speedLevel,
      lastDailyDay = lastDailyDay,
      dailyStreak = dailyStreak,
      crimeCount = crimeCount,
      unlockedVehicles = vehicles,
      unlockedWeapons = weapons,
      equippedWeapon = equippedWeapon,
      unlockedOutfits = outfits,
      equippedOutfit = equippedOutfit,
      equippedCharacter = equippedCharacter,
      useGlbCharacter = useGlbCharacter,
      ownedProperties = ownedProperties,
      unlockedZones = zones,
      installedPackIds = installedPackIds,
      completedMissionIds = completedMissions,
      discoveredLandmarkIds = discoveredLandmarks,
      claimedAchievementIds = claimedAchievements,
      clearedGangCampIds = clearedGangCamps,
      completedRaceIds = completedRaces,
      stuntJumpsCompleted = stuntJumps,
      radioStation = radioStation,
      graphicsQuality = graphics,
      soundEnabled = sound,
      githubRepo = repo,
    )
  }

  fun saveState(state: GameUiState, lastDailyDay: Long) {
    prefs.edit()
      .putInt("taka", state.taka)
      .putInt("coins", state.coins)
      .putInt("gems", state.gems)
      .putInt("xp", state.xp)
      .putInt("level", state.level)
      .putInt("vehicle_speed_level", state.vehicleSpeedLevel)
      .putLong("last_daily_day", lastDailyDay)
      .putInt("daily_streak", state.dailyStreak)
      .putInt("crime_count", state.crimeCount)
      .putStringSet("unlocked_vehicles", state.unlockedVehicles.map { it.name }.toSet())
      .putStringSet("unlocked_weapons", state.unlockedWeapons.map { it.name }.toSet())
      .putString("equipped_weapon", state.equippedWeapon.name)
      .putStringSet("unlocked_outfits", state.unlockedOutfits.map { it.name }.toSet())
      .putString("equipped_outfit", state.equippedOutfit.name)
      .putString("equipped_character", state.equippedCharacter.name)
      .putBoolean("use_glb_character", state.useGlbCharacter)
      .putStringSet("owned_properties", state.ownedProperties)
      .putStringSet("unlocked_zones", state.unlockedZones.map { it.name }.toSet())
      .putStringSet("installed_pack_ids", state.installedPackIds)
      .putStringSet("completed_missions", state.completedMissionIds)
      .putStringSet("discovered_landmarks", state.discoveredLandmarkIds)
      .putStringSet("claimed_achievements", state.claimedAchievementIds)
      .putStringSet("cleared_gang_camps", state.clearedGangCampIds)
      .putStringSet("completed_races", state.completedRaceIds)
      .putInt("stunt_jumps", state.stuntJumpsCompleted)
      .putString("radio_station", state.radioStation.name)
      .putString("graphics", state.graphicsQuality.name)
      .putBoolean("sound", state.soundEnabled)
      .putString("github_repo", state.githubRepo)
      .apply()
  }
}

data class SavedProgress(
  val taka: Int,
  val coins: Int,
  val gems: Int,
  val xp: Int,
  val level: Int,
  val vehicleSpeedLevel: Int,
  val lastDailyDay: Long,
  val dailyStreak: Int,
  val crimeCount: Int,
  val unlockedVehicles: Set<VehicleType>,
  val unlockedWeapons: Set<WeaponType>,
  val equippedWeapon: WeaponType,
  val unlockedOutfits: Set<OutfitType>,
  val equippedOutfit: OutfitType,
  val equippedCharacter: CharacterHero,
  val useGlbCharacter: Boolean,
  val ownedProperties: Set<String>,
  val unlockedZones: Set<WorldZone>,
  val installedPackIds: Set<String>,
  val completedMissionIds: Set<String>,
  val discoveredLandmarkIds: Set<String>,
  val claimedAchievementIds: Set<String>,
  val clearedGangCampIds: Set<String>,
  val completedRaceIds: Set<String>,
  val stuntJumpsCompleted: Int,
  val radioStation: RadioStation,
  val graphicsQuality: GraphicsQuality,
  val soundEnabled: Boolean,
  val githubRepo: String,
)
