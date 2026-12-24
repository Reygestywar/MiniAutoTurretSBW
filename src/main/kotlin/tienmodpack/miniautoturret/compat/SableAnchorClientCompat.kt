package tienmodpack.miniautoturret.compat

import dev.ryanhcode.sable.companion.SableCompanion
import net.minecraft.world.phys.Vec3
import org.joml.Vector3d
import org.joml.Vector3f

/** Only touch this class when Sable is installed. Anchors are in plot coordinates. */
object SableAnchorClientCompat {

    fun logicalWorldPosition(anchor: Vec3): Vec3? {
        val subLevel = SableCompanion.INSTANCE.getContainingClient(anchor) ?: return null
        return subLevel.logicalPose().transformPosition(anchor)
    }

    fun renderView(anchor: Vec3, partialTick: Float): AnchorRenderView? {
        val subLevel = SableCompanion.INSTANCE.getContainingClient(anchor) ?: return null
        val pose = subLevel.renderPose(partialTick)
        val worldPosition = pose.transformPosition(anchor)
        val up = pose.orientation().transform(Vector3d(0.0, 1.0, 0.0))
        return AnchorRenderView(worldPosition, Vector3f(up.x.toFloat(), up.y.toFloat(), up.z.toFloat()))
    }
}
