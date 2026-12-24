package tienmodpack.miniautoturret.config

import com.electronwill.nightconfig.core.CommentedConfig
import com.electronwill.nightconfig.core.file.FileConfig
import net.minecraftforge.common.ForgeConfigSpec
import net.minecraftforge.eventbus.api.EventPriority
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.fml.ModLoadingContext
import net.minecraftforge.fml.config.ModConfig
import net.minecraftforge.fml.event.config.ModConfigEvent

object MiniAutoTurretConfig {

    val GENERAL: GeneralConfig
    val M60: TurretConfig
    private val spec: ForgeConfigSpec

    // turrets reload their stats when this changes
    @Volatile
    var revision = 0
        private set

    init {
        val builder = ForgeConfigSpec.Builder()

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
    fun register(modBus: IEventBus) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, spec)
        modBus.addListener(EventPriority.NORMAL, false, ModConfigEvent.Loading::class.java) { onChanged(it) }
        modBus.addListener(EventPriority.NORMAL, false, ModConfigEvent.Reloading::class.java) { onChanged(it) }
        modBus.addListener(EventPriority.NORMAL, false, ModConfigEvent.Unloading::class.java) { onChanged(it) }
        ConfigFileCheck.register()
    }

    private fun onChanged(event: ModConfigEvent) {
        if (event.config.getSpec<ForgeConfigSpec>() !== spec) return
        ConfigFileCheck.config = if (event is ModConfigEvent.Unloading) null else event.config
        revision++
    }

    internal fun reload(config: FileConfig) {
        config.load()
        if (!spec.isCorrect(config as CommentedConfig)) {
            spec.correct(config)
            config.save()
        }
        spec.afterReload()
        revision++
    }

    internal fun isLoaded(): Boolean = spec.isLoaded
}

// server configs aren't loaded outside of a world
internal fun <T : Any> ForgeConfigSpec.ConfigValue<T>.current(): T =
    if (MiniAutoTurretConfig.isLoaded()) get() else default
