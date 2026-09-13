package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.logic.QuizManager;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class SubmitQuizAnswerPacket {
    private final int choice;
    private final float duration;

    public SubmitQuizAnswerPacket(int choice, float duration) {
        this.choice = choice;
        this.duration = duration;
    }

    public static void encode(SubmitQuizAnswerPacket msg, PacketBuffer buffer) {
        buffer.writeInt(msg.choice);
        buffer.writeFloat(msg.duration);
    }

    public static SubmitQuizAnswerPacket decode(PacketBuffer buffer) {
        return new SubmitQuizAnswerPacket(buffer.readInt(), buffer.readFloat());
    }

    public static void handle(SubmitQuizAnswerPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player != null) {
                // Traitement côté serveur par le gestionnaire
                QuizManager.submitAnswer(player, msg.choice, msg.duration);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}