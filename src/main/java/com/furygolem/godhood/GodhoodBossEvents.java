package com.furygolem.godhood;

import com.furygolem.FuryGolemConfig;
import com.furygolem.FuryGolemMod;
import com.furygolem.registry.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Keeps every living Godhood Fury Golem ticking, protected and rewarded. */
@Mod.EventBusSubscriber(modid = FuryGolemMod.MOD_ID)
public final class GodhoodBossEvents {
    private static final Map<UUID, BossState> BOSSES = new HashMap<>();
    private static final Map<UUID, EliteState> ELITES = new HashMap<>();

    private GodhoodBossEvents() {
    }

    static void register(ServerLevel level, ServerPlayer npc) {
        register(level, npc, null, null);
    }

    static void register(ServerLevel level, ServerPlayer npc, Vec3 seat, Vec3 rise) {
        BOSSES.put(npc.getUUID(), new BossState(level.dimension(), npc.getUUID(), seat, rise));
    }

    static void registerElite(ServerLevel level, ServerPlayer npc, EliteType type) {
        ELITES.put(npc.getUUID(), new EliteState(level.dimension(), npc.getUUID(), type));
    }

    /** True if a Godhood Fury Golem boss is alive in that dimension. */
    static boolean hasLivingBoss(MinecraftServer server, ResourceKey<Level> dimension) {
        for (BossState state : BOSSES.values()) {
            if (state.dimension().equals(dimension)) {
                ServerLevel level = server.getLevel(dimension);
                if (level != null && level.getEntity(state.id()) instanceof ServerPlayer p && p.isAlive()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Removes every boss and armed NPC in one dimension. */
    static void clearDimension(MinecraftServer server, ResourceKey<Level> dimension) {
        ServerLevel level = server.getLevel(dimension);
        if (level == null) {
            return;
        }
        for (BossState state : BOSSES.values().toArray(new BossState[0])) {
            if (state.dimension().equals(dimension) && level.getEntity(state.id()) != null) {
                level.getEntity(state.id()).discard();
            }
        }
        for (EliteState state : ELITES.values().toArray(new EliteState[0])) {
            if (state.dimension().equals(dimension) && level.getEntity(state.id()) != null) {
                level.getEntity(state.id()).discard();
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || (BOSSES.isEmpty() && ELITES.isEmpty())) {
            return;
        }
        if (event.getServer().getTickCount() % 100 == 0) {
            FuryRealm.tidy(event.getServer());
        }
        Iterator<EliteState> eit = ELITES.values().iterator();
        while (eit.hasNext()) {
            EliteState es = eit.next();
            ServerLevel elevel = event.getServer().getLevel(es.dimension());
            ServerPlayer enpc = elevel == null ? null : elevel.getEntity(es.id()) instanceof ServerPlayer ep ? ep : null;
            if (enpc == null || enpc.isRemoved()) {
                eit.remove();
                continue;
            }
            if (!enpc.isDeadOrDying()) {
                es.tick(elevel, enpc);
            }
        }
        Iterator<BossState> it = BOSSES.values().iterator();
        while (it.hasNext()) {
            BossState state = it.next();
            ServerLevel level = event.getServer().getLevel(state.dimension());
            ServerPlayer npc = level == null ? null : level.getEntity(state.id()) instanceof ServerPlayer p ? p : null;
            if (npc == null || npc.isRemoved()) {
                state.dispose();
                it.remove();
                continue;
            }
            if (npc.isDeadOrDying()) {
                continue;
            }
            state.tick(level, npc);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        BossState state = BOSSES.get(event.getEntity().getUUID());
        if (state != null && state.isDormant()) {
            state.requestWake();
        }
        if (state != null && state.isInvulnerable() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        var source = event.getSource();
        if (ELITES.containsKey(event.getEntity().getUUID())) {
            if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL)
                    || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.FLY_INTO_WALL)) {
                event.setCanceled(true);
            }
            return;
        }
        BossState hurtState = BOSSES.get(event.getEntity().getUUID());
        if (hurtState == null) {
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.FLY_INTO_WALL)
                || source.getEntity() == event.getEntity()
                || (source.getEntity() != null && source.getEntity().getPersistentData().getBoolean(GodhoodLink.MINION_TAG))) {
            event.setCanceled(true);
            return;
        }
        float amt = Math.max(event.getAmount(), (float) FuryGolemConfig.GODHOOD_MIN_HIT.get().doubleValue());
        event.setAmount(Math.min(amt, (float) FuryGolemConfig.MAX_DAMAGE_PER_HIT.get().doubleValue()));
        hurtState.noteHit();
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        EliteState elite = ELITES.remove(event.getEntity().getUUID());
        if (elite != null && event.getEntity().level() instanceof ServerLevel elevel) {
            dropElite(elevel, event.getEntity().position(), elite.type());
            return;
        }
        BossState state = BOSSES.remove(event.getEntity().getUUID());
        if (state == null || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        state.dispose();
        if (level.dimension().equals(FuryRealm.KEY)) {
            FuryRealm.noteBossDeath(level.getGameTime());
        }
        Vec3 p = event.getEntity().position();
        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("The Fury Golem has fallen.").withStyle(net.minecraft.ChatFormatting.DARK_RED), false);
        drop(level, p, new ItemStack(ModItems.FURY_CORE.get()));
        drop(level, p, new ItemStack(Items.NETHER_STAR, 2 + level.random.nextInt(3)));
        drop(level, p, new ItemStack(Items.NETHERITE_INGOT, 4 + level.random.nextInt(6)));
        drop(level, p, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2 + level.random.nextInt(4)));
        drop(level, p, new ItemStack(Items.DIAMOND_BLOCK, 4 + level.random.nextInt(9)));
        drop(level, p, new ItemStack(Items.TOTEM_OF_UNDYING));
        ExperienceOrb.award(level, p, 12000);
    }

    private static void dropElite(ServerLevel level, Vec3 p, EliteType type) {
        double chance = FuryGolemConfig.ELITE_GEAR_DROP.get();
        for (ItemStack gear : type.gear()) {
            if (level.random.nextDouble() < chance) {
                drop(level, p, gear);
            }
        }
        switch (type) {
            case THUNDER_ZOMBIE -> {
                drop(level, p, new ItemStack(Items.DIAMOND, 1 + level.random.nextInt(3)));
                drop(level, p, new ItemStack(Items.LIGHTNING_ROD, 1 + level.random.nextInt(2)));
            }
            case IRON_WAR_SKELETON -> {
                drop(level, p, new ItemStack(Items.IRON_INGOT, 2 + level.random.nextInt(4)));
                drop(level, p, new ItemStack(Items.BONE, 2 + level.random.nextInt(4)));
            }
            case HELLFIRE_PIGMAN -> {
                drop(level, p, new ItemStack(Items.GOLD_INGOT, 3 + level.random.nextInt(5)));
                drop(level, p, new ItemStack(Items.BLAZE_POWDER, 1 + level.random.nextInt(3)));
            }
        }
        ExperienceOrb.award(level, p, 120);
    }

    private static void drop(ServerLevel level, Vec3 p, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, p.x, p.y + 1.0D, p.z, stack);
        item.setDeltaMovement((level.random.nextDouble() - 0.5D) * 0.3D, 0.4D, (level.random.nextDouble() - 0.5D) * 0.3D);
        item.setUnlimitedLifetime();
        level.addFreshEntity(item);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BOSSES.values().forEach(BossState::dispose);
        BOSSES.clear();
        ELITES.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("furygolem")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("summon")
                        .executes(ctx -> summon(ctx.getSource(), ctx.getSource().getPosition()))
                        .then(Commands.argument("pos", Vec3Argument.vec3())
                                .executes(ctx -> summon(ctx.getSource(), Vec3Argument.getVec3(ctx, "pos")))))
                .then(eliteCommand())
                .then(FuryRealm.command())
                .then(Commands.literal("killall").executes(ctx -> {
                    int n = 0;
                    for (EliteState es : ELITES.values().toArray(new EliteState[0])) {
                        ServerLevel el = ctx.getSource().getServer().getLevel(es.dimension());
                        if (el != null && el.getEntity(es.id()) != null) {
                            el.getEntity(es.id()).discard();
                            n++;
                        }
                    }
                    for (BossState state : BOSSES.values().toArray(new BossState[0])) {
                        ServerLevel level = ctx.getSource().getServer().getLevel(state.dimension());
                        if (level != null && level.getEntity(state.id()) != null) {
                            level.getEntity(state.id()).discard();
                            n++;
                        }
                    }
                    final int count = n;
                    ctx.getSource().sendSuccess(() -> Component.literal("Removed " + count + " Fury Golem(s)."), true);
                    return count;
                })));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> eliteCommand() {
        var root = Commands.literal("elite");
        for (EliteType type : EliteType.values()) {
            root.then(Commands.literal(type.id)
                    .executes(ctx -> summonElite(ctx.getSource(), type, ctx.getSource().getPosition()))
                    .then(Commands.argument("pos", Vec3Argument.vec3())
                            .executes(ctx -> summonElite(ctx.getSource(), type, Vec3Argument.getVec3(ctx, "pos")))));
        }
        return root;
    }

    private static int summonElite(CommandSourceStack source, EliteType type, Vec3 pos) {
        if (!GodhoodLink.isLoaded()) {
            source.sendFailure(Component.translatable("message.furygolem.need_godhood"));
            return 0;
        }
        if (!type.spawn(source.getLevel(), pos, source.getRotation().y)) {
            source.sendFailure(Component.literal("Could not create the Godhood NPC, check the log."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(type.displayName() + " spawned."), true);
        return 1;
    }

    private static int summon(CommandSourceStack source, Vec3 pos) {
        if (!GodhoodLink.isLoaded()) {
            source.sendFailure(Component.translatable("message.furygolem.need_godhood"));
            return 0;
        }
        boolean ok = GodhoodLink.spawn(source.getLevel(), pos, source.getRotation().y);
        if (!ok) {
            source.sendFailure(Component.literal("Could not create the Godhood NPC, check the log."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("The Fury Golem descends."), true);
        return 1;
    }
}
