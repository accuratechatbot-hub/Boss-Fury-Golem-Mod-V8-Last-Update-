package com.furygolem.godhood;

import com.furygolem.FuryGolemConfig;
import com.furygolem.FuryGolemMod;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Fury Realm: a dark dimension (see data/furygolem/dimension) of lava and blackstone with a fortified
 * island and a throne hall. The Godhood Fury Golem sits on the throne and rises when someone comes close.
 * The hall is built in code the first time the dimension is entered.
 */
public final class FuryRealm {
    public static final ResourceKey<Level> KEY =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(FuryGolemMod.MOD_ID, "fury_realm"));

    private static final String RET_DIM = "furygolem_ret_dim";
    private static final String THRONE_TAG = "furygolem_throne";

    /** Top block of the island floor. Players stand at FLOOR + 1. */
    private static final int FLOOR = 60;
    private static final int RADIUS = 40;
    private static final BlockPos SEAT_BLOCK = new BlockPos(0, 64, -21);
    /** Where the invisible seat (armor stand) sits. The golem rides it, so he is seated on the throne. */
    static final Vec3 SEAT = new Vec3(0.5D, 64.85D, -20.5D);
    /** Where he stands up. */
    static final Vec3 RISE = new Vec3(0.5D, FLOOR + 1.0D, -8.5D);
    private static final Vec3 ARRIVE = new Vec3(0.5D, FLOOR + 1.0D, 31.5D);

    private static long lastDeath = -1L;

    private FuryRealm() {
    }

    // ------------------------------------------------------------------ travel

    public static void toggle(ServerPlayer player) {
        if (player.level().dimension().equals(KEY)) {
            leave(player);
        } else {
            enter(player);
        }
    }

    public static void enter(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        ServerLevel realm = server == null ? null : server.getLevel(KEY);
        if (realm == null) {
            player.sendSystemMessage(Component.translatable("message.furygolem.realm_missing"));
            return;
        }
        if (!player.level().dimension().equals(KEY)) {
            CompoundTag data = player.getPersistentData();
            data.putString(RET_DIM, player.level().dimension().location().toString());
            data.putDouble(RET_DIM + "_x", player.getX());
            data.putDouble(RET_DIM + "_y", player.getY());
            data.putDouble(RET_DIM + "_z", player.getZ());
        }
        ensureHall(realm);
        player.teleportTo(realm, ARRIVE.x, ARRIVE.y, ARRIVE.z, 180.0F, 0.0F);
        player.sendSystemMessage(Component.translatable("message.furygolem.realm_enter"));
        ensureBoss(realm);
    }

    public static void leave(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        ServerLevel dest = null;
        Vec3 pos = null;
        CompoundTag data = player.getPersistentData();
        if (data.contains(RET_DIM)) {
            ResourceLocation id = ResourceLocation.tryParse(data.getString(RET_DIM));
            if (id != null) {
                dest = server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
            }
            pos = new Vec3(data.getDouble(RET_DIM + "_x"), data.getDouble(RET_DIM + "_y"), data.getDouble(RET_DIM + "_z"));
        }
        if (dest == null || dest.dimension().equals(KEY)) {
            dest = server.overworld();
            BlockPos spawn = dest.getSharedSpawnPos();
            pos = new Vec3(spawn.getX() + 0.5D, dest.getHeight(Heightmap.Types.MOTION_BLOCKING, spawn.getX(), spawn.getZ()), spawn.getZ() + 0.5D);
        }
        player.teleportTo(dest, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
        player.sendSystemMessage(Component.translatable("message.furygolem.realm_leave"));
    }

    // ------------------------------------------------------------------ upkeep

    /** Called every few seconds: when nobody is in the realm any more, the golem is removed. */
    static void tidy(MinecraftServer server) {
        ServerLevel realm = server.getLevel(KEY);
        if (realm == null) {
            return;
        }
        boolean anyone = false;
        for (ServerPlayer p : realm.players()) {
            if (!GodhoodLink.isNpc(p)) {
                anyone = true;
                break;
            }
        }
        if (!anyone) {
            GodhoodBossEvents.clearDimension(server, KEY);
        }
    }

    static void noteBossDeath(long gameTime) {
        lastDeath = gameTime;
    }

    private static void ensureBoss(ServerLevel realm) {
        if (!FuryGolemConfig.REALM_BOSS.get() || !GodhoodLink.isLoaded()) {
            return;
        }
        MinecraftServer server = realm.getServer();
        if (GodhoodBossEvents.hasLivingBoss(server, KEY)) {
            return;
        }
        long now = realm.getGameTime();
        long wait = (long) (FuryGolemConfig.REALM_RESPAWN_MINUTES.get() * 1200.0D);
        if (lastDeath >= 0 && now - lastDeath < wait) {
            for (ServerPlayer p : realm.players()) {
                p.sendSystemMessage(Component.translatable("message.furygolem.realm_rests"));
            }
            return;
        }
        for (ArmorStand stale : realm.getEntities(EntityType.ARMOR_STAND, new AABB(-6, 56, -30, 6, 80, -10),
                s -> s.getTags().contains(THRONE_TAG))) {
            stale.discard();
        }
        GodhoodLink.spawnBoss(realm, SEAT, 0.0F, SEAT, RISE);
    }

    /** The invisible armor stand the sleeping golem rides. */
    static ArmorStand makeSeat(ServerLevel level) {
        ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level);
        stand.setPos(SEAT.x, SEAT.y, SEAT.z);
        CompoundTag tag = new CompoundTag();
        stand.saveWithoutId(tag);
        tag.putBoolean("Marker", true);
        tag.putBoolean("Invisible", true);
        tag.putBoolean("NoGravity", true);
        stand.load(tag);
        stand.setInvulnerable(true);
        stand.addTag(THRONE_TAG);
        level.addFreshEntity(stand);
        return stand;
    }

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("realm")
                .executes(ctx -> {
                    enter(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("leave").executes(ctx -> {
                    leave(ctx.getSource().getPlayerOrException());
                    return 1;
                }));
    }

    // ------------------------------------------------------------------ the hall

    private static void ensureHall(ServerLevel level) {
        if (level.getBlockState(SEAT_BLOCK).is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS)) {
            return;
        }
        build(level);
    }

    private static void set(ServerLevel l, int x, int y, int z, BlockState state) {
        l.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private static void set(ServerLevel l, int x, int y, int z, Block block) {
        set(l, x, y, z, block.defaultBlockState());
    }

    private static BlockState stairs(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static int hash(int x, int z) {
        return Math.floorMod((x * 73856093) ^ (z * 19349663), 100);
    }

    private static void box(ServerLevel l, int x0, int x1, int y0, int y1, int z0, int z1, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    set(l, x, y, z, block);
                }
            }
        }
    }

    private static void build(ServerLevel l) {
        // island: a disc of blackstone over the lava sea, with a floor pattern and a walled rim
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > RADIUS) {
                    continue;
                }
                for (int y = FLOOR - 4; y < FLOOR; y++) {
                    set(l, x, y, z, Blocks.BLACKSTONE);
                }
                set(l, x, FLOOR, z, floorBlock(x, z, r));
                if (r > RADIUS - 2.5D) {
                    set(l, x, FLOOR + 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                    set(l, x, FLOOR + 2, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                    if (((x + z) & 1) == 0) {
                        set(l, x, FLOOR + 3, z, Blocks.BLACKSTONE);
                    }
                }
            }
        }

        // pillars with braziers along the hall
        for (int side : new int[]{-1, 1}) {
            for (int z : new int[]{-4, 8, 20, 32}) {
                pillar(l, side * 10, z);
            }
        }

        // back wall with glowing slits
        box(l, -24, 24, FLOOR + 1, FLOOR + 24, -27, -26, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int x : new int[]{-18, -10, 10, 18}) {
            box(l, x, x, FLOOR + 4, FLOOR + 22, -27, -26, Blocks.MAGMA_BLOCK);
        }

        // three-tier dais
        box(l, -10, 10, FLOOR + 1, FLOOR + 1, -24, -13, Blocks.POLISHED_BLACKSTONE_BRICKS);
        box(l, -7, 7, FLOOR + 2, FLOOR + 2, -24, -16, Blocks.POLISHED_BLACKSTONE_BRICKS);
        box(l, -4, 4, FLOOR + 3, FLOOR + 3, -24, -19, Blocks.POLISHED_BLACKSTONE_BRICKS);
        stairRow(l, -10, 10, FLOOR + 1, -12);
        stairRow(l, -7, 7, FLOOR + 2, -15);
        stairRow(l, -4, 4, FLOOR + 3, -18);

        throne(l);
    }

    private static Block floorBlock(int x, int z, double r) {
        if (Math.abs(x) <= 1 && z >= -12) {
            return Blocks.RED_NETHER_BRICKS;
        }
        if (r >= 24 && r < 25) {
            return Blocks.SHROOMLIGHT;
        }
        if (r >= 14 && r < 15) {
            return Blocks.CRYING_OBSIDIAN;
        }
        int h = hash(x, z);
        if (h < 10) {
            return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS;
        }
        if (h < 15) {
            return Blocks.BLACKSTONE;
        }
        return Blocks.POLISHED_BLACKSTONE_BRICKS;
    }

    private static void pillar(ServerLevel l, int x, int z) {
        for (int y = FLOOR + 1; y <= FLOOR + 10; y++) {
            set(l, x, y, z, y % 3 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        set(l, x, FLOOR + 11, z, Blocks.NETHERRACK);
        set(l, x, FLOOR + 12, z, Blocks.FIRE);
    }

    private static void stairRow(ServerLevel l, int x0, int x1, int y, int z) {
        for (int x = x0; x <= x1; x++) {
            Block b = Math.abs(x) <= 1 ? Blocks.RED_NETHER_BRICK_STAIRS : Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS;
            set(l, x, y, z, stairs(b, Direction.NORTH));
        }
    }

    private static void throne(ServerLevel l) {
        int top = FLOOR + 4; // y of the seat
        // back of the throne: two thick, crying obsidian edges, a glowing halo behind the head
        for (int z = -23; z <= -22; z++) {
            box(l, -3, 3, top, top + 9, z, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
            box(l, -3, -3, top, top + 9, z, z, Blocks.CRYING_OBSIDIAN);
            box(l, 3, 3, top, top + 9, z, z, Blocks.CRYING_OBSIDIAN);
        }
        box(l, -1, 1, top + 3, top + 5, -22, -22, Blocks.SHROOMLIGHT);
        // crown
        box(l, -3, 3, top + 10, top + 11, -23, -22, Blocks.POLISHED_BLACKSTONE_BRICKS);
        box(l, -2, 2, top + 12, top + 13, -23, -22, Blocks.CRYING_OBSIDIAN);
        box(l, 0, 0, top + 14, top + 16, -23, -22, Blocks.CRYING_OBSIDIAN);
        set(l, 0, top + 17, -22, Blocks.GILDED_BLACKSTONE);
        // armrests
        for (int side : new int[]{-1, 1}) {
            set(l, side, top, -21, Blocks.POLISHED_BLACKSTONE_BRICKS);
            set(l, side, top + 1, -21, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
        }
        // the seat, placed last: it is also the marker that tells the builder the hall exists
        set(l, SEAT_BLOCK.getX(), SEAT_BLOCK.getY(), SEAT_BLOCK.getZ(), stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH));
    }
}
