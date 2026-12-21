package com.furygolem.godhood;

import com.furygolem.FuryGolemConfig;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Brain of one armed Godhood NPC. GodhoodCore's AI keeps doing the Godhood melee and flight; this class
 * only adds the weapon: it watches the fight and, when a weapon ability makes tactical sense, fires it
 * through Elemental Arms (see ElementalArmsLink).
 */
final class EliteState {

    /** When an ability makes sense. Distances are in blocks from the target. */
    private record Profile(double min, double max, int weight, boolean defensive) {
    }

    private static final Profile DEFAULT = new Profile(0.0D, 25.0D, 1, false);
    private static final Map<String, Profile> PROFILES = new HashMap<>();

    static {
        // Trident
        p("smite", 4, 32, 4, false);
        p("chain", 3, 26, 3, false);
        p("storm", 6, 40, 2, false);
        p("dash", 9, 30, 3, false);
        p("aura", 0, 8, 2, true);
        p("clap", 0, 8, 4, false);
        p("overcharge", 0, 12, 2, false);
        // Golden axe
        p("fireball", 5, 40, 5, false);
        p("cone", 0, 12, 4, false);
        p("pillar", 2, 26, 3, false);
        p("absorb", 0, 10, 2, true);
        p("wave", 0, 18, 3, false);
        p("cloak", 0, 30, 1, true);
        p("tornado", 3, 26, 3, false);
        // Iron sword
        p("blast", 4, 32, 4, false);
        p("leap", 9, 32, 3, false);
        p("shockwave", 0, 9, 4, false);
        p("mark", 4, 28, 2, false);
        p("cluster", 5, 32, 3, false);
        p("slam", 0, 12, 3, false);
    }

    private static void p(String id, double min, double max, int weight, boolean defensive) {
        PROFILES.put(id, new Profile(min, max, weight, defensive));
    }

    /** Never used: it rewrites the world's weather. */
    private static boolean skipped(String id) {
        return id.equals("weather");
    }

    private final ResourceKey<Level> dimension;
    private final UUID id;
    private final EliteType type;
    private final Random rng = new Random();
    private final Map<String, Integer> readyAt = new HashMap<>();
    private final List<ElementalArmsLink.ModeInfo> modes = new ArrayList<>();
    private boolean modesLoaded;
    private int age;
    private int nextCast = 60;

    EliteState(ResourceKey<Level> dimension, UUID id, EliteType type) {
        this.dimension = dimension;
        this.id = id;
        this.type = type;
    }

    ResourceKey<Level> dimension() {
        return dimension;
    }

    UUID id() {
        return id;
    }

    EliteType type() {
        return type;
    }

    void tick(ServerLevel sl, ServerPlayer npc) {
        age++;
        // keep the weapon in hand even if the Godhood AI shuffled the hotbar
        if (age % 20 == 0 && npc.getMainHandItem().isEmpty()) {
            npc.setItemSlot(EquipmentSlot.MAINHAND, type.weaponStack());
        }
        if (!FuryGolemConfig.ELITE_WEAPON_ABILITIES.get() || age < nextCast || !ElementalArmsLink.isLoaded()) {
            return;
        }
        LivingEntity target = GodhoodLink.getTarget(npc);
        if (target == null || !target.isAlive() || target.isSpectator()) {
            return;
        }
        double dist = npc.distanceTo(target);
        if (dist > 45.0D || !npc.hasLineOfSight(target)) {
            return;
        }
        if (!modesLoaded) {
            modes.addAll(ElementalArmsLink.modesOf(type.weaponType));
            modesLoaded = true;
        }
        ElementalArmsLink.ModeInfo choice = choose(npc, dist);
        if (choice == null) {
            nextCast = age + 15;
            return;
        }
        npc.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        String key = choice.alt + ":" + choice.id;
        boolean fired = ElementalArmsLink.cast(npc, type.weaponType, choice);
        if (fired) {
            readyAt.put(key, age + choice.cooldown);
            double seconds = FuryGolemConfig.ELITE_CAST_SECONDS.get();
            nextCast = age + (int) (seconds * 20.0D) + rng.nextInt((int) (seconds * 20.0D) + 1);
        } else {
            // refused (no valid target in the line of aim, or its own cooldown): try something else soon
            readyAt.put(key, age + 60);
            nextCast = age + 20;
        }
    }

    private ElementalArmsLink.ModeInfo choose(ServerPlayer npc, double dist) {
        boolean hurt = npc.getHealth() < npc.getMaxHealth() * 0.6F;
        List<ElementalArmsLink.ModeInfo> bag = new ArrayList<>();
        for (ElementalArmsLink.ModeInfo m : modes) {
            if (skipped(m.id) || readyAt.getOrDefault(m.alt + ":" + m.id, 0) > age) {
                continue;
            }
            Profile pr = PROFILES.getOrDefault(m.id, DEFAULT);
            if (dist < pr.min() || dist > pr.max()) {
                continue;
            }
            int weight = pr.weight();
            if (pr.defensive()) {
                if (!hurt) {
                    continue;
                }
                weight *= 3;
            }
            for (int i = 0; i < weight; i++) {
                bag.add(m);
            }
        }
        return bag.isEmpty() ? null : bag.get(rng.nextInt(bag.size()));
    }
}
