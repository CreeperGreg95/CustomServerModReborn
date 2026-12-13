package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAggloTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class SavePanneauAggloDataPacket {
    private final BlockPos pos;
    private final String mainText;
    private final String subText;
    private final String cartoucheText;
    private final boolean isExit;
    private final boolean showCartouche;
    private final int cartoucheType;
    private final int poleHeight;
    private final boolean locked;

    public SavePanneauAggloDataPacket(BlockPos pos, String mainText, String subText, String cartoucheText,
                                      boolean isExit, boolean showCartouche, int cartoucheType, int poleHeight, boolean locked) {
        this.pos = pos;
        this.mainText = mainText;
        this.subText = subText;
        this.cartoucheText = cartoucheText;
        this.isExit = isExit;
        this.showCartouche = showCartouche;
        this.cartoucheType = cartoucheType;
        this.poleHeight = poleHeight;
        this.locked = locked;
    }

    public static void encode(SavePanneauAggloDataPacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.mainText);
        buf.writeUtf(msg.subText);
        buf.writeUtf(msg.cartoucheText);
        buf.writeBoolean(msg.isExit);
        buf.writeBoolean(msg.showCartouche);
        buf.writeInt(msg.cartoucheType);
        buf.writeInt(msg.poleHeight);
        buf.writeBoolean(msg.locked); // <-- Sérialisation
    }

    public static SavePanneauAggloDataPacket decode(PacketBuffer buf) {
        return new SavePanneauAggloDataPacket(
                buf.readBlockPos(),
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean() // <-- Désérialisation
        );
    }

    public static void handle(SavePanneauAggloDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player != null && player.distanceToSqr(msg.pos.getX()+0.5D, msg.pos.getY()+0.5D, msg.pos.getZ()+0.5D) <= 4096D && player.level.isLoaded(msg.pos)) {
                ServerWorld world = player.getLevel();
                if (world.isLoaded(msg.pos)) {
                    TileEntity te = world.getBlockEntity(msg.pos);
                    if (te instanceof PanneauAggloTileEntity) {
                        PanneauAggloTileEntity sign = (PanneauAggloTileEntity) te;

                        // Vérifications de sécurité serveur
                        boolean isOwner = sign.getOwnerUUID() == null || sign.getOwnerUUID().equals(player.getUUID());
                        boolean hasKey = player.getMainHandItem().getItem() instanceof PanneauModifierItem
                                || player.getOffhandItem().getItem() instanceof PanneauModifierItem;

                        if (msg.locked != sign.isLocked() && !(isOwner && hasKey)) return;
                        if (!sign.isLocked() || (isOwner && hasKey)) {
                            if (sign.getOwnerUUID() == null) {
                                sign.setOwnerUUID(player.getUUID());
                            }

                            sign.setMainText(msg.mainText);
                            sign.setSubText(msg.subText);
                            sign.setCartoucheText(msg.cartoucheText);
                            sign.setExit(msg.isExit);
                            sign.setShowCartouche(msg.showCartouche);
                            sign.setCartoucheType(msg.cartoucheType);
                            sign.setPoleHeight(msg.poleHeight);
                            sign.setLocked(msg.locked);

                            world.sendBlockUpdated(msg.pos, sign.getBlockState(), sign.getBlockState(), 3);
                        }
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}