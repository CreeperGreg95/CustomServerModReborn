package com.creepergreg.mmcustomservermod;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "minecraftmodde", bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModSounds {

    public static SoundEvent MENU_MUSIC;

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        ResourceLocation loc = new ResourceLocation("minecraftmodde", "menu_infinitefusion");
        MENU_MUSIC = new SoundEvent(loc).setRegistryName(loc);
        event.getRegistry().register(MENU_MUSIC);
    }
}