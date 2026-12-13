package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.logic.EmeraldWalletManager;
import com.creepergreg.mmcustomservermod.network.BankActionPacket;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.text.StringTextComponent;

public class BankScreen extends Screen {
    private long webEmeralds;
    private long pendingEmeralds;
    private int mcEmeralds;
    private int mcFreeSpace;
    private boolean autoClaimEnabled;
    private long depositedTotal;
    private long withdrawnTotal;
    private String feedbackMessage;
    private boolean feedbackSuccess;

    private TextFieldWidget amountField;
    private Button refreshButton;
    private Button depositButton;
    private Button withdrawButton;
    private Button depositAllButton;
    private Button claimPendingButton;

    private boolean busy = false;
    private long busyStartedAtMs = 0L;

    private static final int CARD_W = 340;
    private static final int CARD_H = 236;

    public BankScreen(long webEmeralds, long pendingEmeralds, int mcEmeralds, int mcFreeSpace,
                      boolean autoClaimEnabled, long depositedTotal, long withdrawnTotal,
                      String feedbackMessage, boolean feedbackSuccess) {
        super(new StringTextComponent("Banque d'Émeraudes"));
        this.webEmeralds = webEmeralds;
        this.pendingEmeralds = pendingEmeralds;
        this.mcEmeralds = mcEmeralds;
        this.mcFreeSpace = mcFreeSpace;
        this.autoClaimEnabled = autoClaimEnabled;
        this.depositedTotal = depositedTotal;
        this.withdrawnTotal = withdrawnTotal;
        this.feedbackMessage = feedbackMessage != null ? feedbackMessage : "";
        this.feedbackSuccess = feedbackSuccess;
    }

    @Override
    protected void init() {
        super.init();
        int left = (this.width - CARD_W) / 2;
        int top = Math.max(4, (this.height - CARD_H) / 2);

        this.refreshButton = this.addButton(new Button(left + 256, top + 8, 70, 18,
                new StringTextComponent("Actualiser"), b -> sendAction(BankActionPacket.ActionType.REFRESH, 0)));

        this.amountField = new TextFieldWidget(this.font, left + 72, top + 96, 72, 18, new StringTextComponent("Montant"));
        this.amountField.setMaxLength(4);
        this.amountField.setValue("64");
        this.amountField.setResponder(s -> this.amountField.setTextColor(0xFFFFFF));
        this.children.add(this.amountField);

        this.addButton(new Button(left + 150, top + 96, 28, 18, new StringTextComponent("1"), b -> setAmountField(1)));
        this.addButton(new Button(left + 182, top + 96, 32, 18, new StringTextComponent("16"), b -> setAmountField(16)));
        this.addButton(new Button(left + 218, top + 96, 32, 18, new StringTextComponent("64"), b -> setAmountField(64)));
        this.addButton(new Button(left + 254, top + 96, 36, 18, new StringTextComponent("512"), b -> setAmountField(512)));
        this.addButton(new Button(left + 294, top + 96, 32, 18, new StringTextComponent("Max"), b -> {
            int max = mcEmeralds > 0
                    ? Math.min(EmeraldWalletManager.MAX_DEPOSIT, mcEmeralds)
                    : (int) Math.min(EmeraldWalletManager.MAX_DEPOSIT, Math.min(webEmeralds, mcFreeSpace));
            setAmountField(Math.max(1, max));
        }));

        this.depositButton = this.addButton(new Button(left + 14, top + 122, 152, 20,
                new StringTextComponent("Déposer vers Web"), b -> triggerWithField(BankActionPacket.ActionType.DEPOSIT)));
        this.withdrawButton = this.addButton(new Button(left + 174, top + 122, 152, 20,
                new StringTextComponent("Récupérer en Jeu"), b -> triggerWithField(BankActionPacket.ActionType.WITHDRAW)));

        this.depositAllButton = this.addButton(new Button(left + 14, top + 148, 152, 20,
                new StringTextComponent(""), b -> sendAction(BankActionPacket.ActionType.DEPOSIT, -1)));
        this.claimPendingButton = this.addButton(new Button(left + 174, top + 148, 152, 20,
                new StringTextComponent(""), b -> sendAction(BankActionPacket.ActionType.CLAIM_PENDING, 0)));

        this.addButton(new Button(left + (CARD_W - 90) / 2, top + 206, 90, 20,
                new StringTextComponent("Fermer"), b -> this.onClose()));

        syncButtonsState();
    }

    public void updateData(long webEmeralds, long pendingEmeralds, int mcEmeralds, int mcFreeSpace,
                           boolean autoClaimEnabled, long depositedTotal, long withdrawnTotal,
                           String feedbackMessage, boolean feedbackSuccess) {
        this.webEmeralds = webEmeralds;
        this.pendingEmeralds = pendingEmeralds;
        this.mcEmeralds = mcEmeralds;
        this.mcFreeSpace = mcFreeSpace;
        this.autoClaimEnabled = autoClaimEnabled;
        this.depositedTotal = depositedTotal;
        this.withdrawnTotal = withdrawnTotal;
        this.feedbackMessage = feedbackMessage != null ? feedbackMessage : "";
        this.feedbackSuccess = feedbackSuccess;
        this.busy = false;
        syncButtonsState();
    }

    private void setAmountField(int val) {
        this.amountField.setValue(String.valueOf(val));
        this.amountField.setTextColor(0xFFFFFF);
    }

    private void triggerWithField(BankActionPacket.ActionType type) {
        int amount;
        try {
            amount = Integer.parseInt(this.amountField.getValue().trim());
        } catch (NumberFormatException e) {
            this.amountField.setTextColor(0xFF5555);
            this.feedbackMessage = "Montant invalide (1 à " + EmeraldWalletManager.MAX_DEPOSIT + ").";
            this.feedbackSuccess = false;
            return;
        }
        if (amount < 1 || amount > EmeraldWalletManager.MAX_DEPOSIT) {
            this.amountField.setTextColor(0xFF5555);
            this.feedbackMessage = "Montant compris entre 1 et " + EmeraldWalletManager.MAX_DEPOSIT + ".";
            this.feedbackSuccess = false;
            return;
        }
        sendAction(type, amount);
    }

    private void sendAction(BankActionPacket.ActionType action, int amount) {
        if (busy) return;
        this.busy = true;
        this.busyStartedAtMs = System.currentTimeMillis();
        this.feedbackMessage = "Traitement en cours...";
        this.feedbackSuccess = true;
        syncButtonsState();
        ModNetwork.CHANNEL.sendToServer(new BankActionPacket(action, amount));
    }

    private void syncButtonsState() {
        int maxDepositable = Math.min(mcEmeralds, EmeraldWalletManager.MAX_DEPOSIT);
        if (this.depositAllButton != null) {
            this.depositAllButton.setMessage(new StringTextComponent("Tout déposer (" + maxDepositable + ")"));
            this.depositAllButton.active = !busy && maxDepositable > 0;
        }
        if (this.claimPendingButton != null) {
            this.claimPendingButton.setMessage(new StringTextComponent("Claim attente (" + pendingEmeralds + ")"));
            this.claimPendingButton.active = !busy && pendingEmeralds > 0;
        }
        if (this.depositButton != null) this.depositButton.active = !busy && mcEmeralds > 0;
        if (this.withdrawButton != null) this.withdrawButton.active = !busy && webEmeralds > 0 && mcFreeSpace > 0;
        if (this.refreshButton != null) this.refreshButton.active = !busy;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.amountField != null) {
            this.amountField.tick();
        }
        if (this.busy && System.currentTimeMillis() - this.busyStartedAtMs > 12000L) {
            this.busy = false;
            this.feedbackMessage = "Délai dépassé, cliquez sur Actualiser.";
            this.feedbackSuccess = false;
            syncButtonsState();
        }
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);

        int left = (this.width - CARD_W) / 2;
        int top = Math.max(4, (this.height - CARD_H) / 2);

        // Cadre principal (style sombre unifié avec QuizScreen)
        fill(matrixStack, left, top, left + CARD_W, top + CARD_H, 0xF2121826);
        fill(matrixStack, left - 1, top - 1, left + CARD_W + 1, top, 0xFF2A344A);
        fill(matrixStack, left - 1, top + CARD_H, left + CARD_W + 1, top + CARD_H + 1, 0xFF2A344A);
        fill(matrixStack, left - 1, top, left, top + CARD_H, 0xFF2A344A);
        fill(matrixStack, left + CARD_W, top, left + CARD_W + 1, top + CARD_H, 0xFF2A344A);

        // En-tête
        this.itemRenderer.renderGuiItem(new ItemStack(Items.EMERALD), left + 14, top + 8);
        drawString(matrixStack, this.font, "§6§lBANQUE D'ÉMERAUDES", left + 36, top + 12, 0xFFFFFF);

        // 3 cartes d'informations
        drawStatCard(matrixStack, left + 14, top + 34, 100, 52,
                "§7Portefeuille Web", "§a§l" + webEmeralds + " ◈",
                "§8Dépôts: " + depositedTotal);
        drawStatCard(matrixStack, left + 120, top + 34, 100, 52,
                "§7En attente", "§e§l" + pendingEmeralds + " ◈",
                autoClaimEnabled ? "§2Auto-claim: ON" : "§cAuto-claim: OFF");
        drawStatCard(matrixStack, left + 226, top + 34, 100, 52,
                "§7Inventaire MC", "§f§l" + mcEmeralds,
                "§8Place libre: " + mcFreeSpace);

        // Ligne montant
        drawString(matrixStack, this.font, "Montant :", left + 16, top + 101, 0xCBD5E1);
        this.amountField.render(matrixStack, mouseX, mouseY, partialTicks);

        // Historique retraits discret + message retour
        if (!feedbackMessage.isEmpty()) {
            int color = feedbackSuccess ? 0x55FF55 : 0xFF5555;
            String trimmed = this.font.plainSubstrByWidth(feedbackMessage, CARD_W - 24);
            drawCenteredString(matrixStack, this.font, trimmed, left + CARD_W / 2, top + 180, color);
        } else {
            drawCenteredString(matrixStack, this.font,
                    "§8Total retiré : " + withdrawnTotal + " ◈  •  /bank deposit <nb>  •  /bank get <nb>",
                    left + CARD_W / 2, top + 180, 0x94A3B8);
        }

        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }

    private void drawStatCard(MatrixStack matrix, int x, int y, int w, int h, String title, String mainVal, String subVal) {
        fill(matrix, x, y, x + w, y + h, 0xFF1A2234);
        fill(matrix, x, y, x + w, y + 1, 0xFF2E3B55);
        drawCenteredString(matrix, this.font, title, x + w / 2, y + 7, 0xAAAAAA);
        drawCenteredString(matrix, this.font, mainVal, x + w / 2, y + 21, 0xFFFFFF);
        drawCenteredString(matrix, this.font, subVal, x + w / 2, y + 37, 0x94A3B8);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}