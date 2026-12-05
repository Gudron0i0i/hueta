package com.example.caracal.registry;

import com.example.caracal.CaracalMod;
import com.example.caracal.entity.CaracalEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CaracalMod.MOD_ID);

    public static final RegistryObject<EntityType<CaracalEntity>> CARACAL =
        ENTITIES.register("caracal", () -> EntityType.Builder
            .of(CaracalEntity::new, MobCategory.CREATURE)
            .sized(0.9F, 1.25F)
            .clientTrackingRange(10)
            .build("caracal"));
}
