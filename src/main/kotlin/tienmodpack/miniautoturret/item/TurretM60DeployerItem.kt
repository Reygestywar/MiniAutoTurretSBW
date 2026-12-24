package tienmodpack.miniautoturret.item

import com.atsuishio.superbwarfare.item.misc.AbstractDeployerItem
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level
import tienmodpack.miniautoturret.MiniAutoTurretMod

class TurretM60DeployerItem(properties: Item.Properties) : AbstractDeployerItem(properties) {

    // SBW places it and adds it to the world
    override fun spawnDeployedEntity(level: Level, player: Player): Entity {
        val turret = MiniAutoTurretMod.TURRET_M60.get().create(level)
            ?: throw IllegalStateException("Failed to create Turret M60 Entity")
        turret.yRot = player.yRot
        turret.yHeadRot = player.yRot
        return turret
    }
}
