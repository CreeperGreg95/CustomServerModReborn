package com.creepergreg.mmcustomservermod.client.gui;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
public final class PanelLockAccess {
 public static boolean canLock(UUID owner) {
  PlayerEntity p=Minecraft.getInstance().player;
  return p!=null && owner!=null && owner.equals(p.getUUID()) &&
      (p.getMainHandItem().getItem() instanceof PanneauModifierItem || p.getOffhandItem().getItem() instanceof PanneauModifierItem);
 }
}
