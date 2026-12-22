package tienmodpack.miniautoturret.config

import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.config.ModConfig
import net.neoforged.fml.event.config.ModConfigEvent
import net.neoforged.neoforge.common.ModConfigSpec

/** Server config: the server decides, and its values are sent to every player. */
object MiniAutoTurretConfig {

    val GENERAL: GeneralConfig
    val M60: TurretConfig
    private val spec: ModConfigSpec

    /** Goes up on every config change, so turrets know when to read their stats again. */
    @Volatile
    var revision = 0
        private set

    init {
        val builder = ModConfigSpec.Builder()

        GENERAL = GeneralConfig(builder)
        M60 = TurretConfig(
            builder, "m60_turret", "M60 Turret",
            TurretDefaults(
                maxHealth = 60.0,
                bulletDamage = 6.5,
                roundsPerMinute = 600,
                maxRange = 32.0,
                explosionDamage = 8.0,
                safeFallHeight = 3.0,
                lethalFallHeight = 25.0,
                energyCapacity = 100_000,
                energyPerSecond = 0,
                energyPerShot = 100
            )
        )

        spec = builder.build()
    }

    @JvmStatic
    fun register(modBus: IEventBus, container: ModContainer) {
        container.registerConfig(ModConfig.Type.SERVER, spec)
        modBus.addListener(ModConfigEvent.Loading::class.java) { onChanged(it) }
        modBus.addListener(ModConfigEvent.Reloading::class.java) { onChanged(it) }
        modBus.addListener(ModConfigEvent.Unloading::class.java) { onChanged(it) }
    }

    private fun onChanged(event: ModConfigEvent) {
        if (event.config.spec === spec) revision++
    }

    internal fun isLoaded(): Boolean = spec.isLoaded
}

/** A server config has no values outside of a world, so the default is used there. */
internal fun <T : Any> ModConfigSpec.ConfigValue<T>.current(): T =
    if (MiniAutoTurretConfig.isLoaded()) get() else default
