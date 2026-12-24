package tienmodpack.miniautoturret.entity

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import software.bernie.geckolib.cache.`object`.GeoBone
import software.bernie.geckolib.renderer.GeoEntityRenderer
import java.util.IdentityHashMap

class TurretM60Renderer(context: EntityRendererProvider.Context) :
    GeoEntityRenderer<TurretM60Entity>(context, TurretM60EntityModel()) {

    private val boneMeshes = IdentityHashMap<GeoBone, BakedBoneMesh>()

    override fun renderCubesOfBone(
        poseStack: PoseStack,
        bone: GeoBone,
        buffer: VertexConsumer,
        packedLight: Int,
        packedOverlay: Int,
        red: Float,
        green: Float,
        blue: Float,
        alpha: Float
    ) {
        if (bone.isHidden || bone.cubes.isEmpty() || bone.scaleX == 0f) return
        // resource reloads create new bones
        if (boneMeshes.size > MAX_CACHED_BONES) boneMeshes.clear()
        boneMeshes.getOrPut(bone) { BakedBoneMesh(bone) }
            .render(poseStack.last(), buffer, packedLight, packedOverlay, red, green, blue, alpha)
    }

    companion object {
        private const val MAX_CACHED_BONES = 256
    }
}
