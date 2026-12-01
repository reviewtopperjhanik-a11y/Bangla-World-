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
  val uTimeLoc: Int
  val uCameraPosLoc: Int
  val uRainMixLoc: Int
  val uSurfaceModeLoc: Int
  val uSkyZenithLoc: Int
  val uNightFactorLoc: Int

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
    uTimeLoc = GLES20.glGetUniformLocation(programId, "uTime")
    uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
    uRainMixLoc = GLES20.glGetUniformLocation(programId, "uRainMix")
    uSurfaceModeLoc = GLES20.glGetUniformLocation(programId, "uSurfaceMode")
    uSkyZenithLoc = GLES20.glGetUniformLocation(programId, "uSkyZenithColor")
    uNightFactorLoc = GLES20.glGetUniformLocation(programId, "uNightFactor")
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
      varying vec3 vWorldPos;
      varying vec3 vLocalPos;
      varying float vViewDist;

      void main() {
        vec4 worldPos = uModelMatrix * vec4(aPos, 1.0);
        vec4 clipPos = uMvpMatrix * vec4(aPos, 1.0);
        gl_Position = clipPos;
        vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
        vColor = aColor;
        vWorldPos = worldPos.xyz;
        vLocalPos = aPos;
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
      varying vec3 vColor;
      varying vec3 vWorldPos;
      varying vec3 vLocalPos;
      varying float vViewDist;

      uniform vec3 uLightDir;
      uniform vec3 uSunColor;
      uniform vec3 uAmbientColor;
      uniform vec3 uFogColor;
      uniform float uFogDensity;
      uniform float uEmissive;
      uniform vec3 uTint;
      uniform float uTime;
      uniform vec3 uCameraPos;
      uniform float uRainMix;
      uniform float uSurfaceMode;
      uniform vec3 uSkyZenithColor;
      uniform float uNightFactor;

      float hash21(vec2 p) {
        vec2 q = fract(p * vec2(0.1031, 0.1030));
        q += dot(q, q.yx + 33.33);
        return fract((q.x + q.y) * q.x);
      }

      float valueNoise(vec2 p) {
        vec2 i = floor(p);
        vec2 f = fract(p);
        vec2 u = f * f * (3.0 - 2.0 * f);
        float a = hash21(i);
        float b = hash21(i + vec2(1.0, 0.0));
        float c = hash21(i + vec2(0.0, 1.0));
        float d = hash21(i + vec2(1.0, 1.0));
        return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
      }

      vec3 filmicGrade(vec3 col) {
        vec3 c = max(col, vec3(0.0)) * 1.12;
        vec3 mapped = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
        float luma = dot(mapped, vec3(0.2126, 0.7152, 0.0722));
        vec3 naturalCol = mix(vec3(luma), mapped, 0.79);
        return pow(clamp(naturalCol, 0.0, 1.0), vec3(1.06));
      }

      void main() {
        vec3 lightDir = normalize(uLightDir);

        // Mode 4: Procedural Atmospheric Sky Dome (gradient, drifting clouds, sun/moon & twinkling stars)
        if (uSurfaceMode >= 3.5) {
          vec3 dir = normalize(vLocalPos);
          float h = clamp(dir.y, 0.0, 1.0);
          vec3 skyCol = mix(uFogColor, uSkyZenithColor, pow(max(h, 0.0001), 0.58));

          // Sun / Moon disc + soft atmospheric halo
          float sunDot = max(dot(dir, lightDir), 0.0001);
          vec3 discColor = mix(vec3(1.0, 0.93, 0.76), vec3(0.84, 0.90, 1.0), uNightFactor);
          skyCol += discColor * pow(sunDot, 12.0) * (0.26 * (1.0 - 0.5 * uRainMix));
          skyCol += discColor * smoothstep(0.9965, 0.9992, sunDot) * (1.05 - 0.80 * uRainMix);

          // Procedural drifting clouds (day/sunset)
          if (h > 0.04 && uNightFactor < 0.85) {
            vec2 cloudUv = (dir.xz / (h + 0.18)) * 1.45 + vec2(uTime * 0.015, uTime * 0.008);
            float c1 = valueNoise(cloudUv);
            float c2 = valueNoise(cloudUv * 2.3 + vec2(4.1, 7.2));
            float cloud = smoothstep(0.54, 0.82, c1 * 0.65 + c2 * 0.35);
            vec3 cloudTint = mix(vec3(0.95, 0.95, 0.96), uSunColor * 0.82 + vec3(0.22), 0.35);
            skyCol = mix(skyCol, cloudTint, cloud * 0.40 * (1.0 - uNightFactor) * (1.0 - 0.55 * uRainMix));
          }

          // Twinkling stars at night
          if (uNightFactor > 0.15 && h > 0.10 && uRainMix < 0.6) {
            vec2 starCell = floor(dir.xz / (h + 0.25) * 38.0);
            float starRand = hash21(starCell);
            if (starRand > 0.968) {
              float twinkle = 0.55 + 0.45 * sin(uTime * 2.8 + starRand * 62.8);
              float starBright = smoothstep(0.10, 0.35, h) * uNightFactor * (1.0 - uRainMix) * twinkle;
              skyCol += vec3(0.85, 0.92, 1.0) * starBright * 0.85;
            }
          }

          gl_FragColor = vec4(filmicGrade(skyCol), 1.0);
          return;
        }

        vec3 n = normalize(vNormal);
        vec3 viewDir = normalize(uCameraPos - vWorldPos);
        vec3 halfVec = normalize(lightDir + viewDir);
        vec3 base = vColor * uTint;

        // Mode 1: Animated Water (multi-octave ripples, Fresnel sky reflection & sun shimmer)
        if (uSurfaceMode >= 0.5 && uSurfaceMode < 1.5) {
          vec2 wp = mod(vWorldPos.xz, 128.0);
          float w1 = sin(wp.x * 0.72 + uTime * 1.8 + sin(wp.y * 0.42) * 1.4);
          float w2 = cos(wp.y * 0.94 - uTime * 1.45 + cos(wp.x * 0.48) * 1.1);
          float w3 = sin((wp.x + wp.y) * 1.35 + uTime * 2.3);
          vec3 wn = normalize(vec3((w1 + w3 * 0.5) * 0.11, 1.0, (w2 - w3 * 0.5) * 0.11));

          float wDiff = max(dot(wn, lightDir), 0.0);
          float fresnel = pow(max(1.0 - max(dot(wn, viewDir), 0.0), 0.0001), 2.8);
          float sunGlint = pow(max(dot(wn, halfVec), 0.0001), 72.0);
          float foam = smoothstep(1.15, 1.75, w1 + w2) * 0.12;

          vec3 waterLit = base * (uAmbientColor * 0.92 + uSunColor * wDiff * 0.62) + base * uEmissive;
          waterLit = mix(waterLit, uFogColor * 0.90 + vec3(0.04, 0.07, 0.10), clamp(fresnel * 0.72, 0.0, 0.78));
          waterLit += (uSunColor + vec3(0.12)) * sunGlint * (0.85 - 0.55 * uRainMix) + vec3(foam);

          float fogDistW = max(vViewDist, 0.0) * uFogDensity;
          float fogFactorW = clamp(1.0 - exp(-(fogDistW * fogDistW)), 0.0, 1.0);
          gl_FragColor = vec4(filmicGrade(mix(waterLit, uFogColor, fogFactorW)), 1.0);
          return;
        }

        float specStrength = 0.0;
        float specPower = 18.0;
        float aoFactor = 1.0;

        // Mode 0: Static World Procedural Materials
        if (uSurfaceMode < 0.5) {
          float maxC = max(base.r, max(base.g, base.b));
          float minC = min(base.r, min(base.g, base.b));
          vec2 xzWrapped = mod(vWorldPos.xz, 128.0);

          // Ground surfaces
          if (n.y > 0.70) {
            if (maxC < 0.34 && (maxC - minC) < 0.08) {
              // Road Asphalt grain + monsoon rain puddle reflections
              float grit = valueNoise(xzWrapped * 3.8);
              float puddle = smoothstep(0.46, 0.74, valueNoise(xzWrapped * 0.22));
              float dryTone = mix(0.88, 1.06, grit);
              float wetTone = mix(0.66, 0.50, puddle);
              base *= mix(dryTone, wetTone, uRainMix);
              specStrength = mix(0.05, 0.18 + puddle * 0.50, uRainMix);
              specPower = mix(16.0, 64.0, puddle * uRainMix);
            } else if (base.g > base.r * 1.12 && base.g > base.b * 1.12) {
              // Natural Grass & Turf variation (warm earthy undertone)
              float macroGrass = valueNoise(xzWrapped * 0.16);
              float microGrass = valueNoise(xzWrapped * 2.4);
              base *= mix(0.84, 1.08, macroGrass * 0.65 + microGrass * 0.35);
            } else if (base.r > 0.70 && base.g > 0.58 && base.b < 0.68) {
              // Beach Sand ripples
              float ripple = 0.5 + 0.5 * sin(xzWrapped.x * 1.9 + xzWrapped.y * 0.7 + valueNoise(xzWrapped * 0.6) * 2.2);
              float grain = hash21(floor(xzWrapped * 6.0));
              base *= mix(0.90, 1.04, ripple * 0.65 + grain * 0.35);
              specStrength = 0.06 * grain;
            }
          } else if (abs(n.y) < 0.45) {
            // Vertical Building Facades: floor slab lines, window bays, brick texture & ground contact AO
            float yMod = mod(max(vWorldPos.y, 0.0), 3.6);
            float slabLine = smoothstep(0.0, 0.28, yMod) * smoothstep(3.6, 3.35, yMod);
            float bayCoord = mod(vWorldPos.x + vWorldPos.z, 2.8);
            float bayEdge = smoothstep(0.0, 0.22, bayCoord) * smoothstep(2.8, 2.58, bayCoord);
            float facadePattern = mix(0.82, 1.02, slabLine * (0.45 + 0.55 * bayEdge));

            // Brick / Terracotta staggered courses
            if (base.r > base.b * 1.38 && base.r > 0.40) {
              float row = floor(max(vWorldPos.y, 0.0) * 3.5);
              float brick = valueNoise(vec2((vWorldPos.x + vWorldPos.z) * 1.8 + mod(row, 2.0) * 0.5, row));
              facadePattern *= mix(0.86, 1.06, brick);
            }
            // Reflective Glass Towers
            if (base.b > base.r * 1.25 && base.b > 0.38) {
              specStrength = 0.32;
              specPower = 36.0;
            }
            base *= facadePattern;
            aoFactor = mix(0.72, 1.0, smoothstep(0.0, 2.6, max(vWorldPos.y, 0.0)));
          }
        } else if (uSurfaceMode >= 2.5 && uSurfaceMode < 3.5) {
          // Mode 3: Dynamic Vehicles, Metro & Characters realistic satin/clearcoat
          specStrength = 0.20;
          specPower = 24.0;
        } else if (uSurfaceMode >= 1.5 && uSurfaceMode < 2.5) {
          // Mode 2: Coins, Gems, Night Lights & Beacons crisp sparkle
          specStrength = 0.36;
          specPower = 36.0;
        }

        float diff = max(dot(n, lightDir), 0.0);
        float hemi = 0.5 + 0.5 * n.y;
        float spec = pow(max(dot(n, halfVec), 0.0001), specPower) * specStrength;

        vec3 lit = base * aoFactor * (uAmbientColor * (0.58 + 0.42 * hemi) + uSunColor * diff) +
          uSunColor * spec +
          base * uEmissive;

        float fogDist = max(vViewDist, 0.0) * uFogDensity;
        float fogFactor = clamp(1.0 - exp(-(fogDist * fogDist)), 0.0, 1.0);
        vec3 finalRgb = filmicGrade(mix(lit, uFogColor, fogFactor));
        gl_FragColor = vec4(finalRgb, 1.0);
      }
    """.trimIndent()
  }
}
