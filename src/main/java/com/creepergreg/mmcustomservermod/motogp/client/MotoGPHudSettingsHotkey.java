package com.creepergreg.mmcustomservermod.motogp.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

/** Open the settings screen only after the chat input has closed. */
@Mod.EventBusSubscriber(modid = "minecraftmodde", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MotoGPHudSettingsHotkey {
    private static boolean openNextTick;
    private MotoGPHudSettingsHotkey() { }

    @SubscribeEvent
    public static void onKey(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getKey() != GLFW.GLFW_KEY_F8 || event.getAction() != GLFW.GLFW_PRESS) return;
        if (mc.player == null || mc.screen != null) return;
        openNextTick = true;
    }

    @SubscribeEvent
    public static void onChat(ClientChatEvent event) {
        if (!"/motogphud".equalsIgnoreCase(event.getMessage().trim())) return;
        event.setCanceled(true);
        openNextTick = true;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !openNextTick) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            openNextTick = false;
            return;
        }
        // GUI du chat encore ouvert : attendre la fin de l'envoi sans perdre la requete.
        if (mc.screen instanceof net.minecraft.client.gui.screen.ChatScreen) return;
        openNextTick = false;
        mc.setScreen(new MotoGPHudSettingsScreen(null));
    }
}
