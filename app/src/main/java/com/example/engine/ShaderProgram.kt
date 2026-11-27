package com.example.engine

import android.opengl.GLES20
import android.util.Log

class ShaderProgram {
  val programId: Int
  val aPosLoc: Int
  val aNormalLoc: Int
  val aColorLoc: Int

  val uMvpLoc: Int
  val uModelLoc: Int
  val uLightDirLoc: Int
  val uSunColorLoc: Int
  val uAmbientColorLoc: Int
  val uFogColorLoc: Int
  val uFogDensityLoc: Int
  val uEmissiveLoc: Int
  val uTintLoc: Int

  init {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
    programId = GLES20.glCreateProgram()
    GLES20.glAttachShader(programId, vs)
    GLES20.glAttachShader(programId, fs)

    GLES20.glBindAttribLocation(programId, 0, "aPos")
    GLES20.glBindAttribLocation(programId, 1, "aNormal")
    GLES20.glBindAttribLocation(programId, 2, "aColor")

    GLES20.glLinkProgram(programId)
    val linkStatus = IntArray(1)
    GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
    if (linkStatus[0] == 0) {
      Log.e("BanglaWorldGL", "Program link error: ${GLES20.glGetProgramInfoLog(programId)}")
    }
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)

    aPosLoc = GLES20.glGetAttribLocation(programId, "aPos")
    aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
    aColorLoc = GLES20.glGetAttribLocation(programId, "aColor")

    uMvpLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
    uModelLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
    uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")
    uSunColorLoc = GLES20.glGetUniformLocation(programId, "uSunColor")
    uAmbientColorLoc = GLES20.glGetUniformLocation(programId, "uAmbientColor")
    uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
    uFogDensityLoc = GLES20.glGetUniformLocation(programId, "uFogDensity")
    uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
    uTintLoc = GLES20.glGetUniformLocation(programId, "uTint")
  }

  private fun compileShader(type: Int, code: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, code)
    GLES20.glCompileShader(shader)
    val compiled = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
    if (compiled[0] == 0) {
      Log.e("BanglaWorldGL", "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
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
      attribute vec3 aColor;

      uniform mat4 uMvpMatrix;
      uniform mat4 uModelMatrix;

      varying vec3 vNormal;
      varying vec3 vColor;
      varying float vViewDist;

      void main() {
        vec4 clipPos = uMvpMatrix * vec4(aPos, 1.0);
        gl_Position = clipPos;
        vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
        vColor = aColor;
        vViewDist = clipPos.w;
      }
    """.trimIndent()

    private val FRAGMENT_SHADER = """
      precision mediump float;

      varying vec3 vNormal;
      varying vec3 vColor;
      varying float vViewDist;

      uniform vec3 uLightDir;
      uniform vec3 uSunColor;
      uniform vec3 uAmbientColor;
      uniform vec3 uFogColor;
      uniform float uFogDensity;
      uniform float uEmissive;
      uniform vec3 uTint;

      void main() {
        vec3 n = normalize(vNormal);
        float diff = max(dot(n, normalize(uLightDir)), 0.0);
        float hemi = 0.5 + 0.5 * n.y;
        vec3 base = vColor * uTint;
        vec3 lit = base * (uAmbientColor * (0.65 + 0.35 * hemi) + uSunColor * diff) + base * uEmissive;

        float fogDist = max(vViewDist, 0.0) * uFogDensity;
        float fogFactor = clamp(1.0 - exp(-(fogDist * fogDist)), 0.0, 1.0);
        vec3 finalRgb = mix(lit, uFogColor, fogFactor);
        gl_FragColor = vec4(finalRgb, 1.0);
      }
    """.trimIndent()
  }
}
