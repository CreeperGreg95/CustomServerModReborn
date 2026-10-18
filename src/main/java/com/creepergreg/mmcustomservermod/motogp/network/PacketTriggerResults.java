package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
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
            if (this.show) {
                SessionResultsHud.show();
            } else {
                SessionResultsHud.hide();
            }
        });
        ctx.get().setPacketHandled(true);
    }
}