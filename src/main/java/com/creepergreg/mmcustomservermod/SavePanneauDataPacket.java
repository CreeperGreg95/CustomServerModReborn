package com.creepergreg.mmcustomservermod;

import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Paquet envoyé par le client (Screen) → serveur pour sauvegarder
 * le texte et la couleur du panneau Centre Ville.
 */
public class SavePanneauDataPacket {

	private final BlockPos pos;
	private final String[] lines;   // 2 lignes de texte
	private final String colorName;

	public SavePanneauDataPacket(BlockPos pos, String[] lines, String colorName) {
		this.pos       = pos;
		this.lines     = lines;
		this.colorName = colorName;
	}

	// ── Sérialisation ────────────────────────────────────────────────────────

	public static void encode(SavePanneauDataPacket pkt, PacketBuffer buf) {
		buf.writeBlockPos(pkt.pos);
		buf.writeInt(pkt.lines.length);
		for (String line : pkt.lines) buf.writeUtf(line, 64);
		buf.writeUtf(pkt.colorName, 32);
	}

	public static SavePanneauDataPacket decode(PacketBuffer buf) {
		BlockPos pos   = buf.readBlockPos();
		int count      = buf.readInt();
		String[] lines = new String[count];
		for (int i = 0; i < count; i++) lines[i] = buf.readUtf(64);
		String color   = buf.readUtf(32);
		return new SavePanneauDataPacket(pos, lines, color);
	}

	// ── Traitement côté serveur ───────────────────────────────────────────────

	public static void handle(SavePanneauDataPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
		NetworkEvent.Context ctx = ctxSupplier.get();
		ctx.enqueueWork(() -> {
			// getSender() = le joueur qui a envoyé le paquet
			if (ctx.getSender() == null) return;

			TileEntity te = ctx.getSender().level.getBlockEntity(pkt.pos);

		});
		ctx.setPacketHandled(true);
	}
}