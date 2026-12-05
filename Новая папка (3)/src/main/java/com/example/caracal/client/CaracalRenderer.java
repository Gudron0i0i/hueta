package com.example.caracal.client;

import com.example.caracal.CaracalMod;
import com.example.caracal.entity.CaracalEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class CaracalRenderer extends MobRenderer<CaracalEntity, CaracalModel> {
    private static final ResourceLocation TEXTURE =
        new ResourceLocation(CaracalMod.MOD_ID, "textures/entity/caracal.png");

    public CaracalRenderer(EntityRendererProvider.Context context) {
        super(context, new CaracalModel(context.bakeLayer(CaracalClient.CARACAL_LAYER)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(CaracalEntity entity) {
        return TEXTURE;
    }
}
