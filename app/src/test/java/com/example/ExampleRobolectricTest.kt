package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.Aabb2D
import com.example.engine.DhakaWorldBuilder
import com.example.engine.Math3D
import com.example.engine.SpatialColliderGrid
import com.example.engine.Vec3
import com.example.game.BanglaWorldCatalog
import com.example.game.GamePersistence
import com.example.game.GitHubUpdater
import com.example.game.WorldZone
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Bangla World", appName)
  }

  @Test
  fun `default persistence unlocks Dhaka only and initializes economy`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val saved = GamePersistence(context).loadState()
    assertTrue(saved.unlockedZones.contains(WorldZone.DHAKA))
    assertEquals(500, saved.taka)
    assertEquals(50, saved.coins)
    assertEquals(10, saved.gems)
    assertEquals(1, saved.level)
  }

  @Test
  fun `Padma Bridge ramps smoothly and boats pass under elevated span`() {
    // North Mawa approach ramp rises smoothly from y=0.0 at z=275 to y=10.5 at z=360
    assertEquals(0.0f, DhakaWorldBuilder.getTerrainHeight(0f, 275f), 0.1f)
    val midNorthRamp = DhakaWorldBuilder.getTerrainHeight(0f, 317.5f)
    assertTrue(midNorthRamp in 5.0f..5.5f)
    // Main span deck over Padma River
    assertEquals(10.5f, DhakaWorldBuilder.getTerrainHeight(0f, 495f), 0.1f)
    assertFalse(DhakaWorldBuilder.isWaterAt(0f, 495f))
    // South Jajira approach ramp descends smoothly back to ground at z=715
    val midSouthRamp = DhakaWorldBuilder.getTerrainHeight(0f, 672.5f)
    assertTrue(midSouthRamp in 5.0f..5.5f)
    assertEquals(0.0f, DhakaWorldBuilder.getTerrainHeight(0f, 715f), 0.1f)

    // Padma river water on sides, Sylhet Keane Bridge & Nilgiri mountains
    assertTrue(DhakaWorldBuilder.isWaterAt(40f, 495f))
    assertEquals(3.2f, DhakaWorldBuilder.getTerrainHeight(440f, -68f), 0.1f)
    assertTrue(DhakaWorldBuilder.getTerrainHeight(728f, 350f) > 20.0f)

    // Elevation-aware bridge guardrail blocks car on deck (y=10.5) but lets boat pass below (y=-0.25)
    val bridgeRail = Aabb2D(-7.9f, -6.7f, 359f, 631f, minY = 2.4f, maxY = 18f, blocksRoads = false)
    val carOnDeck = Vec3(-6.9f, 10.5f, 495f)
    assertTrue(bridgeRail.pushOut(carOnDeck, 1.5f))
    val boatUnderBridge = Vec3(-6.9f, -0.25f, 495f)
    assertFalse(bridgeRail.pushOut(boatUnderBridge, 1.5f))
  }

  @Test
  fun `road network has zero ground collider overlaps`() {
    val world = DhakaWorldBuilder.buildWorldData(includeExtraDetail = true)
    val groundColliders = world.colliders.filter { it.blocksRoads }
    val allRoads = BanglaWorldCatalog.roadNetwork + BanglaWorldCatalog.bridgeSpans
    val violations = mutableListOf<String>()

    for (box in groundColliders) {
      for (road in allRoads) {
        if (box.overlaps2D(road.minX, road.maxX, road.minZ, road.maxZ)) {
          violations.add("Collider(${box.minX}..${box.maxX}, ${box.minZ}..${box.maxZ}) overlaps road(${road.minX}..${road.maxX}, ${road.minZ}..${road.maxZ})")
        }
      }
    }
    assertTrue("Found road-blocking colliders: $violations", violations.isEmpty())
  }

  @Test
  fun `on-foot joystick moves right on screen when pushed right`() {
    // Camera faces -Z when camYawOffset == PI (so screen right is +X)
    val camYawOffset = PI.toFloat()
    val rightAngle = camYawOffset + atan2(-1f, 0f) // joyX = +1, joyY = 0
    assertTrue(sin(rightAngle) > 0.99f)

    val leftAngle = camYawOffset + atan2(1f, 0f) // joyX = -1, joyY = 0
    assertTrue(sin(leftAngle) < -0.99f)

    val forwardAngle = camYawOffset + atan2(0f, 1f) // joyX = 0, joyY = -1 (up)
    assertTrue(cos(forwardAngle) < -0.99f)
  }

  @Test
  fun `spatial collider grid pushes out overlapping entities`() {
    val grid = SpatialColliderGrid(
      listOf(Aabb2D(10f, 20f, 10f, 20f)),
      cellSize = 48f,
    )
    val pos = Vec3(15f, 0f, 10.2f)
    assertTrue(grid.pushOutAll(pos, 1.0f))
    assertTrue(pos.z <= 9.01f)
  }

  @Test
  fun `entity circle pushOut prevents vehicles from overlapping`() {
    val car = Vec3(0f, 0f, 0.5f)
    assertTrue(Math3D.pushOutCircle(car, 0f, 0f, 3.0f))
    assertTrue(Math3D.dist2D(car.x, car.z, 0f, 0f) >= 2.99f)
  }

  @Test
  fun `catalog has all real Bangladesh divisions, landmarks, missions, and properties`() {
    assertTrue(BanglaWorldCatalog.landmarks.size >= 26)
    assertTrue(BanglaWorldCatalog.missions.size >= 12)
    assertTrue(BanglaWorldCatalog.properties.size >= 7)
    assertTrue(BanglaWorldCatalog.achievements.size >= 5)
    for (prop in BanglaWorldCatalog.properties) {
      assertFalse(DhakaWorldBuilder.isWaterAt(prop.x, prop.z))
    }
    val ids = BanglaWorldCatalog.landmarks.map { it.id }.toSet()
    assertTrue(ids.contains("mymensingh_shashi"))
    assertTrue(ids.contains("cumilla_mainamati"))
    assertTrue(ids.contains("barishal_riverfront"))
    assertTrue(ids.contains("kuakata_beach"))
    assertTrue(ids.contains("rajshahi_puthia"))
    assertTrue(ids.contains("bogura_mahasthan"))
    assertTrue(ids.contains("rangpur_tajhat"))
    assertTrue(ids.contains("sylhet_keane"))
    assertTrue(ids.contains("sylhet_jaflong"))
    assertTrue(ids.contains("padma_bridge"))
    assertTrue(ids.contains("shat_gambuj"))
    assertTrue(ids.contains("chattogram_port"))
    assertTrue(ids.contains("saint_martin"))
  }

  @Test
  fun `github updater normalizes repo urls and compares versions`() {
    val updater = GitHubUpdater()
    assertEquals("alice/bangla-world", updater.normalizeRepoSlug("https://github.com/alice/bangla-world.git"))
    assertEquals("alice/bangla-world", updater.normalizeRepoSlug("alice/bangla-world/releases"))
    assertTrue(updater.isNewerVersion("1.0.2", "1.0.0"))
    assertTrue(updater.isNewerVersion("1.0.10", "1.0.2"))
    assertFalse(updater.isNewerVersion("1.0.0", "1.0.0"))
    assertFalse(updater.isNewerVersion("1.0.1", "1.0.2"))
  }
}
