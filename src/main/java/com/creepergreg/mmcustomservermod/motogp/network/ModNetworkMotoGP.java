package com.creepergreg.mmcustomservermod.motogp.network;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public class ModNetworkMotoGP {
    private static final String VERSION = "1";
    private static int ID = 0;
    private static int nextID() { return ID++; }

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("minecraftmodde", "motogp"),
            () -> VERSION, VERSION::equals, VERSION::equals
    );

    public static void register() {
        CHANNEL.registerMessage(nextID(), SetMastHeightPacket.class, SetMastHeightPacket::encode, SetMastHeightPacket::decode, SetMastHeightPacket::handle);
        CHANNEL.registerMessage(nextID(), PacketTriggerResults.class, PacketTriggerResults::encode, PacketTriggerResults::decode, PacketTriggerResults::handle);
        CHANNEL.registerMessage(nextID(), SetFlagStatePacket.class, SetFlagStatePacket::encode, SetFlagStatePacket::decode, SetFlagStatePacket::handle);
        CHANNEL.registerMessage(nextID(), SetCircuitIdPacket.class, SetCircuitIdPacket::encode, SetCircuitIdPacket::decode, SetCircuitIdPacket::handle);
        CHANNEL.registerMessage(nextID(), PacketRaceDirectionBanner.class, PacketRaceDirectionBanner::encode, PacketRaceDirectionBanner::decode, PacketRaceDirectionBanner::handle);
    }
}