package com.example.engine

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f)

data class Aabb2D(
  val minX: Float,
  val maxX: Float,
  val minZ: Float,
  val maxZ: Float,
  val minY: Float = -10f,
  val maxY: Float = 100f,
) {
  fun contains(x: Float, z: Float, pad: Float = 0.6f, y: Float = 0f): Boolean {
    if (y + 1.6f < minY || y > maxY) return false
    return x >= minX - pad && x <= maxX + pad && z >= minZ - pad && z <= maxZ + pad
  }

  /**
   * Resolves circle vs AABB penetration on XZ plane.
   * Returns true if collision occurred.
   */
  fun pushOut(pos: Vec3, pad: Float = 0.6f): Boolean {
    if (pos.y + 1.6f < minY || pos.y > maxY) return false
    val closestX = pos.x.coerceIn(minX, maxX)
    val closestZ = pos.z.coerceIn(minZ, maxZ)
    val dx = pos.x - closestX
    val dz = pos.z - closestZ
    val distSq = dx * dx + dz * dz

    if (distSq >= pad * pad) return false

    if (distSq > 1e-6f) {
      val dist = hypot(dx, dz)
      val overlap = pad - dist
      pos.x += (dx / dist) * overlap
      pos.z += (dz / dist) * overlap
      return true
    }

    // Center is inside the box: push out along nearest edge
    val dLeft = abs(pos.x - (minX - pad))
    val dRight = abs((maxX + pad) - pos.x)
    val dBack = abs(pos.z - (minZ - pad))
    val dFront = abs((maxZ + pad) - pos.z)
    val m = minOf(dLeft, dRight, dBack, dFront)
    when (m) {
      dLeft -> pos.x = minX - pad
      dRight -> pos.x = maxX + pad
      dBack -> pos.z = minZ - pad
      else -> pos.z = maxZ + pad
    }
    return true
  }
}

object Math3D {
  fun dist2D(x1: Float, z1: Float, x2: Float, z2: Float): Float = hypot(x2 - x1, z2 - z1)

  fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

  fun lerpAngle(a: Float, b: Float, t: Float): Float {
    var diff = (b - a) % (2f * Math.PI.toFloat())
    if (diff > Math.PI) diff -= (2f * Math.PI.toFloat())
    if (diff < -Math.PI) diff += (2f * Math.PI.toFloat())
    return a + diff * t.coerceIn(0f, 1f)
  }

  fun angleTo(x1: Float, z1: Float, x2: Float, z2: Float): Float {
    return atan2(x2 - x1, z2 - z1)
  }

  fun colorToRgb(hex: Long): FloatArray {
    val r = ((hex shr 16) and 0xFF) / 255f
    val g = ((hex shr 8) and 0xFF) / 255f
    val b = (hex and 0xFF) / 255f
    return floatArrayOf(r, g, b)
  }

  fun rotateY(x: Float, z: Float, yaw: Float): Pair<Float, Float> {
    val c = cos(yaw)
    val s = sin(yaw)
    return Pair(x * c + z * s, -x * s + z * c)
  }

  /**
   * Pushes [mover] out of a stationary circle at (obsX, obsZ) with combined radius.
   * Returns true if overlap happened.
   */
  fun pushOutCircle(
    mover: Vec3,
    obsX: Float,
    obsZ: Float,
    combinedRadius: Float,
  ): Boolean {
    val dx = mover.x - obsX
    val dz = mover.z - obsZ
    val distSq = dx * dx + dz * dz
    if (distSq >= combinedRadius * combinedRadius) return false
    if (distSq < 1e-6f) {
      mover.x += combinedRadius
      return true
    }
    val dist = hypot(dx, dz)
    val overlap = combinedRadius - dist
    mover.x += (dx / dist) * overlap
    mover.z += (dz / dist) * overlap
    return true
  }
}
