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

    private static final String PROTOCOL_VERSION = "5";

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
        CHANNEL.messageBuilder(OpenQuizScreenPacket.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenQuizScreenPacket::encode)
                .decoder(OpenQuizScreenPacket::decode)
                .consumer(OpenQuizScreenPacket::handle)
                .add();

        CHANNEL.messageBuilder(SubmitQuizAnswerPacket.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(SubmitQuizAnswerPacket::encode)
                .decoder(SubmitQuizAnswerPacket::decode)
                .consumer(SubmitQuizAnswerPacket::handle)
                .add();

        CHANNEL.messageBuilder(PacketTriggerMotoGP.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketTriggerMotoGP::encode)
                .decoder(PacketTriggerMotoGP::decode)
                .consumer(PacketTriggerMotoGP::handle)
                .add();

        CHANNEL.messageBuilder(PacketPlanningAction.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(PacketPlanningAction::encode)
                .decoder(PacketPlanningAction::decode)
                .consumer(PacketPlanningAction::handle)
                .add();

        CHANNEL.messageBuilder(PacketOpenMotoGPPlanning.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketOpenMotoGPPlanning::encode)
                .decoder(PacketOpenMotoGPPlanning::decode)
                .consumer(PacketOpenMotoGPPlanning::handle)
                .add();

        CHANNEL.messageBuilder(PacketSyncRaceState.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncRaceState::encode)
                .decoder(PacketSyncRaceState::decode)
                .consumer(PacketSyncRaceState::handle)
                .add();

        CHANNEL.messageBuilder(PacketOpenMotoGPSettings.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketOpenMotoGPSettings::encode)
                .decoder(PacketOpenMotoGPSettings::decode)
                .consumer(PacketOpenMotoGPSettings::handle)
                .add();

        CHANNEL.messageBuilder(PacketApplyMotoGPSettings.class, nextId())
                .encoder(PacketApplyMotoGPSettings::encode)
                .decoder(PacketApplyMotoGPSettings::decode)
                .consumer(PacketApplyMotoGPSettings::handle)
                .add();

        CHANNEL.messageBuilder(PacketSectorUpdate.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSectorUpdate::encode)
                .decoder(PacketSectorUpdate::decode)
                .consumer(PacketSectorUpdate::handle)
                .add();

        // IDs 9 & 10 : Interface /bank
        CHANNEL.messageBuilder(OpenBankScreenPacket.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenBankScreenPacket::encode)
                .decoder(OpenBankScreenPacket::decode)
                .consumer(OpenBankScreenPacket::handle)
                .add();

        CHANNEL.messageBuilder(BankActionPacket.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(BankActionPacket::encode)
                .decoder(BankActionPacket::decode)
                .consumer(BankActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(PacketPresentationState.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketPresentationState::encode).decoder(PacketPresentationState::decode)
                .consumer(PacketPresentationState::handle).add();
        CHANNEL.messageBuilder(PacketSafetyState.class,nextId(),net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT).encoder(PacketSafetyState::encode).decoder(PacketSafetyState::decode).consumer(PacketSafetyState::handle).add();
        CHANNEL.messageBuilder(PacketSpeedometer.class, nextId(), net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSpeedometer::encode).decoder(PacketSpeedometer::decode)
                .consumer(PacketSpeedometer::handle).add();
        packetsRegistered = true;
        LOGGER.info("[CSM] Canal mmcustomservermod:main : {} paquets enregistres, PacketSyncRaceState present (ID 5).", packetId);
    }
}