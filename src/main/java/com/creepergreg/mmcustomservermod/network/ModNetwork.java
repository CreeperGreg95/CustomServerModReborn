package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.motogp.network.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ModNetwork {
    private static final Logger LOGGER = LogManager.getLogger("CustomServerModNetwork");
    private static boolean packetsRegistered = false;

    private static final String PROTOCOL_VERSION = "1";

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

    public static synchronized void registerPackets() {
        if (packetsRegistered) {
            LOGGER.debug("[CSM] Paquets mmcustomservermod:main deja enregistres ({}).", packetId);
            return;
        }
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

        // Paquet 3 : Serveur -> Client (Déclencher l'overlay MotoGP)
        CHANNEL.messageBuilder(PacketTriggerMotoGP.class, nextId())
                .encoder(PacketTriggerMotoGP::encode)
                .decoder(PacketTriggerMotoGP::decode)
                .consumer(PacketTriggerMotoGP::handle)
                .add();

        CHANNEL.messageBuilder(PacketPlanningAction.class, nextId())
                .encoder(PacketPlanningAction::encode)
                .decoder(PacketPlanningAction::decode)
                .consumer(PacketPlanningAction::handle)
                .add();

        CHANNEL.messageBuilder(PacketOpenMotoGPPlanning.class, nextId())
                .encoder(PacketOpenMotoGPPlanning::encode)
                .decoder(PacketOpenMotoGPPlanning::decode)
                .consumer(PacketOpenMotoGPPlanning::handle)
                .add();

        CHANNEL.messageBuilder(PacketSyncRaceState.class, nextId())
                .encoder(PacketSyncRaceState::encode)
                .decoder(PacketSyncRaceState::decode)
                .consumer(PacketSyncRaceState::handle)
                .add();

        CHANNEL.messageBuilder(PacketOpenMotoGPSettings.class, nextId())
                .encoder(PacketOpenMotoGPSettings::encode)
                .decoder(PacketOpenMotoGPSettings::decode)
                .consumer(PacketOpenMotoGPSettings::handle)
                .add();

        CHANNEL.messageBuilder(PacketApplyMotoGPSettings.class, nextId())
                .encoder(PacketApplyMotoGPSettings::encode)
                .decoder(PacketApplyMotoGPSettings::decode)
                .consumer(PacketApplyMotoGPSettings::handle)
                .add();

        // ── Nouveau paquet : Synchronisation instantanée des secteurs et chrono en direct ──
        CHANNEL.messageBuilder(PacketSectorUpdate.class, nextId())
                .encoder(PacketSectorUpdate::encode)
                .decoder(PacketSectorUpdate::decode)
                .consumer(PacketSectorUpdate::handle)
                .add();

        packetsRegistered = true;
        LOGGER.info("[CSM] Canal mmcustomservermod:main : {} paquets enregistres, PacketSyncRaceState present (ID 5).", packetId);
    }
}