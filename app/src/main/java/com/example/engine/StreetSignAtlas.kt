package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.util.Log
import com.example.game.BanglaWorldCatalog
import com.example.game.VehicleType
import com.example.game.WorldZone
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class TexturedShaderProgram {
  val programId: Int
  val aPosLoc: Int
  val aNormalLoc: Int
  val aUvLoc: Int

  val uMvpLoc: Int
  val uModelLoc: Int
  val uLightDirLoc: Int
  val uSunColorLoc: Int
  val uAmbientColorLoc: Int
  val uFogColorLoc: Int
  val uFogDensityLoc: Int
  val uEmissiveLoc: Int
  val uTextureLoc: Int

  init {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
    programId = GLES20.glCreateProgram()
    GLES20.glAttachShader(programId, vs)
    GLES20.glAttachShader(programId, fs)
    GLES20.glBindAttribLocation(programId, 0, "aPos")
    GLES20.glBindAttribLocation(programId, 1, "aNormal")
    GLES20.glBindAttribLocation(programId, 2, "aUv")
    GLES20.glLinkProgram(programId)
    val linkStatus = IntArray(1)
    GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
    if (linkStatus[0] == 0) {
      Log.e("BanglaWorldGL", "TexturedProgram link error: ${GLES20.glGetProgramInfoLog(programId)}")
    }
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)

    aPosLoc = GLES20.glGetAttribLocation(programId, "aPos")
    aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
    aUvLoc = GLES20.glGetAttribLocation(programId, "aUv")

    uMvpLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
    uModelLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
    uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")
    uSunColorLoc = GLES20.glGetUniformLocation(programId, "uSunColor")
    uAmbientColorLoc = GLES20.glGetUniformLocation(programId, "uAmbientColor")
    uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
    uFogDensityLoc = GLES20.glGetUniformLocation(programId, "uFogDensity")
    uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
    uTextureLoc = GLES20.glGetUniformLocation(programId, "uTexture")
  }

  private fun compileShader(type: Int, code: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, code)
    GLES20.glCompileShader(shader)
    val compiled = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
    if (compiled[0] == 0) {
      Log.e("BanglaWorldGL", "TexturedShader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
    }
    return shader
  }

  fun dispose() {
    GLES20.glDeleteProgram(programId)
  }

  companion object {
    private val VERTEX_SHADER = """
      attribute vec3 aPos;
      attribute vec3 aNormal;
      attribute vec2 aUv;

      uniform mat4 uMvpMatrix;
      uniform mat4 uModelMatrix;

      varying vec3 vNormal;
      varying vec2 vUv;
      varying float vViewDist;

      void main() {
        vec4 clipPos = uMvpMatrix * vec4(aPos, 1.0);
        gl_Position = clipPos;
        vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
        vUv = aUv;
        vViewDist = clipPos.w;
      }
    """.trimIndent()

    private val FRAGMENT_SHADER = """
      #ifdef GL_FRAGMENT_PRECISION_HIGH
      precision highp float;
      #else
      precision mediump float;
      #endif

      varying vec3 vNormal;
      varying vec2 vUv;
      varying float vViewDist;

      uniform sampler2D uTexture;
      uniform vec3 uLightDir;
      uniform vec3 uSunColor;
      uniform vec3 uAmbientColor;
      uniform vec3 uFogColor;
      uniform float uFogDensity;
      uniform float uEmissive;

      vec3 filmicGrade(vec3 col) {
        vec3 c = max(col, vec3(0.0)) * 1.12;
        vec3 mapped = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
        float luma = dot(mapped, vec3(0.2126, 0.7152, 0.0722));
        vec3 naturalCol = mix(vec3(luma), mapped, 0.80);
        return pow(clamp(naturalCol, 0.0, 1.0), vec3(1.06));
      }

      void main() {
        vec4 tex = texture2D(uTexture, vUv);
        if (tex.a < 0.08) discard;
        vec3 n = normalize(vNormal);
        vec3 lightDir = normalize(uLightDir);
        float diff = max(dot(n, lightDir), 0.0);
        float hemi = 0.5 + 0.5 * n.y;
        vec3 lit = tex.rgb * (uAmbientColor * (0.62 + 0.38 * hemi) + uSunColor * diff * 0.95) +
          tex.rgb * uEmissive;
        float fogDist = max(vViewDist, 0.0) * uFogDensity;
        float fogFactor = clamp(1.0 - exp(-(fogDist * fogDist)), 0.0, 1.0);
        gl_FragColor = vec4(filmicGrade(mix(lit, uFogColor, fogFactor)), 1.0);
      }
    """.trimIndent()
  }
}

class TexturedGpuMesh(private val vboId: Int, val vertexCount: Int) {
  fun draw(shader: TexturedShaderProgram) {
    if (vertexCount == 0) return
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    val stride = 8 * 4
    if (shader.aPosLoc >= 0) {
      GLES20.glEnableVertexAttribArray(shader.aPosLoc)
      GLES20.glVertexAttribPointer(shader.aPosLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
    }
    if (shader.aNormalLoc >= 0) {
      GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
      GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
    }
    if (shader.aUvLoc >= 0) {
      GLES20.glEnableVertexAttribArray(shader.aUvLoc)
      GLES20.glVertexAttribPointer(shader.aUvLoc, 2, GLES20.GL_FLOAT, false, stride, 6 * 4)
    }
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  fun dispose() {
    GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
  }
}

class TexturedMeshBuilder(initialCapacityFloats: Int = 8192) {
  private var data = FloatArray(initialCapacityFloats)
  private var size = 0

  private fun ensureCapacity(extra: Int) {
    if (size + extra > data.size) {
      data = data.copyOf(maxOf(data.size * 2, size + extra))
    }
  }

  private fun pushVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
    ensureCapacity(8)
    data[size++] = x
    data[size++] = y
    data[size++] = z
    data[size++] = nx
    data[size++] = ny
    data[size++] = nz
    data[size++] = u
    data[size++] = v
  }

  private fun addQuadUv(
    x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
    x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
    x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
    x4: Float, y4: Float, z4: Float, u4: Float, v4: Float,
    nx: Float, ny: Float, nz: Float,
  ) {
    pushVertex(x1, y1, z1, nx, ny, nz, u1, v1)
    pushVertex(x2, y2, z2, nx, ny, nz, u2, v2)
    pushVertex(x3, y3, z3, nx, ny, nz, u3, v3)
    pushVertex(x1, y1, z1, nx, ny, nz, u1, v1)
    pushVertex(x3, y3, z3, nx, ny, nz, u3, v3)
    pushVertex(x4, y4, z4, nx, ny, nz, u4, v4)
  }

  /**
   * Adds a single-sided textured quad whose front normal faces +Z rotated by [yawRad].
   */
  fun addSingleSidedSign(
    cx: Float,
    cy: Float,
    cz: Float,
    width: Float,
    height: Float,
    yawRad: Float,
    tileIdx: Int,
  ) {
    val col = tileIdx % 8
    val row = tileIdx / 8
    val uInset = 0.002f
    val vInset = 0.004f
    val uLeft = col * 0.125f + uInset
    val uRight = (col + 1) * 0.125f - uInset
    val vTop = row * 0.25f + vInset
    val vBot = (row + 1) * 0.25f - vInset

    val hw = width * 0.5f
    val hh = height * 0.5f
    val c = cos(yawRad)
    val s = sin(yawRad)
    val nx = s
    val nz = c

    val lx = cx - hw * c
    val lz = cz + hw * s
    val rx = cx + hw * c
    val rz = cz - hw * s

    addQuadUv(
      lx, cy - hh, lz, uLeft, vBot,
      rx, cy - hh, rz, uRight, vBot,
      rx, cy + hh, rz, uRight, vTop,
      lx, cy + hh, lz, uLeft, vTop,
      nx, 0f, nz,
    )
  }

  /**
   * Adds a double-sided sign/poster/banner readable left-to-right from both front and back.
   */
  fun addDoubleSidedSign(
    cx: Float,
    cy: Float,
    cz: Float,
    width: Float,
    height: Float,
    yawRad: Float,
    tileIdx: Int,
  ) {
    val s = sin(yawRad)
    val c = cos(yawRad)
    val off = 0.025f
    addSingleSidedSign(cx + s * off, cy, cz + c * off, width, height, yawRad, tileIdx)
    addSingleSidedSign(cx - s * off, cy, cz - c * off, width, height, yawRad + PI.toFloat(), tileIdx)
  }

  fun buildGpuMesh(): TexturedGpuMesh {
    val vertexCount = size / 8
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
    return TexturedGpuMesh(vboId, vertexCount)
  }
}

data class SignPlacement(
  val x: Float,
  val y: Float,
  val z: Float,
  val width: Float,
  val height: Float,
  val yawRad: Float,
  val tileIdx: Int,
  val doubleSided: Boolean = true,
)

object StreetSignAtlas {
  const val TILE_MAYAR_DOA = 0
  const val TILE_RICKSHAW_ART = 1
  const val TILE_ELECTION_POSTER = 2
  const val TILE_WALL_POSTER_CLUSTER = 3
  const val TILE_JULY_GRAFFITI_1 = 4
  const val TILE_JULY_GRAFFITI_2 = 5
  const val TILE_TONG_TEA_SIGN = 6
  const val TILE_REPAIR_GARAGE_SIGN = 7
  const val TILE_HIGHWAY_DIRECTION = 8
  const val TILE_HAND_FAN_BANNER = 9
  const val TILE_METRO_BANNER = 10
  const val TILE_BUS_ROUTE_BOARD = 11
  const val TILE_BANK_VAULT_SIGN = 12
  const val TILE_COACHING_BANNER = 13
  const val TILE_TRAFFIC_BANNER = 14
  const val TILE_TOURISM_BANNER = 15
  const val TILE_ATM_BOOTH = 16
  const val TILE_CHAI_SHOP = 17
  const val TILE_PHARMACY_STORE = 18
  const val TILE_MOBILE_AGENT = 19
  const val TILE_POLICE_BOX = 20
  const val TILE_LOCAL_BAZAR = 21

  fun createStreetAtlasTexture(): Int {
    val bmp = Bitmap.createBitmap(2048, 1024, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.TRANSPARENT)

    for (tile in 0 until 22) {
      val col = tile % 8
      val row = tile / 8
      val x0 = col * 256f
      val y0 = row * 256f
      canvas.save()
      canvas.translate(x0, y0)
      canvas.clipRect(0f, 0f, 256f, 256f)
      drawTile(canvas, tile)
      canvas.restore()
    }

    val texIds = IntArray(1)
    GLES20.glGenTextures(1, texIds, 0)
    val texId = texIds[0]
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
    GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    bmp.recycle()
    return texId
  }

  private fun drawTile(c: Canvas, tile: Int) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.DEFAULT_BOLD
    }

    fun strokeBorder(color: Int, width: Float = 8f, pad: Float = 6f) {
      p.style = Paint.Style.STROKE
      p.color = color
      p.strokeWidth = width
      c.drawRect(pad, pad, 256f - pad, 256f - pad, p)
      p.style = Paint.Style.FILL
    }

    when (tile) {
      TILE_MAYAR_DOA -> {
        // Ornate "মায়ের দোয়া / আল্লাহর দান" Bangladeshi vehicle backplate
        p.shader = LinearGradient(0f, 0f, 0f, 256f, Color.rgb(185, 28, 28), Color.rgb(6, 78, 59), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 256f, 256f, p)
        p.shader = null
        strokeBorder(Color.rgb(250, 204, 21), 10f, 8f)
        strokeBorder(Color.WHITE, 3f, 18f)

        // Floral medallions in 4 corners
        p.color = Color.rgb(250, 204, 21)
        for ((fx, fy) in listOf(30f to 30f, 226f to 30f, 30f to 226f, 226f to 226f)) {
          c.drawCircle(fx, fy, 11f, p)
          p.color = Color.rgb(239, 68, 68)
          c.drawCircle(fx, fy, 6f, p)
          p.color = Color.rgb(250, 204, 21)
        }

        // Top Crescent & Star
        tPaint.color = Color.rgb(253, 224, 71)
        tPaint.textSize = 24f
        c.drawText("★ আল্লাহর ভরসা ★", 128f, 52f, tPaint)

        // Main "মায়ের দোয়া" Gold Banner Pill
        p.color = Color.rgb(15, 23, 42)
        c.drawRoundRect(RectF(24f, 68f, 232f, 154f), 20f, 20f, p)
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(250, 204, 21)
        p.strokeWidth = 4f
        c.drawRoundRect(RectF(24f, 68f, 232f, 154f), 20f, 20f, p)
        p.style = Paint.Style.FILL

        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 40f
        c.drawText("মায়ের দোয়া", 128f, 124f, tPaint)

        tPaint.color = Color.WHITE
        tPaint.textSize = 24f
        c.drawText("দূরত্ব বজায় রাখুন", 128f, 192f, tPaint)
        tPaint.color = Color.rgb(167, 243, 208)
        tPaint.textSize = 20f
        c.drawText("ঢাকা মেট্রো - থ • ১৪-৭৮৬", 128f, 228f, tPaint)
      }

      TILE_RICKSHAW_ART -> {
        // UNESCO Traditional Rickshaw Folk Art (lotus, bright sun, royal tiger stripes, geometric border)
        p.color = Color.rgb(22, 101, 52)
        c.drawRect(0f, 0f, 256f, 256f, p)
        p.color = Color.rgb(245, 158, 11)
        c.drawRect(12f, 12f, 244f, 244f, p)
        p.color = Color.rgb(30, 64, 175)
        c.drawRect(24f, 24f, 232f, 232f, p)

        // Sun & river ripples
        p.color = Color.rgb(220, 38, 38)
        c.drawCircle(128f, 92f, 48f, p)
        p.color = Color.rgb(250, 204, 21)
        c.drawCircle(128f, 92f, 34f, p)

        // Stylized Lotus Petals
        p.color = Color.rgb(244, 114, 182)
        c.drawOval(RectF(68f, 112f, 188f, 168f), p)
        p.color = Color.rgb(236, 72, 153)
        c.drawOval(RectF(94f, 98f, 162f, 166f), p)

        // River waves
        p.color = Color.rgb(6, 182, 212)
        c.drawRect(24f, 166f, 232f, 202f, p)
        p.color = Color.WHITE
        for (wx in 34..214 step 36) {
          c.drawOval(RectF(wx.toFloat(), 176f, wx + 26f, 190f), p)
        }

        // Bottom Plate
        p.color = Color.rgb(185, 28, 28)
        c.drawRect(24f, 200f, 232f, 234f, p)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 25f
        c.drawText("মায়ের দোয়া • বাংলা", 128f, 225f, tPaint)
      }

      TILE_ELECTION_POSTER -> {
        // Authentic Bangladeshi Black-and-White Laminated Election Poster
        p.color = Color.rgb(244, 244, 240)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(24, 24, 27), 8f, 8f)

        // Top slogan bar
        p.color = Color.rgb(24, 24, 27)
        c.drawRect(14f, 14f, 242f, 50f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 20f
        c.drawText("নগর উন্নয়নে যোগ্য প্রার্থী", 128f, 39f, tPaint)

        // Candidate portrait frame (left) + Ballot symbol (right)
        p.color = Color.rgb(212, 212, 216)
        c.drawRect(22f, 60f, 128f, 162f, p)
        p.color = Color.rgb(39, 39, 42)
        c.drawCircle(75f, 94f, 20f, p) // Head silhouette
        c.drawOval(RectF(42f, 118f, 108f, 162f), p) // Shoulders

        // Election Symbol Box (Torch / Wheel / Star)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = Color.rgb(24, 24, 27)
        c.drawRect(138f, 60f, 234f, 140f, p)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(220, 38, 38)
        c.drawCircle(186f, 96f, 22f, p)
        p.color = Color.rgb(250, 204, 21)
        c.drawCircle(186f, 96f, 10f, p)
        tPaint.color = Color.rgb(24, 24, 27)
        tPaint.textSize = 18f
        c.drawText("প্রতীক: সূর্য", 186f, 158f, tPaint)

        // Bottom appeal
        p.color = Color.rgb(24, 24, 27)
        c.drawRect(20f, 170f, 236f, 210f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 24f
        c.drawText("দোয়া ও সমর্থন চাই", 128f, 198f, tPaint)

        tPaint.color = Color.rgb(63, 63, 70)
        tPaint.textSize = 18f
        c.drawText("ভোট দিন • ঢাকা সিটি", 128f, 234f, tPaint)
      }

      TILE_WALL_POSTER_CLUSTER -> {
        // Layered Dhaka Wall Posters: To-Let, Coaching, Medical, Election mix
        p.color = Color.rgb(214, 211, 209)
        c.drawRect(0f, 0f, 256f, 256f, p)

        // Poster 1: TO-LET (Red/White)
        p.color = Color.rgb(255, 251, 235)
        c.drawRect(10f, 12f, 134f, 134f, p)
        p.color = Color.rgb(185, 28, 28)
        c.drawRect(10f, 12f, 134f, 44f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("টু-লেট", 72f, 36f, tPaint)
        tPaint.color = Color.rgb(24, 24, 27)
        tPaint.textSize = 16f
        c.drawText("ফ্ল্যাট ভাড়া", 72f, 70f, tPaint)
        c.drawText("ফ্যামিলি বাসা", 72f, 94f, tPaint)
        c.drawText("০১৭XX-XXXXXX", 72f, 120f, tPaint)

        // Poster 2: Election / Rally (Green/Black)
        p.color = Color.WHITE
        c.drawRect(122f, 22f, 246f, 148f, p)
        p.color = Color.rgb(21, 128, 61)
        c.drawRect(122f, 22f, 246f, 56f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 20f
        c.drawText("শুভেচ্ছা বার্তা", 184f, 46f, tPaint)
        tPaint.color = Color.rgb(24, 24, 27)
        tPaint.textSize = 17f
        c.drawText("এলাকাবাসীর", 184f, 84f, tPaint)
        c.drawText("পক্ষ থেকে", 184f, 108f, tPaint)
        c.drawText("অভিনন্দন", 184f, 132f, tPaint)

        // Poster 3: Bottom Coaching / Event Banner
        p.color = Color.rgb(254, 249, 195)
        c.drawRect(18f, 138f, 238f, 244f, p)
        p.color = Color.rgb(30, 58, 138)
        c.drawRect(18f, 138f, 238f, 174f, p)
        tPaint.color = Color.rgb(253, 224, 71)
        tPaint.textSize = 22f
        c.drawText("ভর্তি ও বইমেলা ২০২৬", 128f, 164f, tPaint)
        tPaint.color = Color.rgb(30, 41, 59)
        tPaint.textSize = 18f
        c.drawText("বিশেষ ছাড়ে ব্যাচ শুরু", 128f, 202f, tPaint)
        tPaint.color = Color.rgb(185, 28, 28)
        c.drawText("ফার্মগেট • নীলক্ষেত", 128f, 230f, tPaint)
      }

      TILE_JULY_GRAFFITI_1 -> {
        // Iconic 2024-2026 Dhaka Wall Graffiti ("দেশটা কারো বাপের না")
        p.color = Color.rgb(245, 243, 238)
        c.drawRect(0f, 0f, 256f, 256f, p)
        // Subtle spray paint smudge
        p.color = Color.rgb(220, 38, 38)
        c.drawCircle(128f, 78f, 46f, p)
        p.color = Color.rgb(245, 243, 238)
        c.drawRect(20f, 100f, 236f, 150f, p)

        // Black stencil lines
        p.color = Color.rgb(17, 24, 39)
        c.drawRect(0f, 0f, 256f, 16f, p)
        c.drawRect(0f, 240f, 256f, 256f, p)

        tPaint.color = Color.rgb(17, 24, 39)
        tPaint.textSize = 31f
        c.drawText("দেশটা কারো", 128f, 132f, tPaint)
        tPaint.color = Color.rgb(185, 28, 28)
        tPaint.textSize = 34f
        c.drawText("বাপের না!", 128f, 176f, tPaint)

        tPaint.color = Color.rgb(21, 128, 61)
        tPaint.textSize = 20f
        c.drawText("• নতুন বাংলাদেশ •", 128f, 218f, tPaint)
      }

      TILE_JULY_GRAFFITI_2 -> {
        // Iconic TSC / Metro Pier Mural ("৩৬ জুলাই • পানি লাগবে পানি?")
        p.shader = LinearGradient(0f, 0f, 256f, 256f, Color.rgb(254, 242, 242), Color.rgb(236, 253, 245), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 256f, 256f, p)
        p.shader = null

        // Green-Red Rising Sun & Dove brush art
        p.color = Color.rgb(22, 163, 74)
        c.drawRect(14f, 16f, 242f, 64f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 28f
        c.drawText("৩৬ জুলাই ২০২৪", 128f, 50f, tPaint)

        // Sun circle
        p.color = Color.rgb(220, 38, 38)
        c.drawCircle(128f, 122f, 36f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("সাম্য", 128f, 130f, tPaint)

        p.color = Color.rgb(15, 23, 42)
        c.drawRect(14f, 168f, 242f, 240f, p)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 24f
        c.drawText("পানি লাগবে, পানি?", 128f, 200f, tPaint)
        tPaint.color = Color.rgb(167, 243, 208)
        tPaint.textSize = 18f
        c.drawText("চিরস্মরণীয় ঢাকা দেয়াল", 128f, 228f, tPaint)
      }

      TILE_TONG_TEA_SIGN -> {
        // Tong Tea Stall Flex Banner
        p.color = Color.rgb(120, 53, 15)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(251, 191, 36), 8f, 6f)
        p.color = Color.rgb(22, 101, 52)
        c.drawRect(16f, 16f, 240f, 118f, p)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 30f
        c.drawText("বিসমিল্লাহ", 128f, 58f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 28f
        c.drawText("টং চা ও সিঙ্গারা", 128f, 98f, tPaint)

        tPaint.color = Color.rgb(253, 230, 138)
        tPaint.textSize = 24f
        c.drawText("গরম দুধ চা • কেক", 128f, 164f, tPaint)
        p.color = Color.rgb(220, 38, 38)
        c.drawRoundRect(RectF(42f, 186f, 214f, 236f), 14f, 14f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 26f
        c.drawText("প্রতি কাপ ৳২০", 128f, 220f, tPaint)
      }

      TILE_REPAIR_GARAGE_SIGN -> {
        // Vehicle Repair Workshop Sign ("মা-বাবার দোয়া মটরস")
        p.color = Color.rgb(30, 58, 138)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(250, 204, 21), 10f, 6f)
        p.color = Color.rgb(250, 204, 21)
        c.drawRect(18f, 18f, 238f, 98f, p)
        tPaint.color = Color.rgb(15, 23, 42)
        tPaint.textSize = 28f
        c.drawText("মা-বাবার দোয়া", 128f, 54f, tPaint)
        tPaint.textSize = 26f
        c.drawText("মটরস ও গ্যারেজ", 128f, 88f, tPaint)

        tPaint.color = Color.WHITE
        tPaint.textSize = 23f
        c.drawText("গাড়ি, সিএনজি ও ট্যাংক", 128f, 144f, tPaint)
        tPaint.color = Color.rgb(134, 239, 172)
        tPaint.textSize = 25f
        c.drawText("🔧 ১০০% মেরামত", 128f, 186f, tPaint)
        tPaint.color = Color.rgb(253, 224, 71)
        tPaint.textSize = 22f
        c.drawText("মাত্র ৳১০০", 128f, 224f, tPaint)
      }

      TILE_HIGHWAY_DIRECTION -> {
        // Bangladesh National Highway Overhead Green Signboard
        p.color = Color.rgb(6, 95, 70)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.WHITE, 8f, 8f)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 24f
        c.drawText("↑ জাতীয় সংসদ ভবন", 128f, 66f, tPaint)
        p.color = Color.WHITE
        c.drawRect(24f, 88f, 232f, 92f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 24f
        c.drawText("← মিরপুর • লালবাগ", 128f, 136f, tPaint)
        p.color = Color.WHITE
        c.drawRect(24f, 158f, 232f, 162f, p)
        tPaint.color = Color.WHITE
        c.drawText("মতিঝিল • পদ্মা সেতু →", 128f, 206f, tPaint)
      }

      TILE_HAND_FAN_BANNER -> {
        // Talpakha & Hand Fan Street Vendor Banner
        p.color = Color.rgb(234, 88, 12)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(254, 240, 138), 8f, 6f)
        p.color = Color.rgb(255, 251, 235)
        c.drawCircle(52f, 66f, 32f, p)
        p.color = Color.rgb(22, 163, 74)
        c.drawCircle(52f, 66f, 20f, p)
        p.color = Color.rgb(185, 28, 28)
        c.drawRect(49f, 94f, 55f, 128f, p)

        tPaint.color = Color.WHITE
        tPaint.textSize = 26f
        c.drawText("দেশি তালপাখা", 154f, 64f, tPaint)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 24f
        c.drawText("ও হ্যান্ড ফ্যান", 154f, 98f, tPaint)

        p.color = Color.rgb(124, 45, 18)
        c.drawRect(18f, 140f, 238f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("নকশী হাতপাখা ও", 128f, 178f, tPaint)
        tPaint.color = Color.rgb(186, 230, 253)
        tPaint.textSize = 24f
        c.drawText("মিনি চার্জার ফ্যান", 128f, 214f, tPaint)
      }

      TILE_METRO_BANNER -> {
        // Dhaka Metro Rail (MRT-6) Clean City Banner
        p.color = Color.rgb(248, 250, 252)
        c.drawRect(0f, 0f, 256f, 256f, p)
        p.color = Color.rgb(0, 135, 81)
        c.drawRect(0f, 0f, 256f, 90f, p)
        p.color = Color.rgb(217, 43, 58)
        c.drawRect(0f, 90f, 256f, 108f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 28f
        c.drawText("ঢাকা মেট্রোরেল", 128f, 44f, tPaint)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 22f
        c.drawText("MRT-6 • উত্তরা–মতিঝিল", 128f, 76f, tPaint)

        tPaint.color = Color.rgb(15, 23, 42)
        tPaint.textSize = 24f
        c.drawText("পরিচ্ছন্ন ও আধুনিক", 128f, 164f, tPaint)
        tPaint.color = Color.rgb(0, 135, 81)
        tPaint.textSize = 28f
        c.drawText("স্মার্ট ঢাকা", 128f, 208f, tPaint)
      }

      TILE_BUS_ROUTE_BOARD -> {
        // Dhaka Red-Green Bus Route Signboard
        p.color = Color.rgb(245, 158, 11)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(15, 23, 42), 8f, 6f)
        p.color = Color.rgb(0, 135, 81)
        c.drawRect(14f, 14f, 242f, 84f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 26f
        c.drawText("ঢাকা নগর পরিবহন", 128f, 58f, tPaint)

        tPaint.color = Color.rgb(15, 23, 42)
        tPaint.textSize = 28f
        c.drawText("উত্তরা ↔ ফার্মগেট", 128f, 136f, tPaint)
        tPaint.color = Color.rgb(185, 28, 28)
        tPaint.textSize = 28f
        c.drawText("↔ মতিঝিল ↔", 128f, 178f, tPaint)

        p.color = Color.rgb(15, 23, 42)
        c.drawRect(24f, 198f, 232f, 236f, p)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 22f
        c.drawText("সিটিং সার্ভিস • গেটলক", 128f, 224f, tPaint)
      }

      TILE_BANK_VAULT_SIGN -> {
        // Bank & Gold Vault Heist Target Sign
        p.color = Color.rgb(15, 23, 42)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(250, 204, 21), 10f, 6f)
        p.color = Color.rgb(250, 204, 21)
        c.drawCircle(128f, 64f, 34f, p)
        tPaint.color = Color.rgb(15, 23, 42)
        tPaint.textSize = 36f
        c.drawText("৳", 128f, 78f, tPaint)

        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 26f
        c.drawText("কমার্শিয়াল ব্যাংক", 128f, 140f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 24f
        c.drawText("ও গোল্ড ভল্ট", 128f, 176f, tPaint)
        p.color = Color.rgb(220, 38, 38)
        c.drawRect(26f, 196f, 230f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("⚠ উচ্চ নিরাপত্তা এলাকা", 128f, 224f, tPaint)
      }

      TILE_COACHING_BANNER -> {
        // Authentic Dhaka Farmgate Coaching & Book Fair Banner
        p.color = Color.rgb(29, 78, 216)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.WHITE, 6f, 6f)
        p.color = Color.rgb(250, 204, 21)
        c.drawRect(14f, 14f, 242f, 76f, p)
        tPaint.color = Color.rgb(15, 23, 42)
        tPaint.textSize = 26f
        c.drawText("ভর্তি চলছে • ২০২৬", 128f, 54f, tPaint)

        tPaint.color = Color.WHITE
        tPaint.textSize = 26f
        c.drawText("ঢাকা স্পেশাল কোচিং", 128f, 126f, tPaint)
        tPaint.color = Color.rgb(191, 219, 254)
        tPaint.textSize = 21f
        c.drawText("মেডিকেল • বুয়েট • ঢাবি", 128f, 168f, tPaint)
        p.color = Color.rgb(220, 38, 38)
        c.drawRect(24f, 192f, 232f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("ফার্মগেট • ঢাকা-১২১৫", 128f, 222f, tPaint)
      }

      TILE_TRAFFIC_BANNER -> {
        // Dhaka Traffic Police Awareness Banner
        p.color = Color.rgb(15, 23, 42)
        c.drawRect(0f, 0f, 256f, 256f, p)
        p.color = Color.rgb(220, 38, 38)
        c.drawRect(0f, 0f, 256f, 64f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 24f
        c.drawText("ঢাকা মেট্রোপলিটন পুলিশ", 128f, 42f, tPaint)

        tPaint.color = Color.rgb(250, 204, 21)
        tPaint.textSize = 28f
        c.drawText("ট্রাফিক আইন মানুন", 128f, 120f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("হেলমেট পরুন • সিটবেল্ট বাঁধুন", 128f, 166f, tPaint)
        p.color = Color.rgb(22, 163, 74)
        c.drawRect(22f, 194f, 234f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("নিরাপদ সড়ক চাই", 128f, 222f, tPaint)
      }

      TILE_TOURISM_BANNER -> {
        p.shader = LinearGradient(0f, 0f, 0f, 256f, Color.rgb(2, 132, 199), Color.rgb(0, 135, 81), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 256f, 256f, p)
        p.shader = null
        strokeBorder(Color.rgb(254, 240, 138), 8f, 6f)
        p.color = Color.rgb(220, 38, 38)
        c.drawCircle(128f, 68f, 30f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 28f
        c.drawText("সুন্দর বাংলাদেশ", 128f, 138f, tPaint)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 20f
        c.drawText("কক্সবাজার • সিলেট • সুন্দরবন", 128f, 180f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 20f
        c.drawText("স্বাগতম পর্যটক", 128f, 220f, tPaint)
      }

      TILE_ATM_BOOTH -> {
        // 24 Hour Bank ATM Booth Sign (Blue / Emerald / Cyan Glow)
        p.color = Color.rgb(12, 34, 74)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(56, 189, 248), 8f, 6f)
        p.color = Color.rgb(0, 135, 81)
        c.drawRect(14f, 14f, 242f, 92f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 36f
        c.drawText("ATM বুথ", 128f, 66f, tPaint)
        p.color = Color.rgb(250, 204, 21)
        c.drawRoundRect(RectF(32f, 108f, 224f, 156f), 12f, 12f, p)
        tPaint.color = Color.rgb(15, 23, 42)
        tPaint.textSize = 24f
        c.drawText("২৪ ঘণ্টা ফাস্ট ক্যাশ", 128f, 140f, tPaint)
        tPaint.color = Color.rgb(125, 211, 252)
        tPaint.textSize = 21f
        c.drawText("বাংলা ব্যাংক নেটওয়ার্ক", 128f, 198f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 18f
        c.drawText("সিসিটিভি আওতাধীন", 128f, 228f, tPaint)
      }

      TILE_CHAI_SHOP -> {
        // Corner Chayer Dokan & Nasta Sign
        p.color = Color.rgb(146, 64, 14)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(253, 224, 71), 8f, 6f)
        p.color = Color.rgb(21, 128, 61)
        c.drawRect(14f, 14f, 242f, 98f, p)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 28f
        c.drawText("মামা-ভাগিনা", 128f, 52f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 28f
        c.drawText("চায়ের দোকান", 128f, 86f, tPaint)
        tPaint.color = Color.rgb(254, 249, 195)
        tPaint.textSize = 22f
        c.drawText("মালাই চা • পরোটা • ডিম", 128f, 144f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 21f
        c.drawText("বিস্কুট ও সিঙ্গারা পাওয়া যায়", 128f, 182f, tPaint)
        p.color = Color.rgb(220, 38, 38)
        c.drawRect(36f, 200f, 220f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("গরম চা ৳২০", 128f, 226f, tPaint)
      }

      TILE_PHARMACY_STORE -> {
        // Bangladeshi Corner Pharmacy & General Store
        p.color = Color.rgb(248, 250, 252)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(22, 163, 74), 8f, 6f)
        p.color = Color.rgb(220, 38, 38)
        c.drawRect(14f, 14f, 242f, 88f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 26f
        c.drawText("✚ মদিনা ফার্মেসি", 128f, 60f, tPaint)
        tPaint.color = Color.rgb(22, 101, 52)
        tPaint.textSize = 23f
        c.drawText("মেডিসিন ও ফাস্ট-এইড", 128f, 134f, tPaint)
        tPaint.color = Color.rgb(30, 41, 59)
        tPaint.textSize = 21f
        c.drawText("ডিপার্টমেন্টাল স্টোর", 128f, 174f, tPaint)
        p.color = Color.rgb(22, 163, 74)
        c.drawRect(28f, 196f, 228f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("২৪ ঘণ্টা খোলা", 128f, 224f, tPaint)
      }

      TILE_MOBILE_AGENT -> {
        // Mobile Banking & Flexiload Booth ("বিকাশ • নগদ এজেন্ট")
        p.color = Color.rgb(190, 24, 93)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(253, 224, 71), 8f, 6f)
        p.color = Color.WHITE
        c.drawRect(16f, 16f, 240f, 90f, p)
        tPaint.color = Color.rgb(190, 24, 93)
        tPaint.textSize = 28f
        c.drawText("বিকাশ • নগদ", 128f, 62f, tPaint)
        tPaint.color = Color.rgb(254, 240, 138)
        tPaint.textSize = 24f
        c.drawText("এজেন্ট ও রিচার্জ বুথ", 128f, 136f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("ক্যাশ-ইন • ক্যাশ-আউট", 128f, 176f, tPaint)
        p.color = Color.rgb(234, 88, 12)
        c.drawRect(26f, 198f, 230f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 21f
        c.drawText("সিম ও মোবাইল সার্ভিস", 128f, 224f, tPaint)
      }

      TILE_POLICE_BOX -> {
        // DMP Police Box & Citizen Help Desk
        p.color = Color.rgb(15, 23, 42)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(59, 130, 246), 8f, 6f)
        p.color = Color.rgb(37, 99, 235)
        c.drawRect(14f, 14f, 242f, 86f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 28f
        c.drawText("পুলিশ বক্স • DMP", 128f, 60f, tPaint)
        tPaint.color = Color.rgb(250, 204, 21)
        tPaint.textSize = 24f
        c.drawText("জরুরি সহায়তা ৯৯৯", 128f, 136f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 21f
        c.drawText("ঢাকা মেট্রোপলিটন পুলিশ", 128f, 178f, tPaint)
        p.color = Color.rgb(220, 38, 38)
        c.drawRect(26f, 198f, 230f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 20f
        c.drawText("সতর্ক ও নিরাপদ থাকুন", 128f, 224f, tPaint)
      }

      else -> {
        // TILE_LOCAL_BAZAR
        p.color = Color.rgb(21, 94, 117)
        c.drawRect(0f, 0f, 256f, 256f, p)
        strokeBorder(Color.rgb(251, 191, 36), 8f, 6f)
        p.color = Color.rgb(245, 158, 11)
        c.drawRect(14f, 14f, 242f, 88f, p)
        tPaint.color = Color.rgb(15, 23, 42)
        tPaint.textSize = 27f
        c.drawText("ঢাকা নিউ মার্কেট", 128f, 60f, tPaint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 24f
        c.drawText("বস্ত্র, বই ও ইলেকট্রনিক্স", 128f, 138f, tPaint)
        tPaint.color = Color.rgb(167, 243, 208)
        tPaint.textSize = 21f
        c.drawText("পাইকারি ও খুচরা বিক্রয়", 128f, 178f, tPaint)
        p.color = Color.rgb(185, 28, 28)
        c.drawRect(26f, 198f, 230f, 236f, p)
        tPaint.color = Color.WHITE
        tPaint.textSize = 22f
        c.drawText("সুলভ মূল্যে সেরা মান", 128f, 224f, tPaint)
      }
    }
  }

  fun buildWorldTexturedSigns(
    installedZones: Set<WorldZone>,
    extraDetail: Boolean,
    dynamicSigns: List<SignPlacement> = emptyList(),
  ): TexturedGpuMesh {
    val tmb = TexturedMeshBuilder(24576)
    val zones = installedZones + WorldZone.DHAKA

    fun addHangingElectionRope(cx: Float, y: Float, cz: Float, spanWidth: Float, alongX: Boolean, count: Int) {
      for (i in 0 until count) {
        val frac = if (count <= 1) 0f else (i.toFloat() / (count - 1) - 0.5f)
        val sag = (1f - 4f * frac * frac) * 0.38f
        val px = if (alongX) cx + frac * spanWidth else cx
        val pz = if (alongX) cz else cz + frac * spanWidth
        val yaw = if (alongX) 0f else PI.toFloat() * 0.5f
        val tile = if (i % 2 == 0) TILE_ELECTION_POSTER else TILE_WALL_POSTER_CLUSTER
        tmb.addDoubleSidedSign(px, y - sag, pz, 1.35f, 1.85f, yaw, tile)
      }
    }

    // Dynamic signs collected during Dhaka & world construction (ATMs, Chayer Dokans, Tong stalls, Booths, Shops, Alleys)
    for (s in dynamicSigns) {
      if (s.doubleSided) {
        tmb.addDoubleSidedSign(s.x, s.y, s.z, s.width, s.height, s.yawRad, s.tileIdx)
      } else {
        tmb.addSingleSidedSign(s.x, s.y, s.z, s.width, s.height, s.yawRad, s.tileIdx)
      }
    }

    // 1. Hanging Election Poster Ropes strung across Dhaka Avenues & Alleys
    addHangingElectionRope(0f, 5.8f, -12f, 10.0f, alongX = true, count = 4)
    addHangingElectionRope(0f, 5.8f, 44f, 10.0f, alongX = true, count = 4)
    addHangingElectionRope(0f, 5.8f, 118f, 10.0f, alongX = true, count = 4)
    addHangingElectionRope(-58f, 5.7f, -20f, 9.0f, alongX = false, count = 4)
    addHangingElectionRope(35f, 5.7f, 85f, 8.6f, alongX = false, count = 4)
    addHangingElectionRope(-145f, 5.7f, -8f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(215f, 5.7f, 12f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(-82f, 5.6f, 148f, 8.4f, alongX = false, count = 3)
    // Expanded Dhaka West, North, East & Old Dhaka Alley Election Ropes
    addHangingElectionRope(-245f, 5.7f, -45f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(-245f, 5.7f, 58f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(-325f, 5.7f, -80f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(-325f, 5.7f, 118f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(272f, 5.7f, -135f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(272f, 5.7f, 75f, 8.5f, alongX = true, count = 3)
    addHangingElectionRope(-195f, 5.3f, 102f, 6.0f, alongX = true, count = 3)
    addHangingElectionRope(-94f, 5.2f, -88f, 5.4f, alongX = true, count = 3)
    addHangingElectionRope(28f, 5.2f, 114f, 5.4f, alongX = true, count = 3)
    addHangingElectionRope(-32f, 5.2f, 122f, 5.4f, alongX = true, count = 3)
    addHangingElectionRope(45f, 5.4f, -220f, 5.8f, alongX = true, count = 3)
    addHangingElectionRope(135f, 5.4f, -195f, 5.8f, alongX = true, count = 3)

    // 2. Overhead Highway & Street Banners (readable from both directions)
    val overheadBanners = listOf(
      Triple(0f, -26f, TILE_HIGHWAY_DIRECTION) to true,
      Triple(0f, 16f, TILE_METRO_BANNER) to true,
      Triple(0f, 96f, TILE_TRAFFIC_BANNER) to true,
      Triple(-28f, -20f, TILE_COACHING_BANNER) to false,
      Triple(42f, -20f, TILE_TOURISM_BANNER) to false,
      Triple(-145f, -58f, TILE_METRO_BANNER) to true,
      Triple(215f, -65f, TILE_HIGHWAY_DIRECTION) to true,
      Triple(-245f, -18f, TILE_TRAFFIC_BANNER) to true,
      Triple(-325f, -142f, TILE_HIGHWAY_DIRECTION) to true,
      Triple(272f, -162f, TILE_METRO_BANNER) to true,
      Triple(272f, 165f, TILE_TRAFFIC_BANNER) to true,
      Triple(25f, -238f, TILE_TOURISM_BANNER) to false,
    )
    for ((spec, acrossX) in overheadBanners) {
      val (bx, bz, tile) = spec
      val yaw = if (acrossX) 0f else PI.toFloat() * 0.5f
      tmb.addDoubleSidedSign(bx, 6.45f, bz, 8.2f, 2.2f, yaw, tile)
    }

    // 3. Foot-Overbridge Side Banners (Farmgate x=0, z=4 & Mirpur x=-145, z=-38)
    if (extraDetail) {
      tmb.addDoubleSidedSign(0f, 5.5f, 5.2f, 9.6f, 1.35f, 0f, TILE_COACHING_BANNER)
      tmb.addDoubleSidedSign(0f, 5.5f, 2.8f, 9.6f, 1.35f, 0f, TILE_TRAFFIC_BANNER)
      tmb.addDoubleSidedSign(-145f, 5.5f, -36.8f, 8.6f, 1.35f, 0f, TILE_METRO_BANNER)
    }

    // 4. July 2024–2026 Wall Graffiti & Murals on Metro Piers, Shaheed Minar & DU Curzon Hall
    for (pz in listOf(-140f, -60f, 0f, 55f, 110f)) {
      val tile = if ((pz.toInt() / 5) % 2 == 0) TILE_JULY_GRAFFITI_1 else TILE_JULY_GRAFFITI_2
      tmb.addSingleSidedSign(-44.65f, 2.6f, pz, 2.7f, 2.7f, PI.toFloat() * 0.5f, tile)
      tmb.addSingleSidedSign(-47.35f, 2.6f, pz, 2.7f, 2.7f, -PI.toFloat() * 0.5f, TILE_JULY_GRAFFITI_2)
    }
    // Curzon Hall & Dhaka University Boundary Graffiti
    tmb.addSingleSidedSign(113f, 2.5f, 109.7f, 5.8f, 3.2f, PI.toFloat(), TILE_JULY_GRAFFITI_2)
    tmb.addSingleSidedSign(135f, 2.5f, 109.7f, 5.8f, 3.2f, PI.toFloat(), TILE_JULY_GRAFFITI_1)
    // Shaheed Minar side tribute plaque
    tmb.addSingleSidedSign(65f, 2.4f, 66.2f, 5.2f, 2.8f, 0f, TILE_JULY_GRAFFITI_1)
    // New Market Arcade Archway Banner
    tmb.addDoubleSidedSign(-82f, 4.9f, 123.6f, 6.8f, 1.8f, 0f, TILE_COACHING_BANNER)

    // 5. Layered Street Posters on Dhaka City Building Ground Walls
    val wallPosters = listOf(
      Triple(26f, 6.1f, TILE_ELECTION_POSTER) to Pair(6.0f, 2.4f),
      Triple(26f, 47.6f, TILE_WALL_POSTER_CLUSTER) to Pair(6.0f, 2.4f),
      Triple(-24f, 57.6f, TILE_JULY_GRAFFITI_1) to Pair(5.8f, 2.4f),
      Triple(-24f, 117.1f, TILE_WALL_POSTER_CLUSTER) to Pair(5.4f, 2.4f),
      Triple(-64f, 13.6f, TILE_COACHING_BANNER) to Pair(5.4f, 2.4f),
      Triple(-118f, 121.1f, TILE_ELECTION_POSTER) to Pair(5.4f, 2.4f),
    )
    for ((spec, dims) in wallPosters) {
      tmb.addSingleSidedSign(spec.first, 2.15f, spec.second, dims.first, dims.second, 0f, spec.third)
    }

    // Sections 6 & 7 (Tong Stalls, Chayer Dokans, Hand-Fan Carts, ATM Booths, Police/Mobile Booths & Alley Posters)
    // are emitted via dynamicSigns from DhakaWorldBuilder for exact 1:1 coordinate sync.

    // 8. Repair Garage Signboards ("মা-বাবার দোয়া মটরস")
    for (g in BanglaWorldCatalog.repairGarages) {
      if (!zones.contains(g.zone)) continue
      val baseY = DhakaWorldBuilder.getTerrainHeight(g.x, g.z)
      tmb.addDoubleSidedSign(g.x, baseY + 4.35f, g.z + 2.65f, 6.2f, 1.65f, 0f, TILE_REPAIR_GARAGE_SIGN)
    }

    // 9. Bank & Gold Vault Heist Signboards
    for (h in BanglaWorldCatalog.heistSpots) {
      if (!zones.contains(h.zone)) continue
      val baseY = DhakaWorldBuilder.getTerrainHeight(h.x, h.z)
      tmb.addDoubleSidedSign(h.x, baseY + 4.2f, h.z + 2.2f, 4.8f, 1.7f, 0f, TILE_BANK_VAULT_SIGN)
    }

    // 10. Regional Highway Posters & Banners when installed
    if (zones.contains(WorldZone.NORTH_BENGAL)) {
      addHangingElectionRope(-460f, 5.7f, -45f, 8.6f, alongX = true, count = 3)
      tmb.addDoubleSidedSign(-460f, 6.4f, -80f, 7.6f, 2.0f, 0f, TILE_TOURISM_BANNER)
    }
    if (zones.contains(WorldZone.SYLHET)) {
      addHangingElectionRope(440f, 5.7f, -125f, 8.6f, alongX = true, count = 3)
      tmb.addDoubleSidedSign(440f, 6.4f, -104f, 7.6f, 2.0f, 0f, TILE_TOURISM_BANNER)
    }
    if (zones.contains(WorldZone.PADMA_SUNDARBANS)) {
      tmb.addDoubleSidedSign(0f, 6.5f, 265f, 9.0f, 2.3f, 0f, TILE_HIGHWAY_DIRECTION)
    }
    if (zones.contains(WorldZone.BANDARBAN_SYLHET)) {
      addHangingElectionRope(460f, 5.7f, 305f, 8.8f, alongX = true, count = 3)
      tmb.addDoubleSidedSign(460f, 6.4f, 272f, 8.0f, 2.1f, 0f, TILE_TRAFFIC_BANNER)
    }
    if (zones.contains(WorldZone.COXS_BAZAR)) {
      tmb.addDoubleSidedSign(580f, 6.4f, 825f, 8.2f, 2.2f, 0f, TILE_TOURISM_BANNER)
    }

    return tmb.buildGpuMesh()
  }

  fun buildVehicleDecalMeshes(): Map<VehicleType, TexturedGpuMesh> {
    val result = mutableMapOf<VehicleType, TexturedGpuMesh>()

    // 1. Rickshaw: Iconic UNESCO Folk Art Backplate + "মায়ের দোয়া"
    TexturedMeshBuilder(512).apply {
      addSingleSidedSign(0f, 1.38f, -1.215f, 1.24f, 0.76f, PI.toFloat(), TILE_RICKSHAW_ART)
      addSingleSidedSign(0f, 0.76f, -1.215f, 0.96f, 0.28f, PI.toFloat(), TILE_MAYAR_DOA)
      addSingleSidedSign(0.685f, 1.05f, -0.68f, 0.72f, 0.34f, PI.toFloat() * 0.5f, TILE_RICKSHAW_ART)
      addSingleSidedSign(-0.685f, 1.05f, -0.68f, 0.72f, 0.34f, -PI.toFloat() * 0.5f, TILE_RICKSHAW_ART)
      result[VehicleType.RICKSHAW] = buildGpuMesh()
    }

    // 2. CNG Auto: "মায়ের দোয়া / আল্লাহর দান" rear & roof brow plates
    TexturedMeshBuilder(512).apply {
      addSingleSidedSign(0f, 0.78f, -1.34f, 1.18f, 0.44f, PI.toFloat(), TILE_MAYAR_DOA)
      addSingleSidedSign(0f, 1.88f, 1.09f, 1.12f, 0.22f, 0f, TILE_MAYAR_DOA)
      addSingleSidedSign(0.735f, 0.76f, -0.25f, 0.88f, 0.34f, PI.toFloat() * 0.5f, TILE_MAYAR_DOA)
      addSingleSidedSign(-0.735f, 0.76f, -0.25f, 0.88f, 0.34f, -PI.toFloat() * 0.5f, TILE_MAYAR_DOA)
      result[VehicleType.CNG] = buildGpuMesh()
    }

    // 3. City Bus: "উত্তরা ↔ ফার্মগেট ↔ মতিঝিল" Front Route Board & "মায়ের দোয়া" Rear Art
    TexturedMeshBuilder(512).apply {
      addSingleSidedSign(0f, 2.36f, 3.47f, 1.38f, 0.28f, 0f, TILE_BUS_ROUTE_BOARD)
      addSingleSidedSign(0f, 0.96f, -3.44f, 1.56f, 0.52f, PI.toFloat(), TILE_MAYAR_DOA)
      addSingleSidedSign(1.19f, 1.32f, 0f, 2.6f, 0.42f, PI.toFloat() * 0.5f, TILE_BUS_ROUTE_BOARD)
      addSingleSidedSign(-1.19f, 1.32f, 0f, 2.6f, 0.42f, -PI.toFloat() * 0.5f, TILE_BUS_ROUTE_BOARD)
      result[VehicleType.BUS] = buildGpuMesh()
    }

    // 4. Car: Rear & Front "মায়ের দোয়া / ঢাকা মেট্রো" Plate
    TexturedMeshBuilder(256).apply {
      addSingleSidedSign(0f, 0.66f, -1.97f, 0.86f, 0.26f, PI.toFloat(), TILE_MAYAR_DOA)
      addSingleSidedSign(0f, 0.56f, 1.97f, 0.74f, 0.22f, 0f, TILE_MAYAR_DOA)
      result[VehicleType.CAR] = buildGpuMesh()
    }

    // 5. Speedboat: "মায়ের দোয়া" side decal
    TexturedMeshBuilder(256).apply {
      addSingleSidedSign(0.94f, 0.56f, 0f, 1.3f, 0.36f, PI.toFloat() * 0.5f, TILE_MAYAR_DOA)
      addSingleSidedSign(-0.94f, 0.56f, 0f, 1.3f, 0.36f, -PI.toFloat() * 0.5f, TILE_MAYAR_DOA)
      result[VehicleType.BOAT] = buildGpuMesh()
    }

    return result
  }
}
