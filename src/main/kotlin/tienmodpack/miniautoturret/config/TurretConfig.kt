package tienmodpack.miniautoturret.config

import net.minecraftforge.common.ForgeConfigSpec

class TurretDefaults(
    val maxHealth: Double,
    val bulletDamage: Double,
    val roundsPerMinute: Int,
    val maxRange: Double,
    val explosionDamage: Double,
    val safeFallHeight: Double,
    val lethalFallHeight: Double,
    val energyCapacity: Int,
    val energyPerSecond: Int,
    val energyPerShot: Int
)

class TurretConfig(builder: ForgeConfigSpec.Builder, section: String, title: String, defaults: TurretDefaults) {

    private val maxHealthValue: ForgeConfigSpec.DoubleValue
    private val bulletDamageValue: ForgeConfigSpec.DoubleValue
    private val roundsPerMinuteValue: ForgeConfigSpec.IntValue
    private val maxRangeValue: ForgeConfigSpec.DoubleValue
    private val explosionDamageValue: ForgeConfigSpec.DoubleValue
    private val safeFallHeightValue: ForgeConfigSpec.DoubleValue
    private val lethalFallHeightValue: ForgeConfigSpec.DoubleValue
    private val energyCapacityValue: ForgeConfigSpec.IntValue
    private val energyPerSecondValue: ForgeConfigSpec.IntValue
    private val energyPerShotValue: ForgeConfigSpec.IntValue

    init {
        builder.comment(title).push(section)

        maxHealthValue = builder
            .comment("Health of the turret. Turrets that are already placed keep their current health, up to the new limit.")
            .defineInRange("maxHealth", defaults.maxHealth, 1.0, 10000.0)
        bulletDamageValue = builder
            .comment("Damage of one bullet.")
            .defineInRange("bulletDamage", defaults.bulletDamage, 0.0, 1000.0)
        roundsPerMinuteValue = builder
            .comment(
                "Rounds per minute. Automatic fire can only shoot on whole game ticks, so it is rounded down",
                "to the next possible speed: 1200, 600, 400, 300, 240, 200 and so on."
            )
            .defineInRange("roundsPerMinute", defaults.roundsPerMinute, 1, 1200)
        maxRangeValue = builder
            .comment("How far the turret finds and shoots targets, in blocks. Large values cost more performance.")
            .defineInRange("maxRange", defaults.maxRange, 4.0, 128.0)
        explosionDamageValue = builder
            .comment("Damage of the explosion when the turret is destroyed. 0 = no damage.")
            .defineInRange("explosionDamage", defaults.explosionDamage, 0.0, 1000.0)

        safeFallHeightValue = builder
            .comment("Falls up to this height (in blocks) cause no damage. Only used with fallDamage.")
            .defineInRange("safeFallHeight", defaults.safeFallHeight, 0.0, 512.0)
        lethalFallHeightValue = builder
            .comment(
                "A fall from this height (in blocks) destroys a turret with full health.",
                "The damage grows evenly between safeFallHeight and this value. Only used with fallDamage."
            )
            .defineInRange("lethalFallHeight", defaults.lethalFallHeight, 1.0, 512.0)

        energyCapacityValue = builder
            .comment("How much energy (FE) the turret can store. Only used with needsEnergy.")
            .defineInRange("energyCapacity", defaults.energyCapacity, 1, 100_000_000)
        energyPerSecondValue = builder
            .comment(
                "Extra energy (FE) used per second while the turret is switched on and nobody sits on it, even without a target.",
                "0 = energy is only used for shooting. Only used with needsEnergy."
            )
            .defineInRange("energyPerSecond", defaults.energyPerSecond, 0, 1_000_000)
        energyPerShotValue = builder
            .comment("Energy (FE) used per automatic shot. Automatic mode stops below this. Only used with needsEnergy.")
            .defineInRange("energyPerShot", defaults.energyPerShot, 0, 1_000_000)

        builder.pop()
    }

    val maxHealth get() = maxHealthValue.current()
    val bulletDamage get() = bulletDamageValue.current()
    val roundsPerMinute get() = roundsPerMinuteValue.current()
    val maxRange get() = maxRangeValue.current()
    val explosionDamage get() = explosionDamageValue.current()
    val safeFallHeight get() = safeFallHeightValue.current()
    val lethalFallHeight get() = lethalFallHeightValue.current()
    val energyCapacity get() = energyCapacityValue.current()
    val energyPerSecond get() = energyPerSecondValue.current()

    // above the capacity it could never shoot
    val energyPerShot get() = energyPerShotValue.current().coerceAtMost(energyCapacity)
}
