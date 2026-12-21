package com.furygolem.godhood;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Optional bridge to the Elemental Arms mod (modid {@code elementalarms}, 1.2.x). Its weapons are plain
 * vanilla items (trident, iron sword, golden axe, stone sword) whose abilities depend only on the item the
 * player holds and the mode stored in the stack's NBT. So an NPC that holds the weapon can fire a mode with
 * {@code AbilityManager.tryUse(player, stack, type)}, exactly like a player pressing the use key.
 * Reflection only: nothing from Elemental Arms is copied or linked at compile time.
 */
public final class ElementalArmsLink {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String BASE = "com.example.elementalarms.ability.";
    private static final String ALT_KEY = "ElementalArmsAlt";

    private static boolean resolved;
    private static boolean broken;
    private static Class<? extends Enum> typeClass;
    private static Class<?> modeClass;
    private static Method tryUse;
    private static Method setMode;
    private static Method modes;
    private static Method altModes;
    private static Method modeId;
    private static Method modeCooldown;

    private ElementalArmsLink() {
    }

    /** One ability of one weapon. */
    public static final class ModeInfo {
        public final String id;
        public final int index;
        public final boolean alt;
        public final int cooldown;

        ModeInfo(String id, int index, boolean alt, int cooldown) {
            this.id = id;
            this.index = index;
            this.alt = alt;
            this.cooldown = cooldown;
        }
    }

    @SuppressWarnings("unchecked")
    private static synchronized boolean resolve() {
        if (broken) {
            return false;
        }
        if (resolved) {
            return true;
        }
        try {
            typeClass = (Class<? extends Enum>) Class.forName(BASE + "WeaponType").asSubclass(Enum.class);
            modeClass = Class.forName(BASE + "WeaponType$Mode");
            Class<?> manager = Class.forName(BASE + "AbilityManager");
            tryUse = manager.getMethod("tryUse", ServerPlayer.class, ItemStack.class, typeClass);
            setMode = manager.getMethod("setMode", ItemStack.class, int.class);
            modes = typeClass.getMethod("modes");
            altModes = typeClass.getMethod("altModes");
            modeId = modeClass.getMethod("id");
            modeCooldown = modeClass.getMethod("cooldown");
            resolved = true;
            LOGGER.info("Elemental Arms found: armed Godhood NPCs can use weapon abilities.");
            return true;
        } catch (ReflectiveOperationException | LinkageError ex) {
            broken = true;
            LOGGER.info("Elemental Arms API not available, weapon abilities stay off ({}).", ex.toString());
            return false;
        }
    }

    public static boolean isLoaded() {
        return resolve();
    }

    /** Every ability of a weapon (TRIDENT, GOLDEN_AXE, IRON_SWORD, STONE_SWORD), normal modes first, then alt modes. */
    public static List<ModeInfo> modesOf(String weaponType) {
        List<ModeInfo> out = new ArrayList<>();
        if (!resolve()) {
            return out;
        }
        try {
            Enum<?> type = Enum.valueOf(typeClass, weaponType);
            collect(out, (List<?>) modes.invoke(type), false);
            collect(out, (List<?>) altModes.invoke(type), true);
        } catch (ReflectiveOperationException | IllegalArgumentException | LinkageError ex) {
            LOGGER.warn("Could not read Elemental Arms modes for {}", weaponType, ex);
        }
        return out;
    }

    private static void collect(List<ModeInfo> out, List<?> list, boolean alt) throws ReflectiveOperationException {
        for (int i = 0; i < list.size(); i++) {
            Object mode = list.get(i);
            out.add(new ModeInfo((String) modeId.invoke(mode), i, alt, (Integer) modeCooldown.invoke(mode)));
        }
    }

    /**
     * Fires one ability from the weapon in the NPC's main hand.
     *
     * @return true if Elemental Arms actually started the ability (it writes a cooldown into the NPC's data when it does)
     */
    public static boolean cast(ServerPlayer npc, String weaponType, ModeInfo mode) {
        if (!resolve()) {
            return false;
        }
        ItemStack stack = npc.getMainHandItem();
        if (stack.isEmpty()) {
            return false;
        }
        try {
            Enum<?> type = Enum.valueOf(typeClass, weaponType);
            stack.getOrCreateTag().putBoolean(ALT_KEY, mode.alt);
            setMode.invoke(null, stack, mode.index);
            String before = npc.getPersistentData().toString();
            tryUse.invoke(null, npc, stack, type);
            return !before.equals(npc.getPersistentData().toString());
        } catch (ReflectiveOperationException | IllegalArgumentException | LinkageError ex) {
            broken = true;
            LOGGER.warn("Elemental Arms cast failed, turning the link off.", ex);
            return false;
        }
    }
}
