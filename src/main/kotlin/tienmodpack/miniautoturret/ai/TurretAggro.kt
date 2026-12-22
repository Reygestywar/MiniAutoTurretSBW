package tienmodpack.miniautoturret.ai

import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.OwnableEntity
import net.minecraft.world.entity.PathfinderMob
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.monster.MagmaCube
import net.minecraft.world.entity.monster.Slime
import tienmodpack.miniautoturret.MiniAutoTurretMod
import tienmodpack.miniautoturret.config.MiniAutoTurretConfig
import tienmodpack.miniautoturret.entity.TurretM60Entity

/**
 * Sends monsters to a turret. The turret looks for monsters once per second and hands itself
 * to them, so monsters never search for turrets and nothing runs while the option is off.
 */
object TurretAggro {

    private const val SCAN_INTERVAL = 20
    private const val GOAL_PRIORITY = 0

    /** Entity types that never attack turrets. Can be extended with a datapack. */
    private val IGNORES_TURRETS: TagKey<EntityType<*>> = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath(MiniAutoTurretMod.MODID, "ignores_turrets")
    )

    fun tick(turret: TurretM60Entity) {
        if ((turret.tickCount + turret.id) % SCAN_INTERVAL != 0 || !turret.attractsMonsters()) return
        val config = MiniAutoTurretConfig.GENERAL

        val area = turret.boundingBox.inflate(config.monsterAggroRange.toDouble())
        val monsters = turret.level().getEntitiesOfClass(Mob::class.java, area) { canAttackTurrets(it, turret) }
        if (monsters.isEmpty()) return

        var free = config.maxAttackingMonsters
        val candidates = ArrayList<Mob>()
        for (monster in monsters) {
            val goal = goalOf(monster)
            if (goal?.turret === turret) free-- else if (goal == null || goal.isFree()) candidates.add(monster)
        }
        if (free <= 0 || candidates.isEmpty()) return

        candidates.sortBy { it.distanceToSqr(turret) }
        for (monster in candidates.take(free)) {
            val goal = goalOf(monster)
                ?: AttackTurretGoal(monster).also { monster.goalSelector.addGoal(GOAL_PRIORITY, it) }
            goal.assign(turret)
        }
    }

    private fun goalOf(monster: Mob): AttackTurretGoal? {
        for (wrapped in monster.goalSelector.availableGoals) {
            val goal = wrapped.goal
            if (goal is AttackTurretGoal) return goal
        }
        return null
    }

    private fun canAttackTurrets(monster: Mob, turret: TurretM60Entity): Boolean {
        if (monster !is Enemy || !monster.isAlive || monster.isNoAi || monster.isPassenger) return false
        if (monster.type.`is`(IGNORES_TURRETS)) return false
        if (monster is OwnableEntity && monster.ownerUUID != null && monster.ownerUUID == turret.ownerUUID) return false
        if (monster is Slime) return !monster.isTiny || monster is MagmaCube
        // Flying, swimming and brain driven monsters (for example piglins) move in their own way.
        return monster is PathfinderMob &&
            monster.navigation is GroundPathNavigation &&
            monster.brain.activeNonCoreActivity.isEmpty
    }
}
