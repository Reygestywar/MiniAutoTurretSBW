package tienmodpack.miniautoturret.entity

import com.atsuishio.superbwarfare.capability.energy.SyncedEntityEnergyStorage
import com.atsuishio.superbwarfare.data.gun.GunData
import com.atsuishio.superbwarfare.data.gun.GunProp
import com.atsuishio.superbwarfare.data.vehicle.DefaultVehicleData
import com.atsuishio.superbwarfare.entity.projectile.ProjectileEntity
import com.atsuishio.superbwarfare.entity.vehicle.base.AutoAimableEntity
import com.atsuishio.superbwarfare.init.ModItems
import com.atsuishio.superbwarfare.init.ModSounds
import com.mojang.logging.LogUtils
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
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
import net.neoforged.fml.ModList
import net.neoforged.neoforge.energy.IEnergyStorage
import software.bernie.geckolib.animatable.GeoAnimatable
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache
import software.bernie.geckolib.animation.AnimatableManager
import software.bernie.geckolib.animation.AnimationController
import software.bernie.geckolib.animation.RawAnimation
import software.bernie.geckolib.util.GeckoLibUtil
import tienmodpack.miniautoturret.ai.TurretAggro
import tienmodpack.miniautoturret.compat.AnchorRenderView
import tienmodpack.miniautoturret.compat.SableAnchorClientCompat
import tienmodpack.miniautoturret.compat.SableAnchorCompat
import tienmodpack.miniautoturret.config.GeneralConfig
import tienmodpack.miniautoturret.config.MiniAutoTurretConfig
import tienmodpack.miniautoturret.config.TurretConfig
import kotlin.math.abs

class TurretM60Entity(
    type: EntityType<out AutoAimableEntity>,
    level: Level
) : AutoAimableEntity(type, level), GeoAnimatable {

    private val cache: AnimatableInstanceCache = GeckoLibUtil.createInstanceCache(this)
    private var hasSnappedToCenter = false
    private var sableAnchorState: Any? = null

    private var fallSpeed = 0.0
    private var fallenDistance = 0.0
    private var shipWaitTicks = 0
    private var shipWaitDrop = 0.0

    private var configuredStats: DefaultVehicleData? = null
    private var configRevision = MiniAutoTurretConfig.revision
    private var ownerIsAttacking = false

    private val config: TurretConfig get() = MiniAutoTurretConfig.M60
    private val general: GeneralConfig get() = MiniAutoTurretConfig.GENERAL

    /** SuperbWarfare gives every vehicle its own copy of the stats, so they can be changed here. */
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
        // Setting the map again makes SuperbWarfare read the weapon stats again.
        gunDataMap = gunDataMap
        if (level().isClientSide) return
        if (health > getMaxHealth()) health = getMaxHealth()
        if (energy > maxEnergy) (getEnergyStorage() as? SyncedEntityEnergyStorage)?.setEnergy(maxEnergy)
    }

    /** Shots that cost nothing mean endless ammo, SuperbWarfare shows that as an infinity sign. */
    override fun getAmmo(data: GunData): Int =
        if (data.get(GunProp.AMMO_COST_PER_SHOOT) <= 0) Int.MAX_VALUE else super.getAmmo(data)

    /**
     * The battery only exists while the config asks for it. SuperbWarfare builds it in its
     * constructor, so it is always reported there and can be switched on later.
     */
    override fun hasEnergyStorage(): Boolean = !isInitialized || general.needsEnergy

    // SuperbWarfare logs a warning on every energy lookup of a vehicle without a battery, and its
    // automatic aiming does that all the time.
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

    /** Only automatic mode uses energy. While somebody sits on the turret it is aimed and fired by hand. */
    private fun usesEnergy(): Boolean = general.needsEnergy && firstPassenger == null

    private fun hasPower(): Boolean = !general.needsEnergy || energy >= config.energyPerShot.coerceAtLeast(1)

    private fun tickEnergy() {
        if (active && !isWreck && tickCount % 20 == 0 && usesEnergy()) consumeEnergy(config.energyPerSecond)
    }

    override fun autoAim() {
        if (hasPower()) super.autoAim()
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

    /**
     * SuperbWarfare ignores all damage from the owner of a vehicle, and switching the turret on
     * makes the player its owner. The owner is hidden while such a hit is handled.
     */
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

    /** Bullets of turrets belong to the turret owner too, but must not destroy the owner's other turrets. */
    private fun isAllowedOwnerAttack(source: DamageSource): Boolean {
        val attacker = source.entity ?: return false
        if (attacker.uuid != ownerUUID || !general.ownerCanDamage) return false
        val bullet = source.directEntity as? ProjectileEntity ?: return true
        return bullet.gunItemId != ModItems.VEHICLE_GUN.get().descriptionId
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(SABLE_ANCHOR, CompoundTag())
    }

    override fun addAdditionalSaveData(compound: CompoundTag) {
        super.addAdditionalSaveData(compound)
        compound.putBoolean(ON_SHIP_TAG, sableAnchorState != null || shipWaitTicks > 0)
    }

    override fun readAdditionalSaveData(compound: CompoundTag) {
        super.readAdditionalSaveData(compound)
        shipWaitTicks = if (SABLE_PRESENT && compound.getBoolean(ON_SHIP_TAG)) SHIP_WAIT_TICKS else 0
        shipWaitDrop = 0.0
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

        // Elevators and other vehicles mark the turret as grounded between ticks.
        val wasGrounded = onGround()
        val startY = this.y

        setDeltaMovement(0.0, 0.0, 0.0)
        super.tick()
        setDeltaMovement(0.0, 0.0, 0.0)
        if (isRemoved) return

        tickFall(startY, wasGrounded)

        if (SABLE_PRESENT && !sableCompatFailed) {
            if (!general.sableShipSupport) {
                releaseSableAnchor()
            } else if (level().isClientSide) {
                tickSableAnchorClient()
            } else {
                tickSableAnchorServer()
            }
        }

        if (!level().isClientSide) {
            checkLanding(startY, wasGrounded)
            tickEnergy()
            TurretAggro.tick(this)
        }

        // Ship blocks are off the world grid; the ship anchor already centered the turret there.
        if (sableAnchorState != null) hasSnappedToCenter = true

        if (!level().isClientSide && !hasSnappedToCenter && this.tickCount < 5) {
            val blockPos = BlockPos.containing(this.x, this.y, this.z)
            val centerX = blockPos.x + 0.5
            val centerZ = blockPos.z + 0.5

            this.moveTo(centerX, this.y, centerZ)
            hasSnappedToCenter = true
        }
    }

    /**
     * Speeds the fall up by SuperbWarfare's own vehicle gravity. Delta movement is reset
     * every tick to keep the turret still, so SuperbWarfare alone only sinks it at a
     * constant slow speed. Moving here also avoids its impact damage and bouncing.
     */
    private fun tickFall(startY: Double, wasGrounded: Boolean) {
        if (wasGrounded || onGround() || isPassenger || isInFluid() || isAnchoredToShip()) {
            fallSpeed = 0.0
            return
        }
        if (shipWaitTicks > 0) {
            waitForShip(startY)
            return
        }

        fallSpeed = (fallSpeed + computed().gravity).coerceAtMost(MAX_FALL_SPEED)
        val remaining = fallSpeed - (startY - this.y).coerceAtLeast(0.0)
        if (remaining > 0.0) move(MoverType.SELF, Vec3(0.0, -remaining, 0.0))
    }

    /** After a reload the turret can tick before its ship is back, so it must not drop away. */
    private fun waitForShip(startY: Double) {
        shipWaitTicks--
        shipWaitDrop += (startY - this.y).coerceAtLeast(0.0)
        if (shipWaitDrop > SHIP_WAIT_MAX_DROP) setPos(this.x, startY, this.z)
    }

    private fun checkLanding(startY: Double, wasGrounded: Boolean) {
        val anchored = sableAnchorState != null
        if (anchored || onGround()) shipWaitTicks = 0

        if (isPassenger || isInFluid()) {
            fallenDistance = 0.0
            return
        }
        // A turret already riding a ship moves down with it, which is not a fall.
        val riding = anchored && fallenDistance == 0.0
        val drop = if (riding) 0.0 else (startY - this.y).coerceAtLeast(0.0)
        val landed = anchored || onGround()
        if (landed || wasGrounded) {
            applyFallDamage(if (wasGrounded) fallenDistance else fallenDistance + drop)
            fallenDistance = if (landed) 0.0 else drop
        } else {
            fallenDistance += drop
        }
    }

    /**
     * Damage grows evenly from the safe height to the lethal one, where it takes the full
     * health. SuperbWarfare then runs its normal destruction on the next tick.
     */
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

    private fun isAnchoredToShip(): Boolean =
        if (level().isClientSide) syncedSableAnchor() != null else sableAnchorState != null

    private fun releaseSableAnchor() {
        shipWaitTicks = 0
        if (level().isClientSide || sableAnchorState == null) return
        sableAnchorState = null
        syncSableAnchor(null)
    }

    private fun tickSableAnchorServer() {
        try {
            sableAnchorState = SableAnchorCompat.tick(this, sableAnchorState)
            syncSableAnchor(SableAnchorCompat.anchorOf(sableAnchorState))
        } catch (e: Exception) {
            disableSableCompat(e)
        } catch (e: LinkageError) {
            disableSableCompat(e)
        }
    }

    private fun tickSableAnchorClient() {
        val anchor = syncedSableAnchor() ?: return
        try {
            SableAnchorClientCompat.logicalWorldPosition(anchor)?.let { setPos(it) }
        } catch (e: Exception) {
            disableSableCompat(e)
        } catch (e: LinkageError) {
            disableSableCompat(e)
        }
    }

    /** Client only: where the renderer should draw this turret, or null to draw it normally. */
    fun sableRenderView(partialTick: Float): AnchorRenderView? {
        if (!SABLE_PRESENT || sableCompatFailed) return null
        val anchor = syncedSableAnchor() ?: return null
        return try {
            SableAnchorClientCompat.renderView(anchor, partialTick)
        } catch (e: Exception) {
            disableSableCompat(e)
            null
        } catch (e: LinkageError) {
            disableSableCompat(e)
            null
        }
    }

    private fun syncSableAnchor(anchor: Vec3?) {
        val current = entityData.get(SABLE_ANCHOR)
        if (anchor == null) {
            if (!current.isEmpty) entityData.set(SABLE_ANCHOR, CompoundTag())
            return
        }
        if (!current.isEmpty &&
            abs(current.getDouble("x") - anchor.x) < ANCHOR_EPSILON &&
            abs(current.getDouble("y") - anchor.y) < ANCHOR_EPSILON &&
            abs(current.getDouble("z") - anchor.z) < ANCHOR_EPSILON
        ) {
            return
        }
        val tag = CompoundTag()
        tag.putDouble("x", anchor.x)
        tag.putDouble("y", anchor.y)
        tag.putDouble("z", anchor.z)
        entityData.set(SABLE_ANCHOR, tag)
    }

    private fun syncedSableAnchor(): Vec3? {
        val tag = entityData.get(SABLE_ANCHOR)
        if (tag.isEmpty) return null
        return Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"))
    }

    private fun disableSableCompat(error: Throwable) {
        sableCompatFailed = true
        sableAnchorState = null
        if (!level().isClientSide) {
            entityData.set(SABLE_ANCHOR, CompoundTag())
        }
        LOGGER.error("Sable ship anchoring disabled for turret {} after an error", this.id, error)
    }

    companion object {
        private val LOGGER = LogUtils.getLogger()
        private const val MAIN_WEAPON = "Main"
        private val FIRE_ANIMATION = RawAnimation.begin().thenPlay("animation.turret_m60.fire")
        private val IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.turret_m60.idle")
        private const val ANCHOR_EPSILON = 1.0E-4

        /** Blocks per tick. */
        private const val MAX_FALL_SPEED = 3.0

        private const val FALL_DAMAGE_EPSILON = 0.01

        private const val ON_SHIP_TAG = "OnSableShip"
        private const val SHIP_WAIT_TICKS = 100
        private const val SHIP_WAIT_MAX_DROP = 0.5

        private val SABLE_ANCHOR: EntityDataAccessor<CompoundTag> =
            SynchedEntityData.defineId(TurretM60Entity::class.java, EntityDataSerializers.COMPOUND_TAG)

        private val SABLE_PRESENT: Boolean by lazy {
            val mods = ModList.get()
            mods != null && mods.isLoaded("sable") && mods.isLoaded("sablecompanion")
        }

        @Volatile
        private var sableCompatFailed = false
    }
}
