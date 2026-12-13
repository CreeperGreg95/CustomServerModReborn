package com.creepergreg.mmcustomservermod.motogp.hud.status;
import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.util.text.*;
public final class PitReturnHud implements IHudComponent {
 public boolean isVisible(){return ClientRaceData.hudVisible && (ClientRaceData.disqualified ? System.nanoTime()-ClientRaceData.blackFlagUntil<0 : ClientRaceData.pitReturnSeconds>0);}
 public void render(MatrixStack ms,Minecraft mc,FontRenderer font,float partialTicks){
  if(!isVisible())return;int sec=ClientRaceData.pitReturnSeconds;
  String label=ClientRaceData.disqualified?"BLACK FLAG — DISQUALIFIED":"RETURN TO PIT LANE  "+String.format("%02d:%02d",sec/60,sec%60);
  StringTextComponent text=new StringTextComponent(label);text.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
  int w=font.width(text)+20,x=(mc.getWindow().getGuiScaledWidth()-w)/2,y=66;
  AbstractGui.fill(ms,x,y,x+w,y+23,0xF008080C);AbstractGui.fill(ms,x,y+21,x+w,y+23,ClientRaceData.disqualified?0xFF888888:0xFFFF2222);
  font.draw(ms,text,x+10,y+7,0xFFFFFFFF);
 }
}
