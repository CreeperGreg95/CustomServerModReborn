package com.creepergreg.mmcustomservermod.network;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";

    // Le canal utilisé pour envoyer les paquets
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("mmcustomservermod", "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;
    private static int nextId() {
        return packetId++;
    }

    public static void registerPackets() {
        // Paquet 1 : Serveur -> Client (Ouvrir l'écran du quiz)
        CHANNEL.messageBuilder(OpenQuizScreenPacket.class, nextId())
                .encoder(OpenQuizScreenPacket::encode)
                .decoder(OpenQuizScreenPacket::decode)
                .consumer(OpenQuizScreenPacket::handle)
                .add();

        // Paquet 2 : Client -> Serveur (Envoyer la réponse)
        CHANNEL.messageBuilder(SubmitQuizAnswerPacket.class, nextId())
                .encoder(SubmitQuizAnswerPacket::encode)
                .decoder(SubmitQuizAnswerPacket::decode)
                .consumer(SubmitQuizAnswerPacket::handle)
                .add();
    }
}