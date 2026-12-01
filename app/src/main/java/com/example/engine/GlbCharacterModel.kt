package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.example.game.VehicleType
import com.example.game.WeaponType
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class GlbCpuTexture(
  val width: Int,
  val height: Int,
  var bitmap: Bitmap?,
  val fallbackColorRgb: Int,
)

class GlbPreparedPrimitive(
  val basePos: FloatArray,      // vertexCount * 3
  val baseNorm: FloatArray,     // vertexCount * 3
  val uvs: FloatArray,          // vertexCount * 2
  val joints: IntArray,         // vertexCount * 4
  val weights: FloatArray,      // vertexCount * 4
  val indices: ShortArray,
  val vertexCount: Int,
  val textureIdx: Int,
)

class GlbPreparedAsset(
  val primitives: List<GlbPreparedPrimitive>,
  val textures: List<GlbCpuTexture>,
  val nodeCount: Int,
  val nodeOrder: IntArray,
  val nodeParent: IntArray,
  val bindLocalMats: FloatArray,   // nodeCount * 16
  val bindGlobalRots: FloatArray,  // nodeCount * 9 (row/col 3x3 rotation in bind world)
  val skinJointNodes: IntArray,    // jointCount
  val inverseBindMats: FloatArray, // jointCount * 16
  val nodeNameToIndex: Map<String, Int>,
)

private class GlbGpuPrimitive(
  val prep: GlbPreparedPrimitive,
  val posNormVbo: Int,
  val uvVbo: Int,
  val indexVbo: Int,
  val skinnedFloats: FloatArray,
  val skinnedBuffer: FloatBuffer,
) {
  fun dispose() {
    GLES20.glDeleteBuffers(3, intArrayOf(posNormVbo, uvVbo, indexVbo), 0)
  }
}

class GlbCharacterModel private constructor(
  private val asset: GlbPreparedAsset,
  private val gpuPrimitives: List<GlbGpuPrimitive>,
  private val glTextureIds: IntArray,
) {
  private val poseLocalMats = FloatArray(asset.nodeCount * 16)
  private val poseGlobalMats = FloatArray(asset.nodeCount * 16)
  private val skinMats3x4 = FloatArray(asset.skinJointNodes.size * 12)

  private val tmpWorldRot = FloatArray(16)
  private val tmpDelta = FloatArray(16)
  private val tmpOut = FloatArray(16)
  private val tmpJointMat = FloatArray(16)

  val rightHandLocalPos = Vec3(-0.22f, 1.24f, 0.35f)

  fun updatePoseAndSkin(
    shaderTimeSec: Float,
    walkCycle: Float,
    moveSpeedRatio: Float,
    isAirborne: Boolean,
    seatedMode: VehicleType?,
    equippedWeapon: WeaponType,
    isAiming: Boolean,
    punchAnimTimer: Float,
  ) {
    // 1. Reset all node local transforms to bind pose
    System.arraycopy(asset.bindLocalMats, 0, poseLocalMats, 0, poseLocalMats.size)

    // 2. Apply procedural humanoid animation on top of bind pose (fixing T-pose!)
    when {
      seatedMode == VehicleType.MOTORBIKE -> {
        translateNodeY("Hips", -0.16f)
        rotateBoneWorld("Spine", rxDeg = 22f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("Head", rxDeg = -14f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("LeftArm", rxDeg = -58f, ryDeg = 0f, rzDeg = -66f)
        rotateBoneWorld("RightArm", rxDeg = -58f, ryDeg = 0f, rzDeg = 66f)
        rotateBoneWorld("LeftForeArm", rxDeg = 0f, ryDeg = -28f, rzDeg = 0f)
        rotateBoneWorld("RightForeArm", rxDeg = 0f, ryDeg = 28f, rzDeg = 0f)
        rotateBoneWorld("LeftUpLeg", rxDeg = -52f, ryDeg = 0f, rzDeg = 10f)
        rotateBoneWorld("LeftLeg", rxDeg = 82f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("RightUpLeg", rxDeg = -52f, ryDeg = 0f, rzDeg = -10f)
        rotateBoneWorld("RightLeg", rxDeg = 82f, ryDeg = 0f, rzDeg = 0f)
      }
      seatedMode == VehicleType.BICYCLE || seatedMode == VehicleType.RICKSHAW -> {
        val pedal = sin(walkCycle) * 20f
        translateNodeY("Hips", -0.14f)
        rotateBoneWorld("Spine", rxDeg = 14f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("Head", rxDeg = -8f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("LeftArm", rxDeg = -54f, ryDeg = 0f, rzDeg = -70f)
        rotateBoneWorld("RightArm", rxDeg = -54f, ryDeg = 0f, rzDeg = 70f)
        rotateBoneWorld("LeftForeArm", rxDeg = 0f, ryDeg = -22f, rzDeg = 0f)
        rotateBoneWorld("RightForeArm", rxDeg = 0f, ryDeg = 22f, rzDeg = 0f)
        rotateBoneWorld("LeftUpLeg", rxDeg = -58f + pedal, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("LeftLeg", rxDeg = 76f - pedal * 0.7f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("RightUpLeg", rxDeg = -58f - pedal, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("RightLeg", rxDeg = 76f + pedal * 0.7f, ryDeg = 0f, rzDeg = 0f)
      }
      isAirborne -> {
        rotateBoneWorld("LeftArm", rxDeg = -18f, ryDeg = 0f, rzDeg = -52f)
        rotateBoneWorld("RightArm", rxDeg = -18f, ryDeg = 0f, rzDeg = 52f)
        rotateBoneWorld("LeftForeArm", rxDeg = 0f, ryDeg = -28f, rzDeg = 0f)
        rotateBoneWorld("RightForeArm", rxDeg = 0f, ryDeg = 28f, rzDeg = 0f)
        rotateBoneWorld("LeftUpLeg", rxDeg = -26f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("LeftLeg", rxDeg = 42f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("RightUpLeg", rxDeg = -12f, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("RightLeg", rxDeg = 22f, ryDeg = 0f, rzDeg = 0f)
      }
      else -> {
        val strideAmp = moveSpeedRatio.coerceIn(0f, 1f)
        val walkWeight = ((strideAmp - 0.03f) / 0.35f).coerceIn(0f, 1f)
        val runBlend = ((strideAmp - 0.52f) / 0.40f).coerceIn(0f, 1f)
        val breathe = sin(shaderTimeSec * 2.1f) * 1.15f * (1f - strideAmp * 0.55f)

        val sinL = sin(walkCycle)
        val cosL = cos(walkCycle)
        val sinR = -sinL
        val cosR = -cosL

        // Natural pelvis height, weight shift & counter-rotation
        val idleShift = sin(shaderTimeSec * 1.05f) * 1.2f * (1f - walkWeight)
        val walkBob = (-0.012f + 0.018f * abs(sinL)) * walkWeight * (1f - runBlend)
        val runBob = (-0.026f + 0.058f * abs(sinL)) * runBlend
        val idleBob = sin(shaderTimeSec * 2.1f) * 0.005f * (1f - walkWeight)
        translateNodeY("Hips", walkBob + runBob + idleBob)

        val hipYaw = -sinL * (4.5f * walkWeight + 5.0f * runBlend)
        val hipRoll = sinL * (2.4f * walkWeight + 2.0f * runBlend) + idleShift
        rotateBoneWorld("Hips", rxDeg = 0f, ryDeg = hipYaw, rzDeg = hipRoll)

        val spineLean = 3.5f * walkWeight + 10.5f * runBlend + breathe
        rotateBoneWorld("Spine", rxDeg = spineLean * 0.55f, ryDeg = sinL * (2.5f * walkWeight + 3.0f * runBlend), rzDeg = -hipRoll * 0.45f)
        rotateBoneWorld("Spine1", rxDeg = spineLean * 0.45f, ryDeg = sinL * (4.5f * walkWeight + 7.0f * runBlend), rzDeg = 0f)
        rotateBoneWorld("Neck", rxDeg = -spineLean * 0.35f, ryDeg = -sinL * 2.0f * walkWeight, rzDeg = 0f)
        rotateBoneWorld("Head", rxDeg = -spineLean * 0.40f - breathe * 0.5f, ryDeg = -sinL * 1.8f * walkWeight, rzDeg = 0f)

        // Biomechanical legs: swing-phase knee flexion (cos > 0) + stance extension + ankle push-off
        val thighAmp = 27f * walkWeight + 21f * runBlend
        val forwardBias = 6f * runBlend
        val leftThighRx = -sinL * thighAmp - forwardBias - 2.5f * (1f - walkWeight)
        val rightThighRx = -sinR * thighAmp - forwardBias + 1.5f * (1f - walkWeight)

        val leftKnee = (
          4.5f * (1f - walkWeight) +
            max(0f, cosL) * (42f * walkWeight + 42f * runBlend) +
            max(0f, sinL) * (9f * walkWeight + 15f * runBlend)
          ).coerceIn(3f, 92f)
        val rightKnee = (
          3.0f * (1f - walkWeight) +
            max(0f, cosR) * (42f * walkWeight + 42f * runBlend) +
            max(0f, sinR) * (9f * walkWeight + 15f * runBlend)
          ).coerceIn(3f, 92f)

        val leftAnkleRx = (-max(0f, sinL) * 10f + max(0f, -sinL) * (14f * walkWeight + 12f * runBlend)) * walkWeight
        val rightAnkleRx = (-max(0f, sinR) * 10f + max(0f, -sinR) * (14f * walkWeight + 12f * runBlend)) * walkWeight

        rotateBoneWorld("LeftUpLeg", rxDeg = leftThighRx, ryDeg = 0f, rzDeg = 1.2f * (1f - walkWeight))
        rotateBoneWorld("LeftLeg", rxDeg = leftKnee, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("LeftFoot", rxDeg = leftAnkleRx, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("RightUpLeg", rxDeg = rightThighRx, ryDeg = 0f, rzDeg = -1.2f * (1f - walkWeight))
        rotateBoneWorld("RightLeg", rxDeg = rightKnee, ryDeg = 0f, rzDeg = 0f)
        rotateBoneWorld("RightFoot", rxDeg = rightAnkleRx, ryDeg = 0f, rzDeg = 0f)

        // Arms: relaxed natural shoulder hang + counter-swing + athletic elbow pump on run
        val holdingGun = equippedWeapon != WeaponType.FIST
        val twoHanded = equippedWeapon == WeaponType.ASSAULT_RIFLE ||
          equippedWeapon == WeaponType.SHOTGUN ||
          equippedWeapon == WeaponType.SNIPER ||
          equippedWeapon == WeaponType.RPG

        rotateBoneWorld("LeftShoulder", rxDeg = 0f, ryDeg = 0f, rzDeg = -5f)
        rotateBoneWorld("RightShoulder", rxDeg = 0f, ryDeg = 0f, rzDeg = 5f)

        if (punchAnimTimer > 0f) {
          val pNorm = sin((punchAnimTimer / 0.25f).coerceIn(0f, 1f) * Math.PI.toFloat())
          rotateBoneWorld("Spine1", rxDeg = 8f * pNorm, ryDeg = -22f * pNorm, rzDeg = 0f)
          rotateBoneWorld("RightArm", rxDeg = -92f * pNorm - 10f, ryDeg = 0f, rzDeg = 76f)
          rotateBoneWorld("RightForeArm", rxDeg = 0f, ryDeg = 10f, rzDeg = 0f)
          rotateBoneWorld("LeftArm", rxDeg = -22f, ryDeg = 0f, rzDeg = -74f)
          rotateBoneWorld("LeftForeArm", rxDeg = 0f, ryDeg = -38f, rzDeg = 0f)
        } else if (holdingGun || isAiming) {
          val aimPitch = if (isAiming) -88f else -74f
          rotateBoneWorld("RightArm", rxDeg = aimPitch, ryDeg = 0f, rzDeg = 76f)
          rotateBoneWorld("RightForeArm", rxDeg = 0f, ryDeg = 8f, rzDeg = 0f)
          if (twoHanded) {
            rotateBoneWorld("LeftArm", rxDeg = -66f, ryDeg = -18f, rzDeg = -62f)
            rotateBoneWorld("LeftForeArm", rxDeg = 0f, ryDeg = -46f, rzDeg = 0f)
          } else {
            val swingArm = sinL * (18f * walkWeight + 18f * runBlend)
            rotateBoneWorld("LeftArm", rxDeg = swingArm - 6f, ryDeg = 0f, rzDeg = -77f)
            rotateBoneWorld("LeftForeArm", rxDeg = 0f, ryDeg = -24f - 28f * runBlend, rzDeg = 0f)
          }
        } else {
          val armDrop = 79f - 4f * runBlend
          val armSwing = 20f * walkWeight + 24f * runBlend
          val leftArmFwdSweep = max(0f, -sinL)
          val rightArmFwdSweep = max(0f, -sinR)
          val leftElbowBend = 18f + 10f * walkWeight + 50f * runBlend + leftArmFwdSweep * (8f * walkWeight + 12f * runBlend)
          val rightElbowBend = 18f + 10f * walkWeight + 50f * runBlend + rightArmFwdSweep * (8f * walkWeight + 12f * runBlend)

          rotateBoneWorld(
            "LeftArm",
            rxDeg = sinL * armSwing - 3f * walkWeight - 8f * runBlend,
            ryDeg = leftArmFwdSweep * 8f * runBlend,
            rzDeg = -armDrop,
          )
          rotateBoneWorld(
            "RightArm",
            rxDeg = sinR * armSwing - 3f * walkWeight - 8f * runBlend,
            ryDeg = -rightArmFwdSweep * 8f * runBlend,
            rzDeg = armDrop,
          )
          rotateBoneWorld("LeftForeArm", rxDeg = 0f, ryDeg = -leftElbowBend, rzDeg = 0f)
          rotateBoneWorld("RightForeArm", rxDeg = 0f, ryDeg = rightElbowBend, rzDeg = 0f)
        }
      }
    }

    // 3. Propagate skeleton transforms in topological parent-before-child order
    for (idx in asset.nodeOrder) {
      val parent = asset.nodeParent[idx]
      val off = idx * 16
      if (parent < 0) {
        System.arraycopy(poseLocalMats, off, poseGlobalMats, off, 16)
      } else {
        Matrix.multiplyMM(poseGlobalMats, off, poseGlobalMats, parent * 16, poseLocalMats, off)
      }
    }

    // Record live right hand joint position for weapon attachment
    asset.nodeNameToIndex["RightHand"]?.let { rhIdx ->
      val off = rhIdx * 16
      rightHandLocalPos.x = poseGlobalMats[off + 12]
      rightHandLocalPos.y = poseGlobalMats[off + 13]
      rightHandLocalPos.z = poseGlobalMats[off + 14]
    }

    // 4. Build skin matrices = poseGlobal[jointNode] * inverseBindMatrix[j] (packed as 3x4 row-major for fast CPU skinning)
    val jointNodes = asset.skinJointNodes
    val ibm = asset.inverseBindMats
    for (j in jointNodes.indices) {
      val nOff = jointNodes[j] * 16
      Matrix.multiplyMM(tmpJointMat, 0, poseGlobalMats, nOff, ibm, j * 16)
      val sOff = j * 12
      // tmpJointMat is OpenGL column-major: col0=[0..3], col1=[4..7], col2=[8..11], col3=[12..15]
      // Row 0: m[0], m[4], m[8], m[12]
      skinMats3x4[sOff + 0] = tmpJointMat[0]
      skinMats3x4[sOff + 1] = tmpJointMat[4]
      skinMats3x4[sOff + 2] = tmpJointMat[8]
      skinMats3x4[sOff + 3] = tmpJointMat[12]
      // Row 1: m[1], m[5], m[9], m[13]
      skinMats3x4[sOff + 4] = tmpJointMat[1]
      skinMats3x4[sOff + 5] = tmpJointMat[5]
      skinMats3x4[sOff + 6] = tmpJointMat[9]
      skinMats3x4[sOff + 7] = tmpJointMat[13]
      // Row 2: m[2], m[6], m[10], m[14]
      skinMats3x4[sOff + 8] = tmpJointMat[2]
      skinMats3x4[sOff + 9] = tmpJointMat[6]
      skinMats3x4[sOff + 10] = tmpJointMat[10]
      skinMats3x4[sOff + 11] = tmpJointMat[14]
    }

    // 5. Fast zero-allocation CPU skeletal skinning into dynamic VBOs
    for (prim in gpuPrimitives) {
      val p = prim.prep
      val bp = p.basePos
      val bn = p.baseNorm
      val jnts = p.joints
      val wts = p.weights
      val out = prim.skinnedFloats
      val sm = skinMats3x4

      for (v in 0 until p.vertexCount) {
        val v3 = v * 3
        val px = bp[v3]
        val py = bp[v3 + 1]
        val pz = bp[v3 + 2]
        val nx = bn[v3]
        val ny = bn[v3 + 1]
        val nz = bn[v3 + 2]

        val v4 = v * 4
        val w0 = wts[v4]
        val w1 = wts[v4 + 1]
        val w2 = wts[v4 + 2]
        val w3 = wts[v4 + 3]

        val s0 = jnts[v4] * 12
        var m00 = sm[s0] * w0; var m01 = sm[s0 + 1] * w0; var m02 = sm[s0 + 2] * w0; var m03 = sm[s0 + 3] * w0
        var m10 = sm[s0 + 4] * w0; var m11 = sm[s0 + 5] * w0; var m12 = sm[s0 + 6] * w0; var m13 = sm[s0 + 7] * w0
        var m20 = sm[s0 + 8] * w0; var m21 = sm[s0 + 9] * w0; var m22 = sm[s0 + 10] * w0; var m23 = sm[s0 + 11] * w0

        if (w1 > 0.0005f) {
          val s1 = jnts[v4 + 1] * 12
          m00 += sm[s1] * w1; m01 += sm[s1 + 1] * w1; m02 += sm[s1 + 2] * w1; m03 += sm[s1 + 3] * w1
          m10 += sm[s1 + 4] * w1; m11 += sm[s1 + 5] * w1; m12 += sm[s1 + 6] * w1; m13 += sm[s1 + 7] * w1
          m20 += sm[s1 + 8] * w1; m21 += sm[s1 + 9] * w1; m22 += sm[s1 + 10] * w1; m23 += sm[s1 + 11] * w1
        }
        if (w2 > 0.0005f) {
          val s2 = jnts[v4 + 2] * 12
          m00 += sm[s2] * w2; m01 += sm[s2 + 1] * w2; m02 += sm[s2 + 2] * w2; m03 += sm[s2 + 3] * w2
          m10 += sm[s2 + 4] * w2; m11 += sm[s2 + 5] * w2; m12 += sm[s2 + 6] * w2; m13 += sm[s2 + 7] * w2
          m20 += sm[s2 + 8] * w2; m21 += sm[s2 + 9] * w2; m22 += sm[s2 + 10] * w2; m23 += sm[s2 + 11] * w2
        }
        if (w3 > 0.0005f) {
          val s3 = jnts[v4 + 3] * 12
          m00 += sm[s3] * w3; m01 += sm[s3 + 1] * w3; m02 += sm[s3 + 2] * w3; m03 += sm[s3 + 3] * w3
          m10 += sm[s3 + 4] * w3; m11 += sm[s3 + 5] * w3; m12 += sm[s3 + 6] * w3; m13 += sm[s3 + 7] * w3
          m20 += sm[s3 + 8] * w3; m21 += sm[s3 + 9] * w3; m22 += sm[s3 + 10] * w3; m23 += sm[s3 + 11] * w3
        }

        val o6 = v * 6
        out[o6] = m00 * px + m01 * py + m02 * pz + m03
        out[o6 + 1] = m10 * px + m11 * py + m12 * pz + m13
        out[o6 + 2] = m20 * px + m21 * py + m22 * pz + m23
        out[o6 + 3] = m00 * nx + m01 * ny + m02 * nz
        out[o6 + 4] = m10 * nx + m11 * ny + m12 * nz
        out[o6 + 5] = m20 * nx + m21 * ny + m22 * nz
      }

      prim.skinnedBuffer.clear()
      prim.skinnedBuffer.put(out)
      prim.skinnedBuffer.position(0)
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.posNormVbo)
      GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, out.size * 4, prim.skinnedBuffer)
    }
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun translateNodeY(name: String, deltaY: Float) {
    val idx = asset.nodeNameToIndex[name] ?: return
    poseLocalMats[idx * 16 + 13] += deltaY
  }

  /**
   * Rotates bone around its own pivot using character-world Euler axes:
   * +X = Left, +Y = Up, +Z = Forward.
   */
  private fun rotateBoneWorld(name: String, rxDeg: Float, ryDeg: Float, rzDeg: Float) {
    val idx = asset.nodeNameToIndex[name] ?: return
    Matrix.setIdentityM(tmpWorldRot, 0)
    if (abs(rxDeg) > 0.001f) Matrix.rotateM(tmpWorldRot, 0, rxDeg, 1f, 0f, 0f)
    if (abs(ryDeg) > 0.001f) Matrix.rotateM(tmpWorldRot, 0, ryDeg, 0f, 1f, 0f)
    if (abs(rzDeg) > 0.001f) Matrix.rotateM(tmpWorldRot, 0, rzDeg, 0f, 0f, 1f)

    // Convert world-axis delta rotation to bone's local bind space: deltaLocal = B^T * R_world * B
    val bOff = idx * 9
    val b00 = asset.bindGlobalRots[bOff + 0]; val b01 = asset.bindGlobalRots[bOff + 1]; val b02 = asset.bindGlobalRots[bOff + 2]
    val b10 = asset.bindGlobalRots[bOff + 3]; val b11 = asset.bindGlobalRots[bOff + 4]; val b12 = asset.bindGlobalRots[bOff + 5]
    val b20 = asset.bindGlobalRots[bOff + 6]; val b21 = asset.bindGlobalRots[bOff + 7]; val b22 = asset.bindGlobalRots[bOff + 8]

    // R_world in column-major tmpWorldRot
    val r00 = tmpWorldRot[0]; val r01 = tmpWorldRot[4]; val r02 = tmpWorldRot[8]
    val r10 = tmpWorldRot[1]; val r11 = tmpWorldRot[5]; val r12 = tmpWorldRot[9]
    val r20 = tmpWorldRot[2]; val r21 = tmpWorldRot[6]; val r22 = tmpWorldRot[10]

    // RB = R_world * B
    val rb00 = r00 * b00 + r01 * b10 + r02 * b20; val rb01 = r00 * b01 + r01 * b11 + r02 * b21; val rb02 = r00 * b02 + r01 * b12 + r02 * b22
    val rb10 = r10 * b00 + r11 * b10 + r12 * b20; val rb11 = r10 * b01 + r11 * b11 + r12 * b21; val rb12 = r10 * b02 + r11 * b12 + r12 * b22
    val rb20 = r20 * b00 + r21 * b10 + r22 * b20; val rb21 = r20 * b01 + r21 * b11 + r22 * b21; val rb22 = r20 * b02 + r21 * b12 + r22 * b22

    // deltaLocal = B^T * RB (stored in column-major tmpDelta)
    Matrix.setIdentityM(tmpDelta, 0)
    tmpDelta[0] = b00 * rb00 + b10 * rb10 + b20 * rb20
    tmpDelta[1] = b01 * rb00 + b11 * rb10 + b21 * rb20
    tmpDelta[2] = b02 * rb00 + b12 * rb10 + b22 * rb20
    tmpDelta[4] = b00 * rb01 + b10 * rb11 + b20 * rb21
    tmpDelta[5] = b01 * rb01 + b11 * rb11 + b21 * rb21
    tmpDelta[6] = b02 * rb01 + b12 * rb11 + b22 * rb21
    tmpDelta[8] = b00 * rb02 + b10 * rb12 + b20 * rb22
    tmpDelta[9] = b01 * rb02 + b11 * rb12 + b21 * rb22
    tmpDelta[10] = b02 * rb02 + b12 * rb12 + b22 * rb22

    val off = idx * 16
    Matrix.multiplyMM(tmpOut, 0, poseLocalMats, off, tmpDelta, 0)
    System.arraycopy(tmpOut, 0, poseLocalMats, off, 16)
  }

  fun draw(shader: TexturedShaderProgram) {
    for (prim in gpuPrimitives) {
      val texId = glTextureIds.getOrElse(prim.prep.textureIdx) { glTextureIds[0] }
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)

      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.posNormVbo)
      if (shader.aPosLoc >= 0) {
        GLES20.glEnableVertexAttribArray(shader.aPosLoc)
        GLES20.glVertexAttribPointer(shader.aPosLoc, 3, GLES20.GL_FLOAT, false, 6 * 4, 0)
      }
      if (shader.aNormalLoc >= 0) {
        GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
        GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, 6 * 4, 3 * 4)
      }

      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.uvVbo)
      if (shader.aUvLoc >= 0) {
        GLES20.glEnableVertexAttribArray(shader.aUvLoc)
        GLES20.glVertexAttribPointer(shader.aUvLoc, 2, GLES20.GL_FLOAT, false, 2 * 4, 0)
      }

      GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, prim.indexVbo)
      GLES20.glDrawElements(GLES20.GL_TRIANGLES, prim.prep.indices.size, GLES20.GL_UNSIGNED_SHORT, 0)
    }
    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  fun dispose() {
    for (p in gpuPrimitives) p.dispose()
    if (glTextureIds.isNotEmpty()) {
      GLES20.glDeleteTextures(glTextureIds.size, glTextureIds, 0)
    }
  }

  companion object {
    private const val GLB_MAGIC = 0x46546C67
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    fun prepareFromAsset(context: Context, assetPath: String): GlbPreparedAsset? {
      return runCatching {
        val bytes = context.assets.open(assetPath).use { it.readBytes() }
        parseGlbBytes(bytes)
      }.onFailure {
        Log.e("BanglaWorldGL", "Failed to parse GLB $assetPath", it)
      }.getOrNull()
    }

    fun uploadToGpu(prepared: GlbPreparedAsset): GlbCharacterModel {
      val texIds = IntArray(prepared.textures.size)
      GLES20.glGenTextures(texIds.size, texIds, 0)
      for (i in prepared.textures.indices) {
        val tex = prepared.textures[i]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[i])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        val bmp = tex.bitmap
        if (bmp != null) {
          GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
          GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
          bmp.recycle()
          tex.bitmap = null
        } else {
          val fallback = Bitmap.createBitmap(intArrayOf(tex.fallbackColorRgb), 1, 1, Bitmap.Config.ARGB_8888)
          GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, fallback, 0)
          GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
          fallback.recycle()
        }
      }
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

      val gpuPrims = prepared.primitives.map { p ->
        val vbos = IntArray(3)
        GLES20.glGenBuffers(3, vbos, 0)

        val skinnedFloats = FloatArray(p.vertexCount * 6)
        for (v in 0 until p.vertexCount) {
          val v3 = v * 3
          val o6 = v * 6
          skinnedFloats[o6] = p.basePos[v3]
          skinnedFloats[o6 + 1] = p.basePos[v3 + 1]
          skinnedFloats[o6 + 2] = p.basePos[v3 + 2]
          skinnedFloats[o6 + 3] = p.baseNorm[v3]
          skinnedFloats[o6 + 4] = p.baseNorm[v3 + 1]
          skinnedFloats[o6 + 5] = p.baseNorm[v3 + 2]
        }
        val skinnedBuf = ByteBuffer.allocateDirect(skinnedFloats.size * 4)
          .order(ByteOrder.nativeOrder())
          .asFloatBuffer()
          .apply {
            put(skinnedFloats)
            position(0)
          }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbos[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, skinnedFloats.size * 4, skinnedBuf, GLES20.GL_DYNAMIC_DRAW)

        val uvBuf = ByteBuffer.allocateDirect(p.uvs.size * 4)
          .order(ByteOrder.nativeOrder())
          .asFloatBuffer()
          .apply {
            put(p.uvs)
            position(0)
          }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbos[1])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, p.uvs.size * 4, uvBuf, GLES20.GL_STATIC_DRAW)

        val idxBuf = ByteBuffer.allocateDirect(p.indices.size * 2)
          .order(ByteOrder.nativeOrder())
          .asShortBuffer()
          .apply {
            put(p.indices)
            position(0)
          }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, vbos[2])
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, p.indices.size * 2, idxBuf, GLES20.GL_STATIC_DRAW)

        GlbGpuPrimitive(p, vbos[0], vbos[1], vbos[2], skinnedFloats, skinnedBuf)
      }
      GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

      return GlbCharacterModel(prepared, gpuPrims, texIds)
    }

    private fun parseGlbBytes(bytes: ByteArray): GlbPreparedAsset {
      val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
      val magic = header.getInt()
      val version = header.getInt()
      val totalLength = header.getInt()
      require(magic == GLB_MAGIC && version == 2) { "Unsupported GLB header" }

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
      val bindLocalMats = FloatArray(nodeCount * 16)
      val nodeNameToIndex = HashMap<String, Int>(nodeCount * 2)

      for (i in 0 until nodeCount) {
        val nd = nodesArr.getJSONObject(i)
        nd.optString("name", "").takeIf { it.isNotEmpty() }?.let { nodeNameToIndex[it] = i }
        nd.optJSONArray("children")?.let { ch ->
          for (c in 0 until ch.length()) {
            nodeParent[ch.getInt(c)] = i
          }
        }
        val mOff = i * 16
        if (nd.has("matrix")) {
          val mArr = nd.getJSONArray("matrix")
          for (k in 0 until 16) bindLocalMats[mOff + k] = mArr.getDouble(k).toFloat()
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
          System.arraycopy(mat, 0, bindLocalMats, mOff, 16)
        }
      }

      // Topological sort (parent always before child)
      val nodeOrder = IntArray(nodeCount)
      val visited = BooleanArray(nodeCount)
      var orderCursor = 0
      fun visit(idx: Int) {
        if (visited[idx]) return
        val p = nodeParent[idx]
        if (p >= 0 && !visited[p]) visit(p)
        visited[idx] = true
        nodeOrder[orderCursor++] = idx
      }
      for (i in 0 until nodeCount) visit(i)

      val bindGlobalMats = FloatArray(nodeCount * 16)
      for (idx in nodeOrder) {
        val p = nodeParent[idx]
        val off = idx * 16
        if (p < 0) {
          System.arraycopy(bindLocalMats, off, bindGlobalMats, off, 16)
        } else {
          Matrix.multiplyMM(bindGlobalMats, off, bindGlobalMats, p * 16, bindLocalMats, off)
        }
      }
      val bindGlobalRots = FloatArray(nodeCount * 9)
      for (i in 0 until nodeCount) {
        val mOff = i * 16
        val rOff = i * 9
        // Orthonormalize 3x3 from column-major 4x4
        bindGlobalRots[rOff + 0] = bindGlobalMats[mOff + 0]
        bindGlobalRots[rOff + 1] = bindGlobalMats[mOff + 4]
        bindGlobalRots[rOff + 2] = bindGlobalMats[mOff + 8]
        bindGlobalRots[rOff + 3] = bindGlobalMats[mOff + 1]
        bindGlobalRots[rOff + 4] = bindGlobalMats[mOff + 5]
        bindGlobalRots[rOff + 5] = bindGlobalMats[mOff + 9]
        bindGlobalRots[rOff + 6] = bindGlobalMats[mOff + 2]
        bindGlobalRots[rOff + 7] = bindGlobalMats[mOff + 6]
        bindGlobalRots[rOff + 8] = bindGlobalMats[mOff + 10]
      }

      // Skin
      val skinObj = root.getJSONArray("skins").getJSONObject(0)
      val jointsArr = skinObj.getJSONArray("joints")
      val skinJointNodes = IntArray(jointsArr.length()) { jointsArr.getInt(it) }
      val ibmAccIdx = skinObj.getInt("inverseBindMatrices")
      val inverseBindMats = readFloatAccessor(accessors.getJSONObject(ibmAccIdx), bufferViews, binBuf, 16)

      // Materials & Textures
      val materialsArr = root.optJSONArray("materials") ?: JSONArray()
      val texturesArr = root.optJSONArray("textures") ?: JSONArray()
      val imagesArr = root.optJSONArray("images") ?: JSONArray()

      val cpuTextures = mutableListOf(GlbCpuTexture(1, 1, null, 0xFFFFFFFF.toInt()))
      val imgIdxToCpuTexIdx = HashMap<Int, Int>()
      val matToTexIdx = IntArray(materialsArr.length()) { 0 }
      val matSkip = BooleanArray(materialsArr.length()) { false }

      for (mi in 0 until materialsArr.length()) {
        val mat = materialsArr.getJSONObject(mi)
        val pbr = mat.optJSONObject("pbrMetallicRoughness")
        val alphaFactor = pbr?.optJSONArray("baseColorFactor")?.let {
          if (it.length() >= 4) it.getDouble(3).toFloat() else 1f
        } ?: 1f
        if (alphaFactor < 0.05f) {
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
        }
      }

      // Meshes
      val meshesArr = root.getJSONArray("meshes")
      val primitives = mutableListOf<GlbPreparedPrimitive>()
      for (mi in 0 until meshesArr.length()) {
        val mesh = meshesArr.getJSONObject(mi)
        val primsArr = mesh.getJSONArray("primitives")
        for (pi in 0 until primsArr.length()) {
          val prim = primsArr.getJSONObject(pi)
          val matIdx = prim.optInt("material", -1)
          if (matIdx in matSkip.indices && matSkip[matIdx]) continue
          val attrs = prim.getJSONObject("attributes")
          val posAcc = accessors.getJSONObject(attrs.getInt("POSITION"))
          val vertCount = posAcc.getInt("count")
          if (vertCount > 65535) continue

          val pos = readFloatAccessor(posAcc, bufferViews, binBuf, 3)
          val norm = if (attrs.has("NORMAL")) {
            readFloatAccessor(accessors.getJSONObject(attrs.getInt("NORMAL")), bufferViews, binBuf, 3)
          } else {
            FloatArray(vertCount * 3) { idx -> if (idx % 3 == 1) 1f else 0f }
          }
          val uvs = if (attrs.has("TEXCOORD_0")) {
            readFloatAccessor(accessors.getJSONObject(attrs.getInt("TEXCOORD_0")), bufferViews, binBuf, 2)
          } else {
            FloatArray(vertCount * 2)
          }
          val joints = if (attrs.has("JOINTS_0")) {
            readInt4Accessor(accessors.getJSONObject(attrs.getInt("JOINTS_0")), bufferViews, binBuf, skinJointNodes.size)
          } else {
            IntArray(vertCount * 4)
          }
          val weights = if (attrs.has("WEIGHTS_0")) {
            readFloat4Normalized(accessors.getJSONObject(attrs.getInt("WEIGHTS_0")), bufferViews, binBuf)
          } else {
            FloatArray(vertCount * 4) { idx -> if (idx % 4 == 0) 1f else 0f }
          }
          val indices = readIndicesAsShort(accessors.getJSONObject(prim.getInt("indices")), bufferViews, binBuf)
          val texIdx = if (matIdx in matToTexIdx.indices) matToTexIdx[matIdx] else 0

          primitives.add(
            GlbPreparedPrimitive(
              basePos = pos,
              baseNorm = norm,
              uvs = uvs,
              joints = joints,
              weights = weights,
              indices = indices,
              vertexCount = vertCount,
              textureIdx = texIdx,
            ),
          )
        }
      }

      return GlbPreparedAsset(
        primitives = primitives,
        textures = cpuTextures,
        nodeCount = nodeCount,
        nodeOrder = nodeOrder,
        nodeParent = nodeParent,
        bindLocalMats = bindLocalMats,
        bindGlobalRots = bindGlobalRots,
        skinJointNodes = skinJointNodes,
        inverseBindMats = inverseBindMats,
        nodeNameToIndex = nodeNameToIndex,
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

    private fun readInt4Accessor(acc: JSONObject, bufferViews: JSONArray, buf: ByteBuffer, maxJoint: Int): IntArray {
      val count = acc.getInt("count")
      val compType = acc.getInt("componentType")
      val elemBytes = if (compType == 5121) 4 else 8
      val (base, stride) = accessorOffsetAndStride(acc, bufferViews, elemBytes)
      val out = IntArray(count * 4)
      val upper = (maxJoint - 1).coerceAtLeast(0)
      for (i in 0 until count) {
        buf.position(base + i * stride)
        for (c in 0 until 4) {
          val v = if (compType == 5121) (buf.get().toInt() and 0xFF) else (buf.getShort().toInt() and 0xFFFF)
          out[i * 4 + c] = v.coerceIn(0, upper)
        }
      }
      return out
    }

    private fun readFloat4Normalized(acc: JSONObject, bufferViews: JSONArray, buf: ByteBuffer): FloatArray {
      val count = acc.getInt("count")
      val compType = acc.getInt("componentType")
      val elemBytes = when (compType) {
        5121 -> 4
        5123 -> 8
        else -> 16
      }
      val (base, stride) = accessorOffsetAndStride(acc, bufferViews, elemBytes)
      val out = FloatArray(count * 4)
      for (i in 0 until count) {
        buf.position(base + i * stride)
        var w0 = 0f; var w1 = 0f; var w2 = 0f; var w3 = 0f
        when (compType) {
          5121 -> {
            w0 = (buf.get().toInt() and 0xFF) / 255f
            w1 = (buf.get().toInt() and 0xFF) / 255f
            w2 = (buf.get().toInt() and 0xFF) / 255f
            w3 = (buf.get().toInt() and 0xFF) / 255f
          }
          5123 -> {
            w0 = (buf.getShort().toInt() and 0xFFFF) / 65535f
            w1 = (buf.getShort().toInt() and 0xFFFF) / 65535f
            w2 = (buf.getShort().toInt() and 0xFFFF) / 65535f
            w3 = (buf.getShort().toInt() and 0xFFFF) / 65535f
          }
          else -> {
            w0 = buf.getFloat()
            w1 = buf.getFloat()
            w2 = buf.getFloat()
            w3 = buf.getFloat()
          }
        }
        val sum = w0 + w1 + w2 + w3
        val inv = if (sum > 1e-5f) 1f / sum else 1f
        val o4 = i * 4
        out[o4] = if (sum > 1e-5f) w0 * inv else 1f
        out[o4 + 1] = w1 * inv
        out[o4 + 2] = w2 * inv
        out[o4 + 3] = w3 * inv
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
