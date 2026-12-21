# Fury Golem (Forge 1.20.1)

A Darkseid-tier boss mob. Standalone: it does **not** need Hand of God, GodhoodForge or Legendary Bosses installed. Its power set is modelled on Hand of God's abilities and implemented with vanilla mechanics.

## Build with GitHub Actions (no local setup)

1. Create an empty repo on GitHub, then push these files (or upload them in the web UI).
2. Open the **Actions** tab. The `Build` workflow runs on every push (or press *Run workflow*).
3. When it finishes, open the run and download the **furygolem-jar** artifact. Unzip it and put the jar in your `mods/` folder.
4. For a permanent download, tag a release: `git tag v1.0.0 && git push --tags`. The jar is attached to the release automatically.

If the build fails with a compile error, open the log and send it to Claude to fix.

## Build locally

Requires JDK 17. Run `gradle wrapper --gradle-version 8.8` once, then `./gradlew build`.
The jar appears in `build/libs/`. Test in dev with `./gradlew runClient`.

## Two Fury Golems

**1. Godhood Fury Golem (the real boss, needs GodhoodCore)**

This one is built on GodhoodCore's own Godhood NPC, so it really has the Viltrumite powers: flight, Sonic Punch, Lethal Chop, Thunderclap, Barrage, Block, Grab & Carry and Dash, all driven by GodhoodCore's AI. Fury Golem layers the boss on top: 1024 HP, a per-hit damage floor and cap (every hit does at least `minDamagePerHit`, default 6, so the bar always moves), 3 phases with a boss bar, slow regeneration (1 HP/s, only after 5 s without being hit), bigger punches each phase, and the Hand of God powers (Omega Beam, Sunfall/Moonfall, Storm, Time Stop, Reality Warp, Parademon horde, Time Rewind).

Requirements installed on the server and every client: **GodhoodCore 1.10.x** and its required **Viltrumite Flight 1.6.6+**. Hand of God 0.1.0 is optional (see below).

Summon it with the **Fury Golem Spawner (Godhood)** (Spawn Eggs creative tab) or `/furygolem summon [x y z]`. `/furygolem killall` removes it.
It is a fake player, so it does not survive a world reload. Summon it again.

Golem look: his skin now ships inside the mod (`furygolem_fury_golem`), nothing to copy. Set `skin = "skin_viltrumite_1"` in `config/furygolem-common.toml` for GodhoodCore's own skin.

### Real Hand of God powers (optional, needs Hand of God 0.1.0)

If the **hand_of_god** mod is also installed, the Godhood Fury Golem calls it directly, so the powers are Hand of God's own, not imitations. Because the Godhood NPC is a player, it uses the same server entry points a player's keys do (the unlock check is skipped).

| Hand of God power | When the golem uses it |
|---|---|
| Heat Vision | Phase 1+ |
| Telekinesis (grab, then throw, implode or tear apart) | Phase 1+ |
| Void (flash that erases the target) | Phase 1+ |
| Matter (dust snap, area snap in phase 3 when 2+ players are near) | Phase 2+ |
| Electrokinesis (storm, then bolts, chained in phase 3) | Phase 2+ |
| Reality (rewrites biome and ground) | Phase 2+ |
| Time (drops a marker, later rewinds the arena and himself) | Phase 2+ |
| Super Speed (everything near him slows) | Phase 3 |
| Sun / Moon throw | Not borrowed (needs client camera data). The golem's own Sunfall/Moonfall stands in. |

Hand of God's own server config decides who these can hit. By default it does **not** let Matter, Void or Telekinesis target players, and the golem only uses a power when it is allowed to. To let them hit players, set `jogadores = true` in the Matter, Void and Telekinesis sections of Hand of God's config. Matter and Void kill the target outright. Turn the whole link off with `handOfGodPowers = false` in the Fury Golem config.
Without Hand of God installed, the golem falls back to its own beam, Sunfall, Storm, Time Stop, Reality Warp, horde and rewind.

### God Wand skills (optional, needs God Wand 1.8.x)

If the **godwand** mod is installed, the Godhood Fury Golem casts the wand's skills through God Wand's own public entity-cast API (`GodWandApi.castAsEntity`), so the effects, damage and visuals are God Wand's. He chooses what to cast from the situation and keeps a separate cooldown per skill:

| Situation | What he reaches for |
|---|---|
| You are far away | Stone Cannon, Earth Drill, Purple (Red / Blue), Atomic |
| You are close | Block Dominion (single), Small Purple |
| You are flying or on an elytra | Purple Blue (pulls you down) |
| Several players near him | Sword Rain, Silent Gate, a wider Singularity |
| Phase 3 | Fuga, Purple Nuke, and Supernova (used far more when he is below 20% HP or 3+ players are bunched up) |

Phase 1 uses the basic skills, phase 2 adds Atomic, Sword Rain, Silent Gate, Purple Shot / Red and stronger Singularity, phase 3 adds Fuga, Nuke and Supernova. Spatial Path is not offered because God Wand does not allow non-player casters to use it.

The golem also spawns **holding the God Wand** in his main hand (`holdGodWand`, on by default), so you see the staff while he casts.

Settings: `godwandPowers`, `godwandChance` (percent chance, default 60, that his next power is a wand skill whenever one is ready) and `godwandCooldownScale` in the `godhood_boss` section. God Wand's own config still decides damage, terrain damage, disabled skills and whether skills can hurt players (`pvp`). If you want it harder or easier, change its damage multiplier there. Terrain damage also needs Fury Golem's `blockDamage` and the `mobGriefing` gamerule.

### Armed Godhood NPCs (needs GodhoodCore, weapon powers need Elemental Arms 1.2.x)

Three more real GodhoodCore NPCs, so they fly, punch, chop, block, grab and barrage like the Fury Golem. They are player sized, wear full armor and hold an Elemental Arms weapon, and they use that weapon's abilities on their own.

| NPC | Armor | Weapon | Elemental Arms abilities it uses |
|---|---|---|---|
| Thunder Zombie | Diamond | Trident | Smite, Chain Lightning, Thunderstorm, Lightning Dash, Aura, Clap, Overcharge |
| Iron War Skeleton | Iron | Iron Sword | Blast, Rocket Leap, Shockwave, Detonation Mark, Cluster, Slam |
| HellFire Pigman | Golden | Golden Axe | Fireball, Flame Cone, Fire Pillar, Flame Absorb, Wave, Cloak, Tornado |

They pick abilities from the situation: gap-closers when you are far, shockwaves and cones when you are close, ranged blasts at a distance, and defensive abilities (absorb, cloak, aura) once they are below 60% health. They need a clear line of sight and face you before casting. Weather Control is never used because it rewrites the world's weather.

Skins are original mob-style player skins that ship inside the mod. To use your own (for example the real zombie texture), put the PNG in `.minecraft/viltrumitetextures/skins/` on every client, lowercase file name, and put that name (without `.png`) in the `elites` config: `skinThunderZombie`, `skinIronWarSkeleton`, `skinHellfirePigman`. Player skins must be 64x64. Spawn them with the three spawner items (Spawn Eggs creative tab) or `/furygolem elite <thunder_zombie|iron_war_skeleton|hellfire_pigman> [x y z]`. Their name tags are `Thunder Zombie`, `IronWarSkeleton` and `HellFire Pigman` (Minecraft limits player names to 16 characters). They are fake players like the Fury Golem, so they do not survive a world reload.

Settings are in the `elites` section: `health` (200, x1.0 / x0.85 / x1.2), `baseDamage`, `damageReductionPercent`, `intelligence`, `scale` (1.0 = player height), `maxFlightSpeed`, `aggression`, `weaponAbilities`, `castSeconds`, `gearDropChance`. Elemental Arms' own config still sets ability damage and cooldowns.

### Relic summoning rituals

Each armed NPC can also be called by its own relic (needs GodhoodCore; `rituals.enabled` turns them off):

| Summons | Ritual |
|---|---|
| Thunder Zombie | **Throw a trident into an Elder Guardian.** Lightning strikes, the Elder Guardian is consumed, and the trident you threw (enchantments included, Loyalty too) becomes the Thunder Zombie's weapon. It no longer returns to you. |
| HellFire Pigman | **Drop a golden axe into any lava** (Q key, Nether lava seas included). The lava boils for about two seconds, then he bursts out holding that axe. He is immune to fire and lava. |
| Iron War Skeleton | **Place a command block on top of TNT** (any command block type, or place the TNT under a command block). The TNT fuse sounds, then a loud but harmless blast (no block damage) and he rises. Both blocks are consumed. |

Command blocks can only be placed by operators in Creative, as in vanilla. Rituals only happen if the NPC can actually be created (GodhoodCore installed), otherwise nothing is consumed.

### The Fury Realm dimension

A dark realm of lava and blackstone with a fortified island and a throne hall. The Godhood Fury Golem **sits on the throne**, asleep, and rises with lightning when a player comes within 28 blocks or hits him, then the fight starts.

- Craft the **Boom Tube Key**: obsidian in the corners, Eyes of Ender on the sides, a Nether Star in the middle. Right-click to enter, right-click again inside to return (or `/furygolem realm` and `/furygolem realm leave`).
- The throne hall is built the first time anyone enters, so expect a short pause then.
- He is removed when everyone leaves the realm and sits on the throne again for the next visit. After he is killed he returns after `respawnMinutes` (default 20, reset on server restart).
- Settings are in the `realm` section: `throneBoss`, `respawnMinutes`, `wakeDistance`.
- The dimension is `furygolem:fury_realm` (datapack JSON under `data/furygolem`). Its sky is a fixed red dusk; change `fixed_time` in `dimension_type/fury_realm.json` to taste.

**2. Standalone Fury Golem (no other mods)**

The iron-golem based mob described below. It uses vanilla mechanics to imitate the Godhood moves (including flight dives), but it is **not** the real Godhood NPC.
Spawn it with the Fury Golem Spawn Egg (Standalone) or `/summon furygolem:fury_golem`.



## The standalone fight

1024 HP (vanilla attribute cap), 30 armor, 20 toughness, full knockback immunity, immune to every harmful potion effect, fire, fall, drowning and lightning. A single hit can never deal more than `maxDamagePerHit` (default 60) so one-shot weapons do not trivialise him. He regenerates and rewinds time.

| Phase | HP | New |
|---|---|---|
| 1 | 100–66% | Omega Beams, Telekinetic Slam, Omega Stomp, Fury Leap |
| 2 | 66–33% | Sunfall/Moonfall, Storm, Time Stop, Reality Warp, Parademon horde |
| 3 | below 33% | Blitz dashes, Time Rewind, faster, hits for 85 |

Hand of God mapping: heat vision → Omega Beams · telekinesis → Slam · Sun/Moon → Sunfall/Moonfall · time → Time Stop / Rewind · reality → Reality Warp · super speed → Blitz · lightning → Storm.

### Godhood (Viltrumite) powers, from GodhoodCore

| Power | What he does | Phase |
|---|---|---|
| Fast Take-Off | Blasts off the ground (smashing blocks overhead), hovers, then | 1 |
| Supersonic dive | ...dives at you at supersonic speed through blocks for 60 damage and a huge crater (**flight**) | 1 |
| Cruise Flight | Three supersonic passes that tear through terrain and launch anything in the way | 2 |
| Sonic Punch | Cone shockwave: breaks blocks, launches you like a meteor, you explode on impact | 1 |
| Thunderclap | Huge cone shockwave that tears the ground and throws you high into the air | 1 |
| Lethal Chop | Rushes in with a blade-hand sweep; you bleed for 4 seconds | 1 |
| Barrage | Rapid-fire punches that ignore hit-delay | 2 |
| Block | Guard that absorbs 70% of frontal damage, then counters with a Lethal Chop | 1 |
| Grab & Carry | Grabs you, flies you into the sky and drives you into the ground | 2 |
| Dash | Blitz now smashes blocks in its path | 3 |

If you fly, jump on a pillar or use an elytra he will take to the air to reach you.

Counterplay: beams track slowly, Sunfall and Storm are telegraphed on the ground, the Stomp ring can be jumped, Time Stop only holds for ~3s.

## Config (`config/furygolem-common.toml`)

`blockDamage`, `realityWarp`, `summonMinions`, `maxDamagePerHit`, `damageMultiplier`, and a `godhood_boss` section (skin, scale, baseDamage, damageReductionPercent (default 0), minDamagePerHit, regenPerSecond, intelligence, maxFlightSpeed, throttle). Block damage also requires the `mobGriefing` gamerule.

## Drops

Fury Core, 2–4 nether stars, 4–9 netherite ingots, 2–5 enchanted golden apples, 4–12 diamond blocks, a totem of undying, 12000 XP.
