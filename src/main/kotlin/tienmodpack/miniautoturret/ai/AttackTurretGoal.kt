package tienmodpack.miniautoturret.ai

import com.mojang.logging.LogUtils
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.monster.Creeper
import net.minecraft.world.entity.monster.Slime
import net.minecraft.world.entity.projectile.ProjectileUtil
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.ProjectileWeaponItem
import tienmodpack.miniautoturret.config.MiniAutoTurretConfig
import tienmodpack.miniautoturret.entity.TurretM60Entity
import java.util.EnumSet

/**
 * Lets a monster attack a turret. Vanilla attack goals only accept living entities, and
 * SuperbWarfare vehicles are not living entities.
 */
class AttackTurretGoal(private val monster: Mob) : Goal() {

    var turret: TurretM60Entity? = null
        private set

    private var running = false
    private var ignoreUntil = 0L
    private var nextPathAt = 0L
    private var nextAttackAt = 0L
    private var failedPaths = 0
    private var foundPath = false

    init {
        // Slimes keep their own jumping goal, which carries them in the direction set here.
        setFlags(if (monster is Slime) EnumSet.of(Flag.LOOK) else EnumSet.of(Flag.MOVE, Flag.LOOK))
    }

    fun isFree(): Boolean = turret == null && now() >= ignoreUntil

    fun assign(newTurret: TurretM60Entity) {
        turret = newTurret
        failedPaths = 0
        foundPath = false
    }

    override fun canUse(): Boolean {
        val current = turret ?: return false
        if (failed || !isValid(current)) {
            turret = null
            return false
        }
        return isCloserThanTarget(current)
    }

    override fun canContinueToUse(): Boolean = canUse()

    override fun start() {
        running = true
        // A whole group starts together, so the first path searches are spread out.
        nextPathAt = now() + monster.random.nextInt(PATH_INTERVAL)
        monster.isAggressive = true
    }

    override fun stop() {
        running = false
        monster.isAggressive = false
        if (monster !is Slime) monster.navigation.stop()
        if (monster.isUsingItem) monster.stopUsingItem()
    }

    override fun tick() {
        val current = turret ?: return
        try {
            attack(current)
        } catch (e: Exception) {
            failed = true
            turret = null
            LOGGER.error("Monsters stop attacking turrets until the next restart, {} caused an error", monster.type, e)
        }
    }

    private fun attack(turret: TurretM60Entity) {
        monster.lookControl.setLookAt(turret, 30.0f, 30.0f)
        when {
            monster is Slime -> attackAsSlime(monster, turret)
            monster is Creeper -> attackAsCreeper(monster, turret)
            isHoldingRangedWeapon() && canShoot(turret) -> attackWithArrow(turret)
            isInReach(turret, MELEE_REACH) && monster.sensing.hasLineOfSight(turret) -> {
                // Standing still here keeps the monster outside of the turret's blind spot.
                monster.navigation.stop()
                if (attackReady(MELEE_INTERVAL)) {
                    monster.swing(InteractionHand.MAIN_HAND)
                    hit(turret)
                }
            }
            else -> moveTo(turret)
        }
    }

    private fun attackAsSlime(slime: Slime, turret: TurretM60Entity) {
        slime.lookAt(turret, 10.0f, 10.0f)
        (slime.moveControl as? Slime.SlimeMoveControl)?.setDirection(slime.yRot, true)
        if (isInReach(turret, SLIME_REACH) && attackReady(SLIME_INTERVAL)) {
            hit(turret)
            slime.playSound(SoundEvents.SLIME_ATTACK, 1.0f, 1.0f)
        }
    }

    private fun attackAsCreeper(creeper: Creeper, turret: TurretM60Entity) {
        if (creeper.isIgnited) return
        if (isInReach(turret, CREEPER_REACH) && creeper.sensing.hasLineOfSight(turret)) {
            creeper.navigation.stop()
            creeper.ignite()
        } else {
            moveTo(turret)
        }
    }

    private fun isHoldingRangedWeapon(): Boolean = monster.isHolding { it.item is ProjectileWeaponItem }

    private fun canShoot(turret: TurretM60Entity): Boolean =
        monster.distanceToSqr(turret) <= SHOOT_RANGE * SHOOT_RANGE && monster.sensing.hasLineOfSight(turret)

    private fun attackWithArrow(turret: TurretM60Entity) {
        monster.navigation.stop()
        val hand = ProjectileUtil.getWeaponHoldingHand(monster) { it is ProjectileWeaponItem }
        if (!monster.isUsingItem) monster.startUsingItem(hand)
        if (!attackReady(SHOOT_INTERVAL)) return

        val weapon = monster.getItemInHand(hand)
        monster.stopUsingItem()
        val arrow = ProjectileUtil.getMobArrow(monster, ItemStack(Items.ARROW), 1.0f, weapon)
        val dx = turret.x - monster.x
        val dy = turret.getY(0.5) - arrow.y
        val dz = turret.z - monster.z
        // Vanilla aims higher because its targets are taller, those arrows fly over the turret.
        arrow.shoot(dx, dy + (dx * dx + dz * dz) * ARROW_DROP, dz, 1.6f, 4.0f)
        monster.playSound(SoundEvents.SKELETON_SHOOT, 1.0f, 1.0f / (monster.random.nextFloat() * 0.4f + 0.8f))
        monster.level().addFreshEntity(arrow)
    }

    /** Path searches are the expensive part, so they are spread out and given up when they keep failing. */
    private fun moveTo(turret: TurretM60Entity) {
        // Paths of large monsters can end just out of reach, so the last step is taken without one.
        if (foundPath && monster.navigation.isDone && isInReach(turret, LAST_STEP_REACH) &&
            monster.sensing.hasLineOfSight(turret)
        ) {
            monster.moveControl.setWantedPosition(turret.x, turret.y, turret.z, 1.0)
            return
        }

        val now = now()
        if (now < nextPathAt) return

        val path = monster.navigation.createPath(turret, 1)
        if (path != null && path.canReach()) {
            failedPaths = 0
            foundPath = true
        } else if (++failedPaths >= MAX_FAILED_PATHS) {
            ignoreUntil = now + GIVE_UP_TICKS + monster.random.nextInt(GIVE_UP_TICKS)
            this.turret = null
            return
        }
        // The longest searches are the ones that fail, so they are repeated less and less often.
        nextPathAt = now + (PATH_INTERVAL + monster.random.nextInt(PATH_INTERVAL)) * (failedPaths + 1)
        if (path != null) monster.navigation.moveTo(path, 1.0)
    }

    private fun hit(turret: TurretM60Entity) {
        val damage = monster.getAttribute(Attributes.ATTACK_DAMAGE)?.value ?: DEFAULT_DAMAGE
        turret.hurt(monster.damageSources().mobAttack(monster), damage.toFloat())
    }

    private fun attackReady(interval: Int): Boolean {
        val now = now()
        if (now < nextAttackAt) return false
        nextAttackAt = now + interval
        return true
    }

    private fun isInReach(turret: TurretM60Entity, reach: Double): Boolean =
        monster.boundingBox.inflate(reach, reach * 0.5, reach).intersects(turret.boundingBox)

    private fun isValid(turret: TurretM60Entity): Boolean {
        if (turret.level() !== monster.level() || !turret.attractsMonsters()) return false
        val range = MiniAutoTurretConfig.GENERAL.monsterAggroRange * LOSE_RANGE_FACTOR
        return monster.distanceToSqr(turret) <= range * range
    }

    private fun isCloserThanTarget(turret: TurretM60Entity): Boolean {
        val target = monster.target ?: return true
        if (!target.isAlive) return true
        // Without this margin a monster between both would keep changing its mind.
        val margin = if (running) 1.0 else 0.8
        return monster.distanceToSqr(turret) < monster.distanceToSqr(target) * margin
    }

    private fun now(): Long = monster.level().gameTime

    private companion object {
        private val LOGGER = LogUtils.getLogger()

        private const val MELEE_REACH = 0.85
        private const val LAST_STEP_REACH = 2.5
        private const val SLIME_REACH = 0.25
        private const val CREEPER_REACH = 1.5
        private const val SHOOT_RANGE = 15.0
        private const val ARROW_DROP = 0.0105

        private const val MELEE_INTERVAL = 20
        private const val SLIME_INTERVAL = 10
        private const val SHOOT_INTERVAL = 40
        private const val PATH_INTERVAL = 20
        private const val MAX_FAILED_PATHS = 4
        private const val GIVE_UP_TICKS = 300

        private const val LOSE_RANGE_FACTOR = 1.5
        private const val DEFAULT_DAMAGE = 2.0

        @Volatile
        private var failed = false
    }
}
