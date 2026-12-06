package com.example.caracal;

import com.example.caracal.entity.CaracalEntity;
import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModItems;
import com.example.caracal.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;

public class CaracalMod implements ModInitializer {
    public static final String MOD_ID = "caracalmod";
    public static final ResourceLocation IMPACT_PACKET_ID = new ResourceLocation(MOD_ID, "impact_effect");

    @Override
    public void onInitialize() {
        ModEntities.register();
        ModItems.register();
        ModSounds.register();

        FabricDefaultAttributeRegistry.register(ModEntities.CARACAL, CaracalEntity.createAttributes());

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries ->
            entries.accept(ModItems.CARACAL_SPAWN_EGG)
        );
    }
}
