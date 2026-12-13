package com.creepergreg.mmcustomservermod.motogp.network;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;
import java.util.function.Supplier;
public final class PacketSafetyState {
 public final boolean inPits,disqualified;public final int seconds;
 public PacketSafetyState(boolean inPits,int seconds,boolean disqualified){this.inPits=inPits;this.seconds=Math.max(0,Math.min(150,seconds));this.disqualified=disqualified;}
 public static void encode(PacketSafetyState msg,PacketBuffer buf){buf.writeBoolean(msg.inPits);buf.writeVarInt(msg.seconds);buf.writeBoolean(msg.disqualified);}
 public static PacketSafetyState decode(PacketBuffer buf){return new PacketSafetyState(buf.readBoolean(),buf.readVarInt(),buf.readBoolean());}
 public static void handle(PacketSafetyState msg,Supplier<NetworkEvent.Context> context){context.get().enqueueWork(()->net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->()->com.creepergreg.mmcustomservermod.motogp.client.network.SafetyClientHandler.apply(msg)));context.get().setPacketHandled(true);}
}
