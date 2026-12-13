package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.tileentity.PanneauDirectionTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class SavePanneauDirectionPacket {
    private final BlockPos pos;
    private final float yaw;
    private final int arrow, bgType, cartoucheType, lineCount, iconType, poleHeight;
    private final String cartoucheText, line1, line2, line3;
    private final boolean isPOI;
    private final int customArrowType;
    private final float customArrowAngle;
    private final boolean locked;

    public SavePanneauDirectionPacket(BlockPos pos, float yaw, int arrow, int bgType, int cartoucheType,
                                      String cartoucheText, int lineCount, String line1, String line2,
                                      String line3, boolean isPOI, int iconType, int poleHeight,
                                      int customArrowType, float customArrowAngle, boolean locked) {
        this.pos = pos;
        this.yaw = yaw;
        this.arrow = arrow;
        this.bgType = bgType;
        this.cartoucheType = cartoucheType;
        this.cartoucheText = cartoucheText;
        this.lineCount = lineCount;
        this.line1 = line1;
        this.line2 = line2;
        this.line3 = line3;
        this.isPOI = isPOI;
        this.iconType = iconType;
        this.poleHeight = poleHeight;
        this.customArrowType = customArrowType;
        this.customArrowAngle = customArrowAngle;
        this.locked = locked;
    }

    public static void encode(SavePanneauDirectionPacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeFloat(msg.yaw);
        buf.writeInt(msg.arrow);
        buf.writeInt(msg.bgType);
        buf.writeInt(msg.cartoucheType);
        buf.writeUtf(msg.cartoucheText);
        buf.writeInt(msg.lineCount);
        buf.writeUtf(msg.line1);
        buf.writeUtf(msg.line2);
        buf.writeUtf(msg.line3);
        buf.writeBoolean(msg.isPOI);
        buf.writeInt(msg.iconType);
        buf.writeInt(msg.poleHeight);
        buf.writeInt(msg.customArrowType);
        buf.writeFloat(msg.customArrowAngle);
        buf.writeBoolean(msg.locked); // <-- Sérialisation
    }

    public static SavePanneauDirectionPacket decode(PacketBuffer buf) {
        return new SavePanneauDirectionPacket(
                buf.readBlockPos(),
                buf.readFloat(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readUtf(32767),
                buf.readInt(),
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readFloat(),
                buf.readBoolean() // <-- Désérialisation
        );
    }

    public static void handle(SavePanneauDirectionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player != null && player.distanceToSqr(msg.pos.getX()+0.5D, msg.pos.getY()+0.5D, msg.pos.getZ()+0.5D) <= 4096D && player.level.isLoaded(msg.pos)) {
                TileEntity te = player.level.getBlockEntity(msg.pos);
                if (te instanceof PanneauDirectionTileEntity) {
                    PanneauDirectionTileEntity tile = (PanneauDirectionTileEntity) te;

                    boolean isOwner = tile.getOwnerUUID() == null || tile.getOwnerUUID().equals(player.getUUID());
                    boolean hasKey = player.getMainHandItem().getItem() instanceof PanneauModifierItem
                            || player.getOffhandItem().getItem() instanceof PanneauModifierItem;

                    if (msg.locked != tile.isLocked() && !(isOwner && hasKey)) return;
                        if (!tile.isLocked() || (isOwner && hasKey)) {
                        if (tile.getOwnerUUID() == null) {
                            tile.setOwnerUUID(player.getUUID());
                        }

                        tile.setRotationYaw(msg.yaw);
                        tile.setArrowDirection(msg.arrow);
                        tile.setBgType(msg.bgType);
                        tile.setCartoucheType(msg.cartoucheType);
                        tile.setCartoucheText(msg.cartoucheText);
                        tile.setLineCount(msg.lineCount);
                        tile.setLines(msg.line1, msg.line2, msg.line3);
                        tile.setPointOfInterest(msg.isPOI);
                        tile.setIconType(msg.iconType);
                        tile.setPoleHeight(msg.poleHeight);
                        tile.setCustomArrowType(msg.customArrowType);
                        tile.setCustomArrowAngle(msg.customArrowAngle);
                        tile.setLocked(msg.locked);

                        tile.setChanged();
                        tile.getLevel().sendBlockUpdated(msg.pos, tile.getBlockState(), tile.getBlockState(), 3);
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}