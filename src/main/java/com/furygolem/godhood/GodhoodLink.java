package com.furygolem.godhood;

import com.furygolem.FuryGolemConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Talks to GodhoodCore's real Godhood NPC (ViltrumiteFakePlayer) through reflection, so nothing from
 * that mod is copied or compiled in, and Fury Golem still loads when GodhoodCore is not installed.
 */
public final class GodhoodLink {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final String CORE_MOD_ID = "viltrumitecore";
    public static final String BOSS_TAG = "furygolem_godhood_boss";
    public static final String MINION_TAG = "furygolem_minion";
    public static final String ELITE_TAG = "furygolem_elite";

    private static final String NPC_CLASS = "dev.baranhan.viltrumitecore.entity.ViltrumiteFakePlayer";
    private static final String STATS_CLASS = "dev.baranhan.viltrumitecore.util.ViltrumiteStatHolder";
    private static final String COSMETICS_CLASS = "dev.baranhan.viltrumitecore.util.ViltrumiteCosmeticsPlayer";

    private static Method getTargetMethod;

    private GodhoodLink() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(CORE_MOD_ID);
    }

    public static boolean isBoss(net.minecraft.world.entity.Entity e) {
        return e instanceof ServerPlayer && e.getPersistentData().getBoolean(BOSS_TAG);
    }

    /** Everything needed to build one Godhood NPC. */
    public static final class Spec {
        public String name = "NPC";
        public String skin = "skin_viltrumite_1";
        public String targetMode = "PLAYER_AGGRESSIVE";
        public float scale = 1.0F;
        public int intelligence = 5;
        public float baseDamage = 10.0F;
        public float damageReduction = 0.0F;
        public float flySpeed = 12.0F;
        public float throttle = 0.02F;
        public double health = 20.0D;
        public double knockbackResistance = 0.0D;
        /** Persistent-data flags set on the NPC (for example BOSS_TAG). */
        public final java.util.List<String> tags = new java.util.ArrayList<>();
        public ItemStack head = ItemStack.EMPTY;
        public ItemStack chest = ItemStack.EMPTY;
        public ItemStack legs = ItemStack.EMPTY;
        public ItemStack feet = ItemStack.EMPTY;
        public ItemStack mainHand = ItemStack.EMPTY;
    }

    private static Spec bossSpec() {
        Spec s = new Spec();
        s.name = "Fury Golem";
        s.skin = FuryGolemConfig.GODHOOD_SKIN.get();
        s.scale = (float) FuryGolemConfig.GODHOOD_SCALE.get().doubleValue();
        s.intelligence = FuryGolemConfig.GODHOOD_INTELLIGENCE.get();
        s.baseDamage = (float) FuryGolemConfig.GODHOOD_BASE_DAMAGE.get().doubleValue();
        s.damageReduction = (float) FuryGolemConfig.GODHOOD_DAMAGE_REDUCTION.get().doubleValue();
        s.flySpeed = (float) FuryGolemConfig.GODHOOD_FLY_SPEED.get().doubleValue();
        s.throttle = (float) FuryGolemConfig.GODHOOD_THROTTLE.get().doubleValue();
        s.health = 1024.0D;
        s.knockbackResistance = 1.0D;
        s.tags.add(BOSS_TAG);
        if (FuryGolemConfig.GODWAND_HOLD.get()) {
            // he carries the God Wand (godwand:god_wand) from the moment he spawns; empty hands if that mod is missing
            net.minecraft.world.item.Item wand = net.minecraftforge.registries.ForgeRegistries.ITEMS
                    .getValue(new net.minecraft.resources.ResourceLocation("godwand", "god_wand"));
            if (wand != null && wand != net.minecraft.world.item.Items.AIR) {
                s.mainHand = new ItemStack(wand);
            }
        }
        return s;
    }

    /** Spawns the Fury Golem as a GodhoodCore NPC and registers it with the boss director. */
    public static boolean spawn(ServerLevel level, Vec3 pos, float yaw) {
        return spawnBoss(level, pos, yaw, null, null);
    }

    /**
     * Spawns the Fury Golem boss. With a seat the boss starts enthroned: it sits on the throne, asleep, and
     * rises at {@code rise} when a player comes near.
     */
    public static boolean spawnBoss(ServerLevel level, Vec3 pos, float yaw, Vec3 seat, Vec3 rise) {
        Spec spec = bossSpec();
        if (seat != null) {
            spec.targetMode = "NEUTRAL";
        }
        ServerPlayer npc = create(level, pos, yaw, spec);
        if (npc == null) {
            return false;
        }
        GodhoodBossEvents.register(level, npc, seat, rise);
        return true;
    }

    /** Builds a GodhoodCore NPC from a spec, equips it, and adds it to the world. Returns null on failure. */
    public static ServerPlayer create(ServerLevel level, Vec3 pos, float yaw, Spec spec) {
        if (!isLoaded()) {
            return null;
        }
        try {
            MinecraftServer server = level.getServer();
            Class<?> npcClass = Class.forName(NPC_CLASS);
            Class<?> modeClass = Class.forName(NPC_CLASS + "$TargetMode");
            Object mode = Enum.valueOf(modeClass.asSubclass(Enum.class), spec.targetMode);

            Constructor<?> ctor = npcClass.getConstructor(
                    MinecraftServer.class, ServerLevel.class, String.class,
                    float.class, int.class, modeClass,
                    float.class, float.class, float.class, float.class, float.class, float.class);

            Object created = ctor.newInstance(
                    server, level, spec.name,
                    spec.scale, spec.intelligence, mode,
                    spec.baseDamage, 0.0F, spec.damageReduction, 1.0F,
                    spec.flySpeed, spec.throttle);

            ServerPlayer npc = (ServerPlayer) created;
            npc.setPos(pos.x, pos.y, pos.z);
            npc.setYRot(yaw);
            npc.yHeadRot = yaw;

            applyCosmetics(npc, spec.skin);

            npc.getAttribute(Attributes.MAX_HEALTH).setBaseValue(spec.health);
            npc.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
            npc.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(0.0D);
            npc.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(spec.knockbackResistance);
            npc.setHealth((float) spec.health);
            for (String tag : spec.tags) {
                npc.getPersistentData().putBoolean(tag, true);
            }
            equip(npc, EquipmentSlot.HEAD, spec.head);
            equip(npc, EquipmentSlot.CHEST, spec.chest);
            equip(npc, EquipmentSlot.LEGS, spec.legs);
            equip(npc, EquipmentSlot.FEET, spec.feet);
            equip(npc, EquipmentSlot.MAINHAND, spec.mainHand);

            server.getPlayerList().broadcastAll(
                    new ClientboundPlayerInfoUpdatePacket(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER, npc));
            level.addFreshEntity(npc);
            return npc;
        } catch (ReflectiveOperationException | ClassCastException | LinkageError ex) {
            LOGGER.error("Could not create the GodhoodCore NPC '{}'. Is GodhoodCore 1.10.x installed?", spec.name, ex);
            return null;
        }
    }

    private static void equip(ServerPlayer npc, EquipmentSlot slot, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            ItemStack copy = stack.copy();
            copy.getOrCreateTag().putBoolean("Unbreakable", true);
            npc.setItemSlot(slot, copy);
        }
    }

    private static void applyCosmetics(ServerPlayer npc, String skin) throws ReflectiveOperationException {
        Class<?> cosmetics = Class.forName(COSMETICS_CLASS);
        if (cosmetics.isInstance(npc)) {
            cosmetics.getMethod("setViltrumiteSkin", String.class).invoke(npc, skin);
            cosmetics.getMethod("setViltrumiteCape", String.class).invoke(npc, "");
            cosmetics.getMethod("setViltrumiteModel", String.class).invoke(npc, "default");
        }
    }

    /** True for any GodhoodCore NPC (boss, elite or other mods' NPCs). */
    public static boolean isNpc(net.minecraft.world.entity.Entity e) {
        try {
            return Class.forName(NPC_CLASS).isInstance(e);
        } catch (ReflectiveOperationException | LinkageError ex) {
            return false;
        }
    }

    /** Switches how aggressive the NPC is (NEUTRAL, PLAYER_AGGRESSIVE, HOSTILE_AGGRESSIVE, AGGRESSIVE). */
    public static void setTargetMode(ServerPlayer npc, String mode) {
        try {
            Class<?> npcClass = Class.forName(NPC_CLASS);
            if (!npcClass.isInstance(npc)) {
                return;
            }
            Class<?> modeClass = Class.forName(NPC_CLASS + "$TargetMode");
            npcClass.getMethod("setTargetMode", modeClass).invoke(npc, Enum.valueOf(modeClass.asSubclass(Enum.class), mode));
        } catch (ReflectiveOperationException | LinkageError ex) {
            LOGGER.warn("Could not change Godhood NPC target mode", ex);
        }
    }

    /** Raises or lowers the NPC's punch damage as the fight escalates. */
    public static void setBaseDamage(ServerPlayer npc, float value) {
        try {
            Class<?> stats = Class.forName(STATS_CLASS);
            if (stats.isInstance(npc)) {
                stats.getMethod("setBaseDamage", float.class).invoke(npc, value);
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            LOGGER.warn("Could not update Godhood base damage", ex);
        }
    }

    /** The target the Godhood AI is currently fighting, or null. */
    public static LivingEntity getTarget(ServerPlayer npc) {
        try {
            if (getTargetMethod == null) {
                getTargetMethod = Class.forName(NPC_CLASS).getMethod("getTarget");
            }
            if (getTargetMethod.getDeclaringClass().isInstance(npc)) {
                return (LivingEntity) getTargetMethod.invoke(npc);
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            LOGGER.warn("Could not read Godhood NPC target", ex);
        }
        return null;
    }
}
