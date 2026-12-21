package com.furygolem.godhood;

import com.furygolem.FuryGolemConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The three armed Godhood NPCs. Each is a real GodhoodCore NPC (flight, punches, grab, block...) holding an Elemental Arms weapon. */
public enum EliteType {
    // profile names must be 16 characters or fewer (Minecraft's player-name limit)
    THUNDER_ZOMBIE("thunder_zombie", "Thunder Zombie", "TRIDENT", 1.0D,
            Items.TRIDENT, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS),
    IRON_WAR_SKELETON("iron_war_skeleton", "IronWarSkeleton", "IRON_SWORD", 0.85D,
            Items.IRON_SWORD, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS),
    HELLFIRE_PIGMAN("hellfire_pigman", "HellFire Pigman", "GOLDEN_AXE", 1.2D,
            Items.GOLDEN_AXE, Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS);

    public final String id;
    public final String profileName;
    /** Elemental Arms WeaponType constant name. */
    public final String weaponType;
    public final double healthScale;
    private final Item weapon;
    private final Item helmet;
    private final Item chest;
    private final Item legs;
    private final Item boots;

    EliteType(String id, String profileName, String weaponType, double healthScale,
              Item weapon, Item helmet, Item chest, Item legs, Item boots) {
        this.id = id;
        this.profileName = profileName;
        this.weaponType = weaponType;
        this.healthScale = healthScale;
        this.weapon = weapon;
        this.helmet = helmet;
        this.chest = chest;
        this.legs = legs;
        this.boots = boots;
    }

    public String skinKey() {
        return "furygolem_" + id;
    }

    public String displayName() {
        return switch (this) {
            case THUNDER_ZOMBIE -> "Thunder Zombie";
            case IRON_WAR_SKELETON -> "Iron War Skeleton";
            case HELLFIRE_PIGMAN -> "HellFire Pigman";
        };
    }

    java.util.List<ItemStack> gear() {
        return java.util.List.of(new ItemStack(weapon), new ItemStack(helmet), new ItemStack(chest),
                new ItemStack(legs), new ItemStack(boots));
    }

    ItemStack weaponStack() {
        return new ItemStack(weapon);
    }

    public static EliteType byId(String id) {
        for (EliteType t : values()) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }

    GodhoodLink.Spec spec() {
        GodhoodLink.Spec s = new GodhoodLink.Spec();
        s.name = profileName;
        String custom = switch (this) {
            case THUNDER_ZOMBIE -> FuryGolemConfig.SKIN_THUNDER_ZOMBIE.get();
            case IRON_WAR_SKELETON -> FuryGolemConfig.SKIN_IRON_WAR_SKELETON.get();
            case HELLFIRE_PIGMAN -> FuryGolemConfig.SKIN_HELLFIRE_PIGMAN.get();
        };
        s.skin = custom == null || custom.isBlank() ? skinKey() : custom.trim().toLowerCase(java.util.Locale.ROOT);
        s.targetMode = FuryGolemConfig.ELITE_AGGRESSION.get();
        s.scale = (float) FuryGolemConfig.ELITE_SCALE.get().doubleValue();
        s.intelligence = FuryGolemConfig.ELITE_INTELLIGENCE.get();
        s.baseDamage = (float) FuryGolemConfig.ELITE_BASE_DAMAGE.get().doubleValue();
        s.damageReduction = (float) FuryGolemConfig.ELITE_REDUCTION.get().doubleValue();
        s.flySpeed = (float) FuryGolemConfig.ELITE_FLY_SPEED.get().doubleValue();
        s.health = FuryGolemConfig.ELITE_HEALTH.get() * healthScale;
        s.knockbackResistance = 0.5D;
        s.tags.add(GodhoodLink.ELITE_TAG);
        s.head = new ItemStack(helmet);
        s.chest = new ItemStack(chest);
        s.legs = new ItemStack(legs);
        s.feet = new ItemStack(boots);
        s.mainHand = weaponStack();
        return s;
    }

    /** Spawns this NPC fully armed and registers its brain. */
    public boolean spawn(ServerLevel level, Vec3 pos, float yaw) {
        return spawn(level, pos, yaw, null) != null;
    }

    /**
     * Spawns this NPC holding {@code weapon} instead of the default one (used by the relic rituals, where the
     * summoner's own weapon becomes the NPC's). Returns the NPC, or null on failure.
     */
    public ServerPlayer spawn(ServerLevel level, Vec3 pos, float yaw, ItemStack weapon) {
        GodhoodLink.Spec spec = spec();
        if (weapon != null && !weapon.isEmpty()) {
            spec.mainHand = weapon;
        }
        ServerPlayer npc = GodhoodLink.create(level, pos, yaw, spec);
        if (npc == null) {
            return null;
        }
        if (this == HELLFIRE_PIGMAN) {
            // born in lava: fire and lava cannot hurt him
            npc.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
        }
        npc.getPersistentData().putString("furygolem_elite_type", id);
        GodhoodBossEvents.registerElite(level, npc, this);
        return npc;
    }
}
