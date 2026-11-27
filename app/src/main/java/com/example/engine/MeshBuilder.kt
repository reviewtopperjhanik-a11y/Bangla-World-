package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GpuMesh(private val vboId: Int, val vertexCount: Int) {
  fun draw(shader: ShaderProgram) {
    if (vertexCount == 0) return
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    val stride = 9 * 4
    if (shader.aPosLoc >= 0) {
      GLES20.glEnableVertexAttribArray(shader.aPosLoc)
      GLES20.glVertexAttribPointer(shader.aPosLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
    }
    if (shader.aNormalLoc >= 0) {
      GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
      GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
    }
    if (shader.aColorLoc >= 0) {
      GLES20.glEnableVertexAttribArray(shader.aColorLoc)
      GLES20.glVertexAttribPointer(shader.aColorLoc, 3, GLES20.GL_FLOAT, false, stride, 6 * 4)
    }
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  fun dispose() {
    GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
  }
}

class MeshBuilder(initialCapacityFloats: Int = 8192) {
  private var data = FloatArray(initialCapacityFloats)
  private var size = 0

  private fun ensureCapacity(extra: Int) {
    if (size + extra > data.size) {
      data = data.copyOf(maxOf(data.size * 2, size + extra))
    }
  }

  private fun pushVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
    ensureCapacity(9)
    data[size++] = x
    data[size++] = y
    data[size++] = z
    data[size++] = nx
    data[size++] = ny
    data[size++] = nz
    data[size++] = r
    data[size++] = g
    data[size++] = b
  }

  fun addTriangle(
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    x3: Float, y3: Float, z3: Float,
    colorHex: Long,
  ) {
    val ux = x2 - x1
    val uy = y2 - y1
    val uz = z2 - z1
    val vx = x3 - x1
    val vy = y3 - y1
    val vz = z3 - z1
    var nx = uy * vz - uz * vy
    var ny = uz * vx - ux * vz
    var nz = ux * vy - uy * vx
    val len = sqrt(nx * nx + ny * ny + nz * nz)
    if (len > 1e-6f) {
      nx /= len
      ny /= len
      nz /= len
    } else {
      ny = 1f
    }
    val c = Math3D.colorToRgb(colorHex)
    pushVertex(x1, y1, z1, nx, ny, nz, c[0], c[1], c[2])
    pushVertex(x2, y2, z2, nx, ny, nz, c[0], c[1], c[2])
    pushVertex(x3, y3, z3, nx, ny, nz, c[0], c[1], c[2])
  }

  fun addQuad(
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    x3: Float, y3: Float, z3: Float,
    x4: Float, y4: Float, z4: Float,
    colorHex: Long,
  ) {
    addTriangle(x1, y1, z1, x2, y2, z2, x3, y3, z3, colorHex)
    addTriangle(x1, y1, z1, x3, y3, z3, x4, y4, z4, colorHex)
  }

  fun addBox(
    cx: Float,
    cy: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    colorHex: Long,
    yawRad: Float = 0f,
  ) {
    val hx = sx * 0.5f
    val hy = sy * 0.5f
    val hz = sz * 0.5f
    val c = cos(yawRad)
    val s = sin(yawRad)

    fun tx(lx: Float, lz: Float) = cx + lx * c + lz * s
    fun tz(lx: Float, lz: Float) = cz - lx * s + lz * c

    val y0 = cy - hy
    val y1 = cy + hy

    val p000x = tx(-hx, -hz); val p000z = tz(-hx, -hz)
    val p100x = tx(hx, -hz); val p100z = tz(hx, -hz)
    val p101x = tx(hx, hz); val p101z = tz(hx, hz)
    val p001x = tx(-hx, hz); val p001z = tz(-hx, hz)

    // Front (+Z)
    addQuad(p001x, y0, p001z, p101x, y0, p101z, p101x, y1, p101z, p001x, y1, p001z, colorHex)
    // Back (-Z)
    addQuad(p100x, y0, p100z, p000x, y0, p000z, p000x, y1, p000z, p100x, y1, p100z, colorHex)
    // Right (+X)
    addQuad(p101x, y0, p101z, p100x, y0, p100z, p100x, y1, p100z, p101x, y1, p101z, colorHex)
    // Left (-X)
    addQuad(p000x, y0, p000z, p001x, y0, p001z, p001x, y1, p001z, p000x, y1, p000z, colorHex)
    // Top (+Y)
    addQuad(p001x, y1, p001z, p101x, y1, p101z, p100x, y1, p100z, p000x, y1, p000z, colorHex)
    // Bottom (-Y)
    addQuad(p000x, y0, p000z, p100x, y0, p100z, p101x, y0, p101z, p001x, y0, p001z, colorHex)
  }

  fun addCylinder(
    cx: Float,
    cy: Float,
    cz: Float,
    radiusTop: Float,
    radiusBottom: Float,
    height: Float,
    segments: Int,
    colorHex: Long,
  ) {
    val hy = height * 0.5f
    val y0 = cy - hy
    val y1 = cy + hy
    for (i in 0 until segments) {
      val a0 = (2.0 * PI * i / segments).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)

      val bx0 = cx + radiusBottom * c0; val bz0 = cz + radiusBottom * s0
      val bx1 = cx + radiusBottom * c1; val bz1 = cz + radiusBottom * s1
      val tx0 = cx + radiusTop * c0; val tz0 = cz + radiusTop * s0
      val tx1 = cx + radiusTop * c1; val tz1 = cz + radiusTop * s1

      addQuad(bx1, y0, bz1, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz1, colorHex)
      if (radiusTop > 0.001f) {
        addTriangle(cx, y1, cz, tx1, y1, tz1, tx0, y1, tz0, colorHex)
      }
      if (radiusBottom > 0.001f) {
        addTriangle(cx, y0, cz, bx0, y0, bz0, bx1, y0, bz1, colorHex)
      }
    }
  }

  fun addCone(cx: Float, cy: Float, cz: Float, radius: Float, height: Float, segments: Int, colorHex: Long) {
    addCylinder(cx, cy, cz, 0f, radius, height, segments, colorHex)
  }

  fun addDome(cx: Float, cy: Float, cz: Float, radius: Float, segments: Int, rings: Int, colorHex: Long) {
    for (r in 0 until rings) {
      val phi0 = (PI * 0.5 * r / rings).toFloat()
      val phi1 = (PI * 0.5 * (r + 1) / rings).toFloat()
      val y0 = cy + radius * sin(phi0)
      val y1 = cy + radius * sin(phi1)
      val rad0 = radius * cos(phi0)
      val rad1 = radius * cos(phi1)
      for (i in 0 until segments) {
        val a0 = (2.0 * PI * i / segments).toFloat()
        val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
        val x00 = cx + rad0 * cos(a0); val z00 = cz + rad0 * sin(a0)
        val x01 = cx + rad0 * cos(a1); val z01 = cz + rad0 * sin(a1)
        val x10 = cx + rad1 * cos(a0); val z10 = cz + rad1 * sin(a0)
        val x11 = cx + rad1 * cos(a1); val z11 = cz + rad1 * sin(a1)
        addQuad(x01, y0, z01, x00, y0, z00, x10, y1, z10, x11, y1, z11, colorHex)
      }
    }
  }

  fun addWheel(cx: Float, cy: Float, cz: Float, radius: Float, width: Float, colorHex: Long, rimHex: Long = 0xFFD0D5DD) {
    // Stylized octagonal wheel oriented along X axis (rolling forward on Z)
    val segs = 10
    val hw = width * 0.5f
    for (i in 0 until segs) {
      val a0 = (2.0 * PI * i / segs).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segs).toFloat()
      val y0 = cy + radius * sin(a0); val z0 = cz + radius * cos(a0)
      val y1 = cy + radius * sin(a1); val z1 = cz + radius * cos(a1)
      addQuad(cx - hw, y0, z0, cx + hw, y0, z0, cx + hw, y1, z1, cx - hw, y1, z1, colorHex)
      addTriangle(cx + hw, cy, cz, cx + hw, y1, z1, cx + hw, y0, z0, rimHex)
      addTriangle(cx - hw, cy, cz, cx - hw, y0, z0, cx - hw, y1, z1, rimHex)
    }
  }

  /**
   * Builds a sloped roadway slab along the Z axis from (z0, y0) to (z1, y1).
   */
  fun addRampZ(
    cx: Float,
    width: Float,
    z0: Float,
    y0: Float,
    z1: Float,
    y1: Float,
    thickness: Float,
    colorHex: Long,
  ) {
    val hw = width * 0.5f
    val xL = cx - hw
    val xR = cx + hw
    val minZ = minOf(z0, z1)
    val maxZ = maxOf(z0, z1)
    val yAtMin = if (z0 <= z1) y0 else y1
    val yAtMax = if (z0 <= z1) y1 else y0

    // Top deck
    addQuad(xL, yAtMax, maxZ, xR, yAtMax, maxZ, xR, yAtMin, minZ, xL, yAtMin, minZ, colorHex)
    // Bottom face
    addQuad(xL, yAtMin - thickness, minZ, xR, yAtMin - thickness, minZ, xR, yAtMax - thickness, maxZ, xL, yAtMax - thickness, maxZ, colorHex)
    // Left side (-X)
    addQuad(xL, yAtMin - thickness, minZ, xL, yAtMax - thickness, maxZ, xL, yAtMax, maxZ, xL, yAtMin, minZ, colorHex)
    // Right side (+X)
    addQuad(xR, yAtMax - thickness, maxZ, xR, yAtMin - thickness, minZ, xR, yAtMin, minZ, xR, yAtMax, maxZ, colorHex)
    // End caps
    addQuad(xL, yAtMax - thickness, maxZ, xR, yAtMax - thickness, maxZ, xR, yAtMax, maxZ, xL, yAtMax, maxZ, colorHex)
    addQuad(xR, yAtMin - thickness, minZ, xL, yAtMin - thickness, minZ, xL, yAtMin, minZ, xR, yAtMin, minZ, colorHex)
  }

  /**
   * Builds a sloped roadway slab along the X axis from (x0, y0) to (x1, y1).
   */
  fun addRampX(
    cz: Float,
    width: Float,
    x0: Float,
    y0: Float,
    x1: Float,
    y1: Float,
    thickness: Float,
    colorHex: Long,
  ) {
    val hw = width * 0.5f
    val zB = cz - hw
    val zF = cz + hw
    val minX = minOf(x0, x1)
    val maxX = maxOf(x0, x1)
    val yAtMin = if (x0 <= x1) y0 else y1
    val yAtMax = if (x0 <= x1) y1 else y0

    // Top deck
    addQuad(minX, yAtMin, zF, maxX, yAtMax, zF, maxX, yAtMax, zB, minX, yAtMin, zB, colorHex)
    // Bottom face
    addQuad(minX, yAtMin - thickness, zB, maxX, yAtMax - thickness, zB, maxX, yAtMax - thickness, zF, minX, yAtMin - thickness, zF, colorHex)
    // Front side (+Z)
    addQuad(minX, yAtMin - thickness, zF, maxX, yAtMax - thickness, zF, maxX, yAtMax, zF, minX, yAtMin, zF, colorHex)
    // Back side (-Z)
    addQuad(maxX, yAtMax - thickness, zB, minX, yAtMin - thickness, zB, minX, yAtMin, zB, maxX, yAtMax, zB, colorHex)
    // End caps
    addQuad(maxX, yAtMax - thickness, zF, maxX, yAtMax - thickness, zB, maxX, yAtMax, zB, maxX, yAtMax, zF, colorHex)
    addQuad(minX, yAtMin - thickness, zB, minX, yAtMin - thickness, zF, minX, yAtMin, zF, minX, yAtMin, zB, colorHex)
  }

  fun buildGpuMesh(): GpuMesh {
    val vertexCount = size / 9
    val vboIds = IntArray(1)
    GLES20.glGenBuffers(1, vboIds, 0)
    val vboId = vboIds[0]
    val bb = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder())
    val fb: FloatBuffer = bb.asFloatBuffer()
    fb.put(data, 0, size)
    fb.position(0)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, size * 4, fb, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    return GpuMesh(vboId, vertexCount)
  }
}
