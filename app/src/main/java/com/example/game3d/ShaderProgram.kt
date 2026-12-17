package com.example.game3d

import android.opengl.GLES20
import android.util.Log

private const val SHADER_TAG = "ShaderProgram"

object MaterialType {
    const val MATTE = 0
    const val SNOW = 1
    const val WOOD = 2
    const val COBBLE = 3
    const val KNIT = 4
    const val EMISSIVE = 5
    const val ICE = 6
    const val GLOSSY = 7
    const val SHADOW = 8
    const val STRIPE = 9
}

class WorldShader {
    val program: Int
    val aPos: Int
    val aNormal: Int
    val aUv: Int

    val uMvp: Int
    val uModel: Int
    val uNormalMat: Int
    val uColor: Int
    val uAccentColor: Int
    val uMaterial: Int
    val uTime: Int
    val uNight: Int
    val uLightDir: Int
    val uCameraPos: Int
    val uAlpha: Int
    val uEmissive: Int

    init {
        program = compileProgram(VERTEX_SRC, FRAGMENT_SRC)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aUv = GLES20.glGetAttribLocation(program, "aUv")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uNormalMat = GLES20.glGetUniformLocation(program, "uNormalMat")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uAccentColor = GLES20.glGetUniformLocation(program, "uAccentColor")
        uMaterial = GLES20.glGetUniformLocation(program, "uMaterial")
        uTime = GLES20.glGetUniformLocation(program, "uTime")
        uNight = GLES20.glGetUniformLocation(program, "uNight")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
    }

    companion object {
        private const val VERTEX_SRC = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform mat3 uNormalMat;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(uNormalMat * aNormal);
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uAccentColor;
            uniform int uMaterial;
            uniform float uTime;
            uniform float uNight;
            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform float uAlpha;
            uniform float uEmissive;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            void main() {
                // Soft elliptical ground contact shadow
                if (uMaterial == 8) {
                    float d = length(vUv - vec2(0.5)) * 2.0;
                    float falloff = 1.0 - smoothstep(0.08, 1.0, d);
                    vec3 shCol = mix(vec3(0.32, 0.45, 0.62), vec3(0.05, 0.09, 0.18), uNight);
                    gl_FragColor = vec4(shCol, falloff * uAlpha);
                    return;
                }

                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uLightDir);
                vec3 base = uColor;
                float specStrength = 0.08;
                float specPower = 18.0;
                float extraEmissive = uEmissive;

                if (uMaterial == 1) {
                    // Fresh sunlit snow with subtle drifts and sparkling micro-glints
                    float drift = sin(vWorldPos.x * 0.42 + vWorldPos.z * 0.31) * 0.5 + 0.5;
                    vec3 coolSnow = mix(vec3(0.84, 0.91, 0.98), vec3(0.55, 0.67, 0.85), uNight);
                    base = mix(coolSnow, base, 0.55 + drift * 0.45);
                    vec2 cell = mod(floor(vWorldPos.xz * 6.5), 64.0);
                    float rnd = hash21(cell);
                    float twinkle = sin(uTime * 3.8 + rnd * 62.83) * 0.5 + 0.5;
                    float spark = step(0.987, rnd) * twinkle * (1.0 - uNight * 0.35);
                    base += vec3(0.45, 0.48, 0.55) * spark;
                    specStrength = 0.16;
                    specPower = 24.0;
                } else if (uMaterial == 2) {
                    // Cozy painted timber planks
                    float plank = sin(vUv.y * 25.13 + sin(vUv.x * 6.28) * 0.3);
                    float line = smoothstep(-0.92, -0.78, plank);
                    float grain = hash21(vec2(floor(vUv.y * 8.0), floor(vUv.x * 4.0))) * 0.09;
                    base = base * (0.82 + 0.18 * line - grain);
                } else if (uMaterial == 3) {
                    // Rounded cobblestone plaza with snowy mortar
                    vec2 g = vWorldPos.xz * 1.45;
                    g.x += mod(floor(g.y), 2.0) * 0.5;
                    vec2 f = fract(g) - vec2(0.5);
                    float stone = 1.0 - smoothstep(0.30, 0.46, length(f * vec2(1.0, 1.18)));
                    float tone = hash21(mod(floor(g), 64.0)) * 0.18 - 0.09;
                    vec3 stoneCol = base + vec3(tone, tone * 0.9, tone * 0.8);
                    vec3 mortar = vec3(0.90, 0.94, 0.98);
                    base = mix(mortar, stoneCol, stone);
                } else if (uMaterial == 4) {
                    // Nordic knit sweater diamond pattern
                    float row = fract(vUv.y * 4.5);
                    float zig = abs(fract(vUv.x * 8.0) - 0.5) * 2.0;
                    float band = step(0.32, row) * step(row, 0.68) * step(abs(row - 0.5) * 5.0 + zig * 0.9, 1.0);
                    float rib = 0.95 + 0.05 * sin(vUv.x * 70.0);
                    base = mix(base, uAccentColor, band * 0.88) * rib;
                } else if (uMaterial == 5) {
                    // Warm glowing window, lantern, or fairy light
                    float pulse = 0.92 + 0.08 * sin(uTime * 3.0 + vWorldPos.x * 1.7 + vWorldPos.z);
                    extraEmissive = max(extraEmissive, mix(0.68, 1.15, uNight) * pulse);
                } else if (uMaterial == 6) {
                    // Glossy frozen skating pond
                    float streak = sin((vWorldPos.x + vWorldPos.z) * 2.4 + sin(vWorldPos.x * 0.9)) * 0.5 + 0.5;
                    base = mix(base, uAccentColor, streak * 0.35);
                    specStrength = 0.65;
                    specPower = 48.0;
                } else if (uMaterial == 7) {
                    // Glossy bauble / candy / festive paint
                    specStrength = 0.72;
                    specPower = 36.0;
                } else if (uMaterial == 9) {
                    // Crisp striped awning
                    float stripe = step(0.5, fract(vUv.x * 5.0));
                    base = mix(base, uAccentColor, stripe);
                }

                // Warm Hay Day stylized Half-Lambert lighting + hemisphere sky/snow bounce
                float ndl = dot(N, L);
                float wrap = clamp(ndl * 0.55 + 0.45, 0.0, 1.0);
                float toon = mix(wrap, smoothstep(0.16, 0.86, wrap), 0.34);

                vec3 sunCol = mix(vec3(1.06, 0.98, 0.86), vec3(0.62, 0.74, 0.98), uNight);
                vec3 skyFill = mix(vec3(0.58, 0.77, 0.96), vec3(0.24, 0.34, 0.58), uNight);
                vec3 snowBounce = mix(vec3(0.76, 0.74, 0.78), vec3(0.30, 0.28, 0.36), uNight);
                vec3 hemi = mix(snowBounce, skyFill, N.y * 0.5 + 0.5);

                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0001), specPower) * specStrength;

                float rim = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 3.0);
                vec3 rimCol = mix(vec3(1.0, 0.92, 0.76), vec3(0.62, 0.82, 1.0), uNight);

                vec3 lit = base * (hemi * 0.48 + sunCol * toon * 0.82)
                         + sunCol * spec
                         + rimCol * rim * 0.16
                         + base * extraEmissive;

                // Subtle distance horizon fog
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = smoothstep(26.0, 62.0, dist);
                vec3 fogCol = mix(vec3(0.99, 0.89, 0.77), vec3(0.19, 0.27, 0.44), uNight);
                vec3 finalCol = mix(lit, fogCol, fogFactor * 0.78);

                gl_FragColor = vec4(clamp(finalCol, 0.0, 1.0), uAlpha);
            }
        """
    }
}

class SkyShader {
    val program: Int
    val aPos: Int
    val aUv: Int
    val uNight: Int
    val uTime: Int

    init {
        program = compileProgram(VERTEX_SRC, FRAGMENT_SRC)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aUv = GLES20.glGetAttribLocation(program, "aUv")
        uNight = GLES20.glGetUniformLocation(program, "uNight")
        uTime = GLES20.glGetUniformLocation(program, "uTime")
    }

    companion object {
        private const val VERTEX_SRC = """
            attribute vec3 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = vec4(aPos.xy, 0.999, 1.0);
            }
        """

        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform float uNight;
            uniform float uTime;
            varying vec2 vUv;

            float hash(vec2 p) {
                p = fract(p * vec2(234.34, 435.345));
                p += dot(p, p + 34.23);
                return fract(p.x * p.y);
            }

            void main() {
                float y = clamp(vUv.y, 0.0, 1.0);
                vec3 dayBot = vec3(1.00, 0.88, 0.72);
                vec3 dayMid = vec3(0.68, 0.88, 0.96);
                vec3 dayTop = vec3(0.38, 0.74, 0.92);
                vec3 daySky = mix(dayBot, dayMid, smoothstep(0.05, 0.48, y));
                daySky = mix(daySky, dayTop, smoothstep(0.45, 0.98, y));

                vec3 nightBot = vec3(0.24, 0.29, 0.46);
                vec3 nightMid = vec3(0.11, 0.19, 0.36);
                vec3 nightTop = vec3(0.06, 0.11, 0.23);
                vec3 nightSky = mix(nightBot, nightMid, smoothstep(0.05, 0.50, y));
                nightSky = mix(nightSky, nightTop, smoothstep(0.48, 0.98, y));

                vec3 sky = mix(daySky, nightSky, uNight);

                // Warm winter sun / soft glowing moon glow
                vec2 sunPos = vec2(0.76, 0.74);
                float sd = length((vUv - sunPos) * vec2(1.0, 1.55));
                vec3 orbCol = mix(vec3(1.0, 0.96, 0.82), vec3(0.92, 0.95, 1.0), uNight);
                sky += orbCol * (1.0 - smoothstep(0.0, 0.28, sd)) * mix(0.42, 0.28, uNight);
                sky = mix(sky, orbCol, (1.0 - smoothstep(0.045, 0.065, sd)) * 0.85);

                // Gentle twinkling twilight stars
                if (uNight > 0.05 && y > 0.35) {
                    vec2 sc = mod(floor(vUv * vec2(90.0, 140.0)), 64.0);
                    float r = hash(sc);
                    float tw = 0.55 + 0.45 * sin(uTime * 2.8 + r * 62.8);
                    float star = step(0.992, r) * tw * uNight * smoothstep(0.35, 0.65, y);
                    sky += vec3(1.0, 0.97, 0.88) * star;
                }

                gl_FragColor = vec4(sky, 1.0);
            }
        """
    }
}

private fun compileShader(type: Int, src: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, src)
    GLES20.glCompileShader(shader)
    val status = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
        Log.e(SHADER_TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
    }
    return shader
}

private fun compileProgram(vsSrc: String, fsSrc: String): Int {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
    val program = GLES20.glCreateProgram()
    GLES20.glAttachShader(program, vs)
    GLES20.glAttachShader(program, fs)
    GLES20.glLinkProgram(program)
    val status = IntArray(1)
    GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
    if (status[0] == 0) {
        Log.e(SHADER_TAG, "Program link error: ${GLES20.glGetProgramInfoLog(program)}")
    }
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)
    return program
}
