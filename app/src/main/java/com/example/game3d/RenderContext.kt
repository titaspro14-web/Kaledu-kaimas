package com.example.game3d

import android.opengl.GLES20
import android.opengl.Matrix
import kotlin.math.abs

class RenderContext(
    val shader: WorldShader,
    val meshes: MeshLibrary,
) {
    private val stack = Array(20) { FloatArray(16) }
    private var depth = 0
    val viewMatrix = FloatArray(16)
    val projMatrix = FloatArray(16)
    val vpMatrix = FloatArray(16)

    private val mvp = FloatArray(16)
    private val invModel = FloatArray(16)
    private val normalMat = FloatArray(9)

    init {
        Matrix.setIdentityM(stack[0], 0)
    }

    fun resetModel() {
        depth = 0
        Matrix.setIdentityM(stack[0], 0)
    }

    fun push() {
        if (depth + 1 < stack.size) {
            System.arraycopy(stack[depth], 0, stack[depth + 1], 0, 16)
            depth++
        }
    }

    fun pop() {
        if (depth > 0) depth--
    }

    fun translate(x: Float, y: Float, z: Float) {
        Matrix.translateM(stack[depth], 0, x, y, z)
    }

    fun rotateY(deg: Float) {
        if (abs(deg) > 0.0001f) Matrix.rotateM(stack[depth], 0, deg, 0f, 1f, 0f)
    }

    fun rotateX(deg: Float) {
        if (abs(deg) > 0.0001f) Matrix.rotateM(stack[depth], 0, deg, 1f, 0f, 0f)
    }

    fun rotateZ(deg: Float) {
        if (abs(deg) > 0.0001f) Matrix.rotateM(stack[depth], 0, deg, 0f, 0f, 1f)
    }

    fun scale(sx: Float, sy: Float, sz: Float) {
        Matrix.scaleM(stack[depth], 0, sx, sy, sz)
    }

    fun scale(s: Float) = scale(s, s, s)

    fun updateVp() {
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    fun draw(
        mesh: GpuMesh,
        r: Float,
        g: Float,
        b: Float,
        material: Int = MaterialType.MATTE,
        ar: Float = 0.98f,
        ag: Float = 0.95f,
        ab: Float = 0.88f,
        alpha: Float = 1f,
        emissive: Float = 0f,
    ) {
        val model = stack[depth]
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, model, 0)

        // Inverse-transpose upper-left 3x3 for non-uniform scale lighting correctness
        if (Matrix.invertM(invModel, 0, model, 0)) {
            normalMat[0] = invModel[0]; normalMat[1] = invModel[4]; normalMat[2] = invModel[8]
            normalMat[3] = invModel[1]; normalMat[4] = invModel[5]; normalMat[5] = invModel[9]
            normalMat[6] = invModel[2]; normalMat[7] = invModel[6]; normalMat[8] = invModel[10]
        } else {
            normalMat[0] = model[0]; normalMat[1] = model[1]; normalMat[2] = model[2]
            normalMat[3] = model[4]; normalMat[4] = model[5]; normalMat[5] = model[6]
            normalMat[6] = model[8]; normalMat[7] = model[9]; normalMat[8] = model[10]
        }

        GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(shader.uModel, 1, false, model, 0)
        GLES20.glUniformMatrix3fv(shader.uNormalMat, 1, false, normalMat, 0)
        GLES20.glUniform3f(shader.uColor, r, g, b)
        GLES20.glUniform3f(shader.uAccentColor, ar, ag, ab)
        GLES20.glUniform1i(shader.uMaterial, material)
        GLES20.glUniform1f(shader.uAlpha, alpha)
        GLES20.glUniform1f(shader.uEmissive, emissive)

        mesh.draw(shader.aPos, shader.aNormal, shader.aUv)
    }

    fun drawRgb(
        mesh: GpuMesh,
        rgb: FloatArray,
        material: Int = MaterialType.MATTE,
        ar: Float = 0.98f,
        ag: Float = 0.95f,
        ab: Float = 0.88f,
        alpha: Float = 1f,
        emissive: Float = 0f,
    ) = draw(mesh, rgb[0], rgb[1], rgb[2], material, ar, ag, ab, alpha, emissive)

    fun drawShadow(x: Float, z: Float, rx: Float, rz: Float = rx, alpha: Float = 0.34f, y: Float = 0.025f) {
        GLES20.glDepthMask(false)
        push()
        translate(x, y, z)
        scale(rx, 1f, rz)
        draw(meshes.disc, 0f, 0f, 0f, MaterialType.SHADOW, alpha = alpha)
        pop()
        GLES20.glDepthMask(true)
    }

    fun projectToScreen(wx: Float, wy: Float, wz: Float, outNorm: FloatArray): Boolean {
        val cx = vpMatrix[0] * wx + vpMatrix[4] * wy + vpMatrix[8] * wz + vpMatrix[12]
        val cy = vpMatrix[1] * wx + vpMatrix[5] * wy + vpMatrix[9] * wz + vpMatrix[13]
        val cw = vpMatrix[3] * wx + vpMatrix[7] * wy + vpMatrix[11] * wz + vpMatrix[15]
        if (cw <= 0.1f) return false
        outNorm[0] = (cx / cw) * 0.5f + 0.5f
        outNorm[1] = 1f - ((cy / cw) * 0.5f + 0.5f)
        return outNorm[0] in -0.1f..1.1f && outNorm[1] in -0.1f..1.1f
    }
}
