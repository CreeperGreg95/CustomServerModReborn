package com.creepergreg.mmcustomservermod.init;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class SoundInit {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "minecraftmodde");

    public static final RegistryObject<SoundEvent> NATIONAL_ANTHEM = SOUNDS.register("nationalanthemofeurope",
            () -> new SoundEvent(new ResourceLocation("minecraftmodde", "nationalanthemofeurope")));

    public static final RegistryObject<SoundEvent> FORGIVEME = SOUNDS.register("forgivemespokilulu",
            () -> new SoundEvent(new ResourceLocation("minecraftmodde", "forgivemespokilulu")));
}