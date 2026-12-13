package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.network.SavePanneauAggloDataPacket;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAggloTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.button.CheckboxButton;
import net.minecraft.util.text.StringTextComponent;

public class PanneauAggloScreen extends Screen {

    private final PanneauAggloTileEntity tileEntity;
    private TextFieldWidget mainTextField;
    private TextFieldWidget subTextField;
    private TextFieldWidget cartoucheField;
    private CheckboxButton lockedCheckbox; // <-- Coche Bloqué Permanent

    private boolean isExit;
    private boolean showCartouche;
    private int cartoucheType;
    private int poleHeight;

    private static final String[] CARTOUCHE_LABELS = {
            "D (Jaune)", "N (Rouge)", "A (Rouge)", "E (Vert)", "M (Bleu clair)", "C (Blanc)", "Aucun"
    };
    private static final String[] CARTOUCHE_PREFIXES = {
            "D ", "N ", "A ", "E ", "M ", "C ", ""
    };

    public PanneauAggloScreen(PanneauAggloTileEntity tileEntity) {
        super(new StringTextComponent("Éditeur de Panneau d'Agglomération"));
        this.tileEntity = tileEntity;
        this.isExit = tileEntity.isExit();
        this.showCartouche = tileEntity.isShowCartouche();
        this.cartoucheType = tileEntity.getCartoucheType();
        this.poleHeight = Math.max(1, Math.min(2, tileEntity.getPoleHeight()));
    }

    @Override
    protected void init() {
        int midX = this.width / 2;
        int midY = this.height / 2;

        // 1. Nom d'agglomération (30 caractères max)
        this.mainTextField = new TextFieldWidget(this.font, midX - 110, midY - 68, 220, 20, new StringTextComponent("Nom"));
        this.mainTextField.setMaxLength(30);
        this.mainTextField.setValue(tileEntity.getMainText());
        this.children.add(this.mainTextField);

        // 2. Commune rattachée (30 caractères max)
        this.subTextField = new TextFieldWidget(this.font, midX - 110, midY - 33, 220, 20, new StringTextComponent("Sous-nom"));
        this.subTextField.setMaxLength(30);
        this.subTextField.setValue(tileEntity.getSubText());
        this.children.add(this.subTextField);

        // 3. Texte du Cartouche
        this.cartoucheField = new TextFieldWidget(this.font, midX - 110, midY + 2, 90, 20, new StringTextComponent("Cartouche"));
        this.cartoucheField.setMaxLength(12);
        this.cartoucheField.setValue(tileEntity.getCartoucheText());
        this.children.add(this.cartoucheField);

        // 4. Bouton Type & Couleur Cartouche
        this.addButton(new Button(midX - 15, midY + 2, 125, 20,
                new StringTextComponent(CARTOUCHE_LABELS[cartoucheType]), (b) -> {
            cartoucheType = (cartoucheType + 1) % CARTOUCHE_LABELS.length;
            this.showCartouche = (cartoucheType != 6);
            b.setMessage(new StringTextComponent(CARTOUCHE_LABELS[cartoucheType]));

            if (showCartouche && cartoucheField.getValue().matches("^[A-Z]?\\s?[0-9]*$")) {
                String currentDigits = cartoucheField.getValue().replaceAll("[^0-9]", "");
                cartoucheField.setValue(CARTOUCHE_PREFIXES[cartoucheType] + (currentDigits.isEmpty() ? "100" : currentDigits));
            }
        }));

        // 5. Bouton Entrée (EB10) / Sortie (EB20)
        this.addButton(new Button(midX - 110, midY + 34, 105, 20,
                new StringTextComponent(isExit ? "Sortie (EB20)" : "Entrée (EB10)"), (b) -> {
            this.isExit = !this.isExit;
            b.setMessage(new StringTextComponent(isExit ? "Sortie (EB20)" : "Entrée (EB10)"));
        }));

        // 6. Bouton Hauteur Mât (1 ou 2 blocs)
        this.addButton(new Button(midX + 5, midY + 34, 105, 20,
                new StringTextComponent("Mât: " + poleHeight + " bloc" + (poleHeight > 1 ? "s" : "")), (b) -> {
            poleHeight = (poleHeight == 1) ? 2 : 1;
            b.setMessage(new StringTextComponent("Mât: " + poleHeight + " bloc" + (poleHeight > 1 ? "s" : "")));
        }));

        // 7. Coche "Bloquer définitivement" (à gauche)
        this.lockedCheckbox = this.addButton(new CheckboxButton(
                midX - 110,
                midY + 68,
                120,
                20,
                new StringTextComponent("Bloquer définitivement"),
                tileEntity.isLocked()
        ));
        this.lockedCheckbox.active = tileEntity != null && PanelLockAccess.canLock(tileEntity.getOwnerUUID());

        // 8. Bouton Sauvegarder (à droite)
        this.addButton(new Button(midX + 15, midY + 68, 95, 20, new StringTextComponent("Sauvegarder"), (b) -> {
            this.sendDataAndClose();
        }));
    }

    private void sendDataAndClose() {
        PacketHandler.INSTANCE.sendToServer(new SavePanneauAggloDataPacket(
                tileEntity.getBlockPos(),
                mainTextField.getValue(),
                subTextField.getValue(),
                cartoucheField.getValue(),
                isExit,
                showCartouche && (cartoucheType != 6),
                cartoucheType,
                poleHeight,
                this.lockedCheckbox.selected() // <-- Envoi de l'état bloqué
        ));
        this.onClose();
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        drawCenteredString(matrixStack, this.font, this.title, this.width / 2, 18, 0xFFFFFF);

        drawString(matrixStack, this.font, "Nom d'agglomération (max 30 car.) :", this.width / 2 - 110, this.height / 2 - 80, 0xAAAAAA);
        drawString(matrixStack, this.font, "Commune rattachée (max 30 car.) :", this.width / 2 - 110, this.height / 2 - 45, 0xAAAAAA);
        drawString(matrixStack, this.font, "Cartouche :", this.width / 2 - 110, this.height / 2 - 10, 0xAAAAAA);

        this.mainTextField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.subTextField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.cartoucheField.render(matrixStack, mouseX, mouseY, partialTicks);

        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }
}