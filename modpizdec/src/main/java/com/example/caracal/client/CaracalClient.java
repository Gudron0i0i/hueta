package com.example.caracal.client;

import com.example.caracal.CaracalMod;
import com.example.caracal.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

public class CaracalClient implements ClientModInitializer {
    public static final ModelLayerLocation CARACAL_LAYER =
        new ModelLayerLocation(new ResourceLocation(CaracalMod.MOD_ID, "caracal"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(CARACAL_LAYER, CaracalModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.CARACAL, CaracalRenderer::new);
    }
}
