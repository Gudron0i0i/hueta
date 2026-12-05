package com.example.caracal;

import com.example.caracal.entity.CaracalEntity;
import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModSounds;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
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
        MinecraftForge.EVENT_BUS.addListener(this::addRareSpawn);
    }

    private void createAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CARACAL.get(), CaracalEntity.createAttributes().build());
    }

    // Add a tiny spawn weight to every biome, including modded biomes.
    private void addRareSpawn(BiomeLoadingEvent event) {
        event.getSpawns().addSpawn(MobCategory.CREATURE,
            new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(
                ModEntities.CARACAL.get(), 1, 1, 1));
    }
}
