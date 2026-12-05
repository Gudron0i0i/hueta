package com.example.caracal.registry;

import com.example.caracal.CaracalMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CaracalMod.MOD_ID);

    public static final RegistryObject<SoundEvent> OY = SOUNDS.register("oy",
        () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(CaracalMod.MOD_ID, "oy")));
}
