package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.network.PacketApplyMotoGPSettings;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

public class MotoGPSettingsScreen extends Screen {

    private int currentStep = 1;

    // Étape 1
    private static final String[] CATEGORIES = {"MotoGP", "Moto2", "Moto3"};
    private int catIndex = 0;
    private Button catBtn;
    private TextFieldWidget tagField;
    private TextFieldWidget circuitField;
    private TextFieldWidget fullNameField;

    // Étape 2
    private static final String[] SESSIONS = {"FP1", "PR", "FP2", "Q1", "Q2", "SPR", "WUP", "GPRAC", "Official Test"};
    private int sessionIndex = 0;
    private Button sessionBtn;
    private TextFieldWidget customTimeField;

    // Étape 4
    private boolean isAutomaticMode = false;
    private Button modeBtn;

    private Button nextBtn;
    private Button backBtn;

    public MotoGPSettingsScreen() {
        super(new StringTextComponent("Configuration Grand Prix - Assistant"));
        for (int i=0;i<CATEGORIES.length;i++) if (CATEGORIES[i].equalsIgnoreCase(com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.category)) catIndex=i;
        String session = com.creepergreg.mmcustomservermod.motogp.logic.GPManager.normalizeSession(com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.session);
        for(int i=0;i<SESSIONS.length;i++) if(com.creepergreg.mmcustomservermod.motogp.logic.GPManager.normalizeSession(SESSIONS[i]).equals(session)) sessionIndex=i;
    }

    @Override
    protected void init() {
        this.buttons.clear();
        this.children.clear();

        int midX = this.width / 2;
        int startY = 50;

        if (currentStep == 1) {
            catBtn = this.addButton(new Button(midX - 100, startY, 200, 20,
                    new StringTextComponent("Catégorie : " + CATEGORIES[catIndex]), b -> {
                catIndex = (catIndex + 1) % CATEGORIES.length;
                catBtn.setMessage(new StringTextComponent("Catégorie : " + CATEGORIES[catIndex]));
            }));

            this.tagField = new TextFieldWidget(this.font, midX - 100, startY + 35, 200, 20, new StringTextComponent("Tag GP"));
            this.tagField.setValue(com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.gpName);
            this.children.add(this.tagField);

            this.circuitField = new TextFieldWidget(this.font, midX - 100, startY + 70, 200, 20, new StringTextComponent("Circuit"));
            this.circuitField.setValue("Silverstone Circuit");
            this.children.add(this.circuitField);

            this.fullNameField = new TextFieldWidget(this.font, midX - 100, startY + 105, 200, 20, new StringTextComponent("Nom Complet"));
            this.fullNameField.setValue("Monster Energy British Grand Prix");
            this.children.add(this.fullNameField);

        } else if (currentStep == 2) {
            sessionBtn = this.addButton(new Button(midX - 100, startY + 20, 200, 20,
                    new StringTextComponent("Session Active : " + SESSIONS[sessionIndex]), b -> {
                sessionIndex = (sessionIndex + 1) % SESSIONS.length;
                sessionBtn.setMessage(new StringTextComponent("Session Active : " + SESSIONS[sessionIndex]));
            }));

            this.customTimeField = new TextFieldWidget(this.font, midX - 100, startY + 60, 200, 20, new StringTextComponent("Durée (min) / Custom"));
            this.customTimeField.setValue("45");
            this.children.add(this.customTimeField);

        } else if (currentStep == 3) {
            this.addButton(new Button(midX - 100, startY + 40, 200, 20, new StringTextComponent("§e📢 Inviter tous les joueurs connectés"), b -> {
                // Action d'invitation globale
            }));

        } else if (currentStep == 4) {
            modeBtn = this.addButton(new Button(midX - 100, startY + 40, 200, 20,
                    new StringTextComponent("Mode : " + (isAutomaticMode ? "§aAutomatique" : "§eManuel")), b -> {
                isAutomaticMode = !isAutomaticMode;
                modeBtn.setMessage(new StringTextComponent("Mode : " + (isAutomaticMode ? "§aAutomatique" : "§eManuel")));
            }));
        }

        if (currentStep > 1) {
            this.backBtn = this.addButton(new Button(midX - 100, this.height - 45, 95, 20, new StringTextComponent("◀ Précédent"), b -> {
                currentStep--;
                this.init();
            }));
        }

        String nextLabel = (currentStep == 4) ? "§a✔ Enregistrer & Lancer" : "Suivant ▶";
        this.nextBtn = this.addButton(new Button(midX + (currentStep > 1 ? 5 : -100), this.height - 45, currentStep > 1 ? 95 : 200, 20, new StringTextComponent(nextLabel), b -> {
            if (currentStep < 4) {
                currentStep++;
                this.init();
            } else {
                sendFinalConfig();
                this.onClose();
            }
        }));
    }

    private void sendFinalConfig() {
        MotoGPConfig cfg = new MotoGPConfig();
        cfg.category = CATEGORIES[catIndex];
        cfg.gpName = tagField != null ? tagField.getValue() : "#GP";
        cfg.session = SESSIONS[sessionIndex];
        cfg.active = true;
        if (fullNameField != null) {
            cfg.fullName = fullNameField.getValue();
        }
        ModNetwork.CHANNEL.sendToServer(new PacketApplyMotoGPSettings(cfg));
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);

        String stepTitle;
        switch (currentStep) {
            case 1:  stepTitle = "Étape 1/4 : Identité du Grand Prix"; break;
            case 2:  stepTitle = "Étape 2/4 : Planification des Sessions"; break;
            case 3:  stepTitle = "Étape 3/4 : Inscription des Pilotes"; break;
            case 4:  stepTitle = "Étape 4/4 : Mode de Gestion (Auto / Manuel)"; break;
            default: stepTitle = "Configuration MotoGP"; break;
        }

        drawCenteredString(matrixStack, this.font, new StringTextComponent("§6🏁 " + stepTitle + " 🏁"), this.width / 2, 15, 0xFFFFFF);

        int midX = this.width / 2;
        int startY = 50;

        if (currentStep == 1) {
            this.font.draw(matrixStack, new StringTextComponent("Tag du GP (#) :"), midX - 100, startY + 24, 0xAAAAAA);
            this.font.draw(matrixStack, new StringTextComponent("Nom du Circuit :"), midX - 100, startY + 59, 0xAAAAAA);
            this.font.draw(matrixStack, new StringTextComponent("Nom Complet de l'Événement :"), midX - 100, startY + 94, 0xAAAAAA);

            this.tagField.render(matrixStack, mouseX, mouseY, partialTicks);
            this.circuitField.render(matrixStack, mouseX, mouseY, partialTicks);
            this.fullNameField.render(matrixStack, mouseX, mouseY, partialTicks);
        } else if (currentStep == 2) {
            this.font.draw(matrixStack, new StringTextComponent("Temps / Paramètre de session :"), midX - 100, startY + 48, 0xAAAAAA);
            this.customTimeField.render(matrixStack, mouseX, mouseY, partialTicks);
        } else if (currentStep == 3) {
            drawCenteredString(matrixStack, this.font, "Cliquez pour envoyer l'invitation chat à tous les joueurs.", midX, startY + 15, 0xDDDDDD);
        } else if (currentStep == 4) {
            drawCenteredString(matrixStack, this.font, "Définissez si la course est gérée par la FIA / Admin ou automatisée.", midX, startY + 15, 0xDDDDDD);
        }

        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }
}