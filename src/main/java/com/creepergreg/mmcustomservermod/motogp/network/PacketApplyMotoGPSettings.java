package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.client.MotoGPConfig;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.function.Supplier;

public class PacketApplyMotoGPSettings {
    private final MotoGPConfig config;

    public PacketApplyMotoGPSettings(MotoGPConfig config) {
        this.config = config;
    }

    public static void encode(PacketApplyMotoGPSettings msg, PacketBuffer buf) {
        msg.config.encode(buf);
    }

    public static PacketApplyMotoGPSettings decode(PacketBuffer buf) {
        return new PacketApplyMotoGPSettings(MotoGPConfig.decode(buf));
    }

    public static void handle(PacketApplyMotoGPSettings msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (ctx.get().getDirection().getReceptionSide().isServer()) {
                // Reçu par le serveur -> renvoie à TOUS les clients connectés
                ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
            } else {
                // Reçu par le client -> applique à l'overlay
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.creepergreg.mmcustomservermod.motogp.client.network.MotoGPSettingsPacketClientHandler.apply(msg.config));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}