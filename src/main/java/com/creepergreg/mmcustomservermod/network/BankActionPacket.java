package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.logic.EmeraldWalletManager;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class BankActionPacket {
    public enum ActionType {
        REFRESH,
        DEPOSIT,
        WITHDRAW,
        CLAIM_PENDING
    }

    private final ActionType action;
    private final int amount;

    public BankActionPacket(ActionType action, int amount) {
        this.action = action;
        this.amount = amount;
    }

    public static void encode(BankActionPacket msg, PacketBuffer buf) {
        buf.writeEnum(msg.action);
        buf.writeInt(msg.amount);
    }

    public static BankActionPacket decode(PacketBuffer buf) {
        return new BankActionPacket(buf.readEnum(ActionType.class), buf.readInt());
    }

    public static void handle(BankActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player == null) return;

            switch (msg.action) {
                case REFRESH:
                    EmeraldWalletManager.openOrRefreshBank(player, "", true);
                    break;
                case DEPOSIT:
                    EmeraldWalletManager.depositEmeralds(player, msg.amount, true);
                    break;
                case WITHDRAW:
                    EmeraldWalletManager.withdrawEmeralds(player, msg.amount, true);
                    break;
                case CLAIM_PENDING:
                    EmeraldWalletManager.checkPendingEmeralds(player, true, true);
                    break;
            }
        });
        ctx.get().setPacketHandled(true);
    }
}