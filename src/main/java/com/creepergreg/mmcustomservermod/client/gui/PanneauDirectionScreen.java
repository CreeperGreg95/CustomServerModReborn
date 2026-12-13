package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.network.SavePanneauDirectionPacket;
import com.creepergreg.mmcustomservermod.tileentity.PanneauDirectionTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.button.CheckboxButton;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.client.gui.widget.Slider;

public class PanneauDirectionScreen extends Screen {
    private final PanneauDirectionTileEntity tile;

    private TextFieldWidget inputCartouche;
    private TextFieldWidget inputLine1, inputLine2, inputLine3;
    private Slider rotationSlider;
    private Slider customArrowAngleSlider;
    private CheckboxButton lockedCheckbox;

    private Button btnPoleHeight;
    private Button btnHighwayIcon;
    private Button btnCustomArrow;

    private int arrow, bgType, cartoucheType, lineCount, iconType, poleHeight;
    private int customArrowType;
    private boolean isPOI;

    private static final int[] ALLOWED_ANGLES = {0, 50, 90, 130, 180, 220, 270, 320};

    private static final String[] BG_NAMES = {"Fond: Vert", "Fond: Blanc", "Fond: Bleu"};
    private static final String[] CARTOUCHE_NAMES = {"Cartouche: Aucun", "D (Jaune)", "A/N (Rouge)", "C (Blanc)", "E (Vert)"};
    private static final String[] ARROW_NAMES = {"Sans flèche", "Flèche -> Droite", "Flèche <- Gauche"};
    private static final String[] HIGHWAY_ICON_NAMES = {"Logo: Aucun", "Logo: Gauche", "Logo: Droite"};
    private static final String[] CUSTOM_ARROW_NAMES = {"Flèche : Aucune", "Flèche : Gauche", "Flèche : Droite"};

    public PanneauDirectionScreen(PanneauDirectionTileEntity tile) {
        super(new StringTextComponent("Éditeur de Panneau Directionnel"));
        this.tile = tile;
        this.arrow = tile.getArrowDirection();
        this.bgType = tile.getBgType();
        this.cartoucheType = tile.getCartoucheType();
        this.lineCount = tile.getLineCount();
        this.isPOI = tile.isPointOfInterest();
        this.iconType = tile.getIconType();
        this.poleHeight = tile.getPoleHeight();
        this.customArrowType = tile.getCustomArrowType();
    }

    private int getAngleIndex(float angle) {
        int closestIndex = 0;
        float minDiff = Float.MAX_VALUE;
        for (int i = 0; i < ALLOWED_ANGLES.length; i++) {
            float diff = Math.abs(ALLOWED_ANGLES[i] - angle);
            if (diff < minDiff) {
                minDiff = diff;
                closestIndex = i;
            }
        }
        return closestIndex;
    }

    @Override
    protected void init() {
        int x = this.width / 2;
        int y = this.height / 2 - 125;

        // 1. Orientation du panneau global (0° à 360°)
        this.rotationSlider = new Slider(x - 100, y, 200, 20, new StringTextComponent("Orientation : "), new StringTextComponent("°"), 0, 360, tile.getRotationYaw(), false, true, b -> {});
        this.addButton(rotationSlider);

        // 2. Fond et Type de flèche
        this.addButton(new Button(x - 100, y + 24, 98, 20, new StringTextComponent(BG_NAMES[bgType]), b -> {
            bgType = (bgType + 1) % BG_NAMES.length;
            b.setMessage(new StringTextComponent(BG_NAMES[bgType]));
            updateVisibility();
        }));

        this.addButton(new Button(x + 2, y + 24, 98, 20, new StringTextComponent(ARROW_NAMES[arrow]), b -> {
            arrow = (arrow + 1) % ARROW_NAMES.length;
            b.setMessage(new StringTextComponent(ARROW_NAMES[arrow]));
            updateVisibility();
        }));

        // 3. Bouton Position fixe et Slider Angles
        this.btnCustomArrow = this.addButton(new Button(x - 100, y + 48, 98, 20, new StringTextComponent(CUSTOM_ARROW_NAMES[customArrowType]), b -> {
            customArrowType = (customArrowType + 1) % CUSTOM_ARROW_NAMES.length;
            b.setMessage(new StringTextComponent(CUSTOM_ARROW_NAMES[customArrowType]));
        }));

        int initialIndex = getAngleIndex(tile.getCustomArrowAngle());

        this.customArrowAngleSlider = new Slider(
                x + 2, y + 48, 98, 20,
                new StringTextComponent("Angle : "), new StringTextComponent("°"),
                0, ALLOWED_ANGLES.length - 1, initialIndex,
                false, false,
                b -> {},
                slider -> {
                    int idx = Math.max(0, Math.min(ALLOWED_ANGLES.length - 1, slider.getValueInt()));
                    slider.setMessage(new StringTextComponent("Angle : " + ALLOWED_ANGLES[idx] + "°"));
                }
        );
        this.customArrowAngleSlider.setMessage(new StringTextComponent("Angle : " + ALLOWED_ANGLES[initialIndex] + "°"));
        this.addButton(customArrowAngleSlider);

        // 4. Cartouche
        this.addButton(new Button(x - 100, y + 72, 98, 20, new StringTextComponent(CARTOUCHE_NAMES[cartoucheType]), b -> {
            cartoucheType = (cartoucheType + 1) % CARTOUCHE_NAMES.length;
            b.setMessage(new StringTextComponent(CARTOUCHE_NAMES[cartoucheType]));
        }));
        this.inputCartouche = new TextFieldWidget(this.font, x + 2, y + 72, 98, 20, new StringTextComponent(""));
        this.inputCartouche.setMaxLength(10);
        this.inputCartouche.setValue(tile.getCartoucheText());
        this.children.add(inputCartouche);

        // 5. Point d'intérêt et Lignes
        this.addButton(new Button(x - 100, y + 96, 98, 20, new StringTextComponent(isPOI ? "Type: Point d'intérêt" : "Type: Ville"), b -> {
            isPOI = !isPOI;
            b.setMessage(new StringTextComponent(isPOI ? "Type: Point d'intérêt" : "Type: Ville"));
        }));
        this.addButton(new Button(x + 2, y + 96, 98, 20, new StringTextComponent("Lignes : " + lineCount), b -> {
            lineCount = (lineCount % 3) + 1;
            b.setMessage(new StringTextComponent("Lignes : " + lineCount));
            updateVisibility();
        }));

        // 6. Hauteur du mât & Logo Autoroute
        this.btnPoleHeight = this.addButton(new Button(x - 100, y + 120, 200, 20, new StringTextComponent("Hauteur du mât : " + poleHeight + " bloc(s)"), b -> {
            poleHeight = (poleHeight % 3) + 1;
            updatePoleButtonText();
        }));

        this.btnHighwayIcon = this.addButton(new Button(x + 2, y + 120, 98, 20, new StringTextComponent(HIGHWAY_ICON_NAMES[iconType % HIGHWAY_ICON_NAMES.length]), b -> {
            iconType = (iconType + 1) % HIGHWAY_ICON_NAMES.length;
            b.setMessage(new StringTextComponent(HIGHWAY_ICON_NAMES[iconType]));
        }));

        updateVisibility();

        // 7. Lignes de texte
        this.inputLine1 = new TextFieldWidget(this.font, x - 100, y + 144, 200, 18, new StringTextComponent("Ligne 1"));
        this.inputLine1.setMaxLength(21);
        this.inputLine1.setValue(tile.getLine(0));
        this.children.add(inputLine1);

        this.inputLine2 = new TextFieldWidget(this.font, x - 100, y + 164, 200, 18, new StringTextComponent("Ligne 2"));
        this.inputLine2.setMaxLength(21);
        this.inputLine2.setValue(tile.getLine(1));
        this.children.add(inputLine2);

        this.inputLine3 = new TextFieldWidget(this.font, x - 100, y + 184, 200, 18, new StringTextComponent("Ligne 3"));
        this.inputLine3.setMaxLength(21);
        this.inputLine3.setValue(tile.getLine(2));
        this.children.add(inputLine3);

        // 8. Coche Bloqué Permanent (Gauche) et Bouton Valider (Droite)
        this.lockedCheckbox = this.addButton(new CheckboxButton(
                x - 100, y + 208, 115, 20,
                new StringTextComponent("Bloqué perm."),
                tile.isLocked()
        ));
        this.lockedCheckbox.active = tile != null && PanelLockAccess.canLock(tile.getOwnerUUID());

        this.addButton(new Button(x + 18, y + 208, 82, 20, new StringTextComponent("Valider"), b -> {
            float yaw = (float) rotationSlider.getValue();
            int idx = Math.max(0, Math.min(ALLOWED_ANGLES.length - 1, customArrowAngleSlider.getValueInt()));
            float arrowAngle = (float) ALLOWED_ANGLES[idx];

            PacketHandler.INSTANCE.sendToServer(new SavePanneauDirectionPacket(
                    tile.getBlockPos(), yaw, arrow, bgType, cartoucheType,
                    inputCartouche.getValue(), lineCount,
                    inputLine1.getValue(), inputLine2.getValue(), inputLine3.getValue(),
                    isPOI, iconType, poleHeight,
                    customArrowType, arrowAngle,
                    this.lockedCheckbox.selected() // <-- Envoi de l'état bloqué
            ));
            this.minecraft.setScreen(null);
        }));
    }

    private void updateVisibility() {
        boolean isNoArrow = (arrow == 0);
        btnCustomArrow.visible = isNoArrow;
        customArrowAngleSlider.visible = isNoArrow;

        boolean showHighway = (bgType == 2 && arrow == 0 && lineCount == 1);
        btnHighwayIcon.visible = showHighway;

        if (showHighway) {
            btnPoleHeight.setWidth(98);
        } else {
            btnPoleHeight.setWidth(200);
            iconType = 0;
            btnHighwayIcon.setMessage(new StringTextComponent(HIGHWAY_ICON_NAMES[0]));
        }
        updatePoleButtonText();
    }

    private void updatePoleButtonText() {
        if (btnHighwayIcon.visible) {
            btnPoleHeight.setMessage(new StringTextComponent("Mât : " + poleHeight + " bl."));
        } else {
            btnPoleHeight.setMessage(new StringTextComponent("Hauteur du mât : " + poleHeight + " bloc(s)"));
        }
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        drawCenteredString(matrixStack, this.font, this.title.getString(), this.width / 2, 6, 0xFFFFFF);
        inputCartouche.render(matrixStack, mouseX, mouseY, partialTicks);
        inputLine1.render(matrixStack, mouseX, mouseY, partialTicks);
        if (lineCount >= 2) inputLine2.render(matrixStack, mouseX, mouseY, partialTicks);
        if (lineCount >= 3) inputLine3.render(matrixStack, mouseX, mouseY, partialTicks);
        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }
}