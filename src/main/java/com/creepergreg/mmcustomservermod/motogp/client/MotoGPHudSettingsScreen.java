package com.creepergreg.mmcustomservermod.motogp.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

public final class MotoGPHudSettingsScreen extends Screen {
    private final Screen parent;

    public MotoGPHudSettingsScreen(Screen parent) {
        super(new StringTextComponent("MotoGP - HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        double initial = (MotoGPHudScaleSettings.getScale() - 0.55f) / 0.95f;
        this.addButton(new AbstractSlider(center - 110, this.height / 2 - 10, 220, 20,
                new StringTextComponent(""), initial) {
            @Override protected void updateMessage() {
                int percent = Math.round(MotoGPHudScaleSettings.getScale() * 100f);
                setMessage(new StringTextComponent("Taille du HUD : " + percent + "%"));
            }
            @Override protected void applyValue() {
                MotoGPHudScaleSettings.setScale(0.55f + (float) this.value * 0.95f);
                updateMessage();
            }
        });
        this.addButton(new AbstractSlider(center - 110, this.height / 2 + 23, 220, 20,
                new StringTextComponent(""), MotoGPSoundVolumeSettings.getVolume()) {
            @Override protected void updateMessage() {
                setMessage(new StringTextComponent("Volume des sons MotoGP : "
                        + Math.round(MotoGPSoundVolumeSettings.getVolume() * 100f) + "%"));
            }
            @Override protected void applyValue() {
                MotoGPSoundVolumeSettings.setVolume((float) this.value);
                updateMessage();
            }
        });
        this.addButton(new Button(center - 100, this.height / 2 + 58, 200, 20,
                new StringTextComponent("Terminé"), button -> this.minecraft.setScreen(parent)));
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(ms);
        drawCenteredString(ms, this.font, this.title, this.width / 2, this.height / 2 - 62, 0xFFFFFF);
        drawCenteredString(ms, this.font, "Commande : /motogphud", this.width / 2, this.height / 2 + 91, 0xAAAAAA);
        super.render(ms, mouseX, mouseY, partialTicks);
    }
}
