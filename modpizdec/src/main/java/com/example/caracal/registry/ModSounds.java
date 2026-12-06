package com.example.caracal.registry;

import com.example.caracal.CaracalMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class ModSounds {
    private static final ResourceLocation OY_ID = new ResourceLocation(CaracalMod.MOD_ID, "oy");
    private static final ResourceLocation TIMESTOP_ID = new ResourceLocation(CaracalMod.MOD_ID, "timestop");
    private static final ResourceLocation IMPACT_ID = new ResourceLocation(CaracalMod.MOD_ID, "impact");
    private static final ResourceLocation WOW_ID = new ResourceLocation(CaracalMod.MOD_ID, "wow");
    private static final ResourceLocation AWP_ID = new ResourceLocation(CaracalMod.MOD_ID, "awp");
    private static final ResourceLocation BLYAT_ID = new ResourceLocation(CaracalMod.MOD_ID, "blyat");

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

    public static final SoundEvent IMPACT = Registry.register(
        BuiltInRegistries.SOUND_EVENT,
        IMPACT_ID,
        SoundEvent.createVariableRangeEvent(IMPACT_ID)
    );

    public static final SoundEvent WOW = Registry.register(
        BuiltInRegistries.SOUND_EVENT,
        WOW_ID,
        SoundEvent.createVariableRangeEvent(WOW_ID)
    );

    public static final SoundEvent AWP = Registry.register(
        BuiltInRegistries.SOUND_EVENT,
        AWP_ID,
        SoundEvent.createVariableRangeEvent(AWP_ID)
    );

    public static final SoundEvent BLYAT = Registry.register(
        BuiltInRegistries.SOUND_EVENT,
        BLYAT_ID,
        SoundEvent.createVariableRangeEvent(BLYAT_ID)
    );

    public static void register() {
    }
}
