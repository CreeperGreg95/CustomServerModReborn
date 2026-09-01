package com.creepergreg.mmcustomservermod.client.gui;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.network.SavePanneauDirectionPacket;
import com.creepergreg.mmcustomservermod.tileentity.PanneauDirectionTileEntity;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.client.gui.widget.Slider;

public class PanneauDirectionScreen extends Screen {
    private final PanneauDirectionTileEntity tile;

    private TextFieldWidget inputCartouche;
    private TextFieldWidget inputLine1, inputLine2, inputLine3;
    private Slider rotationSlider;

    private int arrow, bgType, cartoucheType, lineCount, iconType, poleHeight;
    private boolean isPOI;

    private static final String[] BG_NAMES = {"Fond: Vert", "Fond: Blanc", "Fond: Bleu"};
    private static final String[] CARTOUCHE_NAMES = {"Cartouche: Aucun", "D (Jaune)", "A/N (Rouge)", "C (Blanc)", "E (Vert)"};
    private static final String[] ARROW_NAMES = {"Sans flèche", "Flèche -> Droite", "Flèche <- Gauche"};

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
    }

    @Override
    protected void init() {
        int x = this.width / 2;
        int y = this.height / 2 - 110;

        // 1. Slider d'angle (0° à 360°)
        this.rotationSlider = new Slider(x - 100, y, 200, 20, new StringTextComponent("Orientation : "), new StringTextComponent("°"), 0, 360, tile.getRotationYaw(), false, true, b -> {});
        this.addButton(rotationSlider);

        // 2. Boutons Fond et Flèche
        this.addButton(new Button(x - 100, y + 24, 98, 20, new StringTextComponent(BG_NAMES[bgType]), b -> {
            bgType = (bgType + 1) % BG_NAMES.length;
            b.setMessage(new StringTextComponent(BG_NAMES[bgType]));
        }));

        this.addButton(new Button(x + 2, y + 24, 98, 20, new StringTextComponent(ARROW_NAMES[arrow]), b -> {
            arrow = (arrow + 1) % ARROW_NAMES.length;
            b.setMessage(new StringTextComponent(ARROW_NAMES[arrow]));
        }));

        // 3. Cartouche
        this.addButton(new Button(x - 100, y + 48, 98, 20, new StringTextComponent(CARTOUCHE_NAMES[cartoucheType]), b -> {
            cartoucheType = (cartoucheType + 1) % CARTOUCHE_NAMES.length;
            b.setMessage(new StringTextComponent(CARTOUCHE_NAMES[cartoucheType]));
        }));
        this.inputCartouche = new TextFieldWidget(this.font, x + 2, y + 48, 98, 20, new StringTextComponent(""));
        this.inputCartouche.setValue(tile.getCartoucheText());
        this.children.add(inputCartouche);

        // 4. Style Ville / Point d'intérêt et Nombre de lignes
        this.addButton(new Button(x - 100, y + 72, 98, 20, new StringTextComponent(isPOI ? "Type: Point d'intérêt" : "Type: Ville"), b -> {
            isPOI = !isPOI;
            b.setMessage(new StringTextComponent(isPOI ? "Type: Point d'intérêt" : "Type: Ville"));
        }));
        this.addButton(new Button(x + 2, y + 72, 98, 20, new StringTextComponent("Lignes : " + lineCount), b -> {
            lineCount = (lineCount % 3) + 1;
            b.setMessage(new StringTextComponent("Lignes : " + lineCount));
        }));

        // 🟢 5. Bouton Hauteur du mât (1, 2 ou 3 blocs)
        this.addButton(new Button(x - 100, y + 96, 200, 20, new StringTextComponent("Hauteur du mât : " + poleHeight + " bloc(s)"), b -> {
            poleHeight = (poleHeight % 3) + 1;
            b.setMessage(new StringTextComponent("Hauteur du mât : " + poleHeight + " bloc(s)"));
        }));

        // 6. Champs textes
        this.inputLine1 = new TextFieldWidget(this.font, x - 100, y + 120, 200, 18, new StringTextComponent("Ligne 1"));
        this.inputLine1.setValue(tile.getLine(0));
        this.children.add(inputLine1);

        this.inputLine2 = new TextFieldWidget(this.font, x - 100, y + 140, 200, 18, new StringTextComponent("Ligne 2"));
        this.inputLine2.setValue(tile.getLine(1));
        this.children.add(inputLine2);

        this.inputLine3 = new TextFieldWidget(this.font, x - 100, y + 160, 200, 18, new StringTextComponent("Ligne 3"));
        this.inputLine3.setValue(tile.getLine(2));
        this.children.add(inputLine3);

        // 7. Bouton Valider
        this.addButton(new Button(x - 100, y + 185, 200, 20, new StringTextComponent("Valider"), b -> {
            float yaw = (float) rotationSlider.getValue();
            PacketHandler.INSTANCE.sendToServer(new SavePanneauDirectionPacket(
                    tile.getBlockPos(), yaw, arrow, bgType, cartoucheType,
                    inputCartouche.getValue(), lineCount,
                    inputLine1.getValue(), inputLine2.getValue(), inputLine3.getValue(),
                    isPOI, iconType, poleHeight
            ));
            this.minecraft.setScreen(null);
        }));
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