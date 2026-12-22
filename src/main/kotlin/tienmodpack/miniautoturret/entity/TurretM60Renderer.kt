package tienmodpack.miniautoturret.entity

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.util.Mth
import org.joml.Matrix4f
import org.joml.Quaternionf
import org.joml.Vector3f
import software.bernie.geckolib.cache.`object`.GeoBone
import software.bernie.geckolib.renderer.GeoEntityRenderer
import java.util.IdentityHashMap
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class TurretM60Renderer(context: EntityRendererProvider.Context) :
    GeoEntityRenderer<TurretM60Entity>(context, TurretM60EntityModel()) {

    private var renderRootInverse: Matrix4f? = null
    private var worldTilt: Quaternionf? = null
    private val boneMeshes = IdentityHashMap<GeoBone, BakedBoneMesh>()

    override fun render(
        entity: TurretM60Entity,
        entityYaw: Float,
        partialTick: Float,
        poseStack: PoseStack,
        bufferSource: MultiBufferSource,
        packedLight: Int
    ) {
        val view = entity.sableRenderView(partialTick)
        if (view == null) {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight)
            return
        }

        val drawnX = Mth.lerp(partialTick.toDouble(), entity.xOld, entity.x)
        val drawnY = Mth.lerp(partialTick.toDouble(), entity.yOld, entity.y)
        val drawnZ = Mth.lerp(partialTick.toDouble(), entity.zOld, entity.z)

        poseStack.pushPose()
        try {
            poseStack.translate(
                view.worldPosition.x - drawnX,
                view.worldPosition.y - drawnY,
                view.worldPosition.z - drawnZ
            )
            renderRootInverse = Matrix4f(poseStack.last().pose()).invert()
            worldTilt = deckTilt(view.deckUp)
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight)
        } finally {
            renderRootInverse = null
            worldTilt = null
            poseStack.popPose()
        }
    }

    override fun renderRecursively(
        poseStack: PoseStack,
        animatable: TurretM60Entity,
        bone: GeoBone,
        renderType: RenderType?,
        bufferSource: MultiBufferSource,
        buffer: VertexConsumer?,
        isReRender: Boolean,
        partialTick: Float,
        packedLight: Int,
        packedOverlay: Int,
        colour: Int
    ) {
        val tilt = worldTilt
        val rootInverse = renderRootInverse
        if (tilt == null || rootInverse == null) {
            super.renderRecursively(
                poseStack, animatable, bone, renderType, bufferSource, buffer,
                isReRender, partialTick, packedLight, packedOverlay, colour
            )
            return
        }

        when (bone.name) {
            ROOT_BONE -> {
                val current = currentRotation(poseStack, rootInverse)
                val localTilt = Quaternionf(current).conjugate().mul(tilt).mul(current)
                poseStack.pushPose()
                try {
                    poseStack.mulPose(localTilt)
                    super.renderRecursively(
                        poseStack, animatable, bone, renderType, bufferSource, buffer,
                        isReRender, partialTick, packedLight, packedOverlay, colour
                    )
                } finally {
                    poseStack.popPose()
                }
            }

            TURRET_BONE -> {
                val barrel = bone.childBones.firstOrNull { it.name == BARREL_BONE }
                val yaw = bone.rotY
                val pitch = barrel?.rotX ?: 0f
                val aim = Vector3f(cos(pitch) * sin(yaw), -sin(pitch), cos(pitch) * cos(yaw))
                val current = currentRotation(poseStack, rootInverse)
                current.transform(aim)
                Quaternionf(tilt).conjugate().transform(aim)
                Quaternionf(current).conjugate().transform(aim)

                bone.rotY = atan2(aim.x, aim.z)
                barrel?.rotX = asin(Mth.clamp(-aim.y, -1f, 1f))
                try {
                    super.renderRecursively(
                        poseStack, animatable, bone, renderType, bufferSource, buffer,
                        isReRender, partialTick, packedLight, packedOverlay, colour
                    )
                } finally {
                    bone.rotY = yaw
                    barrel?.rotX = pitch
                }
            }

            else -> super.renderRecursively(
                poseStack, animatable, bone, renderType, bufferSource, buffer,
                isReRender, partialTick, packedLight, packedOverlay, colour
            )
        }
    }

    override fun renderCubesOfBone(
        poseStack: PoseStack,
        bone: GeoBone,
        buffer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        colour: Int
    ) {
        if (bone.isHidden || bone.cubes.isEmpty() || bone.scaleX == 0f) return
        // Reloading resources makes new bones, the old ones must not pile up here.
        if (boneMeshes.size > MAX_CACHED_BONES) boneMeshes.clear()
        boneMeshes.getOrPut(bone) { BakedBoneMesh(bone) }
            .render(poseStack.last(), buffer, packedLight, packedOverlay, colour)
    }

    private fun deckTilt(deckUp: Vector3f): Quaternionf? {
        val up = Vector3f(deckUp)
        if (up.lengthSquared() < 1.0E-6f) return null
        up.normalize()
        if (up.y > 0.9999f) return null
        return Quaternionf().rotationTo(Vector3f(0f, 1f, 0f), up)
    }

    private fun currentRotation(poseStack: PoseStack, rootInverse: Matrix4f): Quaternionf =
        Matrix4f(rootInverse).mul(poseStack.last().pose()).getNormalizedRotation(Quaternionf())

    companion object {
        private const val ROOT_BONE = "root"
        private const val TURRET_BONE = "turret"
        private const val BARREL_BONE = "barrel"
        private const val MAX_CACHED_BONES = 256
    }
}
