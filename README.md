# [SBW] Mini Auto Turret

**Requires SuperbWarfare. This is an addon: it does nothing without it.**

A compact, tripod-mounted M60 sentry turret for [SuperbWarfare](https://modrinth.com/mod/superb-warfare). SuperbWarfare's own automatic defenses (HPJ-11, Laser Tower) are large. This mod adds a small, cheap one for the early game: place it, load it with rifle ammo, switch it on, and it shoots monsters by itself.

The turret uses SuperbWarfare's own systems for ammo, aiming, damage, inventory, kill feed and HUD. The only thing it changes in SuperbWarfare is the speed text (KM/H), which is hidden while you sit on this turret (since 1.0.4). Other vehicles keep it.

## What you get
- One turret: the **M60 Sentry Turret** (`mini_auto_turret:turret_m60`).
- One shaped crafting recipe that uses SuperbWarfare parts.
- A creative tab named "Mini Auto Turret".
- One advancement, "Democracy Dispenser", given when the turret item enters your inventory.
- English and Indonesian translations.

## Requirements

| | NeoForge 1.21.1 | Forge 1.20.1 |
|---|---|---|
| Minecraft | 1.21.1 only | 1.20.1 |
| Loader | NeoForge 21.1.235 or newer | Forge 47.x (built with 47.4.10) |
| Java | 21 | 17 |
| SuperbWarfare | 0.8.9.1 or newer, but **below 0.8.10** | 0.8.9.1 or newer |
| Kotlin for Forge | Required (SuperbWarfare needs it too) | Required (SuperbWarfare needs it too) |
| Curios API and GeckoLib | SuperbWarfare already carries a copy of both. Installing them separately also works | Same |

- SuperbWarfare **0.8.9 (without the .1) is not supported**: the vehicle classes changed in 0.8.9.1.
- On NeoForge the game refuses to start with SuperbWarfare 0.8.10 or newer. This is on purpose, because SuperbWarfare plans to remove GeckoLib vehicles in 0.8.10. On Forge there is no upper limit yet, so do not update SuperbWarfare past 0.8.9.x there without a backup.
- Install the mod on **both the server and every client**.

## Setup, step by step
1. Install the loader for your Minecraft version, then Kotlin for Forge and SuperbWarfare.
2. Put the jar of this mod that matches your loader into the `mods` folder. The NeoForge and the Forge jar are not interchangeable.
3. Craft the turret, or take it from the "Mini Auto Turret" creative tab.
4. Place it (see "Placing" below).
5. **Load ammo:** right-click the turret without sneaking to sit on it, press your inventory key, and put SuperbWarfare **Rifle Ammo** into its 27 slots. Then get off, because it does not aim by itself while someone sits on it.
6. **Switch it on:** sneak and right-click the turret. You hear a "ding". A new turret is always **off** until you do this. Sneak and right-click again to switch it off; the sound is the same both times, so if you are unsure, watch whether it turns toward a monster.

### Crafting recipe

| Row | Left | Middle | Right |
|---|---|---|---|
| Top | Comparator | SuperbWarfare M60 | (empty) |
| Middle | Redstone Dust | SuperbWarfare Mortar Bipod | (empty) |
| Bottom | SuperbWarfare Steel Block | SuperbWarfare Steel Block | SuperbWarfare Steel Block |

### Placing
- **NeoForge 1.21.1:** the turret comes in a SuperbWarfare **Container**. Place it like a block.
- **Forge 1.20.1:** the recipe gives an **M60 deployer item**. Right-click a block with it. The creative tab gives the Container version.
- On both loaders the turret moves itself to the center of the block it stands on. Forge: since 1.0.4.
- Command (NeoForge 1.21.1): `/give @s superbwarfare:container[minecraft:block_entity_data={id:"superbwarfare:container",EntityType:"mini_auto_turret:turret_m60"}]`

### Picking it up
Sneak and right-click it with the SuperbWarfare **Crowbar**. If the turret has an owner, only the owner can do this. Without an owner, anyone can. The turret goes back into a Container that keeps its saved data.

## How the turret works

### Owner
- The **first player who sneaks and right-clicks** a turret without an owner becomes its owner. Only the owner can switch it on or off afterwards.
- You can hold anything (or nothing) while doing that, except the Crowbar. A SuperbWarfare Monitor works too but is not needed.
- **The owner must be online and in the same dimension as the turret.** Otherwise it does not fire at anything, because SuperbWarfare needs the owner to decide who is an enemy.
- Its chunk must be loaded. The turret does not keep chunks loaded.

### What it shoots

| Target | Shot at? |
|---|---|
| Monsters, from any mod, if Minecraft counts them as an enemy mob | Yes |
| Neutral monsters such as Endermen and Zombified Piglins | **Yes**, they count as enemy mobs even when they are calm |
| Animals, villagers, iron golems without a scoreboard team | No |
| Players without a scoreboard team | No, even if they attack the turret |
| Players or mobs on the owner's scoreboard team | Players no. Monsters are still shot |
| Players or mobs on a different, not allied scoreboard team | Yes |
| Players in creative or spectator mode, invulnerable entities | No |
| Pets and vehicles that belong to the owner | No |
| Enemy projectiles at least 0.25 blocks wide or tall that fly toward the turret | They are valid targets for SuperbWarfare's aiming |

- **Range:** 1 to 32 blocks. Something closer than 1 block is ignored.
- **Line of sight is required.** Solid blocks block it, glass too, and so does **water** between the turret and the target. Targets that are fully under water or inside SuperbWarfare smoke are ignored.
- **Choice of target:** it scores every target again once per second. Distance counts most. It also prefers players over vehicles over monsters, wounded targets, and whoever hit it last. It only switches when the new target is clearly better.
- If your server uses SuperbWarfare's team deathmatch mode, that mode decides who is an enemy.

### Ammo
- It only uses SuperbWarfare rifle ammo from **its own inventory**. A chest or charging station next to it does **not** feed it.
- It needs no energy by default, see "Energy".
- With `needsAmmo = false` in the config it never runs out (since 1.0.4).
- Long bursts build up heat. When the gun overheats it stops until it has cooled down.

### Energy (since 1.0.4, off by default)
By default the turret works without energy and shows no energy bar. With `needsEnergy = true`:
- The energy bar appears above the health bar.
- Only **automatic mode** needs energy. Without it an active turret stands completely still. "Not Enough Energy" appears when you switch it on.
- **Sitting on the turret and firing it by hand needs no energy** and uses none, even with an empty battery. You can also open its inventory as usual.
- A SuperbWarfare **Charging Station** charges it, like the laser tower. The default radius is 8 blocks (`charging_station_charge_radius` in SuperbWarfare's server config). Items that store FE also charge it from the turret's inventory.
- It stores 100000 FE. Energy is only used for automatic shots, 100 FE each, so a full battery lasts for 1000 shots. Waiting for a target uses nothing, like the laser tower. If you want, `energyPerSecond` adds a constant use while the turret is switched on.
- Turrets that are already placed start with an empty battery when you turn the option on. The stored energy is not saved while the option is off.

### Manual control
Right-click without sneaking to sit on the turret and fire it yourself. While somebody sits on it, automatic aiming is paused.

### Stats
These are the default values. Health, damage, rate of fire and range can be changed in the config.

| Stat | Value |
|---|---|
| Health | 60 |
| Damage per bullet | 6.5, of which 30% ignores armor |
| Rate of fire | 600 rounds per minute |
| Range | 32 blocks |
| Up and down aim | NeoForge: 60 degrees down, 80 up. Forge since 1.0.4: 45 down, 60 up |
| Inventory | 27 slots |
| Heat per shot / cooling | 4 / 1 |

### Damage, repair and destruction
- It repairs itself like other SuperbWarfare vehicles. With SuperbWarfare's default server config that starts 10 seconds after the last damage and restores 1 health per second (`repair_cooldown` and `repair_amount`).
- **The owner can damage it too** (since 1.0.4), with melee hits and own guns. In 1.0.3 and older the turret ignored all damage from its owner once it had been switched on. Set `ownerCanDamage` to `false` to get that back. Bullets of your own turrets never damage your turrets.
- At 0 health it explodes: 8 damage in a 2 block radius, no block damage, no wreck.
- **The ammo inside is lost**, and it drops nothing. The explosion also hits whoever sits on it.

### Monsters that attack the turret (since 1.0.4, off by default)
Normally monsters ignore the turret, because it is a vehicle and not a living being. Set `monstersAttackTurrets` to `true` to change that:
- Monsters attack active and switched off turrets. Set `monstersAttackInactiveTurrets` to `false` if they should ignore turrets that are switched off.
- Only monsters take part. Wolves, iron golems and other animals ignore the turret.
- Once per second the turret calls the closest monsters within `monsterAggroRange`, at most `maxAttackingMonsters` at the same time.
- A monster that is closer to its current target, for example a player, goes for that target instead.
- Zombies, spiders, Endermen and most other walking monsters use melee. Monsters with a bow or crossbow shoot arrows from up to 15 blocks. Creepers explode next to it. Slimes and magma cubes jump at it (tiny slimes do not, they deal no damage).
- Walking monsters from other mods take part too if they use Minecraft's normal movement. They use a plain melee or arrow attack, not their special attacks.
- **These never attack it:** flying and swimming monsters (Ghast, Phantom, Guardian), monsters with their own behavior system (Piglin, Hoglin, Warden, Breeze), Shulkers, bosses, and monsters that ride something.
- A monster that finds no way to the turret gives up and tries again 15 to 30 seconds later.
- Datapacks can exclude more monsters with the entity type tag `mini_auto_turret:ignores_turrets`.

### Falling (since 1.0.4)
If the block under the turret disappears, it falls with SuperbWarfare's own vehicle gravity, faster and faster, up to 3 blocks per tick. The damage grows with the height (default config):

| Fall height | Health left (from 60) |
|---|---|
| up to 3 blocks | 60 |
| 5 blocks | 54 |
| 10 blocks | 40 |
| 15 blocks | 27 |
| 20 blocks | 13 |
| 24 blocks | 2 |
| 25 blocks or more | destroyed, it explodes |

- A turret that is already damaged can be destroyed by a lower fall.
- Landing in water or another fluid causes no fall damage.
- Riding down on an elevator, or on a ship it is fixed to, is not a fall.
- In 1.0.3 and older the turret sinks slowly (about 1.2 blocks per second) and takes no fall damage.

## Sable, Create and Create Aeronautics
None of these mods is required. The turret runs next to **Create** on both loaders. It has no special support for Create contraptions (moving parts).

**Ship support, NeoForge only (since 1.0.4):** Sable does not exist for Forge 1.20.1. If **Sable** is installed, the turret works on moving physics ships and balloons:
- It fixes itself to the block it stands on: centered on that block, on its top surface.
- It moves, turns and tilts with the ship as one piece, without lagging behind.
- It keeps its aim at the target while the deck tilts.
- When the ship is taken apart or put together again, it stays on the same block.
- If its block is broken it comes loose and falls. The fall rules above apply.
- When you load a world, a turret that was on a ship waits up to 5 seconds for the ship to load, so it does not drop to its death.
- If anything goes wrong in this part, the turret writes one error to the log and turns ship support off until the next restart. The game keeps running.

**Bug in 1.0.3 and older (NeoForge):** with Sable installed the turret sinks through every block, even bedrock. Update to 1.0.4 if you use Sable.

## NeoForge and Forge differences

| | NeoForge 1.21.1 | Forge 1.20.1 |
|---|---|---|
| Recipe result | SuperbWarfare Container | M60 deployer item |
| Sable ship support | Since 1.0.4 | No, Sable does not exist for 1.20.1 |
| Config file | One file in `config/` | One file per world in `serverconfig/` |
| Change the config in the game | Yes | No, edit the file |
| Highest SuperbWarfare version | Below 0.8.10 | No limit set |
| Centers itself on the block | Yes | Since 1.0.4 |
| Fall damage, owner damage, energy, monsters that attack, faster drawing | Since 1.0.4 | Since 1.0.4 |
| Model, stats, targeting | Same | Same |

## Configuration
The config exists since 1.0.4. The file is named `mini_auto_turret-server.toml` and is created when you open a world or start the server for the first time.

| | NeoForge 1.21.1 | Forge 1.20.1 |
|---|---|---|
| Singleplayer | `config/` | `saves/<your world>/serverconfig/` |
| Server | `config/` | `world/serverconfig/` |
| Change it in the game | Yes, while a world is open: Mods, [SBW] Mini Auto Turret, Config | No, Forge has no such screen. Edit the file with a text editor |
| Other values for one world | Put a copy into the `serverconfig` folder of that world | Every world has its own file |
| Values for all new worlds | Same file | Put a copy into `defaultconfigs/` |

- It is a server config. On a server the server's values count for everyone.
- Changes work right away, also for turrets that are already placed. No restart is needed after saving the file.
- Rules for all turrets are in the `general` section. The stats of each turret type have their own section, the M60 turret uses `m60_turret`.

| Option | Default | Range | Effect |
|---|---|---|---|
| `general.needsAmmo` | true | true / false | false: turrets never run out of ammo and use none |
| `general.needsEnergy` | false | true / false | true: turrets need energy (FE) to aim and shoot on their own. Firing by hand never needs energy. The energy bar is shown. See "Energy" |
| `general.selfRepair` | true | true / false | false: turrets no longer repair themselves over time |
| `general.ownerCanDamage` | true | true / false | The owner can damage a turret with melee hits and own guns. Bullets of the owner's turrets and other vehicle guns never damage it |
| `general.fallDamage` | true | true / false | Turrets take damage when they fall |
| `general.explosionBreaksBlocks` | false | true / false | The explosion of a destroyed turret breaks blocks |
| `general.monstersAttackTurrets` | false | true / false | Monsters walk to turrets and attack them. See "Monsters that attack the turret" |
| `general.monstersAttackInactiveTurrets` | true | true / false | Monsters also attack turrets that are switched off. Only used with `monstersAttackTurrets` |
| `general.monsterAggroRange` | 24 | 4 to 64 | Monsters within this distance (in blocks) notice a turret. Only used with `monstersAttackTurrets` |
| `general.maxAttackingMonsters` | 24 | 1 to 200 | How many monsters can go for one turret at the same time, the closest ones first. Only used with `monstersAttackTurrets` |
| `general.sableShipSupport` | true | true / false | NeoForge only. Turrets fix themselves to moving Sable ships and balloons. Only used when Sable is installed. Turn it off if a new Sable version causes problems |
| `m60_turret.maxHealth` | 60 | 1 to 10000 | Health of the turret. Turrets that are already placed keep their current health, up to the new limit |
| `m60_turret.bulletDamage` | 6.5 | 0 to 1000 | Damage of one bullet |
| `m60_turret.roundsPerMinute` | 600 | 1 to 1200 | Rate of fire. Automatic fire only shoots on whole game ticks, so the value is rounded down to the next possible speed: 1200, 600, 400, 300, 240, 200 and so on |
| `m60_turret.maxRange` | 32 | 4 to 128 | How far the turret finds and shoots targets, in blocks. Large values cost more performance |
| `m60_turret.explosionDamage` | 8 | 0 to 1000 | Damage of the explosion when the turret is destroyed |
| `m60_turret.safeFallHeight` | 3 | 0 to 512 | Falls up to this height (in blocks) cause no damage. Only used with `fallDamage` |
| `m60_turret.lethalFallHeight` | 25 | 1 to 512 | A fall from this height destroys a turret with full health. The damage grows evenly between the safe height and this value. Only used with `fallDamage` |
| `m60_turret.energyCapacity` | 100000 | 1 to 100000000 | How much energy (FE) the turret can store. Only used with `needsEnergy` |
| `m60_turret.energyPerSecond` | 0 | 0 to 1000000 | Extra energy (FE) used per second while the turret is switched on and nobody sits on it, even without a target. 0 = energy is only used for shooting. Only used with `needsEnergy` |
| `m60_turret.energyPerShot` | 100 | 0 to 1000000 | Energy (FE) used per automatic shot. Automatic mode stops below this. Only used with `needsEnergy` |

The speed and delay of the self repair and other general vehicle rules come from SuperbWarfare's own server config.

## Not supported
- Fabric or Quilt, and Minecraft versions other than 1.21.1 (NeoForge) and 1.20.1 (Forge).
- Automatic refill from chests, and any ammo other than SuperbWarfare rifle ammo.
- A whitelist or blacklist of targets inside this mod.
- More turret types. They are planned but do not exist yet.

## Tested and not tested

| Tested in game | Notes |
|---|---|
| Placing, loading, switching on and off, automatic fire, manual fire, pickup | NeoForge, singleplayer |
| Placing the turret with SuperbWarfare 0.8.9.1 on Forge | 1.0.3 |
| A chest next to the turret does not feed it | Confirmed |
| Standing on normal ground with Sable installed | 1.0.4 test build, Sable 2.0.6 |
| Following, turning and tilting with a Create Aeronautics balloon | 1.0.4 test build, Create 6.0.10, Create Aeronautics 1.3.3 |
| Placing it on a balloon with physics on, wild flight, physics off and on | 1.0.4 test build |
| Breaking the block under it, leaving and re-entering the world in flight | 1.0.4 test build |
| Faster fall, fall damage and the 25 block limit | 1.0.4 test build, NeoForge, singleplayer |
| Damage by the owner, monsters attacking the turret, changing the config in the game | 1.0.4 test build, NeoForge, singleplayer |
| `needsEnergy`: automatic mode with and without energy, firing by hand without energy | 1.0.4 test build, NeoForge, singleplayer |
| Version 1.0.4 on Forge: automatic fire and recoil at three angles, placing and pickup, manual fire, damage by the owner, falls of 10 and 26 blocks | Forge 47.4.29 with Create 6.0.8, singleplayer |

| Tested automatically on a dedicated server, not by hand | Notes |
|---|---|
| Config defaults, changing values while the server runs, `needsAmmo`, `needsEnergy` with a Charging Station, `ownerCanDamage`, `fallDamage`, `monstersAttackInactiveTurrets` | 1.0.4 test build, NeoForge with and without Sable |
| Attacks of 19 vanilla monster types on the turret | Zombie, Husk, Drowned, Skeleton, Stray, Wither Skeleton, Spider, Cave Spider, Creeper, Slime, Magma Cube, Enderman, Witch, Pillager, Vindicator, Ravager, Silverfish, Blaze, Zombified Piglin |
| 240 zombies around 6 turrets, reachable and unreachable | No errors |
| Starting on a clean dedicated server | 1.0.4, NeoForge 21.1.235, SuperbWarfare 0.8.9.1 |
| Forge 1.20.1 dedicated server with Create 6.0.8: placing with the deployer, centering, switching on, automatic fire, `needsAmmo`, `needsEnergy`, `ownerCanDamage`, `fallDamage` and the monster options, changing them while the server runs, energy with a Charging Station, falling, attacks of the same 19 monster types, 240 zombies around 6 turrets | 1.0.4, Forge 47.4.10, SuperbWarfare 0.8.9.1-hotfix |
| Forge 1.20.1 client with Create 6.0.8: sitting on the turret, energy bar, hidden speed text, other vehicles unchanged, 40 turrets on screen | 1.0.4, Forge 47.4.29 |
| Recoil along the barrel while aiming 42 degrees down, level and 58 degrees up | 1.0.4, Forge 47.4.29, automatic test |
| Limits of the up and down aim, and picking another target when the locked one moves out of them | 1.0.4, Forge 47.4.10, automatic test |
| Forge 1.20.1 server and client with about 30 other mods, for example Create, Embeddium, ImmediatelyFast, Entity Culling, ModernFix, Canary, C2ME, FerriteCore, The Hordes and Serene Seasons | 1.0.4, no errors from the turret |
| Forge with SuperbWarfare 0.8.9.2: the same server tests, sitting on the turret, energy bar, recoil, 40 turrets on screen | 1.0.4, Forge 47.4.10 and 47.4.29 |
| NeoForge with SuperbWarfare 0.8.9.2-hotfix, with and without Sable | 1.0.4 |
| A dedicated server with about 75 other mods, for example Create, Create Aeronautics, Sable, Lithium, C2ME, ModernFix, The Hordes, Improved Mobs and Zombie Awareness | No errors, NeoForge 21.1.268 |
| A client with about 100 mods, for example Sodium, ImmediatelyFast, Entity Culling, More Culling, Entity Model Features and LambDynamicLights | Starts, draws 40 turrets, no errors, NeoForge 21.1.268 |

| Not tested yet | Notes |
|---|---|
| `monstersAttackTurrets` and `needsEnergy` on Forge, played by hand | Only the automatic tests above |
| Turrets on Create contraptions (moving parts) | |
| Monsters from other mods that attack the turret | |
| Turrets on ships with several players or on a dedicated server | |
| Aim and accuracy while the ship moves fast | |
| Targeting between scoreboard teams, and shooting down projectiles | Described from SuperbWarfare's code |
| A clean game without a separate Curios API | It does run without a separate GeckoLib |

## Known limits
- The recoil animation can look uneven when the frame rate is capped at about 40 FPS. Only the animation is affected.
- NeoForge 1.0.4 and older, Forge 1.0.3 and older: when the gun points steeply up or down, the recoil animation still moves it back level instead of along the barrel. Only the animation is affected. Fixed in Forge 1.0.4.
- NeoForge 1.0.4 and older, Forge 1.0.3 and older: when the turret points steeply down, a part under the gun shows through the mount. Fixed in Forge 1.0.4.
- Forge since 1.0.4: monsters more than 45 degrees below or 60 degrees above the turret are out of its aim. On a wall that is 4 blocks high, this is the area closer than about 4 blocks to the wall.
- The Container always looks like a SuperbWarfare Container, not like the turret.
- A turret at the edge of the simulation distance stops working when its chunk stops ticking.

## FAQ
**My turret does nothing. Why?**
Check these in order: (1) it is switched on (sneak and right-click once, then watch it; the "ding" is the same for on and off), (2) it has rifle ammo in its own inventory, (3) nobody is sitting on it, (4) the owner is online and in the same dimension, (5) the target is a monster within range (32 blocks by default) and in plain sight, (6) if `needsEnergy` is on in the config, it has energy.

**Can it shoot mobs from other mods?**
Yes, if the mod registers them as enemy mobs, which is normal for zombie and monster mods. Custom animals or NPCs without a scoreboard team are ignored.

**Will it shoot my friends?**
Not if they have no scoreboard team, are on your team, or are on an allied team.

**Why did it kill an Enderman that did nothing?**
Neutral monsters are enemy mobs for SuperbWarfare. Do not place it where you want to keep them.

**Can another player use my turret?**
They can sit on it and open its inventory like other SuperbWarfare vehicles, but they cannot switch it on or off or pick it up.

**Does it work in multiplayer?**
It is built on SuperbWarfare's normal vehicle system, so the server controls it. Remember that it only works while its owner is online and in the same dimension.

**Why do monsters ignore my turret?**
That is the default. Set `monstersAttackTurrets` to `true`. Some monsters never attack it, see the list above.

**Can I add it to a modpack?**
Yes, under the terms of the license below.

## Building from source
This repository has two branches, one per loader:
- `main`: NeoForge 1.21.1, built with JDK 21
- `1.20.1-forge`: Forge 1.20.1, built with JDK 17

The dependency jars below are not in this repository. Download them yourself and put them in a `libs/` folder in the project root:

| Branch | File in `libs/` |
|---|---|
| `main` | `superbwarfare-0.8.9.1-final-mc1.21.1-5b92ebe1.jar` |
| `main` | `sable-companion-common-1.21.1-1.6.0.jar` (packed inside the Sable 2.0.6 jar, only needed to compile) |
| `1.20.1-forge` | `superbwarfare-0.8.9.1-hotfix-mc1.20.1-993063bed-all.jar` |

1. Check out the branch for the loader you want.
2. Put the jars in `libs/`.
3. Run `./gradlew clean build` (Windows PowerShell: `.\gradlew clean build`).
4. The jar is in `build/libs/`. Both branches produce the same file name. A NeoForge jar contains `META-INF/neoforge.mods.toml`, a Forge jar contains `META-INF/mods.toml`.

## License
The code is licensed under **GPL-3.0**, like [SuperbWarfare's code](https://github.com/Mercurows/SuperbWarfare). The turret model and textures are adapted from SuperbWarfare's M60 and TOW assets into a compact design; they are not standalone original artwork. The rights to the original assets belong to the SuperbWarfare team. The sounds are played from SuperbWarfare and are not included in this mod.

## Credits
- [SuperbWarfare](https://modrinth.com/mod/superb-warfare) by Mercurows, Atsuishio, Roki27, Light_Quanta and other contributors.
- Ship support uses the public Sable Companion API. It is not included in the jar.
- Project scaffolding based on the NeoForged MDK template (MIT).
