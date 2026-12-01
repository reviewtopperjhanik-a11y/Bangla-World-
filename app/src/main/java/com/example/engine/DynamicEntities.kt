package com.example.engine

import com.example.game.OutfitType
import com.example.game.VehicleType

class VehicleMeshSet(
  val bodyMesh: GpuMesh,
  val rotorMesh: GpuMesh? = null,
) {
  fun dispose() {
    bodyMesh.dispose()
    rotorMesh?.dispose()
  }
}

class PlayerMeshSet(
  val headMesh: GpuMesh,
  val helmetMesh: GpuMesh,
  val torsoMesh: GpuMesh,
  val armMesh: GpuMesh,
  val legMesh: GpuMesh,
) {
  fun dispose() {
    headMesh.dispose()
    helmetMesh.dispose()
    torsoMesh.dispose()
    armMesh.dispose()
    legMesh.dispose()
  }
}

object DynamicMeshFactory {

  fun buildAllVehicleMeshes(): Map<VehicleType, VehicleMeshSet> {
    return mapOf(
      VehicleType.BICYCLE to buildBicycle(),
      VehicleType.RICKSHAW to buildRickshaw(),
      VehicleType.MOTORBIKE to buildMotorbike(),
      VehicleType.CNG to buildCng(),
      VehicleType.CAR to buildCar(0xFFD92B3A),
      VehicleType.BUS to buildBus(),
      VehicleType.BOAT to buildBoat(),
      VehicleType.TANK to buildTank(),
      VehicleType.HELICOPTER to buildHelicopter(),
      VehicleType.PLANE to buildPlane(),
    )
  }

  fun buildPoliceCarMesh(): GpuMesh {
    val mb = MeshBuilder(2048)
    for (wx in listOf(-0.92f, 0.92f)) {
      for (wz in listOf(-1.25f, 1.25f)) {
        mb.addWheel(wx, 0.38f, wz, 0.38f, 0.24f, 0xFF15181C)
      }
    }
    // Navy & White Police Cruiser body
    mb.addBox(0f, 0.68f, 0f, 1.88f, 0.64f, 4.0f, 0xFF132238)
    mb.addBox(0f, 0.72f, 0f, 1.90f, 0.30f, 1.8f, 0xFFF5F7F8) // White police doors
    mb.addBox(0f, 1.25f, -0.22f, 1.58f, 0.56f, 2.0f, 0xFF263238) // Cabin glass
    mb.addBox(0f, 1.54f, -0.22f, 1.54f, 0.10f, 1.8f, 0xFFF5F7F8) // White roof
    // Red & Blue Lightbar
    mb.addBox(-0.34f, 1.66f, -0.18f, 0.52f, 0.14f, 0.26f, 0xFFFF1744)
    mb.addBox(0.34f, 1.66f, -0.18f, 0.52f, 0.14f, 0.26f, 0xFF2979FF)
    // Headlights & Taillights
    mb.addBox(-0.62f, 0.72f, 2.02f, 0.34f, 0.18f, 0.08f, 0xFFFFF59D)
    mb.addBox(0.62f, 0.72f, 2.02f, 0.34f, 0.18f, 0.08f, 0xFFFFF59D)
    mb.addBox(-0.62f, 0.72f, -2.02f, 0.34f, 0.18f, 0.08f, 0xFFFF5252)
    mb.addBox(0.62f, 0.72f, -2.02f, 0.34f, 0.18f, 0.08f, 0xFFFF5252)
    return mb.buildGpuMesh()
  }

  fun buildWeaponMesh(): GpuMesh {
    val mb = MeshBuilder(256)
    mb.addBox(0f, 0f, 0.22f, 0.09f, 0.11f, 0.52f, 0xFF21262D)
    mb.addBox(0f, -0.09f, 0.04f, 0.08f, 0.16f, 0.12f, 0xFF3E2723)
    return mb.buildGpuMesh()
  }

  fun buildBulletMesh(): GpuMesh {
    val mb = MeshBuilder(128)
    mb.addBox(0f, 0f, 0f, 0.16f, 0.16f, 0.52f, 0xFFFFFFFF)
    return mb.buildGpuMesh()
  }

  fun buildExplosionMesh(): GpuMesh {
    val mb = MeshBuilder(512)
    mb.addDome(0f, 0f, 0f, 1.0f, 10, 5, 0xFFFF6D00)
    mb.addDome(0f, 0.1f, 0f, 0.65f, 8, 4, 0xFFFFEA00)
    return mb.buildGpuMesh()
  }

  fun buildMetroTrainMesh(): GpuMesh {
    val mb = MeshBuilder(3072)
    // 4-car white-and-emerald Dhaka MRT Express Train
    for (carIdx in -1..2) {
      val cz = (carIdx - 0.5f) * 6.9f
      mb.addBox(0f, 1.3f, cz, 2.6f, 2.2f, 6.4f, 0xFFF5F7F8)
      mb.addBox(0f, 0.55f, cz, 2.68f, 0.5f, 6.45f, 0xFF008751)
      mb.addBox(0f, 2.35f, cz, 2.5f, 0.25f, 6.3f, 0xFFCFD8DC)
      mb.addBox(0f, 1.55f, cz, 2.66f, 0.75f, 5.2f, 0xFF263238) // Windows
    }
    mb.addBox(0f, 1.15f, 13.55f, 1.9f, 0.42f, 0.14f, 0xFFFFF59D) // Front Headlight
    mb.addBox(0f, 1.15f, -13.55f, 1.9f, 0.42f, 0.14f, 0xFFFF5252) // Rear Taillight
    return mb.buildGpuMesh()
  }

  fun buildGrenadeMesh(): GpuMesh {
    val mb = MeshBuilder(256)
    mb.addDome(0f, 0f, 0f, 0.22f, 8, 4, 0xFF2E7D32)
    mb.addBox(0f, 0.24f, 0f, 0.12f, 0.12f, 0.12f, 0xFFF4B400)
    return mb.buildGpuMesh()
  }

  fun buildAerialRingMesh(): GpuMesh {
    val mb = MeshBuilder(1024)
    val r = 4.2f
    val segments = 16
    for (i in 0 until segments) {
      val a = (i * 2.0 * Math.PI / segments).toFloat()
      val rx = kotlin.math.cos(a) * r
      val ry = kotlin.math.sin(a) * r
      mb.addBox(rx, ry, 0f, 0.65f, 0.65f, 0.65f, 0xFFF4B400)
    }
    return mb.buildGpuMesh()
  }

  fun buildBeaconMesh(): GpuMesh {
    val mb = MeshBuilder(1024)
    mb.addCylinder(0f, 4.5f, 0f, 1.2f, 1.2f, 9f, 10, 0xFFFFFFFF)
    mb.addCone(0f, 1.4f, 0f, 1.8f, 1.4f, 10, 0xFFFFFFFF)
    return mb.buildGpuMesh()
  }

  fun buildRainDropMesh(): GpuMesh {
    val mb = MeshBuilder(256)
    mb.addBox(0f, 0f, 0f, 0.04f, 0.9f, 0.04f, 0xFFB3E5FC)
    return mb.buildGpuMesh()
  }

  fun buildCoinMesh(): GpuMesh {
    val mb = MeshBuilder(512)
    mb.addWheel(0f, 0f, 0f, 0.58f, 0.16f, 0xFFFFD54F)
    mb.addBox(0f, 0f, 0f, 0.22f, 0.44f, 0.44f, 0xFFFFA000)
    return mb.buildGpuMesh()
  }

  fun buildGemMesh(): GpuMesh {
    val mb = MeshBuilder(512)
    mb.addCone(0f, 0.36f, 0f, 0.46f, 0.72f, 6, 0xFF29B6F6)
    mb.addBox(0f, 0.02f, 0f, 0.58f, 0.22f, 0.58f, 0xFF00E5FF)
    mb.addCylinder(0f, -0.26f, 0f, 0.44f, 0.06f, 0.48f, 6, 0xFF0288D1)
    return mb.buildGpuMesh()
  }

  fun buildPropertyMarkerMesh(): GpuMesh {
    val mb = MeshBuilder(512)
    mb.addBox(0f, 0.3f, 0f, 1.2f, 0.9f, 1.2f, 0xFF00E676)
    mb.addCone(0f, 1.05f, 0f, 1.1f, 0.85f, 4, 0xFFF4B400)
    return mb.buildGpuMesh()
  }

  fun buildPlayerMeshSet(): PlayerMeshSet {
    val head = MeshBuilder(1024).apply {
      // Face / Head core
      addBox(0f, 0.25f, 0f, 0.42f, 0.44f, 0.42f, 0xFFD99B72)
      // Top hair & Back-of-head hair (-Z) so rear view is unmistakably the back
      addBox(0f, 0.48f, -0.01f, 0.45f, 0.13f, 0.45f, 0xFF1A1A1A)
      addBox(0f, 0.28f, -0.19f, 0.44f, 0.34f, 0.08f, 0xFF1A1A1A)
      addBox(-0.20f, 0.34f, -0.06f, 0.05f, 0.22f, 0.26f, 0xFF1A1A1A)
      addBox(0.20f, 0.34f, -0.06f, 0.05f, 0.22f, 0.26f, 0xFF1A1A1A)
      // Front Face Features (+Z): Eyes, nose & smile
      addBox(-0.10f, 0.29f, 0.215f, 0.07f, 0.06f, 0.03f, 0xFF111111) // Left eye
      addBox(0.10f, 0.29f, 0.215f, 0.07f, 0.06f, 0.03f, 0xFF111111)  // Right eye
      addBox(0f, 0.22f, 0.225f, 0.06f, 0.07f, 0.04f, 0xFFC07F58)    // Nose
      addBox(0f, 0.13f, 0.215f, 0.14f, 0.035f, 0.03f, 0xFF7A3E32)   // Mouth
    }.buildGpuMesh()

    val helmet = MeshBuilder(1024).apply {
      addDome(0f, 0.28f, 0f, 0.32f, 8, 4, 0xFFF4B400)
      addBox(0f, 0.18f, 0f, 0.40f, 0.24f, 0.40f, 0xFFD99B72) // Chin/jaw visible
      addBox(0f, 0.27f, 0.24f, 0.38f, 0.16f, 0.14f, 0xFF263238) // Front dark visor (+Z)
      addBox(0f, 0.24f, -0.28f, 0.28f, 0.10f, 0.06f, 0xFFD92B3A) // Rear reflector (-Z)
    }.buildGpuMesh()

    val torso = MeshBuilder(1024).apply {
      // Main shirt torso (tinted by outfit color)
      addBox(0f, 0f, 0f, 0.56f, 0.68f, 0.30f, 0xFFFFFFFF)
      // Front (+Z): collar V-notch, button placket & chest pocket
      addBox(0f, 0.30f, 0.152f, 0.22f, 0.09f, 0.03f, 0xFFB8B8B8)
      addBox(0f, 0.08f, 0.155f, 0.06f, 0.38f, 0.025f, 0xFFD8D8D8)
      addBox(0.14f, 0.12f, 0.155f, 0.13f, 0.14f, 0.025f, 0xFFCCCCCC)
      // Back (-Z): backpack/shoulder strap silhouette so rear looks clearly like back
      addBox(0f, -0.02f, -0.19f, 0.38f, 0.46f, 0.12f, 0xFF545E66)
      addBox(0f, 0.08f, -0.255f, 0.30f, 0.22f, 0.04f, 0xFF3E464D)
    }.buildGpuMesh()

    val arm = MeshBuilder(512).apply {
      // Upper & lower sleeve + skin hand at bottom
      addBox(0f, -0.18f, 0f, 0.18f, 0.44f, 0.18f, 0xFFFFFFFF)
      addBox(0f, -0.46f, 0.02f, 0.15f, 0.14f, 0.15f, 0xFFD99B72)
    }.buildGpuMesh()

    val leg = MeshBuilder(512).apply {
      // Pants leg + forward-pointing sneaker/shoe (+Z)
      addBox(0f, -0.26f, 0f, 0.22f, 0.54f, 0.22f, 0xFFFFFFFF)
      addBox(0f, -0.58f, 0.06f, 0.23f, 0.12f, 0.34f, 0xFF3B3F46) // Shoe facing +Z!
    }.buildGpuMesh()

    return PlayerMeshSet(head, helmet, torso, arm, leg)
  }

  private fun buildBicycle(): VehicleMeshSet {
    val mb = MeshBuilder(1024)
    mb.addWheel(0f, 0.42f, 0.72f, 0.40f, 0.10f, 0xFF1E2226)
    mb.addWheel(0f, 0.42f, -0.72f, 0.40f, 0.10f, 0xFF1E2226)
    mb.addBox(0f, 0.62f, 0f, 0.08f, 0.08f, 1.35f, 0xFF008751)
    mb.addBox(0f, 0.85f, -0.35f, 0.10f, 0.5f, 0.10f, 0xFF008751)
    mb.addBox(0f, 1.12f, -0.35f, 0.26f, 0.08f, 0.30f, 0xFF212121) // Seat
    mb.addBox(0f, 0.92f, 0.58f, 0.10f, 0.65f, 0.10f, 0xFFB0BEC5)
    mb.addBox(0f, 1.24f, 0.58f, 0.72f, 0.07f, 0.08f, 0xFF37474F) // Handlebar
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildMotorbike(): VehicleMeshSet {
    val mb = MeshBuilder(1536)
    // Sporty Wide Tires
    mb.addWheel(0f, 0.36f, 0.88f, 0.36f, 0.18f, 0xFF15181C)
    mb.addWheel(0f, 0.36f, -0.82f, 0.36f, 0.22f, 0xFF15181C)
    // Black Engine Core & Exhaust
    mb.addBox(0f, 0.56f, 0.02f, 0.38f, 0.42f, 0.95f, 0xFF263238)
    mb.addBox(0.24f, 0.44f, -0.58f, 0.10f, 0.12f, 0.78f, 0xFF90A4AE)
    // Crimson/Emerald Sport Fairing, Fuel Tank & Tail
    mb.addBox(0f, 0.86f, 0.28f, 0.42f, 0.38f, 0.65f, 0xFFD92B3A) // Tank
    mb.addBox(0f, 0.96f, 0.76f, 0.46f, 0.44f, 0.58f, 0xFFD92B3A) // Front Fairing
    mb.addBox(0f, 1.22f, 0.78f, 0.36f, 0.26f, 0.24f, 0xFF1E293B) // Visor
    mb.addBox(0f, 0.84f, -0.32f, 0.32f, 0.16f, 0.58f, 0xFF1E293B) // Rider Seat
    mb.addBox(0f, 0.94f, -0.78f, 0.30f, 0.18f, 0.42f, 0xFF008751) // Sport Tail
    // Handlebar & LED Headlight
    mb.addBox(0f, 1.12f, 0.54f, 0.78f, 0.07f, 0.08f, 0xFFCFD8DC)
    mb.addBox(0f, 0.96f, 1.07f, 0.32f, 0.16f, 0.08f, 0xFFE0F2FE)
    mb.addBox(0f, 0.96f, -1.00f, 0.22f, 0.10f, 0.06f, 0xFFFF1744)
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildRickshaw(): VehicleMeshSet {
    val mb = MeshBuilder(2048)
    // 3 Wheels (1 front, 2 back)
    mb.addWheel(0f, 0.45f, 1.15f, 0.44f, 0.12f, 0xFF1F2328)
    mb.addWheel(-0.78f, 0.45f, -0.75f, 0.44f, 0.12f, 0xFF1F2328)
    mb.addWheel(0.78f, 0.45f, -0.75f, 0.44f, 0.12f, 0xFF1F2328)
    // Frame & Pedaling Front
    mb.addBox(0f, 0.62f, 0.3f, 0.14f, 0.12f, 1.7f, 0xFF008751)
    mb.addBox(0f, 1.0f, 0.95f, 0.10f, 0.75f, 0.10f, 0xFFF4B400)
    mb.addBox(0f, 1.35f, 0.95f, 0.75f, 0.08f, 0.08f, 0xFFCFD8DC)
    mb.addBox(0f, 1.05f, 0.35f, 0.28f, 0.10f, 0.32f, 0xFF212121) // Puller seat
    // Passenger Carriage (Vibrant Red, Emerald & Gold)
    mb.addBox(0f, 0.72f, -0.65f, 1.35f, 0.35f, 1.1f, 0xFF008751)
    mb.addBox(0f, 1.1f, -0.82f, 1.25f, 0.45f, 0.55f, 0xFFD92B3A) // Red passenger cushion
    mb.addBox(0f, 1.38f, -1.12f, 1.35f, 0.85f, 0.16f, 0xFFF4B400) // Rickshaw art backplate
    // Iconic Folding Canopy Hood & Decorative Fringe
    mb.addBox(-0.62f, 1.65f, -0.75f, 0.08f, 1.1f, 0.08f, 0xFFF4B400)
    mb.addBox(0.62f, 1.65f, -0.75f, 0.08f, 1.1f, 0.08f, 0xFFF4B400)
    mb.addBox(0f, 2.20f, -0.68f, 1.38f, 0.22f, 1.15f, 0xFFD92B3A) // Crimson hood roof
    mb.addBox(0f, 2.24f, -0.68f, 0.55f, 0.24f, 1.17f, 0xFF008751) // Emerald stripe
    mb.addBox(0f, 2.08f, -0.10f, 1.40f, 0.10f, 0.08f, 0xFFF4B400) // Gold front tassel bar
    mb.addBox(0f, 1.15f, 1.15f, 0.22f, 0.22f, 0.14f, 0xFFFFF59D) // Front lamp
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildCng(): VehicleMeshSet {
    val mb = MeshBuilder(2048)
    val cngGreen = 0xFF1B7A43
    val yellowTop = 0xFFF4B400
    mb.addWheel(0f, 0.34f, 1.10f, 0.33f, 0.20f, 0xFF1B1F23)
    mb.addWheel(-0.72f, 0.34f, -0.78f, 0.33f, 0.20f, 0xFF1B1F23)
    mb.addWheel(0.72f, 0.34f, -0.78f, 0.33f, 0.20f, 0xFF1B1F23)
    // Lower Green Body
    mb.addBox(0f, 0.72f, -0.05f, 1.45f, 0.72f, 2.55f, cngGreen)
    mb.addBox(0f, 0.78f, 1.18f, 1.15f, 0.65f, 0.45f, cngGreen)
    // Windshield & Cage
    mb.addBox(0f, 1.45f, 0.92f, 1.18f, 0.65f, 0.10f, 0xFF90CAF9)
    mb.addBox(-0.66f, 1.45f, -0.7f, 0.08f, 0.85f, 0.9f, 0xFF263238)
    mb.addBox(0.66f, 1.45f, -0.7f, 0.08f, 0.85f, 0.9f, 0xFF263238)
    // Iconic Yellow Roof Canopy
    mb.addBox(0f, 1.90f, -0.10f, 1.48f, 0.22f, 2.35f, yellowTop)
    // Headlight
    mb.addBox(0f, 0.72f, 1.43f, 0.36f, 0.22f, 0.08f, 0xFFFFF59D)
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildCar(bodyColor: Long): VehicleMeshSet {
    val mb = MeshBuilder(2048)
    for (wx in listOf(-0.92f, 0.92f)) {
      for (wz in listOf(-1.25f, 1.25f)) {
        mb.addWheel(wx, 0.38f, wz, 0.38f, 0.24f, 0xFF1B1F23)
      }
    }
    mb.addBox(0f, 0.68f, 0f, 1.85f, 0.64f, 3.9f, bodyColor)
    mb.addBox(0f, 1.25f, -0.25f, 1.58f, 0.56f, 2.0f, 0xFF263238) // Cabin glass
    mb.addBox(0f, 1.54f, -0.25f, 1.52f, 0.10f, 1.8f, bodyColor)  // Roof
    // Headlights & Taillights
    mb.addBox(-0.62f, 0.72f, 1.96f, 0.34f, 0.18f, 0.08f, 0xFFFFF59D)
    mb.addBox(0.62f, 0.72f, 1.96f, 0.34f, 0.18f, 0.08f, 0xFFFFF59D)
    mb.addBox(-0.62f, 0.72f, -1.96f, 0.34f, 0.18f, 0.08f, 0xFFFF5252)
    mb.addBox(0.62f, 0.72f, -1.96f, 0.34f, 0.18f, 0.08f, 0xFFFF5252)
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildBus(): VehicleMeshSet {
    val mb = MeshBuilder(2048)
    for (wx in listOf(-1.12f, 1.12f)) {
      for (wz in listOf(-2.2f, 2.2f)) {
        mb.addWheel(wx, 0.48f, wz, 0.48f, 0.32f, 0xFF1B1F23)
      }
    }
    // Iconic Dhaka Red-Green Bus with roof AC pods, destination board & lights
    mb.addBox(0f, 1.45f, 0f, 2.35f, 2.1f, 6.8f, 0xFF008751)
    mb.addBox(0f, 0.85f, 0f, 2.38f, 0.55f, 6.84f, 0xFFD92B3A)
    mb.addBox(0f, 1.85f, 0.1f, 2.40f, 0.85f, 6.1f, 0xFF263238) // Windows
    mb.addBox(0f, 2.55f, 0f, 2.30f, 0.18f, 6.7f, 0xFFF5F5F5)
    mb.addBox(0f, 2.74f, 0.4f, 1.3f, 0.22f, 2.4f, 0xFFCFD8DC) // Roof AC unit
    mb.addBox(0f, 2.36f, 3.42f, 1.4f, 0.28f, 0.08f, 0xFFF4B400) // Route signboard
    mb.addBox(-0.82f, 0.65f, 3.42f, 0.36f, 0.22f, 0.08f, 0xFFFFF59D) // Left headlight
    mb.addBox(0.82f, 0.65f, 3.42f, 0.36f, 0.22f, 0.08f, 0xFFFFF59D) // Right headlight
    mb.addBox(-0.82f, 0.65f, -3.42f, 0.34f, 0.22f, 0.08f, 0xFFFF5252) // Left taillight
    mb.addBox(0.82f, 0.65f, -3.42f, 0.34f, 0.22f, 0.08f, 0xFFFF5252) // Right taillight
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildBoat(): VehicleMeshSet {
    val mb = MeshBuilder(1024)
    mb.addBox(0f, 0.35f, 0f, 1.85f, 0.65f, 4.4f, 0xFFF5F7F8)
    mb.addBox(0f, 0.72f, 0.2f, 1.65f, 0.22f, 3.8f, 0xFFE65100) // Orange racing stripe
    mb.addBox(0f, 1.05f, 0.55f, 1.35f, 0.55f, 0.8f, 0xFF263238) // Windshield
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildTank(): VehicleMeshSet {
    val mb = MeshBuilder(2048)
    val oliveArmor = 0xFF4B5B32
    val darkOlive = 0xFF364223
    val trackDark = 0xFF1B1E22
    // Left & Right Armored Caterpillar Treads
    mb.addBox(-1.32f, 0.42f, 0f, 0.58f, 0.78f, 4.9f, trackDark)
    mb.addBox(1.32f, 0.42f, 0f, 0.58f, 0.78f, 4.9f, trackDark)
    for (wz in listOf(-1.9f, -0.95f, 0f, 0.95f, 1.9f)) {
      mb.addWheel(-1.32f, 0.38f, wz, 0.36f, 0.62f, 0xFF2D3238)
      mb.addWheel(1.32f, 0.38f, wz, 0.36f, 0.62f, 0xFF2D3238)
    }
    // Lower & Upper Armored Hull
    mb.addBox(0f, 0.82f, 0f, 2.25f, 0.72f, 4.65f, oliveArmor)
    mb.addBox(0f, 1.18f, -0.8f, 2.05f, 0.24f, 2.2f, darkOlive) // Rear engine deck
    // Turret & Commander Hatch
    mb.addBox(0f, 1.52f, 0.15f, 1.72f, 0.68f, 2.25f, oliveArmor)
    mb.addBox(-0.35f, 1.92f, -0.15f, 0.56f, 0.18f, 0.56f, darkOlive)
    // Heavy 120mm Cannon Barrel pointing +Z
    mb.addBox(0f, 1.56f, 2.45f, 0.22f, 0.22f, 2.85f, darkOlive)
    mb.addBox(0f, 1.56f, 3.85f, 0.30f, 0.30f, 0.32f, 0xFF1F2429) // Muzzle brake
    // Front tactical headlight
    mb.addBox(-0.78f, 1.05f, 2.34f, 0.26f, 0.18f, 0.08f, 0xFFFFF59D)
    mb.addBox(0.78f, 1.05f, 2.34f, 0.26f, 0.18f, 0.08f, 0xFFFFF59D)
    return VehicleMeshSet(mb.buildGpuMesh())
  }

  private fun buildHelicopter(): VehicleMeshSet {
    val body = MeshBuilder(2048).apply {
      addBox(0f, 1.35f, 0.3f, 1.85f, 1.45f, 3.4f, 0xFF008751)
      addBox(0f, 1.45f, 1.4f, 1.65f, 1.05f, 1.3f, 0xFF81D4FA) // Cockpit glass
      addBox(0f, 1.45f, -2.5f, 0.45f, 0.45f, 3.2f, 0xFFD92B3A) // Tail boom
      addBox(0f, 1.85f, -4.0f, 0.20f, 1.1f, 0.55f, 0xFFF4B400) // Tail fin
      // Landing skids
      addBox(-0.95f, 0.15f, 0.2f, 0.12f, 0.12f, 3.4f, 0xFF455A64)
      addBox(0.95f, 0.15f, 0.2f, 0.12f, 0.12f, 3.4f, 0xFF455A64)
      addBox(-0.85f, 0.45f, -0.5f, 0.10f, 0.6f, 0.10f, 0xFF455A64)
      addBox(0.85f, 0.45f, -0.5f, 0.10f, 0.6f, 0.10f, 0xFF455A64)
      addBox(-0.85f, 0.45f, 1.0f, 0.10f, 0.6f, 0.10f, 0xFF455A64)
      addBox(0.85f, 0.45f, 1.0f, 0.10f, 0.6f, 0.10f, 0xFF455A64)
    }.buildGpuMesh()

    val rotor = MeshBuilder(512).apply {
      addCylinder(0f, 0f, 0f, 0.2f, 0.2f, 0.45f, 6, 0xFF263238)
      addBox(0f, 0.2f, 0f, 6.8f, 0.06f, 0.26f, 0xFF1C2226)
      addBox(0f, 0.2f, 0f, 0.26f, 0.06f, 6.8f, 0xFF1C2226)
    }.buildGpuMesh()

    return VehicleMeshSet(body, rotor)
  }

  private fun buildPlane(): VehicleMeshSet {
    val body = MeshBuilder(2048).apply {
      addWheel(0f, 0.35f, 1.8f, 0.30f, 0.18f, 0xFF1B1F23)
      addWheel(-1.1f, 0.35f, -0.4f, 0.32f, 0.20f, 0xFF1B1F23)
      addWheel(1.1f, 0.35f, -0.4f, 0.32f, 0.20f, 0xFF1B1F23)
      addBox(0f, 1.15f, 0f, 1.4f, 1.25f, 5.2f, 0xFFF5F7F8) // Fuselage
      addBox(0f, 1.25f, 0.8f, 1.32f, 0.65f, 1.5f, 0xFF81D4FA) // Cockpit
      addBox(0f, 1.45f, 0.1f, 8.6f, 0.16f, 1.5f, 0xFF008751) // Main wings
      addBox(0f, 1.35f, -2.3f, 3.0f, 0.14f, 0.8f, 0xFFD92B3A) // Tail wing
      addBox(0f, 2.15f, -2.3f, 0.18f, 1.5f, 0.9f, 0xFFD92B3A) // Vertical stabilizer
    }.buildGpuMesh()

    val prop = MeshBuilder(256).apply {
      addBox(0f, 0f, 0f, 2.2f, 0.18f, 0.08f, 0xFFF4B400)
    }.buildGpuMesh()

    return VehicleMeshSet(body, prop)
  }
}
