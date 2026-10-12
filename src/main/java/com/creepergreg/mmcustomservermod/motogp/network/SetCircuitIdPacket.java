package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;
import java.util.function.Supplier;

public class SetCircuitIdPacket {
    private final BlockPos pos;
    private final String circuitId;

    // Constructeur complet
    public SetCircuitIdPacket(BlockPos pos, String circuitId) {
        this.pos = pos;
        this.circuitId = circuitId;
    }

    public static void encode(SetCircuitIdPacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.circuitId);
    }

    public static SetCircuitIdPacket decode(PacketBuffer buf) {
        BlockPos pos = buf.readBlockPos();
        // Spécifiez une limite maximale raisonnable pour éviter les erreurs de lecture
        String circuitId = buf.readUtf(256);
        return new SetCircuitIdPacket(pos, circuitId);
    }

    // Gestion du packet
    public static void handle(SetCircuitIdPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // Ici, on récupère le monde à partir du joueur qui envoie le paquet
            ServerPlayerEntity sender = ctx.get().getSender();
            if (sender != null) {
                TileEntity te = sender.level.getBlockEntity(msg.pos);
                if (te instanceof FlagPanelTileEntity) {
                    ((FlagPanelTileEntity) te).setCircuitId(msg.circuitId);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}