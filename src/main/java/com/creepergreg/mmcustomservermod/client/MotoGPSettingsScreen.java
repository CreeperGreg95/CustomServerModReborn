package com.creepergreg.mmcustomservermod.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.creepergreg.mmcustomservermod.network.PacketApplyMotoGPSettings;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

public class MotoGPSettingsScreen extends Screen {

    private static final String[] CATEGORIES = {"MotoGP", "Moto2", "Moto3"};
    private static final String[] SESSIONS = {"FP1", "PR", "FP2", "Q1", "Q2", "WUP", "SPR", "RAC"};

    private int catIndex = 0;
    private int sessionIndex = 1;

    private TextFieldWidget gpField;
    private TextFieldWidget lapsField;
    private TextFieldWidget sessionMinutesField;
    private TextFieldWidget startsInField;

    private Button catBtn;
    private Button sessionBtn;

    public MotoGPSettingsScreen() {
        super(new StringTextComponent("MotoGP Settings"));
    }

    @Override
    protected void init() {
        int midX = this.width / 2;
        int startY = 35;

        // 1. Bouton Catégorie
        catBtn = this.addButton(new Button(midX - 100, startY, 200, 20,
                new StringTextComponent("Catégorie : " + CATEGORIES[catIndex]), b -> {
            catIndex = (catIndex + 1) % CATEGORIES.length;
            catBtn.setMessage(new StringTextComponent("Catégorie : " + CATEGORIES[catIndex]));
        }));

        // 2. Nom du GP
        this.gpField = new TextFieldWidget(this.font, midX - 100, startY + 28, 200, 20, new StringTextComponent("GP"));
        this.gpField.setValue("#SanMarinoGP");
        this.children.add(this.gpField);

        // 3. Bouton Session
        sessionBtn = this.addButton(new Button(midX - 100, startY + 56, 200, 20,
                new StringTextComponent("Session : " + SESSIONS[sessionIndex]), b -> {
            sessionIndex = (sessionIndex + 1) % SESSIONS.length;
            sessionBtn.setMessage(new StringTextComponent("Session : " + SESSIONS[sessionIndex]));
            updateVisibility();
        }));

        // 4. Nombre de tours (si RAC ou SPR)
        this.lapsField = new TextFieldWidget(this.font, midX - 100, startY + 84, 95, 20, new StringTextComponent("Laps"));
        this.lapsField.setValue("27");
        this.children.add(this.lapsField);

        // 5. Durée de session en minutes (si FP/PR/Q/WUP)
        this.sessionMinutesField = new TextFieldWidget(this.font, midX - 100, startY + 84, 95, 20, new StringTextComponent("Min"));
        this.sessionMinutesField.setValue("60");
        this.children.add(this.sessionMinutesField);

        // 6. Décompte Starts In (en secondes)
        this.startsInField = new TextFieldWidget(this.font, midX + 5, startY + 84, 95, 20, new StringTextComponent("StartsIn"));
        this.startsInField.setValue("10");
        this.children.add(this.startsInField);

        // 7. Bouton Lancer
        this.addButton(new Button(midX - 100, startY + 120, 95, 20, new StringTextComponent("§aLancer"), b -> {
            sendConfig(true);
            this.onClose();
        }));

        // 8. Bouton Masquer
        this.addButton(new Button(midX + 5, startY + 120, 95, 20, new StringTextComponent("§cMasquer"), b -> {
            sendConfig(false);
            this.onClose();
        }));

        updateVisibility();
    }

    private void updateVisibility() {
        String currentSession = SESSIONS[sessionIndex];
        boolean isSprint = currentSession.equals("SPR");
        boolean isRace = currentSession.equals("RAC") || isSprint;

        // Verrouillage exclusif de la Sprint sur MotoGP
        if (isSprint) {
            catIndex = 0; // Force index 0 = MotoGP
            catBtn.active = false;
            catBtn.setMessage(new StringTextComponent("Catégorie : MotoGP (Sprint)"));
        } else {
            catBtn.active = true;
            catBtn.setMessage(new StringTextComponent("Catégorie : " + CATEGORIES[catIndex]));
        }

        this.lapsField.visible = isRace;
        this.sessionMinutesField.visible = !isRace;
    }

    private void sendConfig(boolean active) {
        MotoGPConfig cfg = new MotoGPConfig();
        cfg.category = CATEGORIES[catIndex];
        cfg.gpName = gpField.getValue();
        cfg.session = SESSIONS[sessionIndex];
        cfg.active = active;

        try { cfg.laps = Integer.parseInt(lapsField.getValue()); } catch (Exception ignored) { cfg.laps = 20; }
        try { cfg.sessionSeconds = Integer.parseInt(sessionMinutesField.getValue()) * 60; } catch (Exception ignored) { cfg.sessionSeconds = 3600; }
        try { cfg.startsInSeconds = Integer.parseInt(startsInField.getValue()); } catch (Exception ignored) { cfg.startsInSeconds = 0; }

        ModNetwork.CHANNEL.sendToServer(new PacketApplyMotoGPSettings(cfg));
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        drawCenteredString(matrixStack, this.font, new StringTextComponent("Configuration MotoGP Overlay"), this.width / 2, 15, 0xFFFFFF);

        int midX = this.width / 2;
        int startY = 35;
        this.font.draw(matrixStack, new StringTextComponent("Nom du Grand Prix :"), midX - 100, startY + 18, 0xAAAAAA);

        if (this.lapsField.visible) {
            this.font.draw(matrixStack, new StringTextComponent("Tours :"), midX - 100, startY + 74, 0xAAAAAA);
        } else {
            this.font.draw(matrixStack, new StringTextComponent("Durée (min) :"), midX - 100, startY + 74, 0xAAAAAA);
        }
        this.font.draw(matrixStack, new StringTextComponent("Starts In (sec) :"), midX + 5, startY + 74, 0xAAAAAA);

        this.gpField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.lapsField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.sessionMinutesField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.startsInField.render(matrixStack, mouseX, mouseY, partialTicks);

        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }
}