package com.example.game3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

data class MeshData(
    val vertices: FloatArray, // interleaved: x, y, z, nx, ny, nz, u, v (8 floats)
    val indices: ShortArray,
)

class GpuMesh(data: MeshData) {
    val indexCount: Int = data.indices.size
    private val vboId: Int
    private val iboId: Int

    init {
        val buffers = IntArray(2)
        GLES20.glGenBuffers(2, buffers, 0)
        vboId = buffers[0]
        iboId = buffers[1]

        val vb: FloatBuffer = ByteBuffer.allocateDirect(data.vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data.vertices)
        vb.position(0)

        val ib: ShortBuffer = ByteBuffer.allocateDirect(data.indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(data.indices)
        ib.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.vertices.size * 4, vb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, data.indices.size * 2, ib, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(posLoc: Int, normalLoc: Int, uvLoc: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0)

        if (normalLoc >= 0) {
            GLES20.glEnableVertexAttribArray(normalLoc)
            GLES20.glVertexAttribPointer(normalLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 3 * 4)
        }
        if (uvLoc >= 0) {
            GLES20.glEnableVertexAttribArray(uvLoc)
            GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 6 * 4)
        }

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

        GLES20.glDisableVertexAttribArray(posLoc)
        if (normalLoc >= 0) GLES20.glDisableVertexAttribArray(normalLoc)
        if (uvLoc >= 0) GLES20.glDisableVertexAttribArray(uvLoc)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    companion object {
        const val STRIDE_BYTES = 8 * 4
    }
}

class MeshLibrary {
    val cube = GpuMesh(ProceduralGeometry.buildCube())
    val sphere = GpuMesh(ProceduralGeometry.buildSphere(14, 18))
    val sphereLow = GpuMesh(ProceduralGeometry.buildSphere(8, 12))
    val cylinder = GpuMesh(ProceduralGeometry.buildCylinder(16, 1f, 1f))
    val cylinderTaper = GpuMesh(ProceduralGeometry.buildCylinder(16, 0.72f, 1f))
    val skirt = GpuMesh(ProceduralGeometry.buildCylinder(18, 0.58f, 1.22f))
    val cone = GpuMesh(ProceduralGeometry.buildCone(16))
    val torusThick = GpuMesh(ProceduralGeometry.buildTorus(0.5f, 0.16f, 20, 10))
    val torusThin = GpuMesh(ProceduralGeometry.buildTorus(0.5f, 0.055f, 24, 8))
    val roof = GpuMesh(ProceduralGeometry.buildGableRoof())
    val disc = GpuMesh(ProceduralGeometry.buildDisc(28))
    val star = GpuMesh(ProceduralGeometry.buildStar3D())
    val quad = GpuMesh(ProceduralGeometry.buildQuad())
    val fullScreenQuad = GpuMesh(ProceduralGeometry.buildFullScreenQuad())
}
