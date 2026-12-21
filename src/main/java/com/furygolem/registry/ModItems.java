package com.furygolem.registry;

import com.furygolem.FuryGolemMod;
import com.furygolem.godhood.EliteType;
import com.furygolem.godhood.FuryRealm;
import com.furygolem.godhood.GodhoodLink;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, FuryGolemMod.MOD_ID);

    public static final RegistryObject<Item> FURY_GOLEM_SPAWN_EGG = ITEMS.register("fury_golem_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.FURY_GOLEM, 0x1A0505, 0xFF2A00, new Item.Properties()));

    public static final RegistryObject<Item> FURY_CORE = ITEMS.register("fury_core",
            () -> new FuryCoreItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> GODHOOD_SPAWNER = ITEMS.register("fury_golem_godhood_spawner",
            () -> new GodhoodSpawnerItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> THUNDER_ZOMBIE_SPAWNER = ITEMS.register("thunder_zombie_spawner",
            () -> new EliteSpawnerItem(EliteType.THUNDER_ZOMBIE, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> IRON_WAR_SKELETON_SPAWNER = ITEMS.register("iron_war_skeleton_spawner",
            () -> new EliteSpawnerItem(EliteType.IRON_WAR_SKELETON, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> HELLFIRE_PIGMAN_SPAWNER = ITEMS.register("hellfire_pigman_spawner",
            () -> new EliteSpawnerItem(EliteType.HELLFIRE_PIGMAN, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> FURY_REALM_KEY = ITEMS.register("fury_realm_key",
            () -> new RealmKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** Spawns one of the armed Godhood NPCs (needs GodhoodCore, weapon abilities need Elemental Arms). */
    public static class EliteSpawnerItem extends Item {
        private final EliteType type;

        public EliteSpawnerItem(EliteType type, Properties properties) {
            super(properties);
            this.type = type;
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            if (context.getLevel().isClientSide() || !(context.getLevel() instanceof ServerLevel level)) {
                return InteractionResult.SUCCESS;
            }
            Player player = context.getPlayer();
            if (!GodhoodLink.isLoaded()) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.furygolem.need_godhood").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            boolean ok = type.spawn(level, Vec3.atBottomCenterOf(pos), player != null ? player.getYRot() + 180.0F : 0.0F);
            if (ok && player != null && !player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
            return ok ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item." + FuryGolemMod.MOD_ID + "." + type.id + "_spawner.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Opens a Boom Tube to the Fury Realm and back. */
    public static class RealmKeyItem extends Item {
        public RealmKeyItem(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                FuryRealm.toggle(sp);
                player.getCooldowns().addCooldown(this, 60);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.furygolem.fury_realm_key.desc").withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** Spawns the real Godhood Fury Golem (needs GodhoodCore). */
    public static class GodhoodSpawnerItem extends Item {
        public GodhoodSpawnerItem(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            if (context.getLevel().isClientSide() || !(context.getLevel() instanceof ServerLevel level)) {
                return InteractionResult.SUCCESS;
            }
            Player player = context.getPlayer();
            if (!GodhoodLink.isLoaded()) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.furygolem.need_godhood").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            boolean ok = GodhoodLink.spawn(level, Vec3.atBottomCenterOf(pos), player != null ? player.getYRot() + 180.0F : 0.0F);
            if (ok && player != null && !player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
            return ok ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.furygolem.fury_golem_godhood_spawner.desc").withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** Trophy dropped by the Fury Golem. */
    public static class FuryCoreItem extends Item {
        public FuryCoreItem(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.furygolem.fury_core.desc").withStyle(ChatFormatting.DARK_RED));
        }
    }

    private ModItems() {
    }
}
