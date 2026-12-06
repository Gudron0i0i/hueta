package com.example.caracal.registry;

import com.example.caracal.CaracalMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class ModSounds {
    private static final ResourceLocation OY_ID = new ResourceLocation(CaracalMod.MOD_ID, "oy");
    private static final ResourceLocation TIMESTOP_ID = new ResourceLocation(CaracalMod.MOD_ID, "timestop");

    public static final SoundEvent OY = Registry.register(
        BuiltInRegistries.SOUND_EVENT,
        OY_ID,
        SoundEvent.createVariableRangeEvent(OY_ID)
    );

    public static final SoundEvent TIMESTOP = Registry.register(
        BuiltInRegistries.SOUND_EVENT,
        TIMESTOP_ID,
        SoundEvent.createVariableRangeEvent(TIMESTOP_ID)
    );

    public static void register() {
    }
}
