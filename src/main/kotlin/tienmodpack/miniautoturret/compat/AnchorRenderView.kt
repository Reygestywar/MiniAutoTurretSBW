package tienmodpack.miniautoturret.compat

import net.minecraft.world.phys.Vec3
import org.joml.Vector3f

/** Where to draw a ship-anchored turret this frame, and the deck's up direction in world space. */
class AnchorRenderView(val worldPosition: Vec3, val deckUp: Vector3f)
