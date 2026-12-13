package com.creepergreg.mmcustomservermod.motogp.network;


import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketTriggerResults {
    private final boolean show;

    public PacketTriggerResults(boolean show) {
        this.show = show;
    }

    public PacketTriggerResults(PacketBuffer buf) {
        this.show = buf.readBoolean();
    }

    public void encode(PacketBuffer buf) {
        buf.writeBoolean(this.show);
    }

    public static PacketTriggerResults decode(PacketBuffer buf) {
        return new PacketTriggerResults(buf);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.creepergreg.mmcustomservermod.motogp.client.network.ResultsClientHandler.apply(show));
        });
        ctx.get().setPacketHandled(true);
    }
}