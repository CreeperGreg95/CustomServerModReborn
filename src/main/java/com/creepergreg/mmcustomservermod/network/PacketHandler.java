package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.network.SavePanneauAggloDataPacket;
import com.creepergreg.mmcustomservermod.tileentity.PanneauRueTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class PacketHandler {

    private static final String PROTOCOL_VERSION = "2";

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("minecraftmodde", "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;
        INSTANCE.registerMessage(id++, UnlinkScreenPacket.class, UnlinkScreenPacket::encode, UnlinkScreenPacket::decode, UnlinkScreenPacket::handle, java.util.Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(id++,
                PanneauPacket.class,
                PanneauPacket::encode,
                PanneauPacket::decode,
                PanneauPacket::handle
        );

        INSTANCE.registerMessage(
                id++, // Ton compteur d'ID habituel
                SavePanneauDirectionPacket.class,
                SavePanneauDirectionPacket::encode,
                SavePanneauDirectionPacket::decode,
                SavePanneauDirectionPacket::handle
        );

        INSTANCE.registerMessage(
                id++, // ou ton compteur d'ID
                SavePanneauAggloDataPacket.class,
                SavePanneauAggloDataPacket::encode,
                SavePanneauAggloDataPacket::decode,
                SavePanneauAggloDataPacket::handle
        );

        INSTANCE.registerMessage(id++, SaveScreenDataPacket.class, SaveScreenDataPacket::encode, SaveScreenDataPacket::decode, SaveScreenDataPacket::handle);

        INSTANCE.registerMessage(id++, PanneauAutoroutePacket.class, PanneauAutoroutePacket::encode, PanneauAutoroutePacket::decode, PanneauAutoroutePacket::handle);
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  Packet : sauvegarde les données du panneau
    // ═════════════════════════════════════════════════════════════════════════

    public static class PanneauPacket {

        public final BlockPos pos;
        public final String   city;
        public final String   road;
        public final boolean  locked;

        public PanneauPacket(BlockPos pos, String city, String road, boolean locked) {
            this.pos    = pos;
            this.city   = city;
            this.road   = road;
            this.locked = locked;
        }

        // ── Sérialisation ─────────────────────────────────────────────────────

        public static void encode(PanneauPacket msg, PacketBuffer buf) {
            buf.writeBlockPos(msg.pos);
            buf.writeUtf(msg.city);
            buf.writeUtf(msg.road);
            buf.writeBoolean(msg.locked);
        }

        public static PanneauPacket decode(PacketBuffer buf) {
            return new PanneauPacket(
                    buf.readBlockPos(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readBoolean()
            );
        }

        // ── Handler côté serveur ──────────────────────────────────────────────

        public static void handle(PanneauPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayerEntity player = ctx.get().getSender();
                if (player == null || !player.level.isLoaded(msg.pos) || player.distanceToSqr(msg.pos.getX()+0.5D,msg.pos.getY()+0.5D,msg.pos.getZ()+0.5D)>4096D) return;

                TileEntity te = player.level.getBlockEntity(msg.pos);
                if (!(te instanceof PanneauRueTileEntity)) return;

                PanneauRueTileEntity panneau = (PanneauRueTileEntity) te;

                // ── Sécurité anti-triche réseau ───────────────────────────────
                // Si le panneau est déjà verrouillé, seul le propriétaire
                // peut envoyer ce packet (le GUI ne devrait pas s'ouvrir pour
                // les autres, mais on re-vérifie côté serveur par sécurité).
                if (panneau.isPermaLocked() && !panneau.isOwner(player)) {
                    return; // Packet ignoré silencieusement
                }

                boolean hasKey = player.getMainHandItem().getItem() instanceof com.creepergreg.mmcustomservermod.item.PanneauModifierItem
                        || player.getOffhandItem().getItem() instanceof com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
                if ((msg.locked != panneau.isPermaLocked() || panneau.isPermaLocked()) && !(panneau.isOwner(player) && hasKey)) return;

                // ── Application des données ───────────────────────────────────
                panneau.setCityName(msg.city);
                panneau.setRoadName(msg.road);
                panneau.setPermaLocked(msg.locked);

                // Sauvegarde sur disque + mise à jour des clients à proximité
                panneau.setChanged();
                player.level.sendBlockUpdated(
                        msg.pos,
                        te.getBlockState(),
                        te.getBlockState(),
                        3
                );
            });
            ctx.get().setPacketHandled(true);
        }
    }
}