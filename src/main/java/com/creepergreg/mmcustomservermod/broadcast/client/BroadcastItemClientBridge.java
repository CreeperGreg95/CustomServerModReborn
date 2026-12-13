package com.creepergreg.mmcustomservermod.broadcast.client;
public final class BroadcastItemClientBridge {
 public static void configure(net.minecraft.item.Item.Properties properties) {
  properties.setISTER(() -> BroadcastItemRenderer::new);
 }
}
