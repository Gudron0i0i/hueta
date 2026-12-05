package com.example.caracal.registry;

import com.example.caracal.CaracalMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, CaracalMod.MOD_ID);

    public static final RegistryObject<Item> CARACAL_SPAWN_EGG = ITEMS.register("caracal_spawn_egg",
        () -> new ForgeSpawnEggItem(ModEntities.CARACAL, 0xCC985C, 0x221B19, new Item.Properties()));
}
