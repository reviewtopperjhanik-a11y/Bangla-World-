package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.DhakaWorldBuilder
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
  fun `terrain height and water detection match Padma Bridge and Bandarban`() {
    assertTrue(DhakaWorldBuilder.getTerrainHeight(0f, 126f) > 4.0f)
    assertFalse(DhakaWorldBuilder.isWaterAt(0f, 126f))
    assertTrue(DhakaWorldBuilder.isWaterAt(25f, 126f))
    assertTrue(DhakaWorldBuilder.getTerrainHeight(155f, -35f) > 10.0f)
  }

  @Test
  fun `catalog has landmarks, missions, properties, and achievements`() {
    assertTrue(BanglaWorldCatalog.landmarks.size >= 18)
    assertTrue(BanglaWorldCatalog.missions.size >= 10)
    assertTrue(BanglaWorldCatalog.properties.size >= 5)
    assertTrue(BanglaWorldCatalog.achievements.size >= 5)
    for (prop in BanglaWorldCatalog.properties) {
      assertFalse(DhakaWorldBuilder.isWaterAt(prop.x, prop.z))
    }
    val ids = BanglaWorldCatalog.landmarks.map { it.id }.toSet()
    assertTrue(ids.contains("rajshahi_puthia"))
    assertTrue(ids.contains("bogura_mahasthan"))
    assertTrue(ids.contains("rangpur_tajhat"))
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
