package com.creepergreg.mmcustomservermod.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class OpenBankScreenPacket {
    private final long webEmeralds;
    private final long pendingEmeralds;
    private final int mcEmeralds;
    private final int mcFreeSpace;
    private final boolean autoClaimEnabled;
    private final long depositedTotal;
    private final long withdrawnTotal;
    private final String feedbackMessage;
    private final boolean feedbackSuccess;

    public OpenBankScreenPacket(long webEmeralds, long pendingEmeralds, int mcEmeralds, int mcFreeSpace,
                                boolean autoClaimEnabled, long depositedTotal, long withdrawnTotal,
                                String feedbackMessage, boolean feedbackSuccess) {
        this.webEmeralds = webEmeralds;
        this.pendingEmeralds = pendingEmeralds;
        this.mcEmeralds = mcEmeralds;
        this.mcFreeSpace = mcFreeSpace;
        this.autoClaimEnabled = autoClaimEnabled;
        this.depositedTotal = depositedTotal;
        this.withdrawnTotal = withdrawnTotal;
        this.feedbackMessage = feedbackMessage != null ? feedbackMessage : "";
        this.feedbackSuccess = feedbackSuccess;
    }

    public static void encode(OpenBankScreenPacket msg, PacketBuffer buf) {
        buf.writeLong(msg.webEmeralds);
        buf.writeLong(msg.pendingEmeralds);
        buf.writeInt(msg.mcEmeralds);
        buf.writeInt(msg.mcFreeSpace);
        buf.writeBoolean(msg.autoClaimEnabled);
        buf.writeLong(msg.depositedTotal);
        buf.writeLong(msg.withdrawnTotal);
        buf.writeUtf(msg.feedbackMessage, 512);
        buf.writeBoolean(msg.feedbackSuccess);
    }

    public static OpenBankScreenPacket decode(PacketBuffer buf) {
        return new OpenBankScreenPacket(
                buf.readLong(),
                buf.readLong(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean(),
                buf.readLong(),
                buf.readLong(),
                buf.readUtf(512),
                buf.readBoolean()
        );
    }

    public static void handle(OpenBankScreenPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.creepergreg.mmcustomservermod.client.gui.BankClientAccess.openOrUpdate(
                            msg.webEmeralds, msg.pendingEmeralds, msg.mcEmeralds, msg.mcFreeSpace,
                            msg.autoClaimEnabled, msg.depositedTotal, msg.withdrawnTotal,
                            msg.feedbackMessage, msg.feedbackSuccess
                    )
            );
        });
        ctx.get().setPacketHandled(true);
    }
}