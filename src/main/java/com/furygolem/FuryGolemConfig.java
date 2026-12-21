package com.furygolem;

import net.minecraftforge.common.ForgeConfigSpec;

public final class FuryGolemConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue BLOCK_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue REALITY_WARP;
    public static final ForgeConfigSpec.BooleanValue SUMMON_MINIONS;
    public static final ForgeConfigSpec.DoubleValue MAX_DAMAGE_PER_HIT;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;

    // Godhood NPC boss (requires GodhoodCore)
    public static final ForgeConfigSpec.ConfigValue<String> GODHOOD_SKIN;
    public static final ForgeConfigSpec.DoubleValue GODHOOD_SCALE;
    public static final ForgeConfigSpec.DoubleValue GODHOOD_BASE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue GODHOOD_DAMAGE_REDUCTION;
    public static final ForgeConfigSpec.DoubleValue GODHOOD_MIN_HIT;
    public static final ForgeConfigSpec.DoubleValue GODHOOD_REGEN;
    public static final ForgeConfigSpec.IntValue GODHOOD_INTELLIGENCE;
    public static final ForgeConfigSpec.DoubleValue GODHOOD_FLY_SPEED;
    public static final ForgeConfigSpec.DoubleValue GODHOOD_THROTTLE;
    public static final ForgeConfigSpec.BooleanValue HOG_POWERS;
    // Armed Godhood NPCs (Thunder Zombie, Iron War Skeleton, HellFire Pigman)
    public static final ForgeConfigSpec.DoubleValue ELITE_HEALTH;
    public static final ForgeConfigSpec.DoubleValue ELITE_BASE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue ELITE_REDUCTION;
    public static final ForgeConfigSpec.IntValue ELITE_INTELLIGENCE;
    public static final ForgeConfigSpec.DoubleValue ELITE_SCALE;
    public static final ForgeConfigSpec.DoubleValue ELITE_FLY_SPEED;
    public static final ForgeConfigSpec.ConfigValue<String> ELITE_AGGRESSION;
    public static final ForgeConfigSpec.BooleanValue ELITE_WEAPON_ABILITIES;
    public static final ForgeConfigSpec.DoubleValue ELITE_CAST_SECONDS;
    public static final ForgeConfigSpec.DoubleValue ELITE_GEAR_DROP;
    public static final ForgeConfigSpec.ConfigValue<String> SKIN_THUNDER_ZOMBIE;
    public static final ForgeConfigSpec.ConfigValue<String> SKIN_IRON_WAR_SKELETON;
    public static final ForgeConfigSpec.ConfigValue<String> SKIN_HELLFIRE_PIGMAN;
    public static final ForgeConfigSpec.BooleanValue RITUALS;
    public static final ForgeConfigSpec.BooleanValue REALM_BOSS;
    public static final ForgeConfigSpec.DoubleValue REALM_RESPAWN_MINUTES;
    public static final ForgeConfigSpec.DoubleValue REALM_WAKE_DISTANCE;
    public static final ForgeConfigSpec.BooleanValue GODWAND_POWERS;
    public static final ForgeConfigSpec.BooleanValue GODWAND_HOLD;
    public static final ForgeConfigSpec.IntValue GODWAND_CHANCE;
    public static final ForgeConfigSpec.DoubleValue GODWAND_COOLDOWN_SCALE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("fury_golem");
        BLOCK_DAMAGE = b.comment("Allow the Fury Golem's explosions and beams to destroy blocks (still requires the mobGriefing gamerule).")
                .define("blockDamage", true);
        REALITY_WARP = b.comment("Allow Reality Warp to rewrite the terrain into magma, netherrack and blackstone (requires blockDamage and mobGriefing).")
                .define("realityWarp", true);
        SUMMON_MINIONS = b.comment("Allow the Fury Golem to summon its Parademon (Vex) horde.")
                .define("summonMinions", true);
        MAX_DAMAGE_PER_HIT = b.comment("The most raw damage the Fury Golem can take from a single hit. Stops one-shot weapons.")
                .defineInRange("maxDamagePerHit", 60.0D, 1.0D, 100000.0D);
        DAMAGE_MULTIPLIER = b.comment("Multiplier on every ability's damage. 1.0 is default, 0.5 is easier, 2.0 is brutal.")
                .defineInRange("damageMultiplier", 1.0D, 0.0D, 100.0D);
        b.pop();

        b.push("godhood_boss");
        GODHOOD_SKIN = b.comment("GodhoodCore skin name (a png in .minecraft/viltrumitetextures/skins on every client, without .png). 'furygolem_fury_golem' ships inside this mod (use 'skin_viltrumite_1' for GodhoodCore's own).")
                .define("skin", "furygolem_fury_golem");
        GODHOOD_SCALE = b.comment("Body scale of the Godhood Fury Golem.")
                .defineInRange("scale", 2.2D, 0.5D, 6.0D);
        GODHOOD_BASE_DAMAGE = b.comment("GodhoodCore base damage (punches, chop, barrage scale from this). Grows 1.4x / 1.9x in phase 2 / 3.")
                .defineInRange("baseDamage", 60.0D, 1.0D, 10000.0D);
        GODHOOD_DAMAGE_REDUCTION = b.comment("GodhoodCore damage reduction in percent. Lower is easier to kill. (Old 'damageReduction' key defaulted to 90 and made the boss nearly unkillable, so this is a new key.)")
                .defineInRange("damageReductionPercent", 0.0D, 0.0D, 90.0D);
        GODHOOD_MIN_HIT = b.comment("Every hit on the Godhood Fury Golem deals at least this much damage, so weak weapons still make the boss bar move.")
                .defineInRange("minDamagePerHit", 6.0D, 0.0D, 1000.0D);
        GODHOOD_REGEN = b.comment("HP regenerated per second, only while nobody has hit him for 5 seconds. 0 disables.")
                .defineInRange("regenPerSecond", 1.0D, 0.0D, 100.0D);
        GODHOOD_INTELLIGENCE = b.comment("GodhoodCore NPC intelligence. Above 1 unlocks grab combos and smarter fighting.")
                .defineInRange("intelligence", 5, 1, 10);
        GODHOOD_FLY_SPEED = b.comment("Maximum flight speed.")
                .defineInRange("maxFlightSpeed", 12.0D, 1.0D, 100.0D);
        GODHOOD_THROTTLE = b.comment("Flight throttle acceleration.")
                .defineInRange("throttle", 0.02D, 0.001D, 1.0D);
        HOG_POWERS = b.comment("Use the real Hand of God mod's powers (heat vision, telekinesis, matter, void, storm, speed, reality, time) when it is installed.")
                .define("handOfGodPowers", true);
        GODWAND_POWERS = b.comment("Let the Godhood Fury Golem cast God Wand skills (Purple, Fuga, Atomic, Supernova, Sword Rain, Silent Gate, Stone Cannon, Earth Drill, Block Dominion, Singularity) when the God Wand mod is installed.")
                .define("godwandPowers", true);
        GODWAND_HOLD = b.comment("The Godhood Fury Golem spawns holding the God Wand (needs the God Wand mod).")
                .define("holdGodWand", true);
        GODWAND_CHANCE = b.comment("Percent chance that each time he picks his next power, he uses a God Wand skill (when one is ready). 0 never, 60 default, 100 always.")
                .defineInRange("godwandChance", 60, 0, 100);
        GODWAND_COOLDOWN_SCALE = b.comment("Multiplier on the golem's own per-skill wand cooldowns. 0.5 casts twice as often, 2.0 half as often. God Wand's damage and terrain settings are in God Wand's own config.")
                .defineInRange("godwandCooldownScale", 1.0D, 0.1D, 10.0D);
        b.pop();

        b.push("elites");
        ELITE_HEALTH = b.comment("Base max health of the armed Godhood NPCs. Thunder Zombie x1.0, Iron War Skeleton x0.85, HellFire Pigman x1.2.")
                .defineInRange("health", 200.0D, 20.0D, 100000.0D);
        ELITE_BASE_DAMAGE = b.comment("GodhoodCore base damage for their punches, chop and barrage.")
                .defineInRange("baseDamage", 12.0D, 1.0D, 10000.0D);
        ELITE_REDUCTION = b.comment("GodhoodCore damage reduction in percent. Their diamond / iron / golden armor still applies on top.")
                .defineInRange("damageReductionPercent", 0.0D, 0.0D, 90.0D);
        ELITE_INTELLIGENCE = b.comment("GodhoodCore NPC intelligence. Above 1 unlocks grab combos and smarter fighting.")
                .defineInRange("intelligence", 4, 1, 10);
        ELITE_SCALE = b.comment("Body scale. 1.0 is player size.")
                .defineInRange("scale", 1.0D, 0.5D, 4.0D);
        ELITE_FLY_SPEED = b.comment("Maximum flight speed.")
                .defineInRange("maxFlightSpeed", 8.0D, 1.0D, 100.0D);
        ELITE_AGGRESSION = b.comment("Who they attack: NEUTRAL, PLAYER_AGGRESSIVE, HOSTILE_AGGRESSIVE, AGGRESSIVE or AGGRESSIVE_NO_ALLIES.")
                .defineInList("aggression", "PLAYER_AGGRESSIVE",
                        java.util.List.of("NEUTRAL", "PLAYER_AGGRESSIVE", "HOSTILE_AGGRESSIVE", "AGGRESSIVE", "AGGRESSIVE_NO_ALLIES"));
        ELITE_WEAPON_ABILITIES = b.comment("Let them use their Elemental Arms weapon abilities (needs the Elemental Arms mod).")
                .define("weaponAbilities", true);
        ELITE_CAST_SECONDS = b.comment("Roughly how many seconds pass between weapon abilities (a random 1x to 2x of this).")
                .defineInRange("castSeconds", 3.0D, 0.5D, 60.0D);
        SKIN_THUNDER_ZOMBIE = b.comment("Skin name for the Thunder Zombie: the file name (without .png) of a skin in .minecraft/viltrumitetextures/skins on every client. Empty = the skin built into this mod.")
                .define("skinThunderZombie", "");
        SKIN_IRON_WAR_SKELETON = b.comment("Same for the Iron War Skeleton.")
                .define("skinIronWarSkeleton", "");
        SKIN_HELLFIRE_PIGMAN = b.comment("Same for the HellFire Pigman.")
                .define("skinHellfirePigman", "");
        ELITE_GEAR_DROP = b.comment("Chance (0 to 1) for each piece of armor and the weapon to drop when they die.")
                .defineInRange("gearDropChance", 0.15D, 0.0D, 1.0D);
        b.pop();

        b.push("rituals");
        RITUALS = b.comment("Enable the relic summoning rituals: trident into an Elder Guardian (Thunder Zombie), golden axe dropped into lava (HellFire Pigman), command block on top of TNT (Iron War Skeleton).")
                .define("enabled", true);
        b.pop();

        b.push("realm");
        REALM_BOSS = b.comment("Put the Godhood Fury Golem on the throne in the Fury Realm (needs GodhoodCore).")
                .define("throneBoss", true);
        REALM_RESPAWN_MINUTES = b.comment("After he is killed in the realm, minutes before he sits on the throne again for the next visitor. Resets when the server restarts.")
                .defineInRange("respawnMinutes", 20.0D, 0.0D, 1440.0D);
        REALM_WAKE_DISTANCE = b.comment("How close (blocks) a player must come to the throne before the sleeping golem rises.")
                .defineInRange("wakeDistance", 28.0D, 4.0D, 128.0D);
        b.pop();

        SPEC = b.build();
    }

    private FuryGolemConfig() {
    }
}
