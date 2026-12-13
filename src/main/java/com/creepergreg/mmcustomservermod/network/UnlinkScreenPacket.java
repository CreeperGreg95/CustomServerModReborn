package com.creepergreg.mmcustomservermod.network;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.fml.network.NetworkEvent;
import java.util.function.Supplier;
public final class UnlinkScreenPacket {
 private final BlockPos pos;
 public UnlinkScreenPacket(BlockPos pos){this.pos=pos;}
 public static void encode(UnlinkScreenPacket msg,PacketBuffer buf){buf.writeBlockPos(msg.pos);}
 public static UnlinkScreenPacket decode(PacketBuffer buf){return new UnlinkScreenPacket(buf.readBlockPos());}
 public static void handle(UnlinkScreenPacket msg,Supplier<NetworkEvent.Context> context){
  context.get().enqueueWork(() -> {
   ServerPlayerEntity p=context.get().getSender();
   if(p==null || !p.level.isLoaded(msg.pos) || p.distanceToSqr(msg.pos.getX()+0.5D,msg.pos.getY()+0.5D,msg.pos.getZ()+0.5D)>4096D) return;
   net.minecraft.tileentity.TileEntity tile=p.level.getBlockEntity(msg.pos);
   if(!(tile instanceof ScreenTileEntity)) return;
   ScreenTileEntity screen=(ScreenTileEntity)tile;
   boolean owner=screen.getOwnerUUID()!=null && screen.getOwnerUUID().equals(p.getUUID());
   boolean key=p.getMainHandItem().getItem() instanceof PanneauModifierItem || p.getOffhandItem().getItem() instanceof PanneauModifierItem;
   if(!screen.isLocked() || (owner && key)) screen.setBroadcastLink(false, "");
  });
  context.get().setPacketHandled(true);
 }
}
