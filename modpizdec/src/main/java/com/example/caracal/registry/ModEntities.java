package com.example.caracal.registry;

import com.example.caracal.CaracalMod;
import com.example.caracal.entity.CaracalEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
    public static final EntityType<CaracalEntity> CARACAL = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        new ResourceLocation(CaracalMod.MOD_ID, "caracal"),
        EntityType.Builder.of(CaracalEntity::new, MobCategory.CREATURE)
            .sized(0.9F, 1.25F)
            .clientTrackingRange(10)
            .build("caracal")
    );

    public static void register() {
    }
}
