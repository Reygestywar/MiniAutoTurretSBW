package tienmodpack.miniautoturret.config

import com.electronwill.nightconfig.core.file.FileConfig
import com.electronwill.nightconfig.toml.TomlParser
import com.mojang.logging.LogUtils
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.TickEvent
import net.minecraftforge.eventbus.api.EventPriority
import net.minecraftforge.fml.config.ModConfig
import java.nio.file.Files
import java.nio.file.Path

/** Forge's file watcher misses some saves on Windows, so check the file time once per second. */
internal object ConfigFileCheck {

    private const val CHECK_INTERVAL = 20

    private val logger = LogUtils.getLogger()

    @Volatile
    var config: ModConfig? = null

    private var watched: ModConfig? = null
    private var loadedTime = 0L
    private var lastSeenTime = 0L

    fun register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent::class.java) {
            if (it.phase == TickEvent.Phase.END && it.server.tickCount % CHECK_INTERVAL == 0) check()
        }
    }

    private fun check() {
        val current = config ?: return
        val file = current.configData as? FileConfig ?: return
        val path = file.nioPath
        val time = modifiedTime(path)
        if (current !== watched) {
            watched = current
            loadedTime = time
            lastSeenTime = time
            return
        }
        // the file could still be in the middle of a save
        val finished = time == lastSeenTime
        lastSeenTime = time
        if (!finished || time == loadedTime || time == 0L) return

        loadedTime = time
        try {
            Files.newBufferedReader(path).use { TomlParser().parse(it) }
            MiniAutoTurretConfig.reload(file)
            // Forge writes corrected files again
            loadedTime = modifiedTime(path)
            lastSeenTime = loadedTime
        } catch (e: Exception) {
            logger.warn("Could not read {}, the old values stay active: {}", path.fileName, e.message)
        }
    }

    private fun modifiedTime(path: Path): Long = path.toFile().lastModified()
}
