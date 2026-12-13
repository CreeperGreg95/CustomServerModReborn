package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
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
    private final boolean locked;

    public SaveScreenDataPacket(BlockPos pos, String url, String author, boolean isPrivate, float width, float height, int depthOffset, boolean locked) {
        this.pos = pos;
        this.url = url;
        this.author = author;
        this.isPrivate = isPrivate;
        this.width = width;
        this.height = height;
        this.depthOffset = depthOffset;
        this.locked = locked;
    }

    public static void encode(SaveScreenDataPacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.url);
        buf.writeUtf(msg.author);
        buf.writeBoolean(msg.isPrivate);
        buf.writeFloat(msg.width);
        buf.writeFloat(msg.height);
        buf.writeInt(msg.depthOffset);
        buf.writeBoolean(msg.locked);
    }

    public static SaveScreenDataPacket decode(PacketBuffer buf) {
        return new SaveScreenDataPacket(
                buf.readBlockPos(),
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readInt(),
                buf.readBoolean()
        );
    }

    public static void handle(SaveScreenDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player != null) {
                ServerWorld world = player.getLevel();
                if (player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D, msg.pos.getZ() + 0.5D) <= 4096D && world.isLoaded(msg.pos)) {
                    TileEntity te = world.getBlockEntity(msg.pos);
                    if (te instanceof ScreenTileEntity) {
                        ScreenTileEntity screen = (ScreenTileEntity) te;

                        boolean isOwner = screen.getOwnerUUID() == null || screen.getOwnerUUID().equals(player.getUUID());
                        boolean hasKey = player.getMainHandItem().getItem() instanceof PanneauModifierItem
                                || player.getOffhandItem().getItem() instanceof PanneauModifierItem;

                        // Autorise la sauvegarde si l'écran n'est pas verrouillé, OU s'il l'est mais par son proprio avec la clé
                        if (msg.locked != screen.isLocked() && !(isOwner && hasKey)) return;
                        if (!screen.isLocked() || (isOwner && hasKey)) {
                            if (screen.getOwnerUUID() == null) {
                                screen.setOwnerUUID(player.getUUID());
                            }

                            screen.setBroadcastLink(false, "");
                            screen.loadFromPacket(msg.url, msg.author, msg.isPrivate, msg.width, msg.height, msg.depthOffset, msg.locked);
                        }
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}