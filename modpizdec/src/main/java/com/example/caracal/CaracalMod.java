package com.example.caracal;

import com.example.caracal.entity.CaracalEntity;
import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModItems;
import com.example.caracal.registry.ModSounds;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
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
        ModItems.ITEMS.register(bus);
        ModSounds.SOUNDS.register(bus);
        bus.addListener(this::createAttributes);
        bus.addListener(this::registerSpawnPlacements);
        bus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.addListener(this::onEntityJoinLevel);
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

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.CARACAL_SPAWN_EGG);
        }
    }

    private void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof Mob mob && mob instanceof Enemy) {
            boolean alreadyAdded = mob.targetSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof CaracalTargetGoal);
            if (!alreadyAdded) {
                mob.targetSelector.addGoal(2, new CaracalTargetGoal(mob));
            }
        }
    }

    private static class CaracalTargetGoal extends NearestAttackableTargetGoal<CaracalEntity> {
        public CaracalTargetGoal(Mob mob) {
            super(mob, CaracalEntity.class, true);
        }
    }
}
