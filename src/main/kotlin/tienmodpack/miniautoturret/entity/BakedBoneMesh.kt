package tienmodpack.miniautoturret.entity

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import org.joml.Vector3f
import software.bernie.geckolib.cache.`object`.GeoBone
import software.bernie.geckolib.cache.`object`.GeoCube
import software.bernie.geckolib.util.RenderUtils

/** Bakes the cube rotations once, GeckoLib redoes them for every cube every frame. */
class BakedBoneMesh(bone: GeoBone) {

    private val quads = ArrayList<Quad>()

    init {
        val pose = PoseStack()
        for (cube in bone.cubes) {
            pose.pushPose()
            RenderUtils.translateToPivotPoint(pose, cube)
            RenderUtils.rotateMatrixAroundCube(pose, cube)
            RenderUtils.translateAwayFromPivotPoint(pose, cube)
            for (quad in cube.quads()) {
                if (quad == null) continue
                val corners = FloatArray(quad.vertices().size * FLOATS_PER_CORNER)
                var i = 0
                for (vertex in quad.vertices()) {
                    val position = pose.last().pose().transformPosition(Vector3f(vertex.position()))
                    corners[i++] = position.x
                    corners[i++] = position.y
                    corners[i++] = position.z
                    corners[i++] = vertex.texU()
                    corners[i++] = vertex.texV()
                }
                if (hasNoArea(corners)) continue
                val normal = pose.last().normal().transform(Vector3f(quad.normal()))
                quads.add(Quad(corners, normal, cube.takeIf(::isFlat)))
            }
            pose.popPose()
        }
    }

    fun render(
        pose: PoseStack.Pose,
        buffer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        red: Float,
        green: Float,
        blue: Float,
        alpha: Float
    ) {
        val matrix = pose.pose()
        val normalMatrix = pose.normal()
        val position = Vector3f()
        val normal = Vector3f()
        for (quad in quads) {
            normalMatrix.transform(quad.normal, normal)
            if (quad.flatCube != null) RenderUtils.fixInvertedFlatCube(quad.flatCube, normal)
            val corners = quad.corners
            var i = 0
            while (i < corners.size) {
                matrix.transformPosition(corners[i], corners[i + 1], corners[i + 2], position)
                buffer.vertex(
                    position.x, position.y, position.z, red, green, blue, alpha, corners[i + 3], corners[i + 4],
                    packedOverlay, packedLight, normal.x, normal.y, normal.z
                )
                i += FLOATS_PER_CORNER
            }
        }
    }

    // flatCube is only set for flat cubes, they need GeckoLib's normal fix
    private class Quad(val corners: FloatArray, val normal: Vector3f, val flatCube: GeoCube?)

    private companion object {
        private const val FLOATS_PER_CORNER = 5

        // side faces of flat cubes
        private fun hasNoArea(corners: FloatArray): Boolean {
            if (corners.size != 4 * FLOATS_PER_CORNER) return false
            fun corner(index: Int) = index.times(FLOATS_PER_CORNER).let { Vector3f(corners[it], corners[it + 1], corners[it + 2]) }
            val diagonal = corner(2).sub(corner(0))
            val otherDiagonal = corner(3).sub(corner(1))
            return diagonal.cross(otherDiagonal).lengthSquared() < 1.0E-14f
        }

        private fun isFlat(cube: GeoCube): Boolean = cube.size().x == 0.0 || cube.size().y == 0.0 || cube.size().z == 0.0
    }
}
