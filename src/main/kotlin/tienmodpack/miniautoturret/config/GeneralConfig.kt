package tienmodpack.miniautoturret.config

import net.neoforged.neoforge.common.ModConfigSpec

/** Rules that are the same for every turret type. */
class GeneralConfig(builder: ModConfigSpec.Builder) {

    private val needsAmmoValue: ModConfigSpec.BooleanValue
    private val needsEnergyValue: ModConfigSpec.BooleanValue
    private val selfRepairValue: ModConfigSpec.BooleanValue
    private val ownerCanDamageValue: ModConfigSpec.BooleanValue
    private val fallDamageValue: ModConfigSpec.BooleanValue
    private val explosionBreaksBlocksValue: ModConfigSpec.BooleanValue
    private val monstersAttackTurretsValue: ModConfigSpec.BooleanValue
    private val monstersAttackInactiveTurretsValue: ModConfigSpec.BooleanValue
    private val monsterAggroRangeValue: ModConfigSpec.IntValue
    private val maxAttackingMonstersValue: ModConfigSpec.IntValue
    private val sableShipSupportValue: ModConfigSpec.BooleanValue

    init {
        builder.comment("Rules for all turrets").push("general")

        needsAmmoValue = builder
            .comment("true = turrets need ammo in their inventory. false = they never run out of ammo.")
            .define("needsAmmo", true)
        needsEnergyValue = builder
            .comment(
                "true = turrets need energy (FE) to aim and shoot on their own. Without it an active turret stands still.",
                "Sitting on a turret and firing it by hand never needs energy. The energy bar is shown.",
                "A SuperbWarfare Charging Station nearby charges them. false = they work without energy."
            )
            .define("needsEnergy", false)
        selfRepairValue = builder
            .comment("true = turrets slowly repair themselves when they were not damaged for a while.")
            .define("selfRepair", true)
        ownerCanDamageValue = builder
            .comment(
                "true = the owner can damage a turret with melee hits and own guns.",
                "Bullets of the owner's turrets and other vehicle guns never damage it."
            )
            .define("ownerCanDamage", true)
        fallDamageValue = builder
            .comment("true = turrets take damage when they fall.")
            .define("fallDamage", true)
        explosionBreaksBlocksValue = builder
            .comment("true = the explosion of a destroyed turret breaks blocks.")
            .define("explosionBreaksBlocks", false)

        monstersAttackTurretsValue = builder
            .comment(
                "true = monsters walk to turrets and attack them.",
                "Monsters that are closer to their current target (for example a player) go for that target."
            )
            .define("monstersAttackTurrets", false)
        monstersAttackInactiveTurretsValue = builder
            .comment("true = monsters also attack turrets that are switched off. Only used with monstersAttackTurrets.")
            .define("monstersAttackInactiveTurrets", true)
        monsterAggroRangeValue = builder
            .comment("Monsters within this distance (in blocks) notice a turret. Only used with monstersAttackTurrets.")
            .defineInRange("monsterAggroRange", 24, 4, 64)
        maxAttackingMonstersValue = builder
            .comment(
                "How many monsters can go for one turret at the same time, the closest ones first.",
                "Lower values cost less performance. Only used with monstersAttackTurrets."
            )
            .defineInRange("maxAttackingMonsters", 24, 1, 200)

        sableShipSupportValue = builder
            .comment(
                "true = turrets fix themselves to moving Sable ships and balloons. Only used when Sable is installed.",
                "Turn this off if a new Sable version causes problems."
            )
            .define("sableShipSupport", true)

        builder.pop()
    }

    val needsAmmo get() = needsAmmoValue.current()
    val needsEnergy get() = needsEnergyValue.current()
    val selfRepair get() = selfRepairValue.current()
    val ownerCanDamage get() = ownerCanDamageValue.current()
    val fallDamage get() = fallDamageValue.current()
    val explosionBreaksBlocks get() = explosionBreaksBlocksValue.current()
    val monstersAttackTurrets get() = monstersAttackTurretsValue.current()
    val monstersAttackInactiveTurrets get() = monstersAttackInactiveTurretsValue.current()
    val monsterAggroRange get() = monsterAggroRangeValue.current()
    val maxAttackingMonsters get() = maxAttackingMonstersValue.current()
    val sableShipSupport get() = sableShipSupportValue.current()
}
