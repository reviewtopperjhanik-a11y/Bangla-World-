package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

enum class StaticPartRole {
  BODY,
  WHEEL_FRONT,
  WHEEL_REAR,
}

class GlbStaticPreparedPart(
  val name: String,
  val role: StaticPartRole,
  val isLightMaterial: Boolean,
  val posNorm: FloatArray, // 6 floats per vertex: x, y, z, nx, ny, nz
  val uvs: FloatArray,     // 2 floats per vertex: u, v
  val indices: ShortArray?,
  val vertexCount: Int,
  val textureIdx: Int,
  val pivotX: Float,
  val pivotY: Float,
  val pivotZ: Float,
)

class GlbStaticPreparedAsset(
  val parts: List<GlbStaticPreparedPart>,
  val textures: List<GlbCpuTexture>,
  val minX: Float,
  val maxX: Float,
  val minY: Float,
  val maxY: Float,
  val minZ: Float,
  val maxZ: Float,
)

private class GlbStaticGpuPart(
  val prep: GlbStaticPreparedPart,
  val posNormVbo: Int,
  val uvVbo: Int,
  val indexVbo: Int,
  val indexCount: Int,
) {
  fun dispose() {
    val ids = if (indexVbo != 0) intArrayOf(posNormVbo, uvVbo, indexVbo) else intArrayOf(posNormVbo, uvVbo)
    GLES20.glDeleteBuffers(ids.size, ids, 0)
  }
}

class GlbStaticModel private constructor(
  private val asset: GlbStaticPreparedAsset,
  private val gpuParts: List<GlbStaticGpuPart>,
  private val glTextureIds: IntArray,
) {
  private val partModelMat = FloatArray(16)
  private val partMvpMat = FloatArray(16)
  private val tmpMat = FloatArray(16)

  val width: Float get() = asset.maxX - asset.minX
  val height: Float get() = asset.maxY - asset.minY
  val length: Float get() = asset.maxZ - asset.minZ

  fun draw(
    shader: TexturedShaderProgram,
    baseModelMatrix: FloatArray,
    vpMatrix: FloatArray,
    baseEmissive: Float,
    lightEmissive: Float,
    wheelSpinDeg: Float = 0f,
    frontSteerDeg: Float = 0f,
  ) {
    var lastTexId = -1
    var lastEmissive = Float.NaN
    GLES20.glEnableVertexAttribArray(shader.aPosLoc)
    GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
    GLES20.glEnableVertexAttribArray(shader.aUvLoc)

    for (gpuPart in gpuParts) {
      val prep = gpuPart.prep
      val texId = glTextureIds[prep.textureIdx]
      if (texId != lastTexId) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        lastTexId = texId
      }
      val partEmissive = if (prep.isLightMaterial) lightEmissive else baseEmissive
      if (partEmissive != lastEmissive) {
        GLES20.glUniform1f(shader.uEmissiveLoc, partEmissive)
        lastEmissive = partEmissive
      }

      when (prep.role) {
        StaticPartRole.BODY -> {
          System.arraycopy(baseModelMatrix, 0, partModelMat, 0, 16)
        }
        StaticPartRole.WHEEL_REAR -> {
          if (abs(wheelSpinDeg) > 0.01f) {
            System.arraycopy(baseModelMatrix, 0, tmpMat, 0, 16)
            Matrix.translateM(tmpMat, 0, 0f, prep.pivotY, prep.pivotZ)
            Matrix.rotateM(tmpMat, 0, wheelSpinDeg, 1f, 0f, 0f)
            Matrix.translateM(tmpMat, 0, 0f, -prep.pivotY, -prep.pivotZ)
            System.arraycopy(tmpMat, 0, partModelMat, 0, 16)
          } else {
            System.arraycopy(baseModelMatrix, 0, partModelMat, 0, 16)
          }
        }
        StaticPartRole.WHEEL_FRONT -> {
          if (abs(wheelSpinDeg) > 0.01f || abs(frontSteerDeg) > 0.01f) {
            System.arraycopy(baseModelMatrix, 0, tmpMat, 0, 16)
            Matrix.translateM(tmpMat, 0, prep.pivotX, prep.pivotY, prep.pivotZ)
            if (abs(frontSteerDeg) > 0.01f) {
              Matrix.rotateM(tmpMat, 0, frontSteerDeg, 0f, 1f, 0f)
            }
            if (abs(wheelSpinDeg) > 0.01f) {
              Matrix.rotateM(tmpMat, 0, wheelSpinDeg, 1f, 0f, 0f)
            }
            Matrix.translateM(tmpMat, 0, -prep.pivotX, -prep.pivotY, -prep.pivotZ)
            System.arraycopy(tmpMat, 0, partModelMat, 0, 16)
          } else {
            System.arraycopy(baseModelMatrix, 0, partModelMat, 0, 16)
          }
        }
      }

      Matrix.multiplyMM(partMvpMat, 0, vpMatrix, 0, partModelMat, 0)
      GLES20.glUniformMatrix4fv(shader.uMvpLoc, 1, false, partMvpMat, 0)
      GLES20.glUniformMatrix4fv(shader.uModelLoc, 1, false, partModelMat, 0)

      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gpuPart.posNormVbo)
      GLES20.glVertexAttribPointer(shader.aPosLoc, 3, GLES20.GL_FLOAT, false, 24, 0)
      GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, 24, 12)

      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gpuPart.uvVbo)
      GLES20.glVertexAttribPointer(shader.aUvLoc, 2, GLES20.GL_FLOAT, false, 8, 0)

      if (gpuPart.indexVbo != 0) {
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, gpuPart.indexVbo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, gpuPart.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
      } else {
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, prep.vertexCount)
      }
    }

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    GLES20.glDisableVertexAttribArray(shader.aPosLoc)
    GLES20.glDisableVertexAttribArray(shader.aNormalLoc)
    GLES20.glDisableVertexAttribArray(shader.aUvLoc)
  }

  fun dispose() {
    gpuParts.forEach { it.dispose() }
    if (glTextureIds.isNotEmpty()) {
      GLES20.glDeleteTextures(glTextureIds.size, glTextureIds, 0)
    }
  }

  companion object {
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    fun prepareFromAsset(
      context: Context,
      assetPath: String,
      uniformScale: Float = 1f,
      yawOffsetDeg: Float = 0f,
      groundAlign: Boolean = true,
    ): GlbStaticPreparedAsset? {
      return try {
        val bytes = context.assets.open(assetPath).use { it.readBytes() }
        parseStaticGlbBytes(bytes, uniformScale, yawOffsetDeg, groundAlign)
      } catch (t: Throwable) {
        Log.e("BanglaWorldGL", "Failed to load static GLB $assetPath: ${t.message}", t)
        null
      }
    }

    fun uploadToGpu(prepared: GlbStaticPreparedAsset): GlbStaticModel {
      val texIds = IntArray(prepared.textures.size)
      GLES20.glGenTextures(texIds.size, texIds, 0)
      prepared.textures.forEachIndexed { idx, tex ->
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[idx])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        val bmp = tex.bitmap
        if (bmp != null) {
          GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
          GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
          GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
          bmp.recycle()
          tex.bitmap = null
        } else {
          GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
          val px = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
            put(((tex.fallbackColorRgb shr 16) and 0xFF).toByte())
            put(((tex.fallbackColorRgb shr 8) and 0xFF).toByte())
            put((tex.fallbackColorRgb and 0xFF).toByte())
            put(((tex.fallbackColorRgb ushr 24) and 0xFF).toByte())
            position(0)
          }
          GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, 1, 1, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, px)
        }
      }
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

      val gpuParts = prepared.parts.map { p ->
        val hasIndices = p.indices != null && p.indices.isNotEmpty()
        val vboCount = if (hasIndices) 3 else 2
        val vbos = IntArray(vboCount)
        GLES20.glGenBuffers(vboCount, vbos, 0)

        val pnBuf: FloatBuffer = ByteBuffer.allocateDirect(p.posNorm.size * 4)
          .order(ByteOrder.nativeOrder())
          .asFloatBuffer()
          .apply {
            put(p.posNorm)
            position(0)
          }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbos[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, p.posNorm.size * 4, pnBuf, GLES20.GL_STATIC_DRAW)

        val uvBuf: FloatBuffer = ByteBuffer.allocateDirect(p.uvs.size * 4)
          .order(ByteOrder.nativeOrder())
          .asFloatBuffer()
          .apply {
            put(p.uvs)
            position(0)
          }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbos[1])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, p.uvs.size * 4, uvBuf, GLES20.GL_STATIC_DRAW)

        var idxVbo = 0
        var idxCount = 0
        if (hasIndices) {
          val indices = p.indices!!
          val idxBuf: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply {
              put(indices)
              position(0)
            }
          idxVbo = vbos[2]
          idxCount = indices.size
          GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, idxVbo)
          GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, idxBuf, GLES20.GL_STATIC_DRAW)
          GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        GlbStaticGpuPart(p, vbos[0], vbos[1], idxVbo, idxCount)
      }

      return GlbStaticModel(prepared, gpuParts, texIds)
    }

    private fun parseStaticGlbBytes(
      bytes: ByteArray,
      uniformScale: Float,
      yawOffsetDeg: Float,
      groundAlign: Boolean,
    ): GlbStaticPreparedAsset {
      val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
      val magic = header.getInt()
      val version = header.getInt()
      val totalLength = header.getInt()
      require(magic == GLB_MAGIC && version == 2) { "Unsupported static GLB header" }

      var jsonString: String? = null
      var binBytes: ByteArray? = null
      var offset = 12
      while (offset + 8 <= minOf(totalLength, bytes.size)) {
        header.position(offset)
        val chunkLen = header.getInt()
        val chunkType = header.getInt()
        val dataStart = offset + 8
        if (chunkType == CHUNK_JSON) {
          jsonString = String(bytes, dataStart, chunkLen, Charsets.UTF_8)
        } else if (chunkType == CHUNK_BIN) {
          binBytes = bytes.copyOfRange(dataStart, dataStart + chunkLen)
        }
        offset = dataStart + chunkLen
      }
      val root = JSONObject(requireNotNull(jsonString) { "Missing JSON chunk" })
      val bin = requireNotNull(binBytes) { "Missing BIN chunk" }
      val binBuf = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)

      val bufferViews = root.getJSONArray("bufferViews")
      val accessors = root.getJSONArray("accessors")
      val nodesArr = root.getJSONArray("nodes")
      val nodeCount = nodesArr.length()

      val nodeParent = IntArray(nodeCount) { -1 }
      val localMats = FloatArray(nodeCount * 16)
      for (i in 0 until nodeCount) {
        val nd = nodesArr.getJSONObject(i)
        nd.optJSONArray("children")?.let { ch ->
          for (c in 0 until ch.length()) {
            nodeParent[ch.getInt(c)] = i
          }
        }
        val mOff = i * 16
        if (nd.has("matrix")) {
          val mArr = nd.getJSONArray("matrix")
          for (k in 0 until 16) localMats[mOff + k] = mArr.getDouble(k).toFloat()
        } else {
          val mat = FloatArray(16)
          Matrix.setIdentityM(mat, 0)
          nd.optJSONArray("translation")?.let { t ->
            Matrix.translateM(mat, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
          }
          nd.optJSONArray("rotation")?.let { r ->
            val rotMat = quatToMat4(
              r.getDouble(0).toFloat(),
              r.getDouble(1).toFloat(),
              r.getDouble(2).toFloat(),
              r.getDouble(3).toFloat(),
            )
            val tmp = FloatArray(16)
            Matrix.multiplyMM(tmp, 0, mat, 0, rotMat, 0)
            System.arraycopy(tmp, 0, mat, 0, 16)
          }
          nd.optJSONArray("scale")?.let { s ->
            Matrix.scaleM(mat, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
          }
          System.arraycopy(mat, 0, localMats, mOff, 16)
        }
      }

      // Topological sort
      val nodeOrder = IntArray(nodeCount)
      val visited = BooleanArray(nodeCount)
      var cursor = 0
      fun visit(idx: Int) {
        if (visited[idx]) return
        val p = nodeParent[idx]
        if (p >= 0 && !visited[p]) visit(p)
        visited[idx] = true
        nodeOrder[cursor++] = idx
      }
      for (i in 0 until nodeCount) visit(i)

      val rootAdjust = FloatArray(16)
      Matrix.setIdentityM(rootAdjust, 0)
      if (abs(yawOffsetDeg) > 0.001f) {
        Matrix.rotateM(rootAdjust, 0, yawOffsetDeg, 0f, 1f, 0f)
      }
      if (abs(uniformScale - 1f) > 0.0001f) {
        Matrix.scaleM(rootAdjust, 0, uniformScale, uniformScale, uniformScale)
      }

      val globalMats = FloatArray(nodeCount * 16)
      for (idx in nodeOrder) {
        val p = nodeParent[idx]
        val off = idx * 16
        if (p < 0) {
          Matrix.multiplyMM(globalMats, off, rootAdjust, 0, localMats, off)
        } else {
          Matrix.multiplyMM(globalMats, off, globalMats, p * 16, localMats, off)
        }
      }

      // Materials & Textures (supporting both baseColorTexture and baseColorFactor)
      val materialsArr = root.optJSONArray("materials") ?: JSONArray()
      val texturesArr = root.optJSONArray("textures") ?: JSONArray()
      val imagesArr = root.optJSONArray("images") ?: JSONArray()

      val cpuTextures = mutableListOf(GlbCpuTexture(1, 1, null, 0xFFFFFFFF.toInt()))
      val imgIdxToCpuTexIdx = HashMap<Int, Int>()
      val matToTexIdx = IntArray(materialsArr.length()) { 0 }
      val matSkip = BooleanArray(materialsArr.length()) { false }
      val matIsLight = BooleanArray(materialsArr.length()) { false }

      for (mi in 0 until materialsArr.length()) {
        val mat = materialsArr.getJSONObject(mi)
        val matName = mat.optString("name", "").lowercase()
        matIsLight[mi] = matName.contains("headlight") ||
          matName.contains("brakelight") ||
          matName.contains("taillight") ||
          matName.contains("emissive") ||
          matName.contains("lamp")
        val pbr = mat.optJSONObject("pbrMetallicRoughness")
        val factor = pbr?.optJSONArray("baseColorFactor")
        val rLin = factor?.optDouble(0, 1.0)?.toFloat() ?: 1f
        val gLin = factor?.optDouble(1, 1.0)?.toFloat() ?: 1f
        val bLin = factor?.optDouble(2, 1.0)?.toFloat() ?: 1f
        val aFactor = factor?.optDouble(3, 1.0)?.toFloat() ?: 1f
        if (aFactor < 0.05f) {
          matSkip[mi] = true
          continue
        }
        val bct = pbr?.optJSONObject("baseColorTexture")
        if (bct != null) {
          val texIdx = bct.getInt("index")
          val imgIdx = texturesArr.getJSONObject(texIdx).getInt("source")
          val existing = imgIdxToCpuTexIdx[imgIdx]
          if (existing != null) {
            matToTexIdx[mi] = existing
          } else {
            val imgObj = imagesArr.getJSONObject(imgIdx)
            val bv = bufferViews.getJSONObject(imgObj.getInt("bufferView"))
            val bvOff = bv.optInt("byteOffset", 0)
            val bvLen = bv.getInt("byteLength")
            val bmp = decodeScaledBitmap(bin, bvOff, bvLen, maxDim = 512)
            val newIdx = cpuTextures.size
            cpuTextures.add(GlbCpuTexture(bmp?.width ?: 1, bmp?.height ?: 1, bmp, 0xFFFFFFFF.toInt()))
            imgIdxToCpuTexIdx[imgIdx] = newIdx
            matToTexIdx[mi] = newIdx
          }
        } else {
          val rByte = (rLin.coerceIn(0f, 1f).pow(1f / 2.2f) * 255f + 0.5f).toInt().coerceIn(0, 255)
          val gByte = (gLin.coerceIn(0f, 1f).pow(1f / 2.2f) * 255f + 0.5f).toInt().coerceIn(0, 255)
          val bByte = (bLin.coerceIn(0f, 1f).pow(1f / 2.2f) * 255f + 0.5f).toInt().coerceIn(0, 255)
          val aByte = (aFactor.coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
          val argb = (aByte shl 24) or (rByte shl 16) or (gByte shl 8) or bByte
          val newIdx = cpuTextures.size
          cpuTextures.add(GlbCpuTexture(1, 1, null, argb))
          matToTexIdx[mi] = newIdx
        }
      }

      // Traverse mesh-bearing nodes in scene
      val meshesArr = root.getJSONArray("meshes")
      val parts = mutableListOf<GlbStaticPreparedPart>()
      val invMat = FloatArray(16)
      val normMat = FloatArray(16)

      var globalMinX = Float.POSITIVE_INFINITY
      var globalMaxX = Float.NEGATIVE_INFINITY
      var globalMinY = Float.POSITIVE_INFINITY
      var globalMaxY = Float.NEGATIVE_INFINITY
      var globalMinZ = Float.POSITIVE_INFINITY
      var globalMaxZ = Float.NEGATIVE_INFINITY

      for (ni in 0 until nodeCount) {
        val nd = nodesArr.getJSONObject(ni)
        if (!nd.has("mesh")) continue
        val nodeName = nd.optString("name", "part_$ni")
        val lowerName = nodeName.lowercase()
        val role = when {
          lowerName.contains("wheel") && lowerName.contains("front") -> StaticPartRole.WHEEL_FRONT
          lowerName.contains("wheel") -> StaticPartRole.WHEEL_REAR
          else -> StaticPartRole.BODY
        }

        val mOff = ni * 16
        val hasInv = Matrix.invertM(invMat, 0, globalMats, mOff)
        if (hasInv) {
          Matrix.transposeM(normMat, 0, invMat, 0)
        } else {
          System.arraycopy(globalMats, mOff, normMat, 0, 16)
        }

        val mesh = meshesArr.getJSONObject(nd.getInt("mesh"))
        val primsArr = mesh.getJSONArray("primitives")
        for (pi in 0 until primsArr.length()) {
          val prim = primsArr.getJSONObject(pi)
          val matIdx = prim.optInt("material", -1)
          if (matIdx in matSkip.indices && matSkip[matIdx]) continue
          val attrs = prim.getJSONObject("attributes")
          val posAcc = accessors.getJSONObject(attrs.getInt("POSITION"))
          val vertCount = posAcc.getInt("count")
          if (vertCount > 65535) continue

          val rawPos = readFloatAccessor(posAcc, bufferViews, binBuf, 3)
          val rawNorm = if (attrs.has("NORMAL")) {
            readFloatAccessor(accessors.getJSONObject(attrs.getInt("NORMAL")), bufferViews, binBuf, 3)
          } else {
            FloatArray(vertCount * 3) { idx -> if (idx % 3 == 1) 1f else 0f }
          }
          val uvs = if (attrs.has("TEXCOORD_0")) {
            readFloatAccessor(accessors.getJSONObject(attrs.getInt("TEXCOORD_0")), bufferViews, binBuf, 2)
          } else {
            FloatArray(vertCount * 2)
          }
          val indices = if (prim.has("indices")) {
            readIndicesAsShort(accessors.getJSONObject(prim.getInt("indices")), bufferViews, binBuf)
          } else {
            null
          }

          val posNorm = FloatArray(vertCount * 6)
          var pMinX = Float.POSITIVE_INFINITY
          var pMaxX = Float.NEGATIVE_INFINITY
          var pMinY = Float.POSITIVE_INFINITY
          var pMaxY = Float.NEGATIVE_INFINITY
          var pMinZ = Float.POSITIVE_INFINITY
          var pMaxZ = Float.NEGATIVE_INFINITY

          for (vi in 0 until vertCount) {
            val s3 = vi * 3
            val px = rawPos[s3]
            val py = rawPos[s3 + 1]
            val pz = rawPos[s3 + 2]

            val wx = globalMats[mOff + 0] * px + globalMats[mOff + 4] * py + globalMats[mOff + 8] * pz + globalMats[mOff + 12]
            val wy = globalMats[mOff + 1] * px + globalMats[mOff + 5] * py + globalMats[mOff + 9] * pz + globalMats[mOff + 13]
            val wz = globalMats[mOff + 2] * px + globalMats[mOff + 6] * py + globalMats[mOff + 10] * pz + globalMats[mOff + 14]

            val nx = rawNorm[s3]
            val ny = rawNorm[s3 + 1]
            val nz = rawNorm[s3 + 2]
            var wnx = normMat[0] * nx + normMat[4] * ny + normMat[8] * nz
            var wny = normMat[1] * nx + normMat[5] * ny + normMat[9] * nz
            var wnz = normMat[2] * nx + normMat[6] * ny + normMat[10] * nz
            val nLen = sqrt(wnx * wnx + wny * wny + wnz * wnz)
            if (nLen > 1e-5f) {
              wnx /= nLen; wny /= nLen; wnz /= nLen
            } else {
              wnx = 0f; wny = 1f; wnz = 0f
            }

            val d6 = vi * 6
            posNorm[d6] = wx
            posNorm[d6 + 1] = wy
            posNorm[d6 + 2] = wz
            posNorm[d6 + 3] = wnx
            posNorm[d6 + 4] = wny
            posNorm[d6 + 5] = wnz

            pMinX = min(pMinX, wx); pMaxX = max(pMaxX, wx)
            pMinY = min(pMinY, wy); pMaxY = max(pMaxY, wy)
            pMinZ = min(pMinZ, wz); pMaxZ = max(pMaxZ, wz)
          }

          globalMinX = min(globalMinX, pMinX); globalMaxX = max(globalMaxX, pMaxX)
          globalMinY = min(globalMinY, pMinY); globalMaxY = max(globalMaxY, pMaxY)
          globalMinZ = min(globalMinZ, pMinZ); globalMaxZ = max(globalMaxZ, pMaxZ)

          val texIdx = if (matIdx in matToTexIdx.indices) matToTexIdx[matIdx] else 0
          val isLight = if (matIdx in matIsLight.indices) matIsLight[matIdx] else false

          parts.add(
            GlbStaticPreparedPart(
              name = nodeName,
              role = role,
              isLightMaterial = isLight,
              posNorm = posNorm,
              uvs = uvs,
              indices = indices,
              vertexCount = vertCount,
              textureIdx = texIdx,
              pivotX = (pMinX + pMaxX) * 0.5f,
              pivotY = (pMinY + pMaxY) * 0.5f,
              pivotZ = (pMinZ + pMaxZ) * 0.5f,
            ),
          )
        }
      }

      if (groundAlign && globalMinY.isFinite() && abs(globalMinY) > 1e-4f) {
        val yLift = -globalMinY
        val shiftedParts = parts.map { part ->
          for (i in 0 until part.vertexCount) {
            part.posNorm[i * 6 + 1] += yLift
          }
          GlbStaticPreparedPart(
            name = part.name,
            role = part.role,
            isLightMaterial = part.isLightMaterial,
            posNorm = part.posNorm,
            uvs = part.uvs,
            indices = part.indices,
            vertexCount = part.vertexCount,
            textureIdx = part.textureIdx,
            pivotX = part.pivotX,
            pivotY = part.pivotY + yLift,
            pivotZ = part.pivotZ,
          )
        }
        return GlbStaticPreparedAsset(
          parts = shiftedParts,
          textures = cpuTextures,
          minX = globalMinX,
          maxX = globalMaxX,
          minY = 0f,
          maxY = globalMaxY + yLift,
          minZ = globalMinZ,
          maxZ = globalMaxZ,
        )
      }

      return GlbStaticPreparedAsset(
        parts = parts,
        textures = cpuTextures,
        minX = if (globalMinX.isFinite()) globalMinX else 0f,
        maxX = if (globalMaxX.isFinite()) globalMaxX else 0f,
        minY = if (globalMinY.isFinite()) globalMinY else 0f,
        maxY = if (globalMaxY.isFinite()) globalMaxY else 0f,
        minZ = if (globalMinZ.isFinite()) globalMinZ else 0f,
        maxZ = if (globalMaxZ.isFinite()) globalMaxZ else 0f,
      )
    }

    private fun decodeScaledBitmap(bytes: ByteArray, offset: Int, length: Int, maxDim: Int): Bitmap? {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, offset, length, bounds)
      var sample = 1
      while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) {
        sample *= 2
      }
      val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      return BitmapFactory.decodeByteArray(bytes, offset, length, opts)
    }

    private fun accessorOffsetAndStride(acc: JSONObject, bufferViews: JSONArray, defaultElemBytes: Int): Pair<Int, Int> {
      val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
      val base = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
      val stride = bv.optInt("byteStride", 0).let { if (it > 0) it else defaultElemBytes }
      return base to stride
    }

    private fun readFloatAccessor(acc: JSONObject, bufferViews: JSONArray, buf: ByteBuffer, comps: Int): FloatArray {
      val count = acc.getInt("count")
      val (base, stride) = accessorOffsetAndStride(acc, bufferViews, comps * 4)
      val out = FloatArray(count * comps)
      for (i in 0 until count) {
        val pos = base + i * stride
        buf.position(pos)
        for (c in 0 until comps) {
          out[i * comps + c] = buf.getFloat()
        }
      }
      return out
    }

    private fun readIndicesAsShort(acc: JSONObject, bufferViews: JSONArray, buf: ByteBuffer): ShortArray {
      val count = acc.getInt("count")
      val compType = acc.getInt("componentType")
      val elemBytes = when (compType) {
        5121 -> 1
        5123 -> 2
        else -> 4
      }
      val (base, stride) = accessorOffsetAndStride(acc, bufferViews, elemBytes)
      val out = ShortArray(count)
      for (i in 0 until count) {
        buf.position(base + i * stride)
        out[i] = when (compType) {
          5121 -> (buf.get().toInt() and 0xFF).toShort()
          5123 -> buf.getShort()
          else -> buf.getInt().toShort()
        }
      }
      return out
    }

    private fun quatToMat4(x: Float, y: Float, z: Float, w: Float): FloatArray {
      val xx = x * x; val yy = y * y; val zz = z * z
      val xy = x * y; val xz = x * z; val yz = y * z
      val wx = w * x; val wy = w * y; val wz = w * z
      return floatArrayOf(
        1f - 2f * (yy + zz), 2f * (xy + wz), 2f * (xz - wy), 0f,
        2f * (xy - wz), 1f - 2f * (xx + zz), 2f * (yz + wx), 0f,
        2f * (xz + wy), 2f * (yz - wx), 1f - 2f * (xx + yy), 0f,
        0f, 0f, 0f, 1f,
      )
    }
  }
}
