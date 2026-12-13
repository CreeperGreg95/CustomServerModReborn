package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketPlanningAction;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

public class MotoGPPlanningScreen extends Screen {

    private static final String[] CATEGORIES = {"MotoGP", "Moto2", "Moto3"};
    private int catIndex = 0;

    private TextFieldWidget gpField;
    private TextFieldWidget lapsField;
    private TextFieldWidget waitSightingField;
    private TextFieldWidget waitGridField;

    private Button catBtn;
    private Button pauseBtn;

    public MotoGPPlanningScreen() {
        super(new StringTextComponent("Direction de Course - Planning"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equalsIgnoreCase(ClientRaceData.category)) catIndex = i;
        }
        int leftX = this.width / 2 - 190;
        int rightX = this.width / 2 + 10;
        int startY = 40;

        // --- COLONNE DE GAUCHE : CONFIGURATION ---
        catBtn = this.addButton(new Button(leftX, startY, 170, 20,
                new StringTextComponent("Catégorie : " + CATEGORIES[catIndex]), b -> {
            catIndex = (catIndex + 1) % CATEGORIES.length;
            catBtn.setMessage(new StringTextComponent("Catégorie : " + CATEGORIES[catIndex]));
        }));

        this.gpField = new TextFieldWidget(this.font, leftX, startY + 36, 170, 20, new StringTextComponent("GP"));
        this.gpField.setValue(ClientRaceData.gpName);
        this.children.add(this.gpField);

        this.lapsField = new TextFieldWidget(this.font, leftX, startY + 74, 170, 20, new StringTextComponent("Tours"));
        this.lapsField.setValue(String.valueOf(ClientRaceData.totalLaps));
        this.children.add(this.lapsField);

        this.waitSightingField = new TextFieldWidget(this.font, leftX, startY + 112, 80, 20, new StringTextComponent("Sighting"));
        this.waitSightingField.setValue("60");
        this.children.add(this.waitSightingField);

        this.waitGridField = new TextFieldWidget(this.font, leftX + 90, startY + 112, 80, 20, new StringTextComponent("Grid"));
        this.waitGridField.setValue("120");
        this.children.add(this.waitGridField);

        // Bouton Démarrer le planning
        this.addButton(new Button(leftX, startY + 145, 170, 20, new StringTextComponent("§a▶ Démarrer Planning"), b -> {
            sendStart();
        }));

        // --- COLONNE DE DROITE : CONTRÔLE DE COURSE EN DIRECT ---
        // Bouton Phase Précédente
        this.addButton(new Button(rightX, startY + 65, 82, 20, new StringTextComponent("◀ Précédent"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PacketPlanningAction(PacketPlanningAction.Action.PREV_PHASE));
        }));

        // Bouton Phase Suivante
        this.addButton(new Button(rightX + 88, startY + 65, 82, 20, new StringTextComponent("Suivant ▶"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PacketPlanningAction(PacketPlanningAction.Action.NEXT_PHASE));
        }));

        // Bouton Retirer 1 tour manuellement
        this.addButton(new Button(rightX, startY + 92, 170, 20, new StringTextComponent("➖ Décrémenter 1 Tour"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PacketPlanningAction(PacketPlanningAction.Action.REMOVE_LAP));
        }));

        // Bouton Pause / Reprendre
        pauseBtn = this.addButton(new Button(rightX, startY + 118, 82, 20,
                new StringTextComponent(ClientRaceData.isPaused ? "§aReprendre" : "§6Pause"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PacketPlanningAction(PacketPlanningAction.Action.TOGGLE_PAUSE));
        }));

        // Bouton Reset / Drapeau Rouge
        this.addButton(new Button(rightX + 88, startY + 118, 82, 20, new StringTextComponent("§c✖ Reset"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PacketPlanningAction(PacketPlanningAction.Action.RESET));
        }));

        // Bouton Fermer
        this.addButton(new Button(this.width / 2 - 60, this.height - 28, 120, 20, new StringTextComponent("Fermer"), b -> {
            this.onClose();
        }));
    }

    private void sendStart() {
        int laps = 20;
        int sighting = 60;
        int grid = 120;
        try { laps = Integer.parseInt(lapsField.getValue()); } catch (Exception ignored) {}
        try { sighting = Integer.parseInt(waitSightingField.getValue()); } catch (Exception ignored) {}
        try { grid = Integer.parseInt(waitGridField.getValue()); } catch (Exception ignored) {}

        ModNetwork.CHANNEL.sendToServer(new PacketPlanningAction(
                PacketPlanningAction.Action.START,
                CATEGORIES[catIndex],
                gpField.getValue(),
                laps,
                sighting,
                grid
        ));
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        drawCenteredString(matrixStack, this.font, new StringTextComponent("§6🏁 Direction de Course - Planning MotoGP 🏁"), this.width / 2, 12, 0xFFFFFF);

        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equalsIgnoreCase(ClientRaceData.category)) catIndex = i;
        }
        int leftX = this.width / 2 - 190;
        int rightX = this.width / 2 + 10;
        int startY = 40;

        // Labels Colonne Gauche
        this.font.draw(matrixStack, new StringTextComponent("Nom du Grand Prix :"), leftX, startY + 25, 0xAAAAAA);
        this.font.draw(matrixStack, new StringTextComponent("Nombre total de tours :"), leftX, startY + 63, 0xAAAAAA);
        this.font.draw(matrixStack, new StringTextComponent("Att. Sighting (s) :"), leftX, startY + 101, 0xAAAAAA);
        this.font.draw(matrixStack, new StringTextComponent("Att. Grille (s) :"), leftX + 90, startY + 101, 0xAAAAAA);

        // --- DASHBOARD EN DIRECT (Colonne Droite) ---
        fill(matrixStack, rightX - 5, startY - 5, rightX + 175, startY + 58, 0xAA000000);

        this.font.draw(matrixStack, new StringTextComponent("§ePhase actuelle :"), rightX, startY, 0xFFFFFF);
        this.font.draw(matrixStack, new StringTextComponent("§b§l" + ClientRaceData.phase.getDisplayName()), rightX, startY + 12, 0x00FFFF);

        // Affichage dynamique Chrono ou Tours
        if (ClientRaceData.phase.isTimed()) {
            int sec = ClientRaceData.timeRemainingSec;
            String timeStr = String.format("%02d:%02d", sec / 60, sec % 60);
            this.font.draw(matrixStack, new StringTextComponent("Temps restant : §a§l" + timeStr), rightX, startY + 28, 0xFFFFFF);
        } else {
            String lapsStr = ClientRaceData.lapsRemaining + " / " + ClientRaceData.totalLaps;
            this.font.draw(matrixStack, new StringTextComponent("Tours restants : §e§l" + lapsStr), rightX, startY + 28, 0xFFFFFF);
        }

        String stateStr = ClientRaceData.isPaused ? "§c[EN PAUSE]" : "§a[ACTIF]";
        this.font.draw(matrixStack, new StringTextComponent("Statut : " + stateStr), rightX, startY + 42, 0xAAAAAA);

        // Mise à jour du libellé du bouton pause
        if (pauseBtn != null) {
            pauseBtn.setMessage(new StringTextComponent(ClientRaceData.isPaused ? "§aReprendre" : "§6Pause"));
        }

        // Rendu des champs de texte
        this.gpField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.lapsField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.waitSightingField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.waitGridField.render(matrixStack, mouseX, mouseY, partialTicks);

        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }
}