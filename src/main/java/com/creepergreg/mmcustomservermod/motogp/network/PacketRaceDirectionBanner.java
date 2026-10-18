package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.hud.banner.RaceDirectionBannerHud;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import java.util.function.Supplier;

/** Server -> clients only. */
public final class PacketRaceDirectionBanner {
    private final String authority, message;
    private final int durationTicks;

    public PacketRaceDirectionBanner(String authority, String message, int durationTicks) {
        this.authority = authority == null ? "RACE DIRECTION" : authority;
        this.message = message == null ? "" : message;
        this.durationTicks = Math.max(40, Math.min(600, durationTicks));
    }

    public static void encode(PacketRaceDirectionBanner packet, PacketBuffer buf) {
        buf.writeUtf(packet.authority, 40);
        buf.writeUtf(packet.message, 512);
        buf.writeInt(packet.durationTicks);
    }

    public static PacketRaceDirectionBanner decode(PacketBuffer buf) {
        return new PacketRaceDirectionBanner(buf.readUtf(40), buf.readUtf(512), buf.readInt());
    }

    public static void handle(PacketRaceDirectionBanner packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> RaceDirectionBannerHud.enqueue(packet.authority, packet.message, packet.durationTicks)));
        ctx.setPacketHandled(true);
    }
}
