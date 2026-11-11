package com.creepergreg.mmcustomservermod.motogp.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketTriggerMotoGP {

    private final String mClass;
    private final String gp;
    private final String session;

    public PacketTriggerMotoGP(String mClass, String gp, String session) {
        this.mClass = mClass;
        this.gp = gp;
        this.session = session;
    }

    public static void encode(PacketTriggerMotoGP msg, PacketBuffer buf) {
        buf.writeUtf(msg.mClass);
        buf.writeUtf(msg.gp);
        buf.writeUtf(msg.session);
    }

    public static PacketTriggerMotoGP decode(PacketBuffer buf) {
        return new PacketTriggerMotoGP(buf.readUtf(32767), buf.readUtf(32767), buf.readUtf(32767));
    }

    public static void handle(PacketTriggerMotoGP msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // Déclenché uniquement côté client
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.creepergreg.mmcustomservermod.motogp.client.network.MotoGPPacketClientHandler.trigger(
                            msg.mClass, msg.gp, msg.session));
        });
        ctx.get().setPacketHandled(true);
    }
}