package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.logic.PanneauAutorouteGenerator;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAutorouteTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PanneauAutoroutePacket {
    private final BlockPos pos;
    private final int type, nbVoies, largeurVoie, bauG, bauD, distance;
    private final String d1, d2, d3, cartouche;
    private final boolean showDist;
    private final boolean locked;

    public PanneauAutoroutePacket(BlockPos pos, int type, int nbVoies, int largeurVoie, int bauG, int bauD,
                                  String d1, String d2, String d3, String cartouche, int distance, boolean showDist, boolean locked) {
        this.pos = pos;
        this.type = type;
        this.nbVoies = nbVoies;
        this.largeurVoie = largeurVoie;
        this.bauG = bauG;
        this.bauD = bauD;
        this.d1 = d1;
        this.d2 = d2;
        this.d3 = d3;
        this.cartouche = cartouche;
        this.distance = distance;
        this.showDist = showDist;
        this.locked = locked;
    }

    public static void encode(PanneauAutoroutePacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeInt(msg.type);
        buf.writeInt(msg.nbVoies);
        buf.writeInt(msg.largeurVoie);
        buf.writeInt(msg.bauG);
        buf.writeInt(msg.bauD);
        buf.writeUtf(msg.d1);
        buf.writeUtf(msg.d2);
        buf.writeUtf(msg.d3);
        buf.writeUtf(msg.cartouche);
        buf.writeInt(msg.distance);
        buf.writeBoolean(msg.showDist);
        buf.writeBoolean(msg.locked); // <-- Sérialisation de l'état bloqué
    }

    public static PanneauAutoroutePacket decode(PacketBuffer buf) {
        return new PanneauAutoroutePacket(
                buf.readBlockPos(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(),
                buf.readUtf(128), buf.readUtf(128), buf.readUtf(128), buf.readUtf(16), buf.readInt(), buf.readBoolean(),
                buf.readBoolean() // <-- Désérialisation
        );
    }

    public static void handle(PanneauAutoroutePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player == null || !player.level.isLoaded(msg.pos) || player.distanceToSqr(msg.pos.getX()+0.5D, msg.pos.getY()+0.5D, msg.pos.getZ()+0.5D) > 4096D) return;
            TileEntity te = player.level.getBlockEntity(msg.pos);
            if (te instanceof PanneauAutorouteTileEntity) {
                PanneauAutorouteTileEntity panneau = (PanneauAutorouteTileEntity) te;

                // Vérification de sécurité côté serveur
                boolean isOwner = panneau.getOwnerUUID() == null || panneau.getOwnerUUID().equals(player.getUUID());
                boolean hasKey = player.getMainHandItem().getItem() instanceof PanneauModifierItem
                        || player.getOffhandItem().getItem() instanceof PanneauModifierItem;

                if (msg.locked != panneau.isLocked() && !(isOwner && hasKey)) return;
                        if (!panneau.isLocked() || (isOwner && hasKey)) {
                    if (panneau.getOwnerUUID() == null) {
                        panneau.setOwnerUUID(player.getUUID());
                    }

                    // Application des données
                    panneau.setPanneauType(msg.type);
                    panneau.setNbVoies(msg.nbVoies);
                    panneau.setLargeurVoie(msg.largeurVoie);
                    panneau.setBauGauche(msg.bauG);
                    panneau.setBauDroite(msg.bauD);
                    panneau.setDest1(msg.d1);
                    panneau.setDest2(msg.d2);
                    panneau.setDest3(msg.d3);
                    panneau.setCartouche(msg.cartouche);
                    panneau.setDistance(msg.distance);
                    panneau.setShowDist(msg.showDist);
                    panneau.setLocked(msg.locked);

                    // Déclenchement de la construction physique
                    PanneauAutorouteGenerator.build(panneau);

                    panneau.setChanged();
                    player.level.sendBlockUpdated(msg.pos, te.getBlockState(), te.getBlockState(), 3);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}