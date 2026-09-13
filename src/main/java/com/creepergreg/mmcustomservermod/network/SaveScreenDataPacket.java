package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class SaveScreenDataPacket {
    private final BlockPos pos;
    private final String url;
    private final String author;
    private final boolean isPrivate;
    private final float width;
    private final float height;
    private final int depthOffset;

    public SaveScreenDataPacket(BlockPos pos, String url, String author, boolean isPrivate, float width, float height, int depthOffset) {
        this.pos = pos;
        this.url = url;
        this.author = author;
        this.isPrivate = isPrivate;
        this.width = width;
        this.height = height;
        this.depthOffset = depthOffset;
    }

    public static void encode(SaveScreenDataPacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.url);
        buf.writeUtf(msg.author);
        buf.writeBoolean(msg.isPrivate);
        buf.writeFloat(msg.width);
        buf.writeFloat(msg.height);
        buf.writeInt(msg.depthOffset);
    }

    public static SaveScreenDataPacket decode(PacketBuffer buf) {
        return new SaveScreenDataPacket(
                buf.readBlockPos(),
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readInt()
        );
    }

    public static void handle(SaveScreenDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player != null) {
                ServerWorld world = player.getLevel();
                if (world.isLoaded(msg.pos)) {
                    TileEntity te = world.getBlockEntity(msg.pos);
                    if (te instanceof ScreenTileEntity) {
                        ScreenTileEntity screen = (ScreenTileEntity) te;
                        screen.loadFromPacket(msg.url, msg.author, msg.isPrivate, msg.width, msg.height, msg.depthOffset);
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}