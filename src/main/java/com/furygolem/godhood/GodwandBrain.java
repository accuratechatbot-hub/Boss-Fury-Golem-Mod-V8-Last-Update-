package com.furygolem.godhood;

import com.furygolem.FuryGolemConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Decides which God Wand skill the Godhood Fury Golem uses, and when. It reads the situation (distance,
 * whether the target is flying, how many players are near, boss phase, own health) and keeps a separate
 * cooldown for every skill variant so it never spams the same move.
 */
final class GodwandBrain {

    /** One concrete way to fire a skill. */
    static final class Pick {
        final String id;
        final String skill;
        final int charge;
        final int sub;
        /** Ticks the boss director stays busy at least. It then waits while a channelled cast is still running. */
        final int minHold;
        final int cooldown;

        Pick(String skill, int charge, int sub, int minHold, int cooldown) {
            this.id = skill + ":" + charge + ":" + sub;
            this.skill = skill;
            this.charge = charge;
            this.sub = sub;
            this.minHold = minHold;
            this.cooldown = cooldown;
        }
    }

    // Purple modes in God Wand's CastOptions.
    private static final int P_SHOT = 0;
    private static final int P_RED = 1;
    private static final int P_NUKE = 2;
    private static final int P_SMALL = 3;
    private static final int P_BLUE = 4;
    // Block Dominion modes.
    private static final int D_VOLLEY = 0;
    private static final int D_SINGLE = 1;

    private final Map<String, Integer> readyAt = new HashMap<>();

    void used(Pick p, int age) {
        double scale = FuryGolemConfig.GODWAND_COOLDOWN_SCALE.get();
        readyAt.put(p.id, age + (int) (p.cooldown * scale));
    }

    /** A cast that God Wand refused: back off for a few seconds so the boss does not keep retrying it. */
    void failed(Pick p, int age) {
        readyAt.put(p.id, age + 200);
    }

    /** Returns a skill to fire now, or null if nothing sensible is ready. */
    Pick pick(ServerLevel sl, ServerPlayer npc, LivingEntity t, int phase, int age, Random rng) {
        double dist = npc.distanceTo(t);
        if (dist > 70.0D) {
            return null;
        }
        int nearPlayers = 0;
        for (ServerPlayer p : sl.players()) {
            if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(npc) < 40.0D * 40.0D) {
                nearPlayers++;
            }
        }
        boolean flying = !t.onGround() && !t.isInWater()
                && (t.isFallFlying() || (t instanceof Player pl && pl.getAbilities().flying) || t.getDeltaMovement().y > 0.2D);
        boolean desperate = npc.getHealth() < npc.getMaxHealth() * 0.2F;
        boolean close = dist < 10.0D;
        boolean far = dist > 18.0D;

        List<Pick> bag = new ArrayList<>();

        // Phase 1 and up: the everyday toolkit.
        add(bag, age, new Pick("STONE_CANNON", Math.min(phase, 3), 0, 25, 100), far ? 4 : 2);
        add(bag, age, new Pick("EARTH_DRILL", Math.min(phase, 2), 0, 45, 180), !close && !flying ? 3 : 0);
        add(bag, age, new Pick("BLOCK_DOMINION", 1, D_VOLLEY, 70, 260), dist < 32.0D ? 3 : 0);
        add(bag, age, new Pick("BLOCK_DOMINION", 1, D_SINGLE, 30, 120), close ? 3 : 0);
        add(bag, age, new Pick("PURPLE", 1, P_SMALL, 50, 200), 2);
        add(bag, age, new Pick("PURPLE", 1, P_BLUE, 60, 320), flying || far ? 3 : 1);
        add(bag, age, new Pick("SINGULARITY", 1, 0, 45, 260), dist < 32.0D ? 2 : 0);

        if (phase >= 2) {
            add(bag, age, new Pick("PURPLE", 1, P_SHOT, 55, 230), 2);
            add(bag, age, new Pick("PURPLE", 1, P_RED, 60, 300), !close ? 3 : 0);
            add(bag, age, new Pick("SINGULARITY", nearPlayers >= 2 ? 3 : 2, 0, 50, 380), dist < 34.0D ? 2 : 0);
            add(bag, age, new Pick("ATOMIC", 1, 0, 80, 700), !close ? 3 : 1);
            add(bag, age, new Pick("SWORD_RAIN", 1, 0, 100, 620), 3);
            add(bag, age, new Pick("SILENT_GATE", 1, 0, 100, 720), 2);
        }

        if (phase >= 3) {
            add(bag, age, new Pick("FUGA", 1, 0, 100, 900), dist > 8.0D ? 3 : 0);
            add(bag, age, new Pick("PURPLE", 1, P_NUKE, 100, 1500), !close ? 1 : 0);
            // Supernova is the finisher: used rarely, but gladly when cornered or when the whole party is bunched up.
            add(bag, age, new Pick("SUPERNOVA", 1, 0, 120, 2400), desperate || nearPlayers >= 3 ? 6 : 1);
        }

        if (bag.isEmpty()) {
            return null;
        }
        return bag.get(rng.nextInt(bag.size()));
    }

    private void add(List<Pick> bag, int age, Pick p, int weight) {
        if (weight <= 0 || readyAt.getOrDefault(p.id, 0) > age || !GodwandLink.enabled(p.skill)) {
            return;
        }
        for (int i = 0; i < weight; i++) {
            bag.add(p);
        }
    }
}
