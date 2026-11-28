package com.example

import com.example.engine.DhakaWorldBuilder
import com.example.game.BanglaWorldCatalog
import com.example.game.WorldZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun expandedDhaka_hasZeroRoadBlockingCollidersAndDenseProps() {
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
    assertTrue("Expected expanded Dhaka Tong & tea stalls >= 25, got ${world.tongStalls.size}", world.tongStalls.size >= 25)
    assertTrue("Expected dynamic signs for ATMs/booths/stalls/posters >= 55, got ${world.signPlacements.size}", world.signPlacements.size >= 55)
    assertTrue("Expected expanded Dhaka alleys & roads >= 60, got ${world.roads.size}", world.roads.size >= 60)
    assertEquals(WorldZone.DHAKA, DhakaWorldBuilder.zoneForCoord(-325f, -135f))
    assertEquals(WorldZone.DHAKA, DhakaWorldBuilder.zoneForCoord(272f, 178f))
    assertEquals(WorldZone.NORTH_BENGAL, DhakaWorldBuilder.zoneForCoord(-460f, -55f))
    assertEquals(WorldZone.BANDARBAN_SYLHET, DhakaWorldBuilder.zoneForCoord(310f, 135f))
    assertFalse(DhakaWorldBuilder.isWaterAt(0f, 16f))
  }
}
