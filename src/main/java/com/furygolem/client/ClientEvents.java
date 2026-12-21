package com.furygolem.client;

import com.furygolem.FuryGolemMod;
import com.furygolem.registry.ModEntities;
import com.furygolem.godhood.EliteType;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Map;

@Mod.EventBusSubscriber(modid = FuryGolemMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    /**
     * GodhoodCore picks an NPC's skin by name from its own SKINS map (normally filled from files in
     * .minecraft/viltrumitetextures/skins). We add our shipped skins to that map, so nothing has to be copied by hand.
     */
    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            try {
                Class<?> loader = Class.forName("dev.baranhan.viltrumitecore.client.CosmeticLoader");
                Map<String, ResourceLocation> skins = (Map<String, ResourceLocation>) loader.getField("SKINS").get(null);
                for (EliteType type : EliteType.values()) {
                    skins.put(type.skinKey(), new ResourceLocation(FuryGolemMod.MOD_ID, "textures/entity/npc/" + type.id + ".png"));
                }
                skins.put("furygolem_fury_golem", new ResourceLocation(FuryGolemMod.MOD_ID, "textures/entity/npc/fury_golem.png"));
            } catch (ReflectiveOperationException | LinkageError | ClassCastException ex) {
                // GodhoodCore is not installed on this client: the NPCs do not exist either
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FURY_GOLEM.get(), FuryGolemRenderer::new);
    }
}
