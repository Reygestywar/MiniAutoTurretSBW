package tienmodpack.miniautoturret.entity

import com.atsuishio.superbwarfare.capability.energy.SyncedEntityEnergyStorage
import com.atsuishio.superbwarfare.data.gun.GunData
import com.atsuishio.superbwarfare.data.gun.GunProp
import com.atsuishio.superbwarfare.data.vehicle.DefaultVehicleData
import com.atsuishio.superbwarfare.entity.projectile.ProjectileEntity
import com.atsuishio.superbwarfare.entity.vehicle.base.AutoAimableEntity
import com.atsuishio.superbwarfare.init.ModItems
import com.atsuishio.superbwarfare.init.ModSounds
import com.atsuishio.superbwarfare.tools.EntityFindUtil
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MoverType
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import net.minecraftforge.energy.IEnergyStorage
import software.bernie.geckolib.core.animatable.GeoAnimatable
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache
import software.bernie.geckolib.core.animation.AnimatableManager
import software.bernie.geckolib.core.animation.AnimationController
import software.bernie.geckolib.core.animation.RawAnimation
import software.bernie.geckolib.util.GeckoLibUtil
import tienmodpack.miniautoturret.ai.TurretAggro
import tienmodpack.miniautoturret.config.GeneralConfig
import tienmodpack.miniautoturret.config.MiniAutoTurretConfig
import tienmodpack.miniautoturret.config.TurretConfig

class TurretM60Entity(
    type: EntityType<out AutoAimableEntity>,
    level: Level
) : AutoAimableEntity(type, level), GeoAnimatable {

    private val cache: AnimatableInstanceCache = GeckoLibUtil.createInstanceCache(this)
    private var hasSnappedToCenter = false

    private var fallSpeed = 0.0
    private var fallenDistance = 0.0

    private var configuredStats: DefaultVehicleData? = null
    private var configRevision = MiniAutoTurretConfig.revision
    private var ownerIsAttacking = false

    private val config: TurretConfig get() = MiniAutoTurretConfig.M60
    private val general: GeneralConfig get() = MiniAutoTurretConfig.GENERAL

    // every vehicle has its own copy of the stats, safe to change
    override fun computed(): DefaultVehicleData {
        val stats = super.computed()
        if (stats !== configuredStats) {
            configuredStats = stats
            applyConfig(stats)
        }
        return stats
    }

    private fun applyConfig(stats: DefaultVehicleData) {
        stats.maxHealth = config.maxHealth.toFloat()
        stats.maxEnergy = config.energyCapacity
        if (!general.selfRepair) stats.repairAmount = 0.0f
        stats.seekInfo?.maxSeekRange = config.maxRange
        stats.destroyInfo.let {
            it.explosionDamage = config.explosionDamage.toFloat()
            it.explodeBlocks = general.explosionBreaksBlocks
        }
        stats.weapons()[MAIN_WEAPON]?.let {
            it.damage = config.bulletDamage
            it.rpm = config.roundsPerMinute
            if (!general.needsAmmo) it.ammoCostPerShoot = 0
        }
    }

    private fun reloadStatsAfterConfigChange() {
        if (configRevision == MiniAutoTurretConfig.revision) return
        configRevision = MiniAutoTurretConfig.revision
        data().update()
        // makes SBW read the weapon stats again
        gunDataMap = gunDataMap
        if (level().isClientSide) return
        if (health > getMaxHealth()) health = getMaxHealth()
        if (energy > maxEnergy) (getEnergyStorage() as? SyncedEntityEnergyStorage)?.setEnergy(maxEnergy)
    }

    // SBW shows this as infinite ammo
    override fun getAmmo(data: GunData): Int =
        if (data.get(GunProp.AMMO_COST_PER_SHOOT) <= 0) Int.MAX_VALUE else super.getAmmo(data)

    // SBW only creates the battery in its constructor
    override fun hasEnergyStorage(): Boolean = !isInitialized || general.needsEnergy

    // without a battery SBW logs a warning on every lookup
    override var energy: Int
        get() = if (hasEnergyStorage()) super.energy else Int.MAX_VALUE
        set(value) {
            if (hasEnergyStorage()) super.energy = value
        }

    override val maxEnergy: Int get() = if (hasEnergyStorage()) super.maxEnergy else Int.MAX_VALUE

    override fun getEnergyStorage(): IEnergyStorage? = if (hasEnergyStorage()) super.getEnergyStorage() else null

    override fun consumeEnergy(amount: Int) {
        if (hasEnergyStorage()) super.consumeEnergy(amount)
    }

    // firing by hand is free
    private fun usesEnergy(): Boolean = general.needsEnergy && firstPassenger == null

    private fun hasPower(): Boolean = !general.needsEnergy || energy >= config.energyPerShot.coerceAtLeast(1)

    private fun tickEnergy() {
        if (active && !isWreck && tickCount % 20 == 0 && usesEnergy()) consumeEnergy(config.energyPerSecond)
    }

    override fun autoAim() {
        if (!hasPower()) return
        dropUnreachableTarget()
        super.autoAim()
    }

    // SBW only checks the pitch limits when it picks a target
    private fun dropUnreachableTarget() {
        if (level().isClientSide || targetUUID.isEmpty()) return
        val target = EntityFindUtil.findEntity(level(), targetUUID) ?: return
        val min = turretMinPitch - PITCH_TOLERANCE
        val max = turretMaxPitch + PITCH_TOLERANCE
        if (!canAim(getShootPos(MAIN_WEAPON, 1.0f), target, min, max)) towerAI.tracker.clearTarget()
    }

    override fun afterShoot(gunData: GunData?, shootVec: Vec3) {
        super.afterShoot(gunData, shootVec)
        if (usesEnergy()) consumeEnergy(config.energyPerShot)
    }

    override fun interact(player: Player, hand: InteractionHand): InteractionResult {
        val wasActive = active
        val result = super.interact(player, hand)
        if (!level().isClientSide && active && !wasActive && !hasPower()) {
            player.displayClientMessage(Component.translatable("tips.superbwarfare.not.enough.energy"), true)
        }
        return result
    }

    fun attractsMonsters(): Boolean =
        general.monstersAttackTurrets && (active || general.monstersAttackInactiveTurrets) &&
            !isRemoved && !isWreck && health > 0.0f

    // SBW ignores damage from the owner, so hide the owner during the hit
    override fun hurt(source: DamageSource, amount: Float): Boolean {
        if (level().isClientSide || !isAllowedOwnerAttack(source)) return super.hurt(source, amount)
        ownerIsAttacking = true
        try {
            return super.hurt(source, amount)
        } finally {
            ownerIsAttacking = false
        }
    }

    override fun getOwner(): LivingEntity? = if (ownerIsAttacking) null else super.getOwner()

    // turret bullets count as the owner's too, but must not hurt other turrets
    private fun isAllowedOwnerAttack(source: DamageSource): Boolean {
        val attacker = source.entity ?: return false
        if (attacker.uuid != ownerUUID || !general.ownerCanDamage) return false
        val bullet = source.directEntity as? ProjectileEntity ?: return true
        return bullet.gunItemId != ModItems.VEHICLE_GUN.get().descriptionId
    }

    override fun registerControllers(data: AnimatableManager.ControllerRegistrar) {
        data.add(
            AnimationController(this, "main_controller", 0) { state ->
                if (getShootAnimationTimer(0, 0) > 0) {
                    state.setAndContinue(FIRE_ANIMATION)
                } else {
                    state.setAndContinue(IDLE_ANIMATION)
                }
            }
        )
    }

    override fun getAnimatableInstanceCache(): AnimatableInstanceCache {
        return cache
    }

    override fun getTick(animatable: Any?): Double {
        return this.tickCount.toDouble()
    }

    override fun tick() {
        reloadStatsAfterConfigChange()

        // elevators set onGround between ticks
        val wasGrounded = onGround()
        val startY = this.y

        setDeltaMovement(0.0, 0.0, 0.0)
        super.tick()
        setDeltaMovement(0.0, 0.0, 0.0)
        if (isRemoved) return

        tickFall(startY, wasGrounded)

        if (!level().isClientSide) {
            checkLanding(startY, wasGrounded)
            tickEnergy()
            TurretAggro.tick(this)
        }

        if (!level().isClientSide && !hasSnappedToCenter && this.tickCount < 5) {
            val blockPos = BlockPos.containing(this.x, this.y, this.z)
            val centerX = blockPos.x + 0.5
            val centerZ = blockPos.z + 0.5

            this.moveTo(centerX, this.y, centerZ)
            hasSnappedToCenter = true
        }
    }

    // delta movement is reset every tick, so SBW's own gravity never builds up
    private fun tickFall(startY: Double, wasGrounded: Boolean) {
        if (wasGrounded || onGround() || isPassenger || isInFluid()) {
            fallSpeed = 0.0
            return
        }

        fallSpeed = (fallSpeed + computed().gravity).coerceAtMost(MAX_FALL_SPEED)
        val remaining = fallSpeed - (startY - this.y).coerceAtLeast(0.0)
        if (remaining > 0.0) move(MoverType.SELF, Vec3(0.0, -remaining, 0.0))
    }

    private fun checkLanding(startY: Double, wasGrounded: Boolean) {
        if (isPassenger || isInFluid()) {
            fallenDistance = 0.0
            return
        }
        val drop = (startY - this.y).coerceAtLeast(0.0)
        if (onGround() || wasGrounded) {
            applyFallDamage(if (wasGrounded) fallenDistance else fallenDistance + drop)
            fallenDistance = if (onGround()) 0.0 else drop
        } else {
            fallenDistance += drop
        }
    }

    private fun applyFallDamage(distance: Double) {
        val safe = config.safeFallHeight
        if (!general.fallDamage || distance <= safe) return
        val lethal = config.lethalFallHeight
        val ratio = if (lethal > safe) (distance - safe) / (lethal - safe) else 1.0
        val damage = Mth.ceil(ratio * getMaxHealth() - FALL_DAMAGE_EPSILON)
        if (damage <= 0) return
        onHurt(damage.toFloat(), null, true)
        playSound(ModSounds.VEHICLE_STRIKE.get(), 1.0f, 1.0f)
    }

    private fun isInFluid(): Boolean = !level().getFluidState(blockPosition()).isEmpty

    companion object {
        private const val MAIN_WEAPON = "Main"

        // SBW still shoots when the barrel is up to one degree off
        private const val PITCH_TOLERANCE = 1.0

        private val FIRE_ANIMATION = RawAnimation.begin().thenPlay("animation.turret_m60.fire")
        private val IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.turret_m60.idle")
        private const val MAX_FALL_SPEED = 3.0 // blocks per tick
        private const val FALL_DAMAGE_EPSILON = 0.01
    }
}
