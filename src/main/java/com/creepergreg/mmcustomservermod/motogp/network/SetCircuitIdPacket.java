package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.logic.GPManager;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public class SetCircuitIdPacket {
    private final BlockPos pos;
    private final String circuitId;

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
        String circuitId = buf.readUtf(256);
        return new SetCircuitIdPacket(pos, circuitId);
    }

    public static void handle(SetCircuitIdPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity sender = ctx.get().getSender();
            if (sender != null && sender.hasPermissions(2) && sender.level.isLoaded(msg.pos)) {
                TileEntity te = sender.level.getBlockEntity(msg.pos);
                if (te instanceof FlagPanelTileEntity) {
                    FlagPanelTileEntity panel = (FlagPanelTileEntity) te;

                    // Si demande de cycle depuis le GUI
                    if ("CYCLE".equalsIgnoreCase(msg.circuitId) || msg.circuitId.isEmpty()) {
                        List<String> gps = GPManager.getCreatedGPs();
                        String current = panel.getCircuitId();
                        String next;

                        if (!gps.isEmpty()) {
                            int idx = gps.indexOf(current);
                            next = gps.get((idx + 1) % gps.size());
                        } else {
                            String activeTag = GPManager.getCurrentHashtag();
                            if (activeTag != null && !activeTag.isEmpty() && !activeTag.equalsIgnoreCase(current)) {
                                next = activeTag;
                            } else {
                                next = "Default";
                            }
                        }
                        panel.setCircuitId(next);
                    } else {
                        panel.setCircuitId(msg.circuitId);
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}