package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;
import java.util.function.Supplier;

public class SetMastHeightPacket {

    private final BlockPos pos;
    private final float   mastHeight;

    public SetMastHeightPacket(BlockPos pos, float mastHeight) {
        this.pos        = pos;
        this.mastHeight = mastHeight;
    }

    public static void encode(SetMastHeightPacket pkt, PacketBuffer buf) {
        buf.writeBlockPos(pkt.pos);
        buf.writeFloat(pkt.mastHeight);
    }

    public static SetMastHeightPacket decode(PacketBuffer buf) {
        return new SetMastHeightPacket(buf.readBlockPos(), buf.readFloat());
    }

    public static void handle(SetMastHeightPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraft.entity.player.ServerPlayerEntity sender = ctx.get().getSender();
            if (sender == null) return;
            TileEntity te = sender.level.getBlockEntity(pkt.pos);
            if (te instanceof FlagPanelTileEntity)
                ((FlagPanelTileEntity) te).setMastHeight(pkt.mastHeight);
        });
        ctx.get().setPacketHandled(true);
    }
}