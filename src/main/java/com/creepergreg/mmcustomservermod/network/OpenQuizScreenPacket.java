package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.client.gui.QuizScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class OpenQuizScreenPacket {
    private final int questionId;
    private final String question;
    private final String[] options;
    private final int reward;

    public OpenQuizScreenPacket(int questionId, String question, String[] options, int reward) {
        this.questionId = questionId;
        this.question = question;
        this.options = options;
        this.reward = reward;
    }

    public static void encode(OpenQuizScreenPacket msg, PacketBuffer buffer) {
        buffer.writeInt(msg.questionId);
        buffer.writeUtf(msg.question);
        buffer.writeInt(msg.options.length);
        for (String opt : msg.options) {
            buffer.writeUtf(opt);
        }
        buffer.writeInt(msg.reward);
    }

    public static OpenQuizScreenPacket decode(PacketBuffer buffer) {
        int id = buffer.readInt();
        String q = buffer.readUtf(32767);
        int len = buffer.readInt();
        String[] opts = new String[len];
        for (int i = 0; i < len; i++) {
            opts[i] = buffer.readUtf(32767);
        }
        int rew = buffer.readInt();
        return new OpenQuizScreenPacket(id, q, opts, rew);
    }

    public static void handle(OpenQuizScreenPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // Côté Client : ouverture de l'écran
            Minecraft.getInstance().setScreen(new QuizScreen(
                    new StringTextComponent("Défi Quotidien"),
                    msg.questionId,
                    msg.question,
                    msg.options,
                    msg.reward
            ));
        });
        ctx.get().setPacketHandled(true);
    }
}