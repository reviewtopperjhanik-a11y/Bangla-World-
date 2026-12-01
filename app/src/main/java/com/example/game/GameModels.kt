package com.example.game

import com.example.BuildConfig

data class RoadSegment(
  val cx: Float,
  val cz: Float,
  val len: Float,
  val width: Float,
  val alongZ: Boolean,
) {
  val minX: Float get() = if (alongZ) cx - width * 0.5f else cx - len * 0.5f
  val maxX: Float get() = if (alongZ) cx + width * 0.5f else cx + len * 0.5f
  val minZ: Float get() = if (alongZ) cz - len * 0.5f else cz - width * 0.5f
  val maxZ: Float get() = if (alongZ) cz + len * 0.5f else cz + width * 0.5f
}

enum class VehicleType(
  val titleBn: String,
  val subtitleBn: String,
  val maxSpeed: Float,
  val priceTaka: Int,
  val priceGems: Int = 0,
  val usesFuel: Boolean,
  val boardingRadius: Float = 5.8f,
  val collisionRadius: Float = 1.2f,
  val isWatercraft: Boolean = false,
  val isAircraft: Boolean = false,
  val isTank: Boolean = false,
  val defaultUnlocked: Boolean = false,
) {
  BICYCLE("সাইকেল", "সরু গলি ও ডেলিভারির জন্য সেরা", 10.5f, 0, 0, false, boardingRadius = 5.5f, collisionRadius = 0.75f, defaultUnlocked = true),
  RICKSHAW("রিকশা", "টুং-টাং বেল ও যাত্রী বহনের জন্য", 9.0f, 0, 0, false, boardingRadius = 5.8f, collisionRadius = 1.05f, defaultUnlocked = true),
  MOTORBIKE("স্পোর্টস বাইক (R15)", "হাই-স্পিড ও হুইলি স্টান্টের জন্য সেরা", 30.0f, 1200, 0, true, boardingRadius = 5.6f, collisionRadius = 0.85f),
  CNG("সিএনজি অটো", "সবুজ রঙের দ্রুতগতির ঢাকা অটো", 17.5f, 600, 0, true, boardingRadius = 6.0f, collisionRadius = 1.25f),
  CAR("প্রাইভেট কার", "মসৃণ ও দ্রুত হাইওয়ে ড্রাইভিং", 24.0f, 1500, 0, true, boardingRadius = 6.2f, collisionRadius = 1.65f),
  BUS("সিটি বাস", "ঢাকার লাল-সবুজ যাত্রীবাহী বাস", 17.0f, 2200, 0, true, boardingRadius = 8.5f, collisionRadius = 2.35f),
  BOAT("স্পিডবোট", "বুড়িগঙ্গা, পদ্মা ও সমুদ্রের জন্য", 20.0f, 2000, 0, true, boardingRadius = 9.5f, collisionRadius = 1.75f, isWatercraft = true),
  TANK("আর্মি ট্যাংক", "ভারী ১২০মিমি কামান ও শক্তিশালী বর্ম", 15.0f, 9500, 45, true, boardingRadius = 7.8f, collisionRadius = 2.55f, isTank = true),
  HELICOPTER("হেলিকপ্টার", "পাহাড় ও শহরের ওপর দিয়ে উড়ুন", 28.0f, 4500, 20, true, boardingRadius = 9.5f, collisionRadius = 1.9f, isAircraft = true),
  PLANE("ছোট প্লেন", "রানওয়ে থেকে আকাশপথে ভ্রমণ", 38.0f, 6500, 35, true, boardingRadius = 10.5f, collisionRadius = 2.2f, isAircraft = true),
}

enum class WeaponType(
  val titleBn: String,
  val shortLabelBn: String,
  val subtitleBn: String,
  val damage: Int,
  val fireCooldownSec: Float,
  val range: Float,
  val priceTaka: Int,
  val projectileSpeed: Float,
  val spreadCount: Int = 1,
  val explosiveRadius: Float = 0f,
  val magSize: Int = 0,
  val reserveMax: Int = 0,
  val reloadSec: Float = 1.2f,
  val defaultUnlocked: Boolean = false,
) {
  FIST("খালি হাত", "ঘুষি", "কাছ থেকে দ্রুত আঘাত", 30, 0.42f, 3.4f, 0, 0f, defaultUnlocked = true),
  PISTOL("৯এমএম পিস্তল", "পিস্তল", "হালকা ও দ্রুতগতির হ্যান্ডগান", 45, 0.34f, 46f, 700, 68f, magSize = 12, reserveMax = 84, reloadSec = 1.15f),
  SHOTGUN("শটগান", "শটগান", "কাছ থেকে ৫টি বুলেটের ভয়ংকর ফায়ার", 30, 0.72f, 30f, 1600, 60f, spreadCount = 5, magSize = 6, reserveMax = 36, reloadSec = 1.55f),
  ASSAULT_RIFLE("AK রাইফেল", "রাইফেল", "অটোমেটিক দ্রুতগতির গুলি বর্ষণ", 34, 0.14f, 64f, 3000, 84f, magSize = 30, reserveMax = 150, reloadSec = 1.45f),
  SNIPER("স্নাইপার রাইফেল", "স্নাইপার", "জুম স্কোপ ও দূরপাল্লার ভয়ংকর ড্যামেজ", 145, 1.05f, 118f, 4400, 128f, magSize = 5, reserveMax = 30, reloadSec = 1.65f),
  GRENADE("হ্যান্ড গ্রেনেড", "গ্রেনেড", "বিস্ফোরক ছোড়ার বোমা — গাড়ি ও গ্যাং উড়িয়ে দেয়", 170, 1.0f, 42f, 2400, 24f, explosiveRadius = 8.4f, magSize = 3, reserveMax = 15, reloadSec = 1.15f),
  RPG("রকেট লঞ্চার", "রকেট", "পুলিশের গাড়ি ও ট্যাংক বিস্ফোরণে সেরা", 140, 1.35f, 76f, 5800, 48f, explosiveRadius = 7.5f, magSize = 2, reserveMax = 10, reloadSec = 1.85f),
}

enum class OutfitType(
  val titleBn: String,
  val subtitleBn: String,
  val priceTaka: Int,
  val shirtHex: Long,
  val pantsHex: Long,
  val accentHex: Long,
  val hasHelmet: Boolean = false,
  val defaultUnlocked: Boolean = false,
) {
  CASUAL("ক্যাজুয়াল টি-শার্ট", "সবুজ টি-শার্ট ও জিন্স", 0, 0xFF008751, 0xFF1F3A5F, 0xFFEAEAEA, defaultUnlocked = true),
  DESHI_PANJABI("দেশি পাঞ্জাবি ও গামছা", "ক্রিম পাঞ্জাবি ও কাঁধে লাল গামছা", 400, 0xFFF4EDE0, 0xFFEDE8DF, 0xFFD92B3A),
  LUNGI_CLASSIC("লুঙ্গি ও পোলো", "সাদা শার্ট ও নীল-সবুজ লুঙ্গি", 300, 0xFFF5F5F5, 0xFF1B6B7A, 0xFF124652),
  DELIVERY_RIDER("রাইডার ও পাইলট", "রাইডিং জ্যাকেট ও সেফটি হেলমেট", 800, 0xFFD92B3A, 0xFF212429, 0xFFF4B400, hasHelmet = true),
}

enum class CharacterHero(
  val titleBn: String,
  val subtitleBn: String,
  val assetPath: String,
) {
  HERO_1("ক্যারেক্টার ১", "আপনার আপলোড করা ৩ডি হিরো ১", "characters/model_1.glb"),
  HERO_2("ক্যারেক্টার ২", "আপনার আপলোড করা ৩ডি হিরো ২", "characters/model_2.glb"),
  HERO_3("ক্যারেক্টার ৩", "আপনার আপলোড করা ৩ডি হিরো ৩", "characters/model_3.glb"),
}

enum class CameraShowcaseMode {
  INTRO_FLYOVER,
  LOBBY_ORBIT,
  GAMEPLAY,
}

enum class WorldZone(
  val titleBn: String,
  val subtitleBn: String,
  val unlockTaka: Int,
  val requiredMissions: Int,
  val spawnX: Float,
  val spawnZ: Float,
  val accentHex: Long,
) {
  DHAKA("ঢাকা মহানগরী", "সংসদ ভবন, আহসান মঞ্জিল, লালবাগ, মেট্রো ও বিমানবন্দর", 0, 0, 0f, 16f, 0xFF008751),
  NORTH_BENGAL("উত্তরবঙ্গ ও ময়মনসিংহ", "শশী লজ, পুঠিয়া রাজবাড়ি, মহাস্থানগড় ও তাজহাট রাজবাড়ি", 900, 1, -460f, -20f, 0xFFE65100),
  SYLHET("সিলেট ও চা বাগান", "কীন ব্রিজ, সুরমা নদী, মালনীছড়া চা বাগান ও জাফলং", 1300, 2, 440f, -110f, 0xFF558B2F),
  PADMA_SUNDARBANS("পদ্মা, খুলনা, বরিশাল ও সুন্দরবন", "বিশাল পদ্মা সেতু, ষাট গম্বুজ, কুয়াকাটা ও ম্যানগ্রোভ", 1700, 2, 0f, 260f, 0xFF1B8A8F),
  BANDARBAN_SYLHET("কুমিল্লা, চট্টগ্রাম ও বান্দরবান", "ময়নামতি, কর্ণফুলী বন্দর শহর ও বান্দরবান নীলগিরি পাহাড়", 2200, 3, 460f, 310f, 0xFF2E7D32),
  COXS_BAZAR("কক্সবাজার ও সেন্টমার্টিন", "মেরিন ড্রাইভ, দীর্ঘ সমুদ্র সৈকত ও প্রবাল দ্বীপ", 3000, 4, 580f, 820f, 0xFFF4B400),
}

data class PropertyDefinition(
  val id: String,
  val nameBn: String,
  val locationBn: String,
  val priceTaka: Int,
  val priceGems: Int,
  val rentPerTickTaka: Int,
  val x: Float,
  val z: Float,
  val zone: WorldZone,
  val colorHex: Long,
)

data class AchievementDefinition(
  val id: String,
  val titleBn: String,
  val descriptionBn: String,
  val rewardGems: Int,
  val rewardCoins: Int,
)

data class LandmarkInfo(
  val id: String,
  val nameBn: String,
  val zone: WorldZone,
  val x: Float,
  val z: Float,
  val radius: Float = 32f,
  val colorHex: Long,
  val customPackId: String? = null,
)

data class RepairGarageInfo(
  val id: String,
  val nameBn: String,
  val x: Float,
  val z: Float,
  val zone: WorldZone,
)

data class HeistSpotInfo(
  val id: String,
  val nameBn: String,
  val x: Float,
  val z: Float,
  val rewardTaka: Int,
  val wantedStars: Int,
  val zone: WorldZone,
)

data class MissionDefinition(
  val id: String,
  val titleBn: String,
  val descriptionBn: String,
  val requiredVehicle: VehicleType?,
  val pickupX: Float,
  val pickupZ: Float,
  val dropX: Float,
  val dropZ: Float,
  val rewardTaka: Int,
  val rewardCoins: Int = 25,
  val rewardGems: Int = 2,
  val timeLimitSec: Int,
  val forceRain: Boolean = false,
  val startsWantedStars: Int = 0,
  val zone: WorldZone = WorldZone.DHAKA,
  val customPackId: String? = null,
)

enum class GraphicsQuality(val labelBn: String) {
  LOW("লো (হালকা)"),
  MEDIUM("মিডিয়াম"),
  HIGH("হাই (বিস্তারিত)"),
}

enum class WeatherMode(val labelBn: String) {
  CLEAR("পরিষ্কার আকাশ"),
  RAIN("বর্ষার বৃষ্টি"),
}

enum class RadioStation(val titleBn: String, val freqLabel: String) {
  OFF("রেডিও বন্ধ", "OFF"),
  DHAKA_BEATS("ঢাকা বিটস", "98.4 FM"),
  FOLK_FUSION("ফোক ফিউশন", "102.0 FM"),
  ACTION_SYNTH("অ্যাকশন থিম", "106.6 FM"),
}

data class PhoneContact(
  val id: String,
  val nameBn: String,
  val roleBn: String,
  val callGreetingBn: String,
  val storyMissionId: String,
  val accentHex: Long,
)

data class GangCampInfo(
  val id: String,
  val nameBn: String,
  val bossNameBn: String,
  val x: Float,
  val z: Float,
  val guardCount: Int,
  val rewardTaka: Int,
  val rewardGems: Int,
  val zone: WorldZone = WorldZone.DHAKA,
)

data class StuntRampInfo(
  val id: String,
  val nameBn: String,
  val x: Float,
  val z: Float,
  val yawRad: Float,
  val zone: WorldZone = WorldZone.DHAKA,
)

data class RaceCheckpoint(
  val x: Float,
  val y: Float,
  val z: Float,
)

data class RaceChallengeDefinition(
  val id: String,
  val titleBn: String,
  val subtitleBn: String,
  val isAerialRings: Boolean,
  val requiredVehicle: VehicleType?,
  val checkpoints: List<RaceCheckpoint>,
  val timeLimitSec: Int,
  val rewardTaka: Int,
  val rewardGems: Int,
  val zone: WorldZone = WorldZone.DHAKA,
)

enum class HudModal {
  NONE,
  MISSIONS,
  GARAGE,
  ARMORY,
  MAP_ZONES,
  REWARDS_PROFILE,
  SETTINGS_UPDATER,
  PHONE,
}

data class UpdateCheckState(
  val isChecking: Boolean = false,
  val currentVersion: String = BuildConfig.VERSION_NAME,
  val latestVersion: String? = null,
  val hasUpdate: Boolean = false,
  val hasDirectApk: Boolean = false,
  val apkSizeLabel: String = "",
  val releaseNotes: String = "",
  val downloadUrl: String = "",
  val releasePageUrl: String = "",
  val statusMessage: String = "গিটহাব রিলিজ থেকে নতুন আপডেট চেক করতে বাটনে চাপুন।",
)

data class GameUiState(
  val showIntroOverlay: Boolean = true,
  val showWelcomeOverlay: Boolean = true,
  val taka: Int = 500,
  val coins: Int = 50,
  val gems: Int = 10,
  val xp: Int = 0,
  val level: Int = 1,
  val vehicleSpeedLevel: Int = 1,
  val dailyClaimAvailable: Boolean = true,
  val dailyStreak: Int = 0,
  val health: Float = 100f,
  val maxHealth: Float = 100f,
  val stamina: Float = 100f,
  val fuel: Float = 100f,
  val nitroBoostActive: Boolean = false,
  val sprintMode: Boolean = false,
  val timeOfDayHours: Float = 9.5f,
  val autoDayNight: Boolean = true,
  val weather: WeatherMode = WeatherMode.CLEAR,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
  val soundEnabled: Boolean = true,
  val playerX: Float = 0f,
  val playerY: Float = 0f,
  val playerZ: Float = 16f,
  val playerYawRad: Float = 3.14f,
  val currentSpeedKmh: Int = 0,
  val currentZone: WorldZone = WorldZone.DHAKA,
  val nearestLandmarkName: String? = null,
  val currentVehicle: VehicleType? = null,
  val nearbyVehicle: VehicleType? = null,
  val nearTongStall: Boolean = false,
  val nearFuelPump: Boolean = false,
  val ridingMetro: Boolean = false,
  val nearMetroStation: Boolean = false,
  val gpsWaypointX: Float? = null,
  val gpsWaypointZ: Float? = null,
  val gpsWaypointLabel: String? = null,
  val wantedStars: Int = 0,
  val wantedCooldownSec: Int = 0,
  val crimeCount: Int = 0,
  val policePositions: List<Pair<Float, Float>> = emptyList(),
  val isAiming: Boolean = false,
  val hasTargetLock: Boolean = false,
  val lockedTargetLabel: String? = null,
  val currentAmmoInMag: Int = 0,
  val currentAmmoReserve: Int = 0,
  val reloadProgress: Float = 0f,
  val hitMarkerTicks: Int = 0,
  val vehicleHp: Float = 0f,
  val vehicleMaxHp: Float = 0f,
  val nearRepairGarage: Boolean = false,
  val nearHeistSpotId: String? = null,
  val nearHeistSpotName: String? = null,
  val heistProgress: Float = 0f,
  val heistCooldownSec: Int = 0,
  val isWasted: Boolean = false,
  val lastWastedPenaltyTaka: Int = 0,
  val unlockedVehicles: Set<VehicleType> = setOf(VehicleType.BICYCLE, VehicleType.RICKSHAW),
  val unlockedWeapons: Set<WeaponType> = setOf(WeaponType.FIST),
  val equippedWeapon: WeaponType = WeaponType.FIST,
  val unlockedOutfits: Set<OutfitType> = setOf(OutfitType.CASUAL),
  val equippedOutfit: OutfitType = OutfitType.CASUAL,
  val equippedCharacter: CharacterHero = CharacterHero.HERO_1,
  val useGlbCharacter: Boolean = true,
  val radioStation: RadioStation = RadioStation.OFF,
  val activeCallContact: PhoneContact? = null,
  val clearedGangCampIds: Set<String> = emptySet(),
  val activeBossName: String? = null,
  val activeBossHp: Float = 0f,
  val activeBossMaxHp: Float = 0f,
  val activeRace: RaceChallengeDefinition? = null,
  val raceCheckpointIndex: Int = 0,
  val raceTimeLeftSec: Int = 0,
  val completedRaceIds: Set<String> = emptySet(),
  val rideShareActive: Boolean = false,
  val rideSharePickedUp: Boolean = false,
  val rideShareFareTaka: Int = 0,
  val rideShareTargetLabel: String? = null,
  val stuntJumpsCompleted: Int = 0,
  val ownedProperties: Set<String> = emptySet(),
  val unlockedZones: Set<WorldZone> = setOf(WorldZone.DHAKA),
  val installedPackIds: Set<String> = setOf(BuiltInMapPackCatalog.BASE_PACK_ID),
  val mapPacks: List<MapPackUiItem> = emptyList(),
  val isRefreshingManifest: Boolean = false,
  val manifestStatusMessage: String = "GitHub থেকে নতুন শহর ও ম্যাপ প্যাক ডাউনলোড করুন।",
  val downloadedStorageLabel: String = "বেস",
  val customPacks: List<CustomCityPackData> = emptyList(),
  val customLandmarks: List<LandmarkInfo> = emptyList(),
  val customMissions: List<MissionDefinition> = emptyList(),
  val completedMissionIds: Set<String> = emptySet(),
  val discoveredLandmarkIds: Set<String> = emptySet(),
  val claimedAchievementIds: Set<String> = emptySet(),
  val activeMission: MissionDefinition? = null,
  val missionPickedUp: Boolean = false,
  val missionTimeLeftSec: Int = 0,
  val activeModal: HudModal = HudModal.NONE,
  val toastMessage: String? = null,
  val githubRepo: String = BuildConfig.DEFAULT_GITHUB_REPO,
  val updateState: UpdateCheckState = UpdateCheckState(),
) {
  val installedZones: Set<WorldZone>
    get() = buildSet {
      add(WorldZone.DHAKA)
      for (zone in WorldZone.entries) {
        if (installedPackIds.contains(BuiltInMapPackCatalog.packIdForZone(zone))) {
          add(zone)
        }
      }
    }

  val allLandmarks: List<LandmarkInfo>
    get() = BanglaWorldCatalog.landmarks + customLandmarks

  val allMissions: List<MissionDefinition>
    get() = BanglaWorldCatalog.missions + customMissions

  val playerRankTitleBn: String
    get() = when {
      level >= 10 -> "বাংলা ওয়ার্ল্ড কিংবদন্তি"
      level >= 6 -> "মহা-শহর টাইকুন"
      level >= 4 -> "দক্ষ এক্সপ্লোরার"
      level >= 2 -> "ঢাকার রাইডার"
      else -> "নতুন অভিযাত্রী"
    }

  val totalPassiveRentPerTick: Int
    get() = BanglaWorldCatalog.properties
      .filter { ownedProperties.contains(it.id) }
      .sumOf { it.rentPerTickTaka }
}

object BanglaWorldCatalog {
  const val WORLD_MIN_X = -680f
  const val WORLD_MAX_X = 900f
  const val WORLD_MIN_Z = -740f
  const val WORLD_MAX_Z = 1200f

  val roadNetwork = listOf(
    // Dhaka North-South Central Spine (North of Sangsad & South of Sangsad -> Buriganga)
    RoadSegment(0f, -422.5f, 555f, 11f, alongZ = true),   // x=0, z=-700..-145 (Rangpur/Mymensingh -> Dhaka North)
    RoadSegment(0f, 92.5f, 225f, 11f, alongZ = true),     // x=0, z=-20..205 (Manik Mia -> Buriganga)
    RoadSegment(-76f, -70f, 170f, 9f, alongZ = true),     // x=-76, z=-155..15 (West Sangsad Bypass)
    // Uttara - Airport - Banani - Badda Blvd (expanded West->East across Dhaka)
    RoadSegment(-45f, -150f, 660f, 9.5f, alongZ = false), // z=-150, x=-375..285
    // Grand East-West Highway (split cleanly by zone so Dhaka base doesn't float into uninstalled divisions)
    RoadSegment(-158f, -20f, 444f, 10f, alongZ = false),  // z=-20, x=-380..64 (Dhaka West -> Hatirjheel)
    RoadSegment(-420f, -20f, 80f, 10f, alongZ = false),   // z=-20, x=-460..-380 (North Bengal Rajshahi link)
    RoadSegment(244f, -20f, 96f, 10f, alongZ = false),    // z=-20, x=196..292 (Hatirjheel -> East Dhaka)
    RoadSegment(368f, -20f, 152f, 10f, alongZ = false),   // z=-20, x=292..444 (Sylhet Connector)
    // Hatirjheel South Connector -> Rampura/Khilgaon
    RoadSegment(32f, 20f, 68f, 9f, alongZ = false),       // z=20, x=-2..66
    RoadSegment(239f, 20f, 86f, 9f, alongZ = false),      // z=20, x=196..282
    // Dhaka Inner Avenues & Sadarghat / Chattogram Highways
    RoadSegment(-38f, 85f, 660f, 9.5f, alongZ = false),   // z=85, x=-368..292 (Bosila-Lalbagh-DU-Khilgaon)
    RoadSegment(378.5f, 85f, 173f, 9.5f, alongZ = false), // z=85, x=292..465 (Cumilla-Chattogram Hwy)
    RoadSegment(-147.5f, 148f, 435f, 9f, alongZ = false), // z=148, x=-365..70 (Hazaribagh-Sadarghat Blvd)
    RoadSegment(-145f, -25f, 360f, 9f, alongZ = true),    // x=-145, z=-205..155 (Mirpur-Lalbagh West Ave)
    RoadSegment(215f, -15f, 350f, 9f, alongZ = true),     // x=215, z=-190..160 (Gulshan-Motijheel East Ave)

    // === NEW EXPANDED DHAKA OUTER RING & DISTRICT AVENUES ===
    RoadSegment(-245f, 23.5f, 357f, 9f, alongZ = true),   // x=-245, z=-155..202 (Mohammadpur-Hazaribagh Spine)
    RoadSegment(-325f, -21.5f, 447f, 9f, alongZ = true),  // x=-325, z=-245..202 (Gabtoli-Bosila Outer West Ave)
    RoadSegment(272f, -21.5f, 447f, 9f, alongZ = true),   // x=272, z=-245..202 (Badda-Jatrabari Outer East Ave)
    RoadSegment(65f, -238f, 420f, 9f, alongZ = false),    // z=-238, x=-145..275 (Uttara Diabari-Bashundhara North)
    RoadSegment(-305f, -238f, 110f, 8.5f, alongZ = false),// z=-238, x=-360..-250 (Turag West Connector)
    RoadSegment(166.5f, -106f, 217f, 8.5f, alongZ = false),// z=-106, x=58..275 (Banani-Gulshan-Badda Link)
    RoadSegment(209.5f, 178f, 131f, 8.5f, alongZ = false),// z=178, x=144..275 (Jatrabari-Gulistan South)
    RoadSegment(213.5f, 134f, 123f, 8f, alongZ = false),  // z=134, x=152..275 (Motijheel South-Khilgaon)
    RoadSegment(-241f, 200f, 238f, 6.5f, alongZ = false), // z=200, x=-360..-122 (Buriganga West Embankment)
    RoadSegment(126.5f, 200f, 297f, 6.5f, alongZ = false),// z=200, x=-22..275 (Buriganga East Embankment)

    // === DENSE DHAKA ALLEYS & BY-LANES ("ঢাকার অলিগলি") ===
    // Farmgate, Green Road & Karwan Bazar Alleys
    RoadSegment(36f, 32.5f, 105f, 5.6f, alongZ = true),   // x=36, z=-20..85
    RoadSegment(46f, 32.5f, 105f, 5.6f, alongZ = true),   // x=46, z=-20..85
    RoadSegment(28f, 58f, 56f, 5.4f, alongZ = false),     // z=58, x=0..56
    RoadSegment(49f, -68f, 30f, 5.4f, alongZ = false),    // z=-68, x=34..64
    // Dhanmondi, Kalabagan & Lalmatia Numbered Lanes
    RoadSegment(-126f, -85f, 126f, 5.8f, alongZ = true),  // x=-126, z=-148..-22
    RoadSegment(-94f, -85f, 126f, 5.8f, alongZ = true),   // x=-94, z=-148..-22
    RoadSegment(-110f, -68f, 68f, 5.4f, alongZ = false),  // z=-68, x=-144..-76
    RoadSegment(-110f, -112f, 68f, 5.4f, alongZ = false), // z=-112, x=-144..-76
    RoadSegment(-110f, -4f, 68f, 5.4f, alongZ = false),   // z=-4, x=-144..-76
    // Old Dhaka Maze: Chawkbazar, Islampur, Wari & Nawabpur
    RoadSegment(-128f, 141.5f, 113f, 5.5f, alongZ = true),// x=-128, z=85..198
    RoadSegment(-96f, 173f, 50f, 5.4f, alongZ = true),    // x=-96, z=148..198
    RoadSegment(-54f, 116.5f, 63f, 5.4f, alongZ = true),  // x=-54, z=85..148
    RoadSegment(-32f, 124.5f, 79f, 5.5f, alongZ = true),  // x=-32, z=85..164
    RoadSegment(-14f, 141.5f, 113f, 5.2f, alongZ = true), // x=-14, z=85..198
    RoadSegment(-84f, 97f, 120f, 5.4f, alongZ = false),   // z=97, x=-144..-24
    RoadSegment(-84f, 132f, 120f, 5.4f, alongZ = false),  // z=132, x=-144..-24
    RoadSegment(-116f, 172f, 56f, 5.4f, alongZ = false),  // z=172, x=-144..-88
    RoadSegment(28f, 141.5f, 113f, 5.6f, alongZ = true),  // x=28, z=85..198
    RoadSegment(58f, 141.5f, 113f, 5.6f, alongZ = true),  // x=58, z=85..198
    RoadSegment(92f, 141.5f, 113f, 5.6f, alongZ = true),  // x=92, z=85..198
    RoadSegment(152f, 141.5f, 113f, 5.8f, alongZ = true), // x=152, z=85..198
    RoadSegment(50f, 134f, 100f, 5.4f, alongZ = false),   // z=134, x=0..100
    RoadSegment(49f, 168f, 98f, 5.4f, alongZ = false),    // z=168, x=0..98
    // Mirpur, Mohammadpur, Hazaribagh & Gabtoli Lanes
    RoadSegment(-195f, -67f, 162f, 6.2f, alongZ = true),  // x=-195, z=-148..14
    RoadSegment(-195f, 131f, 134f, 6.2f, alongZ = true),  // x=-195, z=64..198
    RoadSegment(-285f, -20f, 436f, 6.4f, alongZ = true),  // x=-285, z=-238..198
    RoadSegment(-362f, -20f, 436f, 6.5f, alongZ = true),  // x=-362, z=-238..198
    RoadSegment(-253.5f, -105f, 217f, 5.8f, alongZ = false),// z=-105, x=-362..-145
    RoadSegment(-253.5f, -62f, 217f, 5.8f, alongZ = false), // z=-62, x=-362..-145
    RoadSegment(-303.5f, 26f, 117f, 5.8f, alongZ = false),  // z=26, x=-362..-245
    RoadSegment(-303.5f, 54f, 117f, 5.8f, alongZ = false),  // z=54, x=-362..-245
    RoadSegment(-253.5f, 116f, 217f, 5.8f, alongZ = false), // z=116, x=-362..-145
    RoadSegment(-253.5f, 174f, 217f, 5.8f, alongZ = false), // z=174, x=-362..-145
    // Uttara Sectors, Banani, Badda, Khilgaon & Jatrabari Lanes
    RoadSegment(45f, -209f, 118f, 6.0f, alongZ = true),   // x=45, z=-268..-150
    RoadSegment(95f, -187f, 162f, 6.0f, alongZ = true),   // x=95, z=-268..-106
    RoadSegment(135f, -187f, 162f, 6.0f, alongZ = true),  // x=135, z=-268..-106
    RoadSegment(175f, -200f, 136f, 6.0f, alongZ = true),  // x=175, z=-268..-132
    RoadSegment(244f, -35f, 466f, 6.2f, alongZ = true),   // x=244, z=-268..198
    RoadSegment(63.5f, -205f, 417f, 5.8f, alongZ = false),// z=-205, x=-145..272
    RoadSegment(63.5f, -165f, 417f, 5.8f, alongZ = false),// z=-165, x=-145..272
    RoadSegment(233.5f, -68f, 77f, 5.6f, alongZ = false), // z=-68, x=195..272
    RoadSegment(243.5f, -46f, 57f, 5.6f, alongZ = false), // z=-46, x=215..272
    RoadSegment(243.5f, 54f, 57f, 5.6f, alongZ = false),  // z=54, x=215..272
    RoadSegment(243.5f, 112f, 57f, 5.6f, alongZ = false), // z=112, x=215..272
    RoadSegment(212f, 158f, 120f, 5.6f, alongZ = false),  // z=158, x=152..272

    // Mymensingh Spur
    RoadSegment(-26f, -370f, 56f, 8.5f, alongZ = false),  // z=-370, x=-54..2
    // North Bengal Loop (Rajshahi -> Bogura -> Rangpur)
    RoadSegment(-460f, -170f, 310f, 9.5f, alongZ = true), // x=-460, z=-325..-15
    RoadSegment(-310f, -320f, 310f, 9.5f, alongZ = false),// z=-320, x=-465..-155
    RoadSegment(-160f, -450f, 270f, 9.5f, alongZ = true), // x=-160, z=-585..-315
    RoadSegment(-80f, -575f, 170f, 9.5f, alongZ = false), // z=-575, x=-165..5
    // Sylhet Division Roads
    RoadSegment(440f, -115f, 195f, 9.5f, alongZ = true),  // x=440, z=-212..-18 (Keane Bridge North/South)
    RoadSegment(510f, -210f, 150f, 8.5f, alongZ = false), // z=-210, x=435..585 (Tea Gardens Road)
    RoadSegment(580f, -295f, 175f, 8.5f, alongZ = true),  // x=580, z=-382..-207 (Jaflong Road)
    // Buriganga -> Mawa -> Padma Bridge -> South Division Highways
    RoadSegment(0f, 262.5f, 27f, 11.5f, alongZ = true),   // z=249..276
    RoadSegment(0f, 770f, 112f, 11f, alongZ = true),      // z=714..826
    RoadSegment(-120f, 820f, 480f, 10f, alongZ = false),  // z=820, x=-360..120 (Bagerhat-Khulna-Barishal Hwy)
    RoadSegment(-290f, 925f, 215f, 8.5f, alongZ = true),  // x=-290, z=818..1032 (Sundarbans Road)
    RoadSegment(100f, 935f, 235f, 9f, alongZ = true),     // x=100, z=818..1052 (Barishal-Kuakata Road)
    // Cumilla, Chattogram, Bandarban & Cox's Bazar Marine Drive
    RoadSegment(310f, 135f, 105f, 8.5f, alongZ = true),   // x=310, z=82..187 (Cumilla Spur)
    RoadSegment(460f, 235f, 305f, 10f, alongZ = true),    // x=460, z=82..387 (Ctg North of Karnaphuli)
    RoadSegment(460f, 572.5f, 260f, 10f, alongZ = true),  // x=460, z=442..702 (Ctg South -> Cox's Junction)
    RoadSegment(520f, 700f, 130f, 9.5f, alongZ = false),  // z=700, x=455..585 (Cox's Bazar Connector)
    RoadSegment(580f, 870f, 345f, 9.5f, alongZ = true),   // x=580, z=697..1042 (Marine Drive)
  )

  // Elevated / sloped bridge segments included on the map
  val bridgeSpans = listOf(
    RoadSegment(0f, 227f, 46f, 11f, alongZ = true),       // Buriganga Bridge (z=204..250)
    RoadSegment(0f, 495f, 440f, 13f, alongZ = true),      // Padma Bridge (z=275..715)
    RoadSegment(130f, -20f, 140f, 6.5f, alongZ = false),  // Hatirjheel Bridge 1 (x=60..200)
    RoadSegment(130f, 20f, 140f, 6.5f, alongZ = false),   // Hatirjheel Bridge 2 (x=60..200)
    RoadSegment(440f, -68f, 44f, 11f, alongZ = true),     // Sylhet Keane Bridge (z=-90..-46)
    RoadSegment(460f, 415f, 62f, 11.5f, alongZ = true),   // Karnaphuli Bridge (z=384..446)
    RoadSegment(580f, 350f, 235f, 7.5f, alongZ = false),  // Bandarban Hill Highway (x=462..698)
  )

  val repairGarages = listOf(
    RepairGarageInfo("rep_farmgate", "মা-বাবার দোয়া মটরস (ফার্মগেট)", 20f, 10f, WorldZone.DHAKA),
    RepairGarageInfo("rep_gulshan", "ঢাকা অটো রিপেয়ার গ্যারেজ", 198f, -42f, WorldZone.DHAKA),
    RepairGarageInfo("rep_old_dhaka", "ভাই ভাই ইঞ্জিনিয়ারিং (পুরান ঢাকা)", -114f, 158f, WorldZone.DHAKA),
    RepairGarageInfo("rep_gabtoli", "গাবতলী ট্রাক ও গাড়ি সার্ভিস", -306f, -124f, WorldZone.DHAKA),
    RepairGarageInfo("rep_jatrabari", "যাত্রাবাড়ী মটর ওয়ার্কশপ", 258f, 166f, WorldZone.DHAKA),
    RepairGarageInfo("rep_rajshahi", "রাজশাহী অটো সার্ভিস", -442f, -105f, WorldZone.NORTH_BENGAL),
    RepairGarageInfo("rep_sylhet", "সুরমা অটো ওয়ার্কশপ", 422f, -162f, WorldZone.SYLHET),
    RepairGarageInfo("rep_khulna", "খুলনা গ্যারেজ", -142f, 804f, WorldZone.PADMA_SUNDARBANS),
    RepairGarageInfo("rep_ctg", "চট্টগ্রাম পোর্ট ওয়ার্কশপ", 442f, 240f, WorldZone.BANDARBAN_SYLHET),
    RepairGarageInfo("rep_coxs", "মেরিন ড্রাইভ সার্ভিস", 564f, 855f, WorldZone.COXS_BAZAR),
  )

  val heistSpots = listOf(
    HeistSpotInfo("heist_motijheel", "মতিঝিল কমার্শিয়াল ব্যাংক ভল্ট", 156f, 62f, rewardTaka = 2200, wantedStars = 3, zone = WorldZone.DHAKA),
    HeistSpotInfo("heist_newmarket", "নিউমার্কেট স্বর্ণের দোকান", -82f, 125f, rewardTaka = 1400, wantedStars = 2, zone = WorldZone.DHAKA),
    HeistSpotInfo("heist_gulshan", "গুলশান জুয়েলারি ভল্ট", 145f, -78f, rewardTaka = 1850, wantedStars = 2, zone = WorldZone.DHAKA),
    HeistSpotInfo("heist_uttara", "উত্তরা সেক্টর ব্যাংক ভল্ট", 68f, -224f, rewardTaka = 1750, wantedStars = 2, zone = WorldZone.DHAKA),
    HeistSpotInfo("heist_chawk", "চকবাজার স্বর্ণ ট্রেজারি", -80f, 162f, rewardTaka = 1550, wantedStars = 2, zone = WorldZone.DHAKA),
    HeistSpotInfo("heist_rajshahi", "রাজশাহী সিল্ক ও ট্রেজারি", -442f, 24f, rewardTaka = 1500, wantedStars = 2, zone = WorldZone.NORTH_BENGAL),
    HeistSpotInfo("heist_sylhet", "সিলেট চা এক্সপোর্ট অফিস", 464f, -116f, rewardTaka = 1650, wantedStars = 2, zone = WorldZone.SYLHET),
    HeistSpotInfo("heist_ctg", "চট্টগ্রাম বন্দর কাস্টমস ভল্ট", 428f, 326f, rewardTaka = 2500, wantedStars = 3, zone = WorldZone.BANDARBAN_SYLHET),
  )

  val properties = listOf(
    PropertyDefinition(
      id = "prop_mirpur",
      nameBn = "মিরপুর অ্যাপার্টমেন্ট",
      locationBn = "মিরপুর ১০, ঢাকা",
      priceTaka = 1200,
      priceGems = 0,
      rentPerTickTaka = 45,
      x = -112f,
      z = -95f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFFE8DFCA,
    ),
    PropertyDefinition(
      id = "prop_dhanmondi",
      nameBn = "ধানমন্ডি লেকভিউ ফ্ল্যাট",
      locationBn = "সংসদ ভবন সংলগ্ন, ঢাকা",
      priceTaka = 2600,
      priceGems = 0,
      rentPerTickTaka = 100,
      x = -105f,
      z = -46f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFF80CBC4,
    ),
    PropertyDefinition(
      id = "prop_mohammadpur",
      nameBn = "মোহাম্মদপুর টাউন হাউস",
      locationBn = "তাজমহল রোড, ঢাকা",
      priceTaka = 3400,
      priceGems = 8,
      rentPerTickTaka = 145,
      x = -265f,
      z = -42f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFFF2D7D5,
    ),
    PropertyDefinition(
      id = "prop_uttara",
      nameBn = "উত্তরা সেক্টর ১১ ফ্ল্যাট",
      locationBn = "দিয়াবাড়ি রোড, ঢাকা",
      priceTaka = 4100,
      priceGems = 10,
      rentPerTickTaka = 170,
      x = 22f,
      z = -222f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFFD4E6F1,
    ),
    PropertyDefinition(
      id = "prop_gulshan",
      nameBn = "গুলশান ডুপ্লেক্স ভিলা",
      locationBn = "হাতিরঝিল পাড়, ঢাকা",
      priceTaka = 5200,
      priceGems = 15,
      rentPerTickTaka = 220,
      x = 188f,
      z = -80f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFFFFE0B2,
    ),
    PropertyDefinition(
      id = "prop_rajshahi",
      nameBn = "রাজশাহী পদ্মাপাড় বাংলো",
      locationBn = "রাজশাহী শহর",
      priceTaka = 4200,
      priceGems = 12,
      rentPerTickTaka = 175,
      x = -428f,
      z = 12f,
      zone = WorldZone.NORTH_BENGAL,
      colorHex = 0xFFF3EFE6,
    ),
    PropertyDefinition(
      id = "prop_sylhet",
      nameBn = "সিলেট টি-রিসোর্ট কটেজ",
      locationBn = "শ্রীমঙ্গল, সিলেট",
      priceTaka = 6000,
      priceGems = 18,
      rentPerTickTaka = 260,
      x = 485f,
      z = -182f,
      zone = WorldZone.SYLHET,
      colorHex = 0xFFC8E6C9,
    ),
    PropertyDefinition(
      id = "prop_nilgiri",
      nameBn = "নীলগিরি পাহাড়ি কটেজ",
      locationBn = "বান্দরবান পাহাড়",
      priceTaka = 7500,
      priceGems = 20,
      rentPerTickTaka = 330,
      x = 678f,
      z = 330f,
      zone = WorldZone.BANDARBAN_SYLHET,
      colorHex = 0xFFA1887F,
    ),
    PropertyDefinition(
      id = "prop_coxs",
      nameBn = "কক্সবাজার সি-ভিউ রিসোর্ট",
      locationBn = "মেরিন ড্রাইভ বিচ",
      priceTaka = 10000,
      priceGems = 30,
      rentPerTickTaka = 460,
      x = 552f,
      z = 835f,
      zone = WorldZone.COXS_BAZAR,
      colorHex = 0xFFFFF8E1,
    ),
  )

  val achievements = listOf(
    AchievementDefinition("ach_first_mission", "প্রথম আয়", "যেকোনো ১টি মিশন সম্পন্ন করুন", 5, 40),
    AchievementDefinition("ach_5_landmarks", "বাংলা ভ্রমণকারী", "৫টি বিখ্যাত জায়গা আবিষ্কার করুন", 8, 60),
    AchievementDefinition("ach_homeowner", "বাড়ির মালিক", "আপনার প্রথম বাড়ি বা রিসোর্ট কিনুন", 10, 80),
    AchievementDefinition("ach_3_vehicles", "গাড়ির কালেকশন", "মোট ৪টি যানবাহন আনলক করুন", 8, 70),
    AchievementDefinition("ach_rich", "লাখপতি স্বপ্ন", "৫,০০০ টাকা বা তার বেশি জমা করুন", 12, 100),
    AchievementDefinition("ach_pilot", "আকাশ জয়ী", "হেলিকপ্টার বা প্লেন আনলক করুন", 15, 120),
    AchievementDefinition("ach_tank_boss", "ট্যাংক কমান্ডার", "আর্মি ট্যাংক আনলক করুন", 20, 150),
    AchievementDefinition("ach_street_boss", "ঢাকার ক্রাইম বস", "মোট ১০টি ক্রাইম বা অ্যাকশন সম্পন্ন করুন", 12, 100),
  )

  val landmarks = listOf(
    // Dhaka Metropolis + Expanded 3-Line Mega Metro Stations
    LandmarkInfo("sangsad", "জাতীয় সংসদ ভবন", WorldZone.DHAKA, 0f, -80f, 38f, 0xFFDCDAD5),
    LandmarkInfo("hatirjheel", "হাতিরঝিল লেক ও ব্রিজ", WorldZone.DHAKA, 130f, 0f, 38f, 0xFFF4B400),
    LandmarkInfo("metro_diabari", "উত্তরা দিয়াবাড়ি মেট্রো টার্মিনাল", WorldZone.DHAKA, -46f, -254f, 22f, 0xFF008751),
    LandmarkInfo("metro_interchange", "মেট্রো মেগা ইন্টারচেঞ্জ (MRT-6 ↔ MRT-1)", WorldZone.DHAKA, -46f, -138f, 24f, 0xFF00BCD4),
    LandmarkInfo("metro_mirpur10", "মিরপুর-১০ মেট্রো স্টেশন", WorldZone.DHAKA, -46f, -90f, 20f, 0xFF008751),
    LandmarkInfo("metro_farmgate", "ফার্মগেট মেট্রো স্টেশন", WorldZone.DHAKA, -46f, 25f, 22f, 0xFF008751),
    LandmarkInfo("metro_kamalapur", "কমলাপুর-মতিঝিল সাউথ মেট্রো", WorldZone.DHAKA, -46f, 186f, 22f, 0xFF008751),
    LandmarkInfo("metro_airport", "বিমানবন্দর এক্সপ্রেস মেট্রো (MRT-1)", WorldZone.DHAKA, -218f, -138f, 22f, 0xFF0284C7),
    LandmarkInfo("metro_gulshan", "গুলশান-২ মেট্রো ও MRT-5 জংশন", WorldZone.DHAKA, 155f, -138f, 22f, 0xFFF59E0B),
    LandmarkInfo("metro_badda", "বাড্ডা–পূর্বাচল মেট্রো স্টেশন", WorldZone.DHAKA, 258f, -138f, 22f, 0xFF0284C7),
    LandmarkInfo("metro_motijheel_east", "মতিঝিল–যাত্রাবাড়ী স্কাই মেট্রো (MRT-5)", WorldZone.DHAKA, 228f, 146f, 22f, 0xFFF59E0B),
    LandmarkInfo("shaheed_minar", "কেন্দ্রীয় শহীদ মিনার", WorldZone.DHAKA, 65f, 58f, 24f, 0xFFD92B3A),
    LandmarkInfo("dhaka_medical", "ঢাকা মেডিকেল কলেজ হাসপাতাল", WorldZone.DHAKA, -24f, 108f, 24f, 0xFFEF4444),
    LandmarkInfo("curzon_hall", "কার্জন হল (ঢাবি)", WorldZone.DHAKA, 125f, 118f, 30f, 0xFF8E2E2B),
    LandmarkInfo("lalbagh", "লালবাগ কেল্লা", WorldZone.DHAKA, -110f, 48f, 34f, 0xFFA44A3F),
    LandmarkInfo("ahsan_manzil", "আহসান মঞ্জিল ও সদরঘাট", WorldZone.DHAKA, -55f, 182f, 34f, 0xFFD86C70),
    LandmarkInfo("cantonment_base", "ঢাকা ক্যান্টনমেন্ট ট্যাংক বেস", WorldZone.DHAKA, -162f, -162f, 28f, 0xFF4D7C0F),
    LandmarkInfo("airport", "শাহজালাল আন্তর্জাতিক বিমানবন্দর", WorldZone.DHAKA, -195f, -215f, 44f, 0xFF90A4AE),
    LandmarkInfo("dhaka_stadium", "মিরপুর জাতীয় ক্রিকেট স্টেডিয়াম", WorldZone.DHAKA, -194f, 36f, 34f, 0xFF008751),
    LandmarkInfo("shapla_chattar", "মতিঝিল শাপলা চত্বর", WorldZone.DHAKA, 178f, 60f, 26f, 0xFFF4B400),
    LandmarkInfo("baitul_mukarram", "বায়তুল মোকাররম ও গুলিস্তান", WorldZone.DHAKA, 120f, 158f, 28f, 0xFFECEFF1),
    LandmarkInfo("uttara_diabari", "উত্তরা দিয়াবাড়ি ও সেক্টর এলাকা", WorldZone.DHAKA, 25f, -218f, 34f, 0xFF0288D1),
    LandmarkInfo("bashundhara_badda", "বসুন্ধরা ও বাড্ডা আবাসিক এলাকা", WorldZone.DHAKA, 245f, -155f, 34f, 0xFF008751),
    LandmarkInfo("mohammadpur_town", "মোহাম্মদপুর ও ধানমন্ডি পশ্চিম", WorldZone.DHAKA, -245f, -20f, 34f, 0xFFE65100),
    LandmarkInfo("gabtoli_terminal", "গাবতলী ও মিরপুর পশ্চিম টার্মিনাল", WorldZone.DHAKA, -325f, -135f, 34f, 0xFFF4B400),
    LandmarkInfo("jatrabari_flyover", "যাত্রাবাড়ী ও সায়েদাবাদ মোড়", WorldZone.DHAKA, 240f, 168f, 32f, 0xFFD92B3A),
    LandmarkInfo("old_dhaka_chawk", "চকবাজার ও ইসলামপুর অলিগলি", WorldZone.DHAKA, -85f, 168f, 30f, 0xFFA44A3F),
    // North Bengal & Mymensingh
    LandmarkInfo("mymensingh_shashi", "ময়মনসিংহ শশী লজ", WorldZone.NORTH_BENGAL, -68f, -395f, 32f, 0xFFE91E63),
    LandmarkInfo("rajshahi_puthia", "রাজশাহী পুঠিয়া রাজবাড়ি", WorldZone.NORTH_BENGAL, -498f, -55f, 34f, 0xFFF3EFE6),
    LandmarkInfo("bogura_mahasthan", "বগুড়া মহাস্থানগড়", WorldZone.NORTH_BENGAL, -340f, -368f, 34f, 0xFF9E4738),
    LandmarkInfo("rangpur_tajhat", "রংপুর তাজহাট রাজবাড়ি", WorldZone.NORTH_BENGAL, -110f, -618f, 34f, 0xFFF7F8FA),
    // North-East: Sylhet Division
    LandmarkInfo("sylhet_keane", "সিলেট কীন ব্রিজ ও সুরমা", WorldZone.SYLHET, 440f, -68f, 32f, 0xFF78909C),
    LandmarkInfo("sylhet_tea", "মালনীছড়া ও শ্রীমঙ্গল চা বাগান", WorldZone.SYLHET, 520f, -245f, 38f, 0xFF689F38),
    LandmarkInfo("sylhet_jaflong", "জাফলং পাহাড় ও ঝর্ণা", WorldZone.SYLHET, 630f, -405f, 36f, 0xFF26C6DA),
    // South: Padma Bridge, Khulna, Bagerhat, Barishal, Kuakata & Sundarbans
    LandmarkInfo("padma_bridge", "পদ্মা বহুমুখী সেতু", WorldZone.PADMA_SUNDARBANS, 0f, 495f, 55f, 0xFF607D8B),
    LandmarkInfo("khulna_city", "খুলনা মহানগর ও রূপসা", WorldZone.PADMA_SUNDARBANS, -170f, 820f, 34f, 0xFF4CAF50),
    LandmarkInfo("shat_gambuj", "বাগেরহাট ষাট গম্বুজ মসজিদ", WorldZone.PADMA_SUNDARBANS, -345f, 868f, 34f, 0xFFA64B3C),
    LandmarkInfo("sundarbans", "সুন্দরবন ম্যানগ্রোভ অরণ্য", WorldZone.PADMA_SUNDARBANS, -290f, 1055f, 38f, 0xFF1B5E20),
    LandmarkInfo("barishal_riverfront", "বরিশাল কীর্তনখোলা ও ভাসমান বাজার", WorldZone.PADMA_SUNDARBANS, 100f, 820f, 34f, 0xFF00ACC1),
    LandmarkInfo("kuakata_beach", "কুয়াকাটা সমুদ্র সৈকত (সাগরকন্যা)", WorldZone.PADMA_SUNDARBANS, 105f, 1075f, 38f, 0xFFFFB74D),
    // South-East: Cumilla, Chattogram & Bandarban
    LandmarkInfo("cumilla_mainamati", "কুমিল্লা ময়নামতি শালবন বিহার", WorldZone.BANDARBAN_SYLHET, 355f, 165f, 34f, 0xFFD84315),
    LandmarkInfo("chattogram_port", "চট্টগ্রাম বন্দর ও বাণিজ্যিক শহর", WorldZone.BANDARBAN_SYLHET, 435f, 330f, 40f, 0xFFF4B400),
    LandmarkInfo("nilgiri", "বান্দরবান নীলগিরি চূড়া", WorldZone.BANDARBAN_SYLHET, 728f, 350f, 38f, 0xFF4CAF50),
    // Far South-East Coast: Cox's Bazar & Saint Martin
    LandmarkInfo("coxs_bazar", "কক্সবাজার সমুদ্র সৈকত", WorldZone.COXS_BAZAR, 610f, 880f, 48f, 0xFF0288D1),
    LandmarkInfo("saint_martin", "সেন্টমার্টিন প্রবাল দ্বীপ", WorldZone.COXS_BAZAR, 790f, 1110f, 34f, 0xFF00ACC1),
  )

  val missions = listOf(
    MissionDefinition(
      id = "m_rickshaw_1",
      titleBn = "রিকশায় শহর ভ্রমণ",
      descriptionBn = "জাতীয় সংসদ ভবন সাউথ প্লাজা থেকে যাত্রী তুলে কেন্দ্রীয় শহীদ মিনারে পৌঁছে দিন।",
      requiredVehicle = VehicleType.RICKSHAW,
      pickupX = 0f, pickupZ = -20f,
      dropX = 65f, dropZ = 75f,
      rewardTaka = 450,
      rewardCoins = 30,
      rewardGems = 2,
      timeLimitSec = 120,
    ),
    MissionDefinition(
      id = "m_cycle_delivery",
      titleBn = "সাইকেল বিরিয়ানি ডেলিভারি",
      descriptionBn = "হাতিরঝিল থেকে পুরান ঢাকার আহসান মঞ্জিলে দ্রুত গরম বিরিয়ানি ডেলিভারি দিন।",
      requiredVehicle = VehicleType.BICYCLE,
      pickupX = 52f, pickupZ = -20f,
      dropX = -55f, dropZ = 152f,
      rewardTaka = 600,
      rewardCoins = 40,
      rewardGems = 3,
      timeLimitSec = 125,
    ),
    MissionDefinition(
      id = "m_rain_rickshaw",
      titleBn = "হঠাৎ বর্ষা চ্যালেঞ্জ",
      descriptionBn = "বৃষ্টি নেমেছে! লালবাগ কেল্লার গেট থেকে যাত্রী নিয়ে কার্জন হলে পৌঁছে দিন।",
      requiredVehicle = VehicleType.RICKSHAW,
      pickupX = -72f, pickupZ = 85f,
      dropX = 125f, dropZ = 95f,
      rewardTaka = 850,
      rewardCoins = 50,
      rewardGems = 4,
      timeLimitSec = 135,
      forceRain = true,
    ),
    MissionDefinition(
      id = "m_cng_airport",
      titleBn = "সিএনজি এয়ারপোর্ট এক্সপ্রেস",
      descriptionBn = "ফার্মগেট মেট্রো স্টেশন থেকে যাত্রী নিয়ে শাহজালাল বিমানবন্দরে যান।",
      requiredVehicle = VehicleType.CNG,
      pickupX = -32f, pickupZ = 25f,
      dropX = -155f, dropZ = -165f,
      rewardTaka = 950,
      rewardCoins = 55,
      rewardGems = 4,
      timeLimitSec = 125,
    ),
    MissionDefinition(
      id = "m_dhaka_stadium",
      titleBn = "মিরপুর স্টেডিয়াম শাটল",
      descriptionBn = "ফার্মগেট মেট্রো স্টেশন থেকে ক্রিকেট ভক্তদের নিয়ে মিরপুর জাতীয় স্টেডিয়ামে পৌঁছে দিন।",
      requiredVehicle = null,
      pickupX = -32f, pickupZ = 25f,
      dropX = -156f, dropZ = 36f,
      rewardTaka = 550,
      rewardCoins = 35,
      rewardGems = 3,
      timeLimitSec = 115,
    ),
    MissionDefinition(
      id = "m_dhaka_motijheel",
      titleBn = "মতিঝিল বাণিজ্যিক এক্সপ্রেস",
      descriptionBn = "শাপলা চত্বর থেকে জরুরি ফাইল নিয়ে বায়তুল মোকাররম মার্কেটে পৌঁছে দিন।",
      requiredVehicle = null,
      pickupX = 178f, pickupZ = 78f,
      dropX = 120f, dropZ = 140f,
      rewardTaka = 700,
      rewardCoins = 45,
      rewardGems = 3,
      timeLimitSec = 110,
    ),
    MissionDefinition(
      id = "m_motijheel_heist",
      titleBn = "মতিঝিল ভল্ট হেইস্ট (ক্রাইম)",
      descriptionBn = "মতিঝিল ভল্ট থেকে ক্যাশ ব্যাগ নিয়ে পুলিশকে ফাঁকি দিয়ে লালবাগের সেফ জোনে পালান!",
      requiredVehicle = null,
      pickupX = 178f, pickupZ = 60f,
      dropX = -110f, dropZ = 85f,
      rewardTaka = 2400,
      rewardCoins = 120,
      rewardGems = 9,
      timeLimitSec = 150,
      startsWantedStars = 2,
    ),
    MissionDefinition(
      id = "m_cantonment_tank",
      titleBn = "ক্যান্টনমেন্ট ট্যাংক অভিযান",
      descriptionBn = "ক্যান্টনমেন্ট থেকে আর্মি ট্যাংক নিয়ে সংসদ ভবন সাউথ প্লাজায় পৌঁছান।",
      requiredVehicle = VehicleType.TANK,
      pickupX = -162f, pickupZ = -162f,
      dropX = 0f, dropZ = -20f,
      rewardTaka = 1800,
      rewardCoins = 95,
      rewardGems = 7,
      timeLimitSec = 160,
      startsWantedStars = 3,
    ),
    MissionDefinition(
      id = "m_buriganga_escape",
      titleBn = "বুড়িগঙ্গা নদী এস্কেপ (ক্রাইম)",
      descriptionBn = "সদরঘাট থেকে পুলিশের ধাওয়া এড়িয়ে বুড়িগঙ্গা পেরিয়ে ওপারে পৌঁছান!",
      requiredVehicle = null,
      pickupX = -55f, pickupZ = 182f,
      dropX = -158f, dropZ = 212f,
      rewardTaka = 1600,
      rewardCoins = 80,
      rewardGems = 6,
      timeLimitSec = 140,
      startsWantedStars = 2,
    ),
    MissionDefinition(
      id = "m_rajshahi_mango",
      titleBn = "রাজশাহী আম ও রেশম ডেলিভারি",
      descriptionBn = "রাজশাহী পুঠিয়া থেকে তাজা আম নিয়ে বগুড়া মহাস্থানগড়ে পৌঁছে দিন।",
      requiredVehicle = null,
      pickupX = -460f, pickupZ = -48f,
      dropX = -340f, dropZ = -328f,
      rewardTaka = 1250,
      rewardCoins = 65,
      rewardGems = 5,
      timeLimitSec = 165,
      zone = WorldZone.NORTH_BENGAL,
    ),
    MissionDefinition(
      id = "m_rangpur_palace",
      titleBn = "রংপুর ও ময়মনসিংহ হেরিটেজ ট্যুর",
      descriptionBn = "বগুড়া মহাস্থানগড় থেকে রংপুর তাজহাট রাজবাড়ি হয়ে ময়মনসিংহ পথে এগিয়ে যান।",
      requiredVehicle = null,
      pickupX = -340f, pickupZ = -328f,
      dropX = -110f, dropZ = -582f,
      rewardTaka = 1400,
      rewardCoins = 75,
      rewardGems = 5,
      timeLimitSec = 160,
      zone = WorldZone.NORTH_BENGAL,
    ),
    MissionDefinition(
      id = "m_sylhet_tea_run",
      titleBn = "সিলেট চা বাগান ও জাফলং যাত্রা",
      descriptionBn = "কীন ব্রিজের কাছ থেকে চা-পাতা ও পর্যটক নিয়ে জাফলং পাহাড়ে পৌঁছে দিন।",
      requiredVehicle = null,
      pickupX = 440f, pickupZ = -105f,
      dropX = 580f, dropZ = -375f,
      rewardTaka = 1550,
      rewardCoins = 80,
      rewardGems = 6,
      timeLimitSec = 155,
      zone = WorldZone.SYLHET,
    ),
    MissionDefinition(
      id = "m_padma_bagerhat",
      titleBn = "পদ্মা সেতু ও ষাট গম্বুজ যাত্রা",
      descriptionBn = "মাওয়া প্রান্ত থেকে বিশাল পদ্মা সেতু পেরিয়ে বাগেরহাট ষাট গম্বুজ মসজিদে যান।",
      requiredVehicle = null,
      pickupX = 0f, pickupZ = 262f,
      dropX = -345f, dropZ = 828f,
      rewardTaka = 1750,
      rewardCoins = 95,
      rewardGems = 7,
      timeLimitSec = 220,
      zone = WorldZone.PADMA_SUNDARBANS,
    ),
    MissionDefinition(
      id = "m_boat_river",
      titleBn = "পদ্মা স্পিডবোট অভিযান",
      descriptionBn = "পদ্মা নদী থেকে স্পিডবোটে খুলনা-বরিশাল নদীপথে পৌঁছান।",
      requiredVehicle = VehicleType.BOAT,
      pickupX = -85f, pickupZ = 480f,
      dropX = -210f, dropZ = 620f,
      rewardTaka = 1900,
      rewardCoins = 100,
      rewardGems = 7,
      timeLimitSec = 165,
      zone = WorldZone.PADMA_SUNDARBANS,
    ),
    MissionDefinition(
      id = "m_ctg_port",
      titleBn = "কুমিল্লা–চট্টগ্রাম–বান্দরবান হাইওয়ে",
      descriptionBn = "চট্টগ্রাম বন্দর থেকে জরুরি পণ্য নিয়ে নীলগিরির পাহাড়ি পথে উঠুন।",
      requiredVehicle = null,
      pickupX = 460f, pickupZ = 330f,
      dropX = 696f, dropZ = 350f,
      rewardTaka = 2200,
      rewardCoins = 115,
      rewardGems = 8,
      timeLimitSec = 165,
      zone = WorldZone.BANDARBAN_SYLHET,
    ),
    MissionDefinition(
      id = "m_heli_hills",
      titleBn = "বিমানবন্দর–নীলগিরি হেলিকপ্টার রেসকিউ",
      descriptionBn = "ঢাকা বিমানবন্দর থেকে হেলিকপ্টারে বান্দরবান নীলগিরির চূড়ায় ত্রাণ দিন।",
      requiredVehicle = VehicleType.HELICOPTER,
      pickupX = -195f, pickupZ = -215f,
      dropX = 728f, dropZ = 350f,
      rewardTaka = 2600,
      rewardCoins = 135,
      rewardGems = 10,
      timeLimitSec = 210,
      zone = WorldZone.BANDARBAN_SYLHET,
    ),
    MissionDefinition(
      id = "m_coxs_flight",
      titleBn = "কক্সবাজার–সেন্টমার্টিন অভিযান",
      descriptionBn = "কক্সবাজার সমুদ্র সৈকত থেকে স্পিডবোট বা হেলিকপ্টারে সেন্টমার্টিন দ্বীপে যান।",
      requiredVehicle = null,
      pickupX = 595f, pickupZ = 880f,
      dropX = 790f, dropZ = 1110f,
      rewardTaka = 3200,
      rewardCoins = 160,
      rewardGems = 12,
      timeLimitSec = 185,
      zone = WorldZone.COXS_BAZAR,
    ),
    // Story Call Missions (Triggered via Smartphone Contacts)
    MissionDefinition(
      id = "m_story_mama_vip",
      titleBn = "মামার কল: পুরান ঢাকা VIP উদ্ধার",
      descriptionBn = "মামার এক ঘনিষ্ঠ ব্যবসায়ীকে চকবাজার গ্যাং আটকেছে—তাঁকে উদ্ধার করে সংসদ প্লাজায় আনুন!",
      requiredVehicle = null,
      pickupX = -108f, pickupZ = 152f,
      dropX = 0f, dropZ = -20f,
      rewardTaka = 2100,
      rewardCoins = 110,
      rewardGems = 8,
      timeLimitSec = 140,
      startsWantedStars = 1,
    ),
    MissionDefinition(
      id = "m_story_tanvir_nitro",
      titleBn = "তানভীরের কল: এয়ারপোর্ট নাইট্রো রান",
      descriptionBn = "তানভীরের চ্যালেঞ্জ: শাপলা চত্বর থেকে স্পিডে পার্সেল নিয়ে শাহজালাল বিমানবন্দরে পৌঁছান!",
      requiredVehicle = null,
      pickupX = 178f, pickupZ = 60f,
      dropX = -195f, dropZ = -215f,
      rewardTaka = 1850,
      rewardCoins = 95,
      rewardGems = 7,
      timeLimitSec = 115,
    ),
    MissionDefinition(
      id = "m_story_riya_metro",
      titleBn = "রিয়ার কল: দিয়াবাড়ি–কমলাপুর মেট্রো কুরিয়ার",
      descriptionBn = "দিয়াবাড়ি মেট্রো টার্মিনাল থেকে জরুরি মেডিকেল বক্স নিয়ে কমলাপুর–ঢাকা মেডিকেলে পৌঁছে দিন।",
      requiredVehicle = null,
      pickupX = -36f, pickupZ = -254f,
      dropX = -24f, dropZ = 108f,
      rewardTaka = 1650,
      rewardCoins = 85,
      rewardGems = 6,
      timeLimitSec = 130,
    ),
    MissionDefinition(
      id = "m_story_sakib_raid",
      titleBn = "ক্যাপ্টেন সাকিব: বাড্ডা ডক রেইড",
      descriptionBn = "বাড্ডা ডকইয়ার্ড আস্তানা থেকে গোপন ফাইল উদ্ধার করে ক্যান্টনমেন্ট বেসে পৌঁছে দিন!",
      requiredVehicle = null,
      pickupX = 254f, pickupZ = 42f,
      dropX = -162f, dropZ = -162f,
      rewardTaka = 2500,
      rewardCoins = 130,
      rewardGems = 10,
      timeLimitSec = 150,
      startsWantedStars = 2,
    ),
  )

  val phoneContacts = listOf(
    PhoneContact(
      id = "contact_mama",
      nameBn = "রফিক মামা (পুরান ঢাকা)",
      roleBn = "স্টোরি কন্ট্রাক্ট ও গ্যাং বস ইন্টেল",
      callGreetingBn = "হ্যালো ভাগিনা! চকবাজারের দিকে ঝামেলা হচ্ছে—গাড়ি বা অস্ত্র নিয়ে এখনই বের হও, মোটা টাকা পাবি!",
      storyMissionId = "m_story_mama_vip",
      accentHex = 0xFFD92B3A,
    ),
    PhoneContact(
      id = "contact_tanvir",
      nameBn = "তানভীর (নাইট রেসার)",
      roleBn = "হাইওয়ে ডেলিভারি ও স্ট্রিট রেস",
      callGreetingBn = "দোস্ত! মতিঝিল থেকে এয়ারপোর্ট পর্যন্ত একটা জরুরি নাইট্রো রান আছে, বাইক বা গাড়ি নিয়ে উড়িয়ে দাও!",
      storyMissionId = "m_story_tanvir_nitro",
      accentHex = 0xFFF4B400,
    ),
    PhoneContact(
      id = "contact_riya",
      nameBn = "রিয়া (মেট্রো ও রাইড কো-অর্ডিনেটর)",
      roleBn = "মেট্রো কুরিয়ার ও রাইড শেয়ারিং",
      callGreetingBn = "হ্যালো! নতুন মেট্রো লাইন দিয়ে দিয়াবাড়ি থেকে ঢাকা মেডিকেলে একটা আর্জেন্ট বক্স পাঠাতে হবে, পারবে তো?",
      storyMissionId = "m_story_riya_metro",
      accentHex = 0xFF008751,
    ),
    PhoneContact(
      id = "contact_sakib",
      nameBn = "ক্যাপ্টেন সাকিব",
      roleBn = "স্পেশাল অপস ও ট্যাক্টিকাল রেইড",
      callGreetingBn = "এজেন্ট, বাড্ডা ডকইয়ার্ডে গ্যাং ক্যাম্প সক্রিয়! গোপন ফাইল নিয়ে ক্যান্টনমেন্টে ফিরে এসো!",
      storyMissionId = "m_story_sakib_raid",
      accentHex = 0xFF38BDF8,
    ),
  )

  val gangCamps = listOf(
    GangCampInfo(
      id = "gang_chawk",
      nameBn = "চকবাজার গ্যাং আস্তানা",
      bossNameBn = "বস কালা জাহাঙ্গীর",
      x = -108f,
      z = 152f,
      guardCount = 3,
      rewardTaka = 1800,
      rewardGems = 8,
      zone = WorldZone.DHAKA,
    ),
    GangCampInfo(
      id = "gang_gabtoli",
      nameBn = "গাবতলী ট্রাক সিন্ডিকেট",
      bossNameBn = "বস টাইগার রফিক",
      x = -302f,
      z = -135f,
      guardCount = 4,
      rewardTaka = 2200,
      rewardGems = 10,
      zone = WorldZone.DHAKA,
    ),
    GangCampInfo(
      id = "gang_badda",
      nameBn = "বাড্ডা ডকইয়ার্ড আস্তানা",
      bossNameBn = "বস সুলতান ভাই",
      x = 254f,
      z = 42f,
      guardCount = 4,
      rewardTaka = 2400,
      rewardGems = 11,
      zone = WorldZone.DHAKA,
    ),
    GangCampInfo(
      id = "gang_ctg",
      nameBn = "চট্টগ্রাম পোর্ট মাফিয়া ক্যাম্প",
      bossNameBn = "ডন সেলিম",
      x = 495f,
      z = 340f,
      guardCount = 5,
      rewardTaka = 3200,
      rewardGems = 14,
      zone = WorldZone.BANDARBAN_SYLHET,
    ),
  )

  val stuntRamps = listOf(
    StuntRampInfo("ramp_manik", "মানিক মিয়া ফ্লাই-র‍্যাম্প", 18f, -20f, 1.57f),
    StuntRampInfo("ramp_hatirjheel", "হাতিরঝিল ওয়াটার জাম্প", 64f, -20f, 1.57f),
    StuntRampInfo("ramp_airport", "এয়ারপোর্ট রানওয়ে স্টান্ট", -211f, -210f, 0f),
    StuntRampInfo("ramp_uttara", "উত্তরা দিয়াবাড়ি র‍্যাম্প", 45f, -238f, 1.57f),
    StuntRampInfo("ramp_gulshan", "গুলশান–বাড্ডা মেগা র‍্যাম্প", 215f, -45f, 0f),
    StuntRampInfo("ramp_padma", "মাওয়া এক্সপ্রেস জাম্প", 0f, 256f, 0f, WorldZone.DHAKA),
    StuntRampInfo("ramp_coxs", "মেরিন ড্রাইভ বিচ র‍্যাম্প", 580f, 845f, 0f, WorldZone.COXS_BAZAR),
  )

  val raceChallenges = listOf(
    RaceChallengeDefinition(
      id = "race_dhaka_sprint",
      titleBn = "ঢাকা সিটি নাইট স্প্রিন্ট",
      subtitleBn = "মানিক মিয়া → এয়ারপোর্ট → গুলশান → হাতিরঝিল → ফার্মগেট (৬ চেকপয়েন্ট)",
      isAerialRings = false,
      requiredVehicle = null,
      checkpoints = listOf(
        RaceCheckpoint(0f, 0f, -20f),
        RaceCheckpoint(-145f, 0f, -20f),
        RaceCheckpoint(-145f, 0f, -150f),
        RaceCheckpoint(120f, 0f, -150f),
        RaceCheckpoint(215f, 0f, -20f),
        RaceCheckpoint(130f, 2.6f, -20f),
        RaceCheckpoint(0f, 0f, 16f),
      ),
      timeLimitSec = 125,
      rewardTaka = 1900,
      rewardGems = 8,
      zone = WorldZone.DHAKA,
    ),
    RaceChallengeDefinition(
      id = "race_marine_drive",
      titleBn = "কক্সবাজার মেরিন ড্রাইভ সুপার রেস",
      subtitleBn = "সমুদ্র সৈকতের পাশ দিয়ে হাই-স্পিড বাইক/কার রেস",
      isAerialRings = false,
      requiredVehicle = null,
      checkpoints = listOf(
        RaceCheckpoint(580f, 0f, 720f),
        RaceCheckpoint(580f, 0f, 820f),
        RaceCheckpoint(580f, 0f, 920f),
        RaceCheckpoint(580f, 0f, 1020f),
        RaceCheckpoint(620f, 0f, 880f),
      ),
      timeLimitSec = 100,
      rewardTaka = 2400,
      rewardGems = 10,
      zone = WorldZone.COXS_BAZAR,
    ),
    RaceChallengeDefinition(
      id = "race_aerial_rings",
      titleBn = "আকাশের গোল্ডেন রিং চ্যালেঞ্জ",
      subtitleBn = "হেলিকপ্টার বা প্লেন নিয়ে ঢাকার আকাশে ৭টি গোল্ডেন রিং ভেদ করুন!",
      isAerialRings = true,
      requiredVehicle = VehicleType.HELICOPTER,
      checkpoints = listOf(
        RaceCheckpoint(-160f, 20f, -180f),
        RaceCheckpoint(-46f, 24f, -138f),
        RaceCheckpoint(0f, 26f, -80f),
        RaceCheckpoint(130f, 22f, -20f),
        RaceCheckpoint(178f, 28f, 60f),
        RaceCheckpoint(-55f, 22f, 182f),
        RaceCheckpoint(0f, 26f, 280f),
      ),
      timeLimitSec = 135,
      rewardTaka = 2900,
      rewardGems = 12,
      zone = WorldZone.DHAKA,
    ),
  )
}
