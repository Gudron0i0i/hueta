package com.example.caracal.registry;

import com.example.caracal.CaracalMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public class ModItems {
    public static final Item CARACAL_SPAWN_EGG = Registry.register(
        BuiltInRegistries.ITEM,
        new ResourceLocation(CaracalMod.MOD_ID, "caracal_spawn_egg"),
        new SpawnEggItem(ModEntities.CARACAL, 0xCC985C, 0x221B19, new Item.Properties())
    );

    public static void register() {
    }
}
