package com.furygolem.godhood;

import com.furygolem.FuryGolemConfig;
import com.furygolem.FuryGolemMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Relic summoning rituals. Each armed Godhood NPC is called by its own relic:
 * <ul>
 *   <li>Thunder Zombie: throw a trident into an Elder Guardian. The trident (with its enchantments) becomes his.</li>
 *   <li>HellFire Pigman: drop a golden axe into lava. He bursts out of the lava holding that axe.</li>
 *   <li>Iron War Skeleton: place a command block on top of TNT (or TNT under a command block).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = FuryGolemMod.MOD_ID)
public final class Rituals {

    private static final class Delayed {
        int ticks;
        final Runnable stepEvery;
        final int stepInterval;
        final Runnable finish;

        Delayed(int ticks, int stepInterval, Runnable stepEvery, Runnable finish) {
            this.ticks = ticks;
            this.stepInterval = stepInterval;
            this.stepEvery = stepEvery;
            this.finish = finish;
        }
    }

    private static final class WatchedAxe {
        final ItemEntity item;
        final UUID owner;
        int age;

        WatchedAxe(ItemEntity item, UUID owner) {
            this.item = item;
            this.owner = owner;
        }
    }

    private static final List<Delayed> DELAYED = new ArrayList<>();
    private static final List<WatchedAxe> AXES = new ArrayList<>();

    private Rituals() {
    }

    // ------------------------------------------------------------------ helpers

    private static boolean ready(ServerLevel level, Player owner) {
        if (!FuryGolemConfig.RITUALS.get()) {
            return false;
        }
        if (!GodhoodLink.isLoaded()) {
            if (owner != null) {
                owner.sendSystemMessage(Component.translatable("message.furygolem.need_godhood").withStyle(ChatFormatting.RED));
            }
            return false;
        }
        return true;
    }

    private static float yawToward(Vec3 from, Entity looker) {
        if (looker == null) {
            return 0.0F;
        }
        return (float) (Math.toDegrees(Math.atan2(looker.getZ() - from.z, looker.getX() - from.x))) - 90.0F;
    }

    private static void lightning(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static void tell(ServerLevel level, Vec3 pos, String key, ChatFormatting colour) {
        for (ServerPlayer p : level.players()) {
            if (!GodhoodLink.isNpc(p) && p.distanceToSqr(pos) < 96.0D * 96.0D) {
                p.sendSystemMessage(Component.translatable(key).withStyle(colour, ChatFormatting.BOLD));
            }
        }
    }

    private static void later(int ticks, int interval, Runnable step, Runnable finish) {
        DELAYED.add(new Delayed(ticks, interval, step, finish));
    }

    // ------------------------------------------------------------------ 1. trident into an Elder Guardian

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrownTrident trident) || trident.level().isClientSide()
                || !(trident.level() instanceof ServerLevel level)
                || !(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof ElderGuardian guardian)) {
            return;
        }
        Entity owner = trident.getOwner();
        Player ownerPlayer = owner instanceof Player p ? p : null;
        if (!ready(level, ownerPlayer)) {
            return;
        }
        // the thrown stack, enchantments included, is saved by the trident under "Trident"
        CompoundTag tag = new CompoundTag();
        trident.saveWithoutId(tag);
        ItemStack relic = tag.contains("Trident", 10) ? ItemStack.of(tag.getCompound("Trident")) : new ItemStack(Items.TRIDENT);
        if (relic.isEmpty()) {
            relic = new ItemStack(Items.TRIDENT);
        }

        event.setCanceled(true);
        trident.discard();
        Vec3 pos = guardian.position().add(0.0D, guardian.getBbHeight() * 0.5D, 0.0D);
        guardian.discard(); // the Elder Guardian is the sacrifice
        float yaw = yawToward(pos, owner);
        ItemStack weapon = relic;

        lightning(level, pos);
        level.playSound(null, BlockPos.containing(pos), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8.0F, 0.8F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 120, 1.5, 1.5, 1.5, 0.6);
        later(30, 5, () -> {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 40, 1.0, 1.2, 1.0, 0.4);
            level.playSound(null, BlockPos.containing(pos), SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 4.0F, 1.0F);
        }, () -> {
            lightning(level, pos);
            level.playSound(null, BlockPos.containing(pos), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 8.0F, 0.9F);
            if (EliteType.THUNDER_ZOMBIE.spawn(level, pos, yaw, weapon) != null) {
                tell(level, pos, "message.furygolem.ritual_trident", ChatFormatting.AQUA);
            }
        });
    }

    // ------------------------------------------------------------------ 2. golden axe into lava

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        ItemEntity item = event.getEntity();
        if (item.level().isClientSide() || !item.getItem().is(Items.GOLDEN_AXE) || AXES.size() > 64) {
            return;
        }
        AXES.add(new WatchedAxe(item, event.getPlayer().getUUID()));
    }

    private static void tickAxes() {
        Iterator<WatchedAxe> it = AXES.iterator();
        while (it.hasNext()) {
            WatchedAxe w = it.next();
            w.age++;
            ItemEntity item = w.item;
            if (item.isRemoved() || w.age > 6000 || !(item.level() instanceof ServerLevel level)) {
                it.remove();
                continue;
            }
            if (!item.isInLava()) {
                continue;
            }
            it.remove();
            Player owner = level.getServer().getPlayerList().getPlayer(w.owner);
            if (!ready(level, owner)) {
                continue;
            }
            ItemStack axe = item.getItem().copy();
            axe.setCount(1);
            Vec3 pos = item.position();
            item.discard();
            lavaRitual(level, pos, axe, owner);
        }
    }

    private static void lavaRitual(ServerLevel level, Vec3 pos, ItemStack axe, Player owner) {
        float yaw = yawToward(pos, owner);
        level.playSound(null, BlockPos.containing(pos), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.5F);
        later(45, 3, () -> {
            level.sendParticles(ParticleTypes.LAVA, pos.x, pos.y + 0.6D, pos.z, 18, 0.9, 0.3, 0.9, 0.2);
            level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.4D, pos.z, 12, 0.6, 0.6, 0.6, 0.05);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 1.0D, pos.z, 6, 0.6, 0.8, 0.6, 0.02);
            level.playSound(null, BlockPos.containing(pos), SoundEvents.LAVA_POP, SoundSource.HOSTILE, 2.0F, 0.6F);
        }, () -> {
            ServerPlayer npc = EliteType.HELLFIRE_PIGMAN.spawn(level, pos.add(0.0D, 0.2D, 0.0D), yaw, axe);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 1.0D, pos.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.LAVA, pos.x, pos.y + 1.0D, pos.z, 80, 1.5, 1.0, 1.5, 0.6);
            level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 1.0D, pos.z, 60, 1.2, 1.5, 1.2, 0.3);
            level.playSound(null, BlockPos.containing(pos), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.6F);
            if (npc != null) {
                npc.setDeltaMovement(0.0D, 1.3D, 0.0D); // bursts up out of the lava
                npc.hurtMarked = true;
                tell(level, pos, "message.furygolem.ritual_lava", ChatFormatting.GOLD);
            }
        });
    }

    // ------------------------------------------------------------------ 3. command block on TNT

    private static boolean isCommandBlock(BlockState state) {
        return state.getBlock() instanceof CommandBlock;
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState placed = event.getPlacedBlock();
        BlockPos commandPos;
        BlockPos tntPos;
        if (isCommandBlock(placed) && level.getBlockState(pos.below()).is(Blocks.TNT)) {
            commandPos = pos;
            tntPos = pos.below();
        } else if (placed.is(Blocks.TNT) && isCommandBlock(level.getBlockState(pos.above()))) {
            commandPos = pos.above();
            tntPos = pos;
        } else {
            return;
        }
        Player owner = event.getEntity() instanceof Player p ? p : null;
        if (!ready(level, owner)) {
            return;
        }
        event.setCanceled(true); // the placed block is never left behind
        level.removeBlock(commandPos, false);
        level.removeBlock(tntPos, false);
        Vec3 pos0 = Vec3.atBottomCenterOf(tntPos);
        float yaw = yawToward(pos0, owner);
        level.playSound(null, tntPos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 2.0F, 1.0F);
        later(40, 4, () -> {
            level.sendParticles(ParticleTypes.SMOKE, pos0.x, pos0.y + 1.0D, pos0.z, 10, 0.4, 0.6, 0.4, 0.02);
            level.sendParticles(ParticleTypes.FLAME, pos0.x, pos0.y + 0.5D, pos0.z, 4, 0.3, 0.3, 0.3, 0.02);
        }, () -> {
            // a loud, harmless blast: particles and sound only, no block damage
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos0.x, pos0.y + 1.0D, pos0.z, 1, 0, 0, 0, 0);
            level.playSound(null, tntPos, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.9F);
            lightning(level, pos0);
            if (EliteType.IRON_WAR_SKELETON.spawn(level, pos0, yaw, null) != null) {
                tell(level, pos0, "message.furygolem.ritual_tnt", ChatFormatting.GRAY);
            }
        });
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!AXES.isEmpty()) {
            tickAxes();
        }
        if (DELAYED.isEmpty()) {
            return;
        }
        Iterator<Delayed> it = DELAYED.iterator();
        List<Runnable> done = new ArrayList<>();
        while (it.hasNext()) {
            Delayed d = it.next();
            d.ticks--;
            if (d.ticks % d.stepInterval == 0 && d.ticks > 0) {
                d.stepEvery.run();
            }
            if (d.ticks <= 0) {
                done.add(d.finish);
                it.remove();
            }
        }
        done.forEach(Runnable::run);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        DELAYED.clear();
        AXES.clear();
    }
}
