package com.example.caracal;

import com.example.caracal.entity.CaracalEntity;
import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModSounds;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CaracalMod.MOD_ID)
public class CaracalMod {
    public static final String MOD_ID = "caracalmod";

    public CaracalMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        ModSounds.SOUNDS.register(bus);
        bus.addListener(this::createAttributes);
        bus.addListener(this::registerSpawnPlacements);
    }

    private void createAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CARACAL.get(), CaracalEntity.createAttributes().build());
    }

    private void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(
            ModEntities.CARACAL.get(),
            SpawnPlacements.Type.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Animal::checkAnimalSpawnRules,
            SpawnPlacementRegisterEvent.Operation.REPLACE
        );
    }
}
