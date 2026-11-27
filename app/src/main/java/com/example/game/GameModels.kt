package com.example.game

import com.example.BuildConfig

enum class VehicleType(
  val titleBn: String,
  val subtitleBn: String,
  val maxSpeed: Float,
  val priceTaka: Int,
  val priceGems: Int = 0,
  val usesFuel: Boolean,
  val boardingRadius: Float = 5.8f,
  val isWatercraft: Boolean = false,
  val isAircraft: Boolean = false,
  val defaultUnlocked: Boolean = false,
) {
  BICYCLE("সাইকেল", "সরু গলি ও ডেলিভারির জন্য সেরা", 16f, 0, 0, false, boardingRadius = 5.5f, defaultUnlocked = true),
  RICKSHAW("রিকশা", "টুং-টাং বেল ও যাত্রী বহনের জন্য", 14f, 0, 0, false, boardingRadius = 5.8f, defaultUnlocked = true),
  CNG("সিএনজি অটো", "সবুজ রঙের দ্রুতগতির ঢাকা অটো", 25f, 600, 0, true, boardingRadius = 6.0f),
  CAR("প্রাইভেট কার", "মসৃণ ও দ্রুত হাইওয়ে ড্রাইভিং", 35f, 1500, 0, true, boardingRadius = 6.2f),
  BUS("সিটি বাস", "ঢাকার লাল-সবুজ যাত্রীবাহী বাস", 23f, 2200, 0, true, boardingRadius = 8.2f),
  BOAT("স্পিডবোট", "বুড়িগঙ্গা, পদ্মা ও সমুদ্রের জন্য", 29f, 2000, 0, true, boardingRadius = 9.0f, isWatercraft = true),
  HELICOPTER("হেলিকপ্টার", "পাহাড় ও শহরের ওপর দিয়ে উড়ুন", 37f, 4500, 20, true, boardingRadius = 9.5f, isAircraft = true),
  PLANE("ছোট প্লেন", "রানওয়ে থেকে আকাশপথে ভ্রমণ", 48f, 6500, 35, true, boardingRadius = 10.5f, isAircraft = true),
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

enum class WorldZone(
  val titleBn: String,
  val subtitleBn: String,
  val unlockTaka: Int,
  val requiredMissions: Int,
  val spawnX: Float,
  val spawnZ: Float,
  val accentHex: Long,
) {
  DHAKA("ঢাকা শহর", "সংসদ ভবন, আহসান মঞ্জিল, মেট্রো ও হাতিরঝিল", 0, 0, 0f, 16f, 0xFF008751),
  NORTH_BENGAL("উত্তরবঙ্গ (রাজশাহী-বগুড়া-রংপুর)", "পুঠিয়া রাজবাড়ি, মহাস্থানগড় ও তাজহাট জমিদার বাড়ি", 900, 1, -105f, -25f, 0xFFE65100),
  PADMA_SUNDARBANS("পদ্মা, বাগেরহাট ও সুন্দরবন", "পদ্মা সেতু, ষাট গম্বুজ মসজিদ ও ম্যানগ্রোভ বন", 1400, 2, -5f, 155f, 0xFF1B8A8F),
  BANDARBAN_SYLHET("চট্টগ্রাম, সিলেট ও বান্দরবান", "চট্টগ্রাম বন্দর, চা বাগান ও নীলগিরি পাহাড়", 2200, 3, 125f, 82f, 0xFF2E7D32),
  COXS_BAZAR("কক্সবাজার ও সেন্টমার্টিন", "মেরিন ড্রাইভ, সমুদ্র সৈকত ও প্রবাল দ্বীপ", 3200, 4, 155f, 158f, 0xFFF4B400),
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
  val radius: Float = 18f,
  val colorHex: Long,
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
  val zone: WorldZone = WorldZone.DHAKA,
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

enum class HudModal {
  NONE,
  MISSIONS,
  GARAGE,
  MAP_ZONES,
  REWARDS_PROFILE,
  SETTINGS_UPDATER,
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
  val showWelcomeOverlay: Boolean = true,
  val taka: Int = 500,
  val coins: Int = 50,
  val gems: Int = 10,
  val xp: Int = 0,
  val level: Int = 1,
  val vehicleSpeedLevel: Int = 1,
  val dailyClaimAvailable: Boolean = true,
  val dailyStreak: Int = 0,
  val stamina: Float = 100f,
  val fuel: Float = 100f,
  val nitroBoostActive: Boolean = false,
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
  val unlockedVehicles: Set<VehicleType> = setOf(VehicleType.BICYCLE, VehicleType.RICKSHAW),
  val unlockedOutfits: Set<OutfitType> = setOf(OutfitType.CASUAL),
  val equippedOutfit: OutfitType = OutfitType.CASUAL,
  val ownedProperties: Set<String> = emptySet(),
  val unlockedZones: Set<WorldZone> = setOf(WorldZone.DHAKA),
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
  val properties = listOf(
    PropertyDefinition(
      id = "prop_mirpur",
      nameBn = "মিরপুর অ্যাপার্টমেন্ট",
      locationBn = "ঢাকা উত্তর",
      priceTaka = 1200,
      priceGems = 0,
      rentPerTickTaka = 45,
      x = -26f,
      z = -46f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFFE8DFCA,
    ),
    PropertyDefinition(
      id = "prop_dhanmondi",
      nameBn = "ধানমন্ডি লেকভিউ ফ্ল্যাট",
      locationBn = "সংসদ ভবনের পাশে",
      priceTaka = 2800,
      priceGems = 0,
      rentPerTickTaka = 100,
      x = -16f,
      z = -24f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFF80CBC4,
    ),
    PropertyDefinition(
      id = "prop_gulshan",
      nameBn = "গুলশান ডুপ্লেক্স ভিলা",
      locationBn = "হাতিরঝিল সংলগ্ন",
      priceTaka = 5500,
      priceGems = 15,
      rentPerTickTaka = 220,
      x = 34f,
      z = -38f,
      zone = WorldZone.DHAKA,
      colorHex = 0xFFFFE0B2,
    ),
    PropertyDefinition(
      id = "prop_nilgiri",
      nameBn = "নীলগিরি পাহাড়ি কটেজ",
      locationBn = "বান্দরবান চূড়া",
      priceTaka = 7500,
      priceGems = 20,
      rentPerTickTaka = 320,
      x = 148f,
      z = -24f,
      zone = WorldZone.BANDARBAN_SYLHET,
      colorHex = 0xFFA1887F,
    ),
    PropertyDefinition(
      id = "prop_coxs",
      nameBn = "কক্সবাজার সি-ভিউ রিসোর্ট",
      locationBn = "মেরিন ড্রাইভ বিচ",
      priceTaka = 10000,
      priceGems = 30,
      rentPerTickTaka = 450,
      x = 146f,
      z = 146f,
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
  )

  val landmarks = listOf(
    LandmarkInfo("sangsad", "জাতীয় সংসদ ভবন", WorldZone.DHAKA, 0f, -35f, 22f, 0xFFDCDAD5),
    LandmarkInfo("hatirjheel", "হাতিরঝিল ব্রিজ", WorldZone.DHAKA, 48f, -15f, 18f, 0xFFF4B400),
    LandmarkInfo("metro_farmgate", "ফার্মগেট মেট্রো স্টেশন", WorldZone.DHAKA, -20f, 5f, 14f, 0xFF008751),
    LandmarkInfo("shaheed_minar", "কেন্দ্রীয় শহীদ মিনার", WorldZone.DHAKA, 28f, 35f, 16f, 0xFFD92B3A),
    LandmarkInfo("curzon_hall", "কার্জন হল (ঢাবি)", WorldZone.DHAKA, 52f, 45f, 16f, 0xFF8E2E2B),
    LandmarkInfo("lalbagh", "লালবাগ কেল্লা", WorldZone.DHAKA, -52f, 42f, 20f, 0xFFA44A3F),
    LandmarkInfo("ahsan_manzil", "আহসান মঞ্জিল", WorldZone.DHAKA, -18f, 76f, 20f, 0xFFD86C70),
    LandmarkInfo("airport", "শাহজালাল বিমানবন্দর", WorldZone.DHAKA, -55f, -68f, 26f, 0xFF90A4AE),
    // North Bengal Cities
    LandmarkInfo("rajshahi_puthia", "রাজশাহী পুঠিয়া রাজবাড়ি", WorldZone.NORTH_BENGAL, -115f, -25f, 22f, 0xFFF3EFE6),
    LandmarkInfo("bogura_mahasthan", "বগুড়া মহাস্থানগড়", WorldZone.NORTH_BENGAL, -75f, -115f, 24f, 0xFF9E4738),
    LandmarkInfo("rangpur_tajhat", "রংপুর তাজহাট রাজবাড়ি", WorldZone.NORTH_BENGAL, -30f, -142f, 24f, 0xFFF7F8FA),
    // Padma, Bagerhat & Khulna/Sundarbans
    LandmarkInfo("padma_bridge", "পদ্মা সেতু", WorldZone.PADMA_SUNDARBANS, 0f, 130f, 28f, 0xFF607D8B),
    LandmarkInfo("shat_gambuj", "বাগেরহাট ষাট গম্বুজ মসজিদ", WorldZone.PADMA_SUNDARBANS, -95f, 145f, 24f, 0xFFA64B3C),
    LandmarkInfo("sundarbans", "খুলনা ও সুন্দরবন ম্যানগ্রোভ", WorldZone.PADMA_SUNDARBANS, -55f, 178f, 26f, 0xFF1B5E20),
    // East: Chattogram, Sylhet & Bandarban
    LandmarkInfo("chattogram_port", "চট্টগ্রাম বন্দর ও শহর", WorldZone.BANDARBAN_SYLHET, 125f, 92f, 26f, 0xFFF4B400),
    LandmarkInfo("nilgiri", "বান্দরবান নীলগিরি", WorldZone.BANDARBAN_SYLHET, 155f, -35f, 24f, 0xFF4CAF50),
    LandmarkInfo("sylhet_tea", "সিলেট চা বাগান", WorldZone.BANDARBAN_SYLHET, 140f, 45f, 24f, 0xFF689F38),
    // Coast & Island
    LandmarkInfo("coxs_bazar", "কক্সবাজার সমুদ্র সৈকত", WorldZone.COXS_BAZAR, 155f, 160f, 32f, 0xFF0288D1),
    LandmarkInfo("saint_martin", "সেন্টমার্টিন প্রবাল দ্বীপ", WorldZone.COXS_BAZAR, 192f, 204f, 24f, 0xFF00ACC1),
  )

  val missions = listOf(
    MissionDefinition(
      id = "m_rickshaw_1",
      titleBn = "রিকশায় শহর ভ্রমণ",
      descriptionBn = "জাতীয় সংসদ ভবনের সামনে থেকে যাত্রী তুলে শহীদ মিনারে পৌঁছে দিন।",
      requiredVehicle = VehicleType.RICKSHAW,
      pickupX = 0f, pickupZ = -12f,
      dropX = 28f, dropZ = 35f,
      rewardTaka = 450,
      rewardCoins = 30,
      rewardGems = 2,
      timeLimitSec = 95,
    ),
    MissionDefinition(
      id = "m_cycle_delivery",
      titleBn = "সাইকেল বিরিয়ানি ডেলিভারি",
      descriptionBn = "হাতিরঝিল থেকে গরম বিরিয়ানি নিয়ে দ্রুত আহসান মঞ্জিলে ডেলিভারি দিন।",
      requiredVehicle = VehicleType.BICYCLE,
      pickupX = 48f, pickupZ = -10f,
      dropX = -18f, dropZ = 72f,
      rewardTaka = 600,
      rewardCoins = 40,
      rewardGems = 3,
      timeLimitSec = 85,
    ),
    MissionDefinition(
      id = "m_rain_rickshaw",
      titleBn = "হঠাৎ বর্ষা চ্যালেঞ্জ",
      descriptionBn = "বৃষ্টি নেমেছে! লালবাগ কেল্লা থেকে যাত্রী নিয়ে দ্রুত কার্জন হলে নামিয়ে দিন।",
      requiredVehicle = VehicleType.RICKSHAW,
      pickupX = -52f, pickupZ = 42f,
      dropX = 52f, dropZ = 45f,
      rewardTaka = 850,
      rewardCoins = 50,
      rewardGems = 4,
      timeLimitSec = 100,
      forceRain = true,
    ),
    MissionDefinition(
      id = "m_cng_airport",
      titleBn = "সিএনজি এয়ারপোর্ট এক্সপ্রেস",
      descriptionBn = "ফার্মগেট মেট্রো স্টেশন থেকে যাত্রী নিয়ে শাহজালাল বিমানবন্দরে যান।",
      requiredVehicle = VehicleType.CNG,
      pickupX = -20f, pickupZ = 8f,
      dropX = -55f, dropZ = -60f,
      rewardTaka = 950,
      rewardCoins = 55,
      rewardGems = 4,
      timeLimitSec = 90,
    ),
    MissionDefinition(
      id = "m_rajshahi_mango",
      titleBn = "রাজশাহী আম ও রেশম ডেলিভারি",
      descriptionBn = "রাজশাহী পুঠিয়া রাজবাড়ি থেকে তাজা আম নিয়ে বগুড়া মহাস্থানগড়ে পৌঁছে দিন।",
      requiredVehicle = null,
      pickupX = -115f, pickupZ = -25f,
      dropX = -75f, dropZ = -115f,
      rewardTaka = 1200,
      rewardCoins = 65,
      rewardGems = 5,
      timeLimitSec = 115,
      zone = WorldZone.NORTH_BENGAL,
    ),
    MissionDefinition(
      id = "m_rangpur_palace",
      titleBn = "রংপুর তাজহাট হেরিটেজ ট্যুর",
      descriptionBn = "মহাস্থানগড় থেকে পর্যটকদের নিয়ে রংপুরের তাজহাট জমিদার বাড়িতে যান।",
      requiredVehicle = null,
      pickupX = -75f, pickupZ = -115f,
      dropX = -30f, dropZ = -142f,
      rewardTaka = 1350,
      rewardCoins = 75,
      rewardGems = 5,
      timeLimitSec = 110,
      zone = WorldZone.NORTH_BENGAL,
    ),
    MissionDefinition(
      id = "m_padma_bagerhat",
      titleBn = "পদ্মা সেতু ও ষাট গম্বুজ যাত্রা",
      descriptionBn = "আহসান মঞ্জিল থেকে পদ্মা সেতু পেরিয়ে বাগেরহাটের ষাট গম্বুজ মসজিদে যান।",
      requiredVehicle = null,
      pickupX = -12f, pickupZ = 78f,
      dropX = -95f, dropZ = 145f,
      rewardTaka = 1600,
      rewardCoins = 85,
      rewardGems = 6,
      timeLimitSec = 135,
      zone = WorldZone.PADMA_SUNDARBANS,
    ),
    MissionDefinition(
      id = "m_boat_river",
      titleBn = "বুড়িগঙ্গা স্পিডবোট রান",
      descriptionBn = "আহসান মঞ্জিল ঘাট থেকে স্পিডবোটে নদীপথে সুন্দরবন এলাকায় পৌঁছান।",
      requiredVehicle = VehicleType.BOAT,
      pickupX = -18f, pickupZ = 96f,
      dropX = -50f, dropZ = 165f,
      rewardTaka = 1800,
      rewardCoins = 95,
      rewardGems = 7,
      timeLimitSec = 115,
      zone = WorldZone.PADMA_SUNDARBANS,
    ),
    MissionDefinition(
      id = "m_ctg_port",
      titleBn = "চট্টগ্রাম বন্দর থেকে সিলেট",
      descriptionBn = "চট্টগ্রাম বন্দর থেকে পণ্যের চালান নিয়ে সিলেট চা বাগানে পৌঁছে দিন।",
      requiredVehicle = null,
      pickupX = 125f, pickupZ = 92f,
      dropX = 140f, dropZ = 45f,
      rewardTaka = 2100,
      rewardCoins = 110,
      rewardGems = 8,
      timeLimitSec = 120,
      zone = WorldZone.BANDARBAN_SYLHET,
    ),
    MissionDefinition(
      id = "m_heli_hills",
      titleBn = "নীলগিরি হেলিকপ্টার রেসকিউ",
      descriptionBn = "বিমানবন্দর থেকে হেলিকপ্টার নিয়ে বান্দরবান নীলগিরির চূড়ায় ত্রাণ পৌঁছে দিন।",
      requiredVehicle = VehicleType.HELICOPTER,
      pickupX = -55f, pickupZ = -68f,
      dropX = 155f, dropZ = -35f,
      rewardTaka = 2500,
      rewardCoins = 130,
      rewardGems = 10,
      timeLimitSec = 130,
      zone = WorldZone.BANDARBAN_SYLHET,
    ),
    MissionDefinition(
      id = "m_coxs_flight",
      titleBn = "কক্সবাজার ও সেন্টমার্টিন অভিযান",
      descriptionBn = "কক্সবাজার সমুদ্র সৈকত থেকে নৌকা বা হেলিকপ্টারে সেন্টমার্টিন দ্বীপে যান।",
      requiredVehicle = null,
      pickupX = 155f, pickupZ = 158f,
      dropX = 192f, dropZ = 204f,
      rewardTaka = 3200,
      rewardCoins = 160,
      rewardGems = 12,
      timeLimitSec = 135,
      zone = WorldZone.COXS_BAZAR,
    ),
  )
}
