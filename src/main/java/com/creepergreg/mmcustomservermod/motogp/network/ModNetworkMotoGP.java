package com.creepergreg.mmcustomservermod.motogp.network;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ModNetworkMotoGP {
    private static final String VERSION = "1";
    private static final Logger LOGGER = LogManager.getLogger("MotoGPNetwork");
    private static boolean packetsRegistered = false;
    private static int ID = 0;
    private static int nextID() { return ID++; }

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("minecraftmodde", "motogp"),
            () -> VERSION, VERSION::equals, VERSION::equals
    );

    /** Force la declaration du SimpleChannel sur les deux distributions. */
    public static void initializeChannel() {
        // Acceder au canal declenche son initialisation statique si necessaire.
        if (CHANNEL == null) throw new IllegalStateException("Canal MotoGP non initialise");
        LOGGER.info("[MotoGP] Canal reseau minecraftmodde:motogp initialise (protocole {})", VERSION);
    }

    public static synchronized void register() {
        if (packetsRegistered) return;
        CHANNEL.registerMessage(nextID(), SetMastHeightPacket.class, SetMastHeightPacket::encode, SetMastHeightPacket::decode, SetMastHeightPacket::handle, java.util.Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextID(), PacketTriggerResults.class, PacketTriggerResults::encode, PacketTriggerResults::decode, PacketTriggerResults::handle, java.util.Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextID(), SetFlagStatePacket.class, SetFlagStatePacket::encode, SetFlagStatePacket::decode, SetFlagStatePacket::handle, java.util.Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextID(), SetCircuitIdPacket.class, SetCircuitIdPacket::encode, SetCircuitIdPacket::decode, SetCircuitIdPacket::handle, java.util.Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextID(), PacketRaceDirectionBanner.class, PacketRaceDirectionBanner::encode, PacketRaceDirectionBanner::decode, PacketRaceDirectionBanner::handle, java.util.Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT));
        packetsRegistered = true;
        LOGGER.info("[MotoGP] {} paquets enregistres sur minecraftmodde:motogp", ID);
    }
}