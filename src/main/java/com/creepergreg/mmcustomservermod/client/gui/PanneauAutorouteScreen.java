package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.container.PanneauAutorouteContainer;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.network.PanneauAutoroutePacket;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAutorouteTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

public class PanneauAutorouteScreen extends ContainerScreen<PanneauAutorouteContainer> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraftmodde", "textures/screens/gui_panneau_autoroute.png");

    private TextFieldWidget nvF, lvF, bgF, bdF, d1F, d2F, d3F, cartF, distF;
    private boolean showDist;
    private int type = 1;

    public PanneauAutorouteScreen(PanneauAutorouteContainer container, PlayerInventory inv, ITextComponent title) {
        super(container, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 220;
    }

    @Override
    protected void init() {
        super.init();
        this.minecraft.keyboardHandler.setSendRepeatsToGui(true);
        PanneauAutorouteTileEntity te = (PanneauAutorouteTileEntity) this.minecraft.level.getBlockEntity(this.menu.pos);

        int x = this.leftPos + 10;
        // Champs numériques (droite)
        nvF = new TextFieldWidget(font, leftPos + 120, topPos + 30, 40, 14, new StringTextComponent(""));
        lvF = new TextFieldWidget(font, leftPos + 120, topPos + 45, 40, 14, new StringTextComponent(""));
        bgF = new TextFieldWidget(font, leftPos + 120, topPos + 60, 40, 14, new StringTextComponent(""));
        bdF = new TextFieldWidget(font, leftPos + 120, topPos + 75, 40, 14, new StringTextComponent(""));

        // Destinations (bas)
        d1F = new TextFieldWidget(font, x, topPos + 110, 155, 14, new StringTextComponent(""));
        d2F = new TextFieldWidget(font, x, topPos + 125, 155, 14, new StringTextComponent(""));
        d3F = new TextFieldWidget(font, x, topPos + 140, 155, 14, new StringTextComponent(""));

        // Cartouche & Distance
        cartF = new TextFieldWidget(font, x, topPos + 170, 40, 14, new StringTextComponent(""));
        // Optionnel : remet le texte en blanc dès qu'on tape dedans
        cartF.setResponder(s -> cartF.setTextColor(0xFFFFFF));

        distF = new TextFieldWidget(font, x + 50, topPos + 170, 40, 14, new StringTextComponent(""));

        if (te != null) {
            nvF.setValue(String.valueOf(te.getNbVoies()));
            lvF.setValue(String.valueOf(te.getLargeurVoie()));
            bgF.setValue(String.valueOf(te.getBauGauche()));
            bdF.setValue(String.valueOf(te.getBauDroite()));
            d1F.setValue(te.getDest1());
            d2F.setValue(te.getDest2());
            d3F.setValue(te.getDest3());
            cartF.setValue(te.getCartouche());
            distF.setValue(String.valueOf(te.getDistance()));
            this.showDist = te.isShowDist();
            this.type = te.getPanneauType();
        }

        this.addWidget(nvF); this.addWidget(lvF); this.addWidget(bgF); this.addWidget(bdF);
        this.addWidget(d1F); this.addWidget(d2F); this.addWidget(d3F);
        this.addWidget(cartF); this.addWidget(distF);

        this.addButton(new Button(leftPos + 38, topPos + 195, 100, 20, new StringTextComponent("CONSTRUIRE"), b -> {
            saveAndSend();
            // Ne mettez pas "this.onClose()" ici, car saveAndSend s'en occupe
            // uniquement si les données sont valides !
        }));
    }

    private void saveAndSend() {
        boolean hasError = false;
        String cartValue = cartF.getValue().trim();

        // 1. Validation de la Cartouche (1 lettre + au moins 1 chiffre)
        if (!cartValue.matches("^[a-zA-Z][0-9]+$")) {
            cartF.setTextColor(0xFF5555); // Rouge clair (Minecraft error color)
            hasError = true;
        }

        try {
            // 2. Validation des autres champs numériques
            // On parse tout pour vérifier la validité
            int nv = Integer.parseInt(nvF.getValue());
            int lv = Integer.parseInt(lvF.getValue());
            int bg = Integer.parseInt(bgF.getValue());
            int bd = Integer.parseInt(bdF.getValue());
            int dist = Integer.parseInt(distF.getValue());

            // Si la cartouche est bonne, on envoie
            if (!hasError) {
                PacketHandler.INSTANCE.sendToServer(new PanneauAutoroutePacket(
                        menu.pos, type, nv, lv, bg, bd, d1F.getValue(), d2F.getValue(), d3F.getValue(), cartValue, dist, dist > 0
                ));
                this.onClose(); // On ferme le GUI uniquement si tout est correct
            }

        } catch (NumberFormatException e) {
            // Si un des champs numériques est vide ou contient des lettres
            // On peut marquer tous les champs suspects en rouge
            if (!isNumeric(nvF.getValue())) nvF.setTextColor(0xFF5555);
            if (!isNumeric(lvF.getValue())) lvF.setTextColor(0xFF5555);
            if (!isNumeric(bgF.getValue())) bgF.setTextColor(0xFF5555);
            if (!isNumeric(bdF.getValue())) bdF.setTextColor(0xFF5555);
            if (!isNumeric(distF.getValue())) distF.setTextColor(0xFF5555);
        }
    }

    // Petite méthode utilitaire à ajouter en bas de votre classe
    private boolean isNumeric(String str) {
        try {
            Integer.parseInt(str);
            return true;
        } catch(NumberFormatException e){
            return false;
        }
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float pt) {
        renderBackground(ms);
        super.render(ms, mouseX, mouseY, pt);
        nvF.render(ms, mouseX, mouseY, pt); lvF.render(ms, mouseX, mouseY, pt);
        bgF.render(ms, mouseX, mouseY, pt); bdF.render(ms, mouseX, mouseY, pt);
        d1F.render(ms, mouseX, mouseY, pt); d2F.render(ms, mouseX, mouseY, pt);
        d3F.render(ms, mouseX, mouseY, pt); cartF.render(ms, mouseX, mouseY, pt);
        distF.render(ms, mouseX, mouseY, pt);
        renderTooltip(ms, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(MatrixStack ms, int mouseX, int mouseY) {
        font.draw(ms, "Géométrie", 10, 20, 0x404040);
        font.draw(ms, "Voies / Largeur", 10, 33, 0x666666);
        font.draw(ms, "BAU G / D", 10, 63, 0x666666);
        font.draw(ms, "Destinations (Libres)", 10, 100, 0x404040);
        font.draw(ms, "Cartouche / Dist.", 10, 160, 0x404040);
    }

    @Override
    protected void renderBg(MatrixStack ms, float pt, int mx, int my) {
        RenderSystem.color4f(1,1,1,1);
        minecraft.getTextureManager().bind(TEXTURE);
        blit(ms, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Si la touche est Echap (256), on ferme normalement le GUI
        if (keyCode == 256) {
            this.minecraft.player.closeContainer();
            return true;
        }

        // On vérifie si l'un des champs de texte est focalisé (isFocused)
        // canConsumeInput() est une méthode pratique qui vérifie si le champ est focus et éditable
        if (nvF.canConsumeInput() || lvF.canConsumeInput() || bgF.canConsumeInput() ||
                bdF.canConsumeInput() || d1F.canConsumeInput() || d2F.canConsumeInput() ||
                d3F.canConsumeInput() || cartF.canConsumeInput() || distF.canConsumeInput()) {

            // Si la touche pressée correspond à la touche d'inventaire (par défaut 'E')
            if (this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                return true; // On retourne true pour dire que l'événement est géré, donc le GUI ne se ferme pas
            }
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}