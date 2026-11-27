package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.Aabb2D
import com.example.engine.DhakaWorldBuilder
import com.example.engine.Math3D
import com.example.engine.Vec3
import com.example.game.BanglaWorldCatalog
import com.example.game.GamePersistence
import com.example.game.GitHubUpdater
import com.example.game.WorldZone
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
    // North Mawa approach ramp rises smoothly from y=0.0 at z=165 to y=8.5 at z=215
    assertEquals(0.0f, DhakaWorldBuilder.getTerrainHeight(0f, 165f), 0.1f)
    val midNorthRamp = DhakaWorldBuilder.getTerrainHeight(0f, 190f)
    assertTrue(midNorthRamp in 4.0f..4.5f)
    // Main span deck over Padma River
    assertEquals(8.5f, DhakaWorldBuilder.getTerrainHeight(0f, 290f), 0.1f)
    assertFalse(DhakaWorldBuilder.isWaterAt(0f, 290f))
    // South Jajira approach ramp descends smoothly back to ground at z=415
    val midSouthRamp = DhakaWorldBuilder.getTerrainHeight(0f, 390f)
    assertTrue(midSouthRamp in 4.0f..4.5f)
    assertEquals(0.0f, DhakaWorldBuilder.getTerrainHeight(0f, 415f), 0.1f)

    // Padma river water on sides, Sylhet Keane Bridge & Nilgiri mountains
    assertTrue(DhakaWorldBuilder.isWaterAt(25f, 290f))
    assertEquals(3.0f, DhakaWorldBuilder.getTerrainHeight(235f, -31f), 0.1f)
    assertTrue(DhakaWorldBuilder.getTerrainHeight(385f, 185f) > 15.0f)

    // Elevation-aware bridge guardrail blocks car on deck (y=8.5) but lets boat pass below (y=-0.25)
    val bridgeRail = Aabb2D(-7.8f, -6.4f, 214f, 366f, minY = 2.4f, maxY = 16f)
    val carOnDeck = Vec3(-6.8f, 8.5f, 290f)
    assertTrue(bridgeRail.pushOut(carOnDeck, 1.5f))
    val boatUnderBridge = Vec3(-6.8f, -0.25f, 290f)
    assertFalse(bridgeRail.pushOut(boatUnderBridge, 1.5f))
  }

  @Test
  fun `entity circle pushOut prevents vehicles from overlapping`() {
    val car = Vec3(0f, 0f, 0.5f)
    assertTrue(Math3D.pushOutCircle(car, 0f, 0f, 3.0f))
    assertTrue(Math3D.dist2D(car.x, car.z, 0f, 0f) >= 2.99f)
  }

  @Test
  fun `catalog has all real Bangladesh divisions, landmarks, missions, and properties`() {
    assertTrue(BanglaWorldCatalog.landmarks.size >= 22)
    assertTrue(BanglaWorldCatalog.missions.size >= 12)
    assertTrue(BanglaWorldCatalog.properties.size >= 7)
    assertTrue(BanglaWorldCatalog.achievements.size >= 5)
    for (prop in BanglaWorldCatalog.properties) {
      assertFalse(DhakaWorldBuilder.isWaterAt(prop.x, prop.z))
    }
    val ids = BanglaWorldCatalog.landmarks.map { it.id }.toSet()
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
