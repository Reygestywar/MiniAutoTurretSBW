package tienmodpack.miniautoturret.compat

import dev.ryanhcode.sable.companion.SableCompanion
import dev.ryanhcode.sable.companion.SubLevelAccess
import dev.ryanhcode.sable.companion.math.BoundingBox3d
import dev.ryanhcode.sable.companion.math.Pose3dc
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.phys.Vec3
import org.joml.Vector3d
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor

/**
 * Keeps a turret seated on one block of the Sable sub-level (ship, balloon) it stands on.
 *
 * Ship blocks live on their own grid in plot coordinates, so centering and seating are
 * done there. When the ship is turned back into world blocks, Sable leaves the turret
 * where it was while the blocks move onto the world grid, so the turret is moved onto
 * the block it stood on.
 *
 * Only ever loaded when Sable and Sable Companion are present: callers must check
 * that first. Public signatures use plain Minecraft and Kotlin types so nothing
 * outside this class needs Sable on the classpath.
 */
object SableAnchorCompat {

    private const val MAX_SNAP_DISTANCE_SQR = 64.0
    private const val SEARCH_MARGIN = 1.5

    /** How far below or above the feet a surface may be when a turret is seated on it. */
    private const val SEAT_BELOW = 1.25
    private const val SEAT_ABOVE = 1.0
    private const val RESTING_TOLERANCE = 0.3

    /** Half a block plus half the turret width: beyond this a column no longer carries it. */
    private const val COLUMN_REACH = 0.9
    private const val SURFACE_EPSILON = 1.0E-4

    /** A block that carries a turret and the centered position on top of it. */
    private class Seat(val support: BlockPos, val position: Vec3)

    /**
     * [support] and [supportBlock] are null when Sable tracks the turret but no carrying
     * block was found. [landing] is where the support block would end up in the world if
     * the ship were turned back into world blocks now.
     */
    private class State(
        val subLevel: SubLevelAccess,
        val localAnchor: Vec3,
        val support: BlockPos?,
        val supportBlock: Block?,
        val landing: BlockPos?
    )

    /**
     * Runs once per server tick after the entity moved. Returns the new state to
     * store on the entity, or null when the turret is not riding a sub-level.
     */
    fun tick(entity: Entity, previousState: Any?): Any? {
        val previous = previousState as? State
        if (previous != null) {
            val held = hold(entity, previous)
            if (held != null) return held
            if (landInWorld(entity, previous)) return null
        }
        return acquire(entity)
    }

    /** The anchor in sub-level plot coordinates, or null when not riding a sub-level. */
    fun anchorOf(state: Any?): Vec3? = (state as? State)?.localAnchor

    /** Moves the turret along with its ship, or returns null when it lost its block. */
    private fun hold(entity: Entity, state: State): State? {
        val level = entity.level()
        val current = SableCompanion.INSTANCE.getContaining(level, state.localAnchor) ?: return null
        if (current.uniqueId != state.subLevel.uniqueId) return null

        if (state.support != null) {
            if (!hasCollision(level, state.support)) return null
        } else if (SableCompanion.INSTANCE.getTrackingSubLevel(entity)?.uniqueId != current.uniqueId) {
            return null
        }

        val pose = current.logicalPose()
        val target = pose.transformPosition(state.localAnchor)
        if (target.distanceToSqr(entity.position()) > MAX_SNAP_DISTANCE_SQR) return null
        entity.setPos(target)

        val landing = state.support?.let { landingOf(pose, it) }
        return State(current, state.localAnchor, state.support, state.supportBlock, landing)
    }

    /** Looks for a ship block to stand on and seats the turret on its center. */
    private fun acquire(entity: Entity): State? {
        val level = entity.level()
        val tracking = SableCompanion.INSTANCE.getTrackingSubLevel(entity)
        if (tracking != null) {
            seatOn(entity, tracking)?.let { return it }
            val anchor = tracking.logicalPose().transformPositionInverse(entity.position())
            return State(tracking, anchor, null, null, null)
        }

        // Resting on normal ground: no need to search for ships every tick.
        if (findSeat(level, entity.position(), RESTING_TOLERANCE, RESTING_TOLERANCE) != null) return null

        val searchBox = BoundingBox3d(entity.boundingBox.inflate(SEARCH_MARGIN))
        for (subLevel in SableCompanion.INSTANCE.getAllIntersecting(level, searchBox)) {
            seatOn(entity, subLevel)?.let { return it }
        }
        return null
    }

    private fun seatOn(entity: Entity, subLevel: SubLevelAccess): State? {
        val level = entity.level()
        val pose = subLevel.logicalPose()
        val localPosition = pose.transformPositionInverse(entity.position())
        // Outside the plot these coordinates would point at unrelated world blocks.
        if (SableCompanion.INSTANCE.getContaining(level, localPosition)?.uniqueId != subLevel.uniqueId) return null

        val seat = findSeat(level, localPosition, SEAT_BELOW, SEAT_ABOVE) ?: return null
        entity.setPos(pose.transformPosition(seat.position))
        val block = level.getBlockState(seat.support).block
        return State(subLevel, seat.position, seat.support, block, landingOf(pose, seat.support))
    }

    /** After the ship became world blocks: seats the turret on the block it stood on. */
    private fun landInWorld(entity: Entity, state: State): Boolean {
        val landing = state.landing ?: return false
        val block = state.supportBlock ?: return false
        if (Vec3.atCenterOf(landing).distanceToSqr(entity.position()) > MAX_SNAP_DISTANCE_SQR) return false

        val level = entity.level()
        val support = BlockPos.betweenClosed(landing.offset(-1, -1, -1), landing.offset(1, 1, 1))
            .map { it.immutable() }
            .filter { level.getBlockState(it).`is`(block) && surfaceOf(level, it) != null }
            .minByOrNull { it.distSqr(landing) } ?: return false
        val top = surfaceOf(level, support) ?: return false
        entity.setPos(support.x + 0.5, top, support.z + 0.5)
        return true
    }

    /**
     * Same rounding the ship uses when it is turned back into world blocks: nearest
     * quarter turn around the vertical axis, and a reference block moved onto the grid.
     */
    private fun landingOf(pose: Pose3dc, support: BlockPos): BlockPos {
        val reference = centerOfBlock(Vector3d(pose.rotationPoint()))
        val goal = centerOfBlock(pose.transformPosition(Vector3d(reference)))
        val forward = pose.transformNormal(Vector3d(1.0, 0.0, 0.0))
        val quarterTurn = Math.PI / 2.0
        val yaw = Math.round(atan2(-forward.z, forward.x) / quarterTurn) * quarterTurn
        val offset = Vector3d(support.x + 0.5, support.y + 0.5, support.z + 0.5).sub(reference).rotateY(yaw)
        return BlockPos.containing(goal.x + offset.x, goal.y + offset.y, goal.z + offset.z)
    }

    private fun centerOfBlock(position: Vector3d): Vector3d = position.floor().add(0.5, 0.5, 0.5)

    /** Finds the best block to stand on near [position], trying the turret's own column first. */
    private fun findSeat(level: Level, position: Vec3, below: Double, above: Double): Seat? {
        val ownX = Mth.floor(position.x)
        val ownZ = Mth.floor(position.z)
        val columns = (-1..1).flatMap { dx -> (-1..1).map { dz -> BlockPos(ownX + dx, 0, ownZ + dz) } }
            .filter { abs(it.x + 0.5 - position.x) < COLUMN_REACH && abs(it.z + 0.5 - position.z) < COLUMN_REACH }
            .sortedBy { Mth.square(it.x + 0.5 - position.x) + Mth.square(it.z + 0.5 - position.z) }

        val feet = Mth.floor(position.y)
        for (column in columns) {
            val isOwnColumn = column.x == ownX && column.z == ownZ
            val maxRise = if (isOwnColumn) above else minOf(above, RESTING_TOLERANCE)
            var best: Seat? = null
            var bestDistance = Double.MAX_VALUE
            for (y in feet - 3..feet + 1) {
                val support = BlockPos(column.x, y, column.z)
                val top = surfaceOf(level, support) ?: continue
                val rise = top - position.y
                if (rise < -below || rise > maxRise || abs(rise) >= bestDistance) continue
                best = Seat(support, Vec3(support.x + 0.5, top, support.z + 0.5))
                bestDistance = abs(rise)
            }
            if (best != null) return best
        }
        return null
    }

    /** Height of the top of a block, or null when nothing can stand on it. */
    private fun surfaceOf(level: Level, pos: BlockPos): Double? {
        val shape = level.getBlockState(pos).getCollisionShape(level, pos)
        if (shape.isEmpty) return null
        val top = pos.y + shape.max(Direction.Axis.Y)
        val above = BlockPos(pos.x, floor(top + SURFACE_EPSILON).toInt(), pos.z)
        return if (above != pos && hasCollision(level, above)) null else top
    }

    private fun hasCollision(level: Level, pos: BlockPos): Boolean =
        !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty
}
