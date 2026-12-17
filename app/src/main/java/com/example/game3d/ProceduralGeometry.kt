package com.example.game3d

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object ProceduralGeometry {

    private class Builder {
        private val v = ArrayList<Float>(256)
        private val idx = ArrayList<Short>(256)

        fun vert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, w: Float): Short {
            val id = (v.size / 8).toShort()
            v.add(x); v.add(y); v.add(z)
            v.add(nx); v.add(ny); v.add(nz)
            v.add(u); v.add(w)
            return id
        }

        fun tri(a: Short, b: Short, c: Short) {
            idx.add(a); idx.add(b); idx.add(c)
        }

        fun quad(a: Short, b: Short, c: Short, d: Short) {
            tri(a, b, c)
            tri(a, c, d)
        }

        fun build(): MeshData = MeshData(v.toFloatArray(), idx.toShortArray())
    }

    fun buildFullScreenQuad(): MeshData {
        val b = Builder()
        val a = b.vert(-1f, -1f, 0f, 0f, 0f, 1f, 0f, 0f)
        val c = b.vert(1f, -1f, 0f, 0f, 0f, 1f, 1f, 0f)
        val d = b.vert(1f, 1f, 0f, 0f, 0f, 1f, 1f, 1f)
        val e = b.vert(-1f, 1f, 0f, 0f, 0f, 1f, 0f, 1f)
        b.quad(a, c, d, e)
        return b.build()
    }

    fun buildQuad(): MeshData {
        val b = Builder()
        val a = b.vert(-0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, 0f)
        val c = b.vert(0.5f, -0.5f, 0f, 0f, 0f, 1f, 1f, 0f)
        val d = b.vert(0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 1f)
        val e = b.vert(-0.5f, 0.5f, 0f, 0f, 0f, 1f, 0f, 1f)
        b.quad(a, c, d, e)
        return b.build()
    }

    fun buildCube(): MeshData {
        val b = Builder()
        val h = 0.5f
        fun face(
            p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray,
            nx: Float, ny: Float, nz: Float,
        ) {
            val a = b.vert(p0[0], p0[1], p0[2], nx, ny, nz, 0f, 0f)
            val c = b.vert(p1[0], p1[1], p1[2], nx, ny, nz, 1f, 0f)
            val d = b.vert(p2[0], p2[1], p2[2], nx, ny, nz, 1f, 1f)
            val e = b.vert(p3[0], p3[1], p3[2], nx, ny, nz, 0f, 1f)
            b.quad(a, c, d, e)
        }
        // Front (+Z)
        face(floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h), 0f, 0f, 1f)
        // Back (-Z)
        face(floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h), 0f, 0f, -1f)
        // Right (+X)
        face(floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h), 1f, 0f, 0f)
        // Left (-X)
        face(floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h), -1f, 0f, 0f)
        // Top (+Y)
        face(floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h), 0f, 1f, 0f)
        // Bottom (-Y)
        face(floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h), 0f, -1f, 0f)
        return b.build()
    }

    fun buildSphere(stacks: Int, slices: Int): MeshData {
        val b = Builder()
        val ring = slices + 1
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = v * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * (2.0 * PI).toFloat()
                val nx = sinP * cos(theta)
                val ny = cosP
                val nz = sinP * sin(theta)
                b.vert(nx, ny, nz, nx, ny, nz, u, 1f - v)
            }
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * ring + j).toShort()
                val c = ((i + 1) * ring + j).toShort()
                val d = ((i + 1) * ring + j + 1).toShort()
                val e = (i * ring + j + 1).toShort()
                b.quad(a, e, d, c)
            }
        }
        return b.build()
    }

    fun buildCylinder(slices: Int, topScale: Float, bottomScale: Float): MeshData {
        val b = Builder()
        val rTop = 0.5f * topScale
        val rBot = 0.5f * bottomScale
        val slopeY = (rBot - rTop)
        val nLen = sqrt(1f + slopeY * slopeY).coerceAtLeast(0.0001f)

        val sideStart = 0
        for (i in 0..slices) {
            val u = i.toFloat() / slices
            val ang = u * (2.0 * PI).toFloat()
            val ca = cos(ang)
            val sa = sin(ang)
            val nx = ca / nLen
            val ny = slopeY / nLen
            val nz = sa / nLen
            b.vert(ca * rBot, -0.5f, sa * rBot, nx, ny, nz, u, 0f)
            b.vert(ca * rTop, 0.5f, sa * rTop, nx, ny, nz, u, 1f)
        }
        for (i in 0 until slices) {
            val k = sideStart + i * 2
            b.quad(k.toShort(), (k + 1).toShort(), (k + 3).toShort(), (k + 2).toShort())
        }

        // Top cap
        val topCenter = b.vert(0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
        for (i in 0 until slices) {
            val a0 = i.toFloat() / slices * (2.0 * PI).toFloat()
            val a1 = (i + 1).toFloat() / slices * (2.0 * PI).toFloat()
            val p0 = b.vert(cos(a0) * rTop, 0.5f, sin(a0) * rTop, 0f, 1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f)
            val p1 = b.vert(cos(a1) * rTop, 0.5f, sin(a1) * rTop, 0f, 1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f)
            b.tri(topCenter, p1, p0)
        }

        // Bottom cap
        val botCenter = b.vert(0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
        for (i in 0 until slices) {
            val a0 = i.toFloat() / slices * (2.0 * PI).toFloat()
            val a1 = (i + 1).toFloat() / slices * (2.0 * PI).toFloat()
            val p0 = b.vert(cos(a0) * rBot, -0.5f, sin(a0) * rBot, 0f, -1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f)
            val p1 = b.vert(cos(a1) * rBot, -0.5f, sin(a1) * rBot, 0f, -1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f)
            b.tri(botCenter, p0, p1)
        }
        return b.build()
    }

    fun buildCone(slices: Int): MeshData = buildCylinder(slices, 0.02f, 1.0f)

    fun buildTorus(majorR: Float, minorR: Float, majorSegs: Int, minorSegs: Int): MeshData {
        val b = Builder()
        val ring = minorSegs + 1
        for (i in 0..majorSegs) {
            val u = i.toFloat() / majorSegs
            val theta = u * (2.0 * PI).toFloat()
            val ct = cos(theta)
            val st = sin(theta)
            for (j in 0..minorSegs) {
                val v = j.toFloat() / minorSegs
                val phi = v * (2.0 * PI).toFloat()
                val cp = cos(phi)
                val sp = sin(phi)
                val r = majorR + minorR * cp
                val x = r * ct
                val y = minorR * sp
                val z = r * st
                val nx = cp * ct
                val ny = sp
                val nz = cp * st
                b.vert(x, y, z, nx, ny, nz, u, v)
            }
        }
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val a = (i * ring + j).toShort()
                val c = ((i + 1) * ring + j).toShort()
                val d = ((i + 1) * ring + j + 1).toShort()
                val e = (i * ring + j + 1).toShort()
                b.quad(a, e, d, c)
            }
        }
        return b.build()
    }

    fun buildGableRoof(): MeshData {
        val b = Builder()
        val hw = 0.5f
        val hd = 0.5f
        val topY = 0.5f
        val botY = -0.5f

        val sLen = sqrt(hw * hw + 1f)
        val nSideX = 1f / sLen
        val nSideY = hw / sLen

        // Right slope
        b.quad(
            b.vert(hw, botY, hd, nSideX, nSideY, 0f, 0f, 0f),
            b.vert(hw, botY, -hd, nSideX, nSideY, 0f, 1f, 0f),
            b.vert(0f, topY, -hd, nSideX, nSideY, 0f, 1f, 1f),
            b.vert(0f, topY, hd, nSideX, nSideY, 0f, 0f, 1f),
        )
        // Left slope
        b.quad(
            b.vert(-hw, botY, -hd, -nSideX, nSideY, 0f, 0f, 0f),
            b.vert(-hw, botY, hd, -nSideX, nSideY, 0f, 1f, 0f),
            b.vert(0f, topY, hd, -nSideX, nSideY, 0f, 1f, 1f),
            b.vert(0f, topY, -hd, -nSideX, nSideY, 0f, 0f, 1f),
        )
        // Front gable triangle
        b.tri(
            b.vert(-hw, botY, hd, 0f, 0f, 1f, 0f, 0f),
            b.vert(hw, botY, hd, 0f, 0f, 1f, 1f, 0f),
            b.vert(0f, topY, hd, 0f, 0f, 1f, 0.5f, 1f),
        )
        // Back gable triangle
        b.tri(
            b.vert(hw, botY, -hd, 0f, 0f, -1f, 0f, 0f),
            b.vert(-hw, botY, -hd, 0f, 0f, -1f, 1f, 0f),
            b.vert(0f, topY, -hd, 0f, 0f, -1f, 0.5f, 1f),
        )
        // Bottom
        b.quad(
            b.vert(-hw, botY, -hd, 0f, -1f, 0f, 0f, 0f),
            b.vert(hw, botY, -hd, 0f, -1f, 0f, 1f, 0f),
            b.vert(hw, botY, hd, 0f, -1f, 0f, 1f, 1f),
            b.vert(-hw, botY, hd, 0f, -1f, 0f, 0f, 1f),
        )
        return b.build()
    }

    fun buildDisc(slices: Int): MeshData {
        val b = Builder()
        val center = b.vert(0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
        for (i in 0..slices) {
            val ang = i.toFloat() / slices * (2.0 * PI).toFloat()
            val ca = cos(ang)
            val sa = sin(ang)
            b.vert(ca, 0f, sa, 0f, 1f, 0f, 0.5f + ca * 0.5f, 0.5f + sa * 0.5f)
        }
        for (i in 1..slices) {
            b.tri(center, (i + 1).toShort(), i.toShort())
        }
        return b.build()
    }

    fun buildStar3D(): MeshData {
        val b = Builder()
        val points = 5
        val outerR = 1.0f
        val innerR = 0.44f
        val depth = 0.28f
        val ringCount = points * 2
        val rx = FloatArray(ringCount)
        val ry = FloatArray(ringCount)
        for (i in 0 until ringCount) {
            val ang = (PI / 2.0 + i * PI / points).toFloat()
            val r = if (i % 2 == 0) outerR else innerR
            rx[i] = cos(ang) * r
            ry[i] = sin(ang) * r
        }
        for (i in 0 until ringCount) {
            val n = (i + 1) % ringCount
            // Front face
            val f0 = b.vert(0f, 0f, depth, 0f, 0f, 1f, 0.5f, 0.5f)
            val f1 = b.vert(rx[i], ry[i], 0f, rx[i] * 0.5f, ry[i] * 0.5f, 0.85f, 0.5f + rx[i] * 0.5f, 0.5f + ry[i] * 0.5f)
            val f2 = b.vert(rx[n], ry[n], 0f, rx[n] * 0.5f, ry[n] * 0.5f, 0.85f, 0.5f + rx[n] * 0.5f, 0.5f + ry[n] * 0.5f)
            b.tri(f0, f1, f2)

            // Back face
            val k0 = b.vert(0f, 0f, -depth, 0f, 0f, -1f, 0.5f, 0.5f)
            val k1 = b.vert(rx[i], ry[i], 0f, rx[i] * 0.5f, ry[i] * 0.5f, -0.85f, 0.5f + rx[i] * 0.5f, 0.5f + ry[i] * 0.5f)
            val k2 = b.vert(rx[n], ry[n], 0f, rx[n] * 0.5f, ry[n] * 0.5f, -0.85f, 0.5f + rx[n] * 0.5f, 0.5f + ry[n] * 0.5f)
            b.tri(k0, k2, k1)
        }
        return b.build()
    }
}
