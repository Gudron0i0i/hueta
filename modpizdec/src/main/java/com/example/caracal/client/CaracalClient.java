package com.example.caracal.client;

import com.example.caracal.CaracalMod;
import com.example.caracal.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

public class CaracalClient implements ClientModInitializer {
    public static final ModelLayerLocation CARACAL_LAYER =
        new ModelLayerLocation(new ResourceLocation(CaracalMod.MOD_ID, "caracal"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(CARACAL_LAYER, CaracalModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.CARACAL, CaracalRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(CaracalMod.IMPACT_PACKET_ID, (client, handler, buf, responseSender) -> {
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            client.execute(() -> ImpactEffectRenderer.trigger(x, y, z));
        });

        ClientTickEvents.END_CLIENT_TICK.register(ImpactEffectRenderer::tick);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ImpactEffectRenderer::renderWorld);
        HudRenderCallback.EVENT.register(ImpactEffectRenderer::renderHud);
    }
}
