package com.furygolem.godhood;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Optional bridge to the God Wand mod (modid {@code godwand}, 1.8.x). It uses God Wand's own public
 * {@code net.godwand.api.GodWandApi#castAsEntity}, which exists so non-player casters can fire the wand's
 * skills. Everything is reflection: nothing from God Wand is copied or linked at compile time, and if the
 * mod is missing or an API call changes, the link switches itself off instead of crashing.
 */
public final class GodwandLink {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String API = "net.godwand.api.GodWandApi";
    private static final String SKILL = "net.godwand.api.GodWandSkill";
    private static final String OPTIONS = "net.godwand.api.CastOptions";

    private static boolean resolved;
    private static boolean broken;
    private static Class<? extends Enum> skillClass;
    private static Constructor<?> optionsCtor;
    private static Method castMethod;
    private static Method enabledMethod;
    private static Method castingMethod;
    private static Method cancelMethod;

    private GodwandLink() {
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
            Class<?> api = Class.forName(API);
            skillClass = (Class<? extends Enum>) Class.forName(SKILL).asSubclass(Enum.class);
            Class<?> options = Class.forName(OPTIONS);
            optionsCtor = options.getConstructor(int.class, boolean.class, boolean.class, int.class);
            castMethod = api.getMethod("castAsEntity", LivingEntity.class, skillClass, LivingEntity.class, options);
            enabledMethod = api.getMethod("isSkillEnabled", skillClass);
            castingMethod = api.getMethod("isEntityCasting", LivingEntity.class);
            cancelMethod = api.getMethod("cancelEntityCast", LivingEntity.class);
            resolved = true;
            LOGGER.info("God Wand found: the Godhood Fury Golem can use its skills.");
            return true;
        } catch (ReflectiveOperationException | LinkageError ex) {
            broken = true;
            LOGGER.info("God Wand API not available, wand skills stay off ({}).", ex.toString());
            return false;
        }
    }

    public static boolean isLoaded() {
        return resolve();
    }

    private static Enum<?> skill(String name) {
        return Enum.valueOf(skillClass, name);
    }

    /** True if the skill exists and has not been disabled in God Wand's own config. */
    public static boolean enabled(String skillName) {
        if (!resolve()) {
            return false;
        }
        try {
            return (Boolean) enabledMethod.invoke(null, skill(skillName));
        } catch (ReflectiveOperationException | IllegalArgumentException | LinkageError ex) {
            return false;
        }
    }

    /**
     * Fires a God Wand skill from {@code caster} at {@code target}.
     *
     * @param charge    charge or power level (God Wand clamps it to 1..4)
     * @param terrain   whether the skill may damage terrain
     * @param skipWait  skip the wind-up phase of skills that have one
     * @param subAction Purple mode (0 shot, 1 red, 2 nuke, 3 small, 4 blue) or Block Dominion mode (0 volley, 1 single)
     * @return true if God Wand accepted the cast
     */
    public static boolean cast(LivingEntity caster, String skillName, LivingEntity target,
                               int charge, boolean terrain, boolean skipWait, int subAction) {
        if (!resolve()) {
            return false;
        }
        try {
            Object opts = optionsCtor.newInstance(charge, terrain, skipWait, subAction);
            return (Boolean) castMethod.invoke(null, caster, skill(skillName), target, opts);
        } catch (ReflectiveOperationException | IllegalArgumentException | LinkageError ex) {
            broken = true;
            LOGGER.warn("God Wand cast failed, turning the link off.", ex);
            return false;
        }
    }

    /** True while one of God Wand's channelled entity casts (Atomic, Fuga, Gate, Sword Rain, Purple) is running. */
    public static boolean isCasting(LivingEntity caster) {
        if (!resolve()) {
            return false;
        }
        try {
            return (Boolean) castingMethod.invoke(null, caster);
        } catch (ReflectiveOperationException | IllegalArgumentException | LinkageError ex) {
            return false;
        }
    }

    public static void cancel(LivingEntity caster) {
        if (caster == null || !resolve()) {
            return;
        }
        try {
            cancelMethod.invoke(null, caster);
        } catch (ReflectiveOperationException | IllegalArgumentException | LinkageError ex) {
            // nothing to cancel
        }
    }
}
