package com.creepergreg.mmcustomservermod.client.network;

import com.creepergreg.mmcustomservermod.client.gui.QuizScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class QuizPacketClientHandler {
    private QuizPacketClientHandler() {}

    public static void open(int questionId, String question, String[] options, int reward) {
        Minecraft.getInstance().setScreen(new QuizScreen(
                new StringTextComponent("Défi Quotidien"), questionId, question, options, reward));
    }
}
