package com.example.caracal;

import com.example.caracal.entity.CaracalEntity;
import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModItems;
import com.example.caracal.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.levelgen.Heightmap;

public class CaracalMod implements ModInitializer {
    public static final String MOD_ID = "caracalmod";

    @Override
    public void onInitialize() {
        ModEntities.register();
        ModItems.register();
        ModSounds.register();

        FabricDefaultAttributeRegistry.register(ModEntities.CARACAL, CaracalEntity.createAttributes());

        SpawnPlacements.register(
            ModEntities.CARACAL,
            SpawnPlacements.Type.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Animal::checkAnimalSpawnRules
        );

        BiomeModifications.addSpawn(
            BiomeSelectors.foundInOverworld(),
            MobCategory.CREATURE,
            ModEntities.CARACAL,
            1,
            1,
            1
        );

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries ->
            entries.accept(ModItems.CARACAL_SPAWN_EGG)
        );

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Mob mob && mob instanceof Enemy) {
                boolean alreadyAdded = mob.targetSelector.getAvailableGoals().stream()
                    .anyMatch(wrapped -> wrapped.getGoal() instanceof CaracalTargetGoal);
                if (!alreadyAdded) {
                    mob.targetSelector.addGoal(2, new CaracalTargetGoal(mob));
                }
            }
        });
    }

    private static class CaracalTargetGoal extends NearestAttackableTargetGoal<CaracalEntity> {
        public CaracalTargetGoal(Mob mob) {
            super(mob, CaracalEntity.class, true);
        }
    }
}
