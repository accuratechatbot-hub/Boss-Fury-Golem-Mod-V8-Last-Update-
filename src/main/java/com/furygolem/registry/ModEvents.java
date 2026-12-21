package com.furygolem.registry;

import com.furygolem.FuryGolemMod;
import com.furygolem.entity.FuryGolem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FuryGolemMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEvents {
    private ModEvents() {
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.FURY_GOLEM.get(), FuryGolem.createAttributes().build());
    }

    @SubscribeEvent
    public static void onTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.FURY_GOLEM_SPAWN_EGG);
            event.accept(ModItems.GODHOOD_SPAWNER);
            event.accept(ModItems.THUNDER_ZOMBIE_SPAWNER);
            event.accept(ModItems.IRON_WAR_SKELETON_SPAWNER);
            event.accept(ModItems.HELLFIRE_PIGMAN_SPAWNER);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.FURY_REALM_KEY);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.FURY_CORE);
        }
    }
}
