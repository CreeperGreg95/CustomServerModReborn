package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.container.PanneauRueContainer;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.tileentity.PanneauRueTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

import java.util.Arrays;
import java.util.List;

public class PanneauRueScreen extends ContainerScreen<PanneauRueContainer> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("minecraftmodde", "textures/screens/gui_panneau_rue_roubaix.png");

    // ── Palette de couleurs ───────────────────────────────────────────────────
    // 8 couleurs proposées (code Minecraft → RGB pour rendu dans le GUI)
    private static final char[] PALETTE     = { 'f',      'e',      '6',      'c',      'b',      'a',      '9',      '7'      };
    private static final int[]  PALETTE_RGB = { 0xFFFFFF, 0xFFFF55, 0xFFAA00, 0xFF5555, 0x55FFFF, 0x55FF55, 0x5555FF, 0xAAAAAA };
    private static final String[] PALETTE_NAMES = { "Blanc", "Jaune", "Or", "Rouge", "Cyan", "Vert", "Bleu", "Gris" };

    private static final int SWATCH = 10; // largeur/hauteur d'un carré de couleur
    private static final int GAP    = 2;  // espace entre deux carrés

    // ── Couleurs ──────────────────────────────────────────────────────────────
    private static final int COLOR_TITLE      = 0xFFFFFF;
    private static final int COLOR_LABEL      = 0x404040;
    private static final int COLOR_LOCKED_ON  = 0xC0392B;
    private static final int COLOR_LOCKED_OFF = 0x666666;

    // ── Tooltip du bouton [?] ─────────────────────────────────────────────────
    private static final List<ITextComponent> INFO_TOOLTIP = Arrays.asList(
            new StringTextComponent("\u00a76Bloqué permanent"),
            new StringTextComponent("\u00a77Une fois activé, ce panneau ne pourra"),
            new StringTextComponent("\u00a77plus être modifié par personne,"),
            new StringTextComponent("\u00a77sauf par \u00a7fcelui qui l'a posé\u00a77,"),
            new StringTextComponent("\u00a77via un \u00a7foutil spécial\u00a77 (à venir).")
    );

    // ── Widgets ───────────────────────────────────────────────────────────────
    private TextFieldWidget cityNameField;
    private TextFieldWidget roadNameField;
    private boolean isPermaLocked;

    // Couleurs sélectionnées pour chaque champ (code Minecraft)
    private char cityColor = 'f';
    private char roadColor = 'f';

    // Positions absolues (écran) — calculées dans init()
    private int paletteX;
    private int cityPaletteY;
    private int roadPaletteY;
    private int checkboxX, checkboxY;
    private static final int CB = 9;
    private int helpBtnX, helpBtnY;
    private static final int HELP_W = 10, HELP_H = 10;

    // ─────────────────────────────────────────────────────────────────────────

    public PanneauRueScreen(PanneauRueContainer container,
                            PlayerInventory inv, ITextComponent title) {
        super(container, inv, title);
        this.imageWidth  = 176;
        this.imageHeight = 200; // plus haut pour les palettes de couleur
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  INIT
    // ══════════════════════════════════════════════════════════════════════════

    @Override
    protected void init() {
        super.init();
        this.minecraft.keyboardHandler.setSendRepeatsToGui(true);

        // ── Champs de saisie ─────────────────────────────────────────────────
        this.cityNameField = new TextFieldWidget(this.font,
                this.leftPos + 10, this.topPos + 36, 155, 16, new StringTextComponent(""));
        this.roadNameField = new TextFieldWidget(this.font,
                this.leftPos + 10, this.topPos + 80, 155, 16, new StringTextComponent(""));
        this.cityNameField.setMaxLength(32);
        this.roadNameField.setMaxLength(32);

        // ── Chargement depuis la TileEntity ──────────────────────────────────
        PanneauRueTileEntity te =
                (PanneauRueTileEntity) this.minecraft.level.getBlockEntity(this.menu.pos);
        if (te != null) {
            // Texte brut potentiellement préfixé par §X
            String rawCity = te.getCityName();
            String rawRoad = te.getRoadName();

            // Parse et retire le préfixe couleur si présent
            if (rawCity.length() >= 2 && rawCity.charAt(0) == '\u00a7') {
                cityColor = rawCity.charAt(1);
                rawCity   = rawCity.substring(2);
            }
            if (rawRoad.length() >= 2 && rawRoad.charAt(0) == '\u00a7') {
                roadColor = rawRoad.charAt(1);
                rawRoad   = rawRoad.substring(2);
            }

            this.cityNameField.setValue(rawCity);
            this.roadNameField.setValue(rawRoad);
            this.isPermaLocked = te.isPermaLocked();
        }

        // Applique la couleur sélectionnée dans les widgets
        applyFieldColors();

        this.addWidget(this.cityNameField);
        this.addWidget(this.roadNameField);

        // ── Positions des palettes (absolues) ────────────────────────────────
        this.paletteX    = this.leftPos + 10;
        this.cityPaletteY = this.topPos + 55;
        this.roadPaletteY = this.topPos + 99;

        // ── Checkbox et [?] ──────────────────────────────────────────────────
        this.checkboxX = this.leftPos + 10;
        this.checkboxY = this.topPos + 136;
        this.helpBtnX  = this.leftPos + 130;
        this.helpBtnY  = this.topPos + 136;

        // ── Bouton Enregistrer ────────────────────────────────────────────────
        this.addButton(new Button(
                this.leftPos + 55, this.topPos + 168, 66, 20,
                new StringTextComponent("Enregistrer"),
                b -> {
                    // Préfixe §X ajouté avant l'envoi au serveur
                    String cityText = "\u00a7" + cityColor + cityNameField.getValue();
                    String roadText = "\u00a7" + roadColor + roadNameField.getValue();
                    PacketHandler.INSTANCE.sendToServer(new PacketHandler.PanneauPacket(
                            this.menu.pos, cityText, roadText, isPermaLocked));
                    this.onClose();
                }
        ));
    }

    /** Met à jour la couleur de texte des deux widgets selon la sélection. */
    private void applyFieldColors() {
        cityNameField.setTextColor(paletteRGB(cityColor));
        roadNameField.setTextColor(paletteRGB(roadColor));
    }

    /** Retourne la valeur RGB pour un code couleur Minecraft (ex: 'f' → 0xFFFFFF). */
    private int paletteRGB(char code) {
        for (int i = 0; i < PALETTE.length; i++) {
            if (PALETTE[i] == code) return PALETTE_RGB[i];
        }
        return 0xFFFFFF;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  RENDU PRINCIPAL
    // ══════════════════════════════════════════════════════════════════════════

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(ms);
        super.render(ms, mouseX, mouseY, partialTicks);

        this.cityNameField.render(ms, mouseX, mouseY, partialTicks);
        this.roadNameField.render(ms, mouseX, mouseY, partialTicks);

        // Palettes de couleurs
        renderPalette(ms, mouseX, mouseY, paletteX, cityPaletteY, cityColor);
        renderPalette(ms, mouseX, mouseY, paletteX, roadPaletteY, roadColor);

        // Tooltip du swatch survolé
        renderSwatchTooltip(ms, mouseX, mouseY);

        // Checkbox
        renderCheckbox(ms, mouseX, mouseY);

        // Tooltip du [?]
        if (isHoveringHelp(mouseX, mouseY)) {
            this.renderComponentTooltip(ms, INFO_TOOLTIP, mouseX, mouseY);
        }

        this.renderTooltip(ms, mouseX, mouseY);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  LABELS  (coords relatives au panneau)
    // ══════════════════════════════════════════════════════════════════════════

    @Override
    protected void renderLabels(MatrixStack ms, int mouseX, int mouseY) {
        // Titre
        String title = "Panneau de rue";
        this.font.draw(ms, title,
                (float)(this.imageWidth / 2 - this.font.width(title) / 2), 7f, COLOR_TITLE);

        // Labels des champs
        this.font.draw(ms, "Nom de la ville :", 10, 26, COLOR_LABEL);
        this.font.draw(ms, "Nom de la rue :",   10, 70, COLOR_LABEL);

        // Séparateur
        this.font.draw(ms, "- - - - - - - - - - - - - - - - - -", 10, 122, 0xAAAAAA);

        // Label checkbox
        int lblColor = isPermaLocked ? COLOR_LOCKED_ON : COLOR_LOCKED_OFF;
        this.font.draw(ms, "Bloqué permanent", 25, 137, lblColor);

        // Bouton [?]
        int hx = helpBtnX - this.leftPos;
        int hy = helpBtnY - this.topPos;
        fill(ms, hx - 1, hy - 1, hx + HELP_W + 1, hy + HELP_H + 1, 0xFF555555);
        fill(ms, hx,     hy,     hx + HELP_W,     hy + HELP_H,     0xFF222222);
        this.font.draw(ms, "\u00a7e?", hx + 2, hy + 1, 0xFFFFFF);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  FOND
    // ══════════════════════════════════════════════════════════════════════════

    @Override
    protected void renderBg(MatrixStack ms, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1, 1, 1, 1);
        this.minecraft.getTextureManager().bind(TEXTURE);
        this.blit(ms, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // Barre de titre
        fill(ms, leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + 20, 0xFF2C2C2C);

        // Fond + bordure de la zone verrou
        int zoneBg     = isPermaLocked ? 0x25C0392B : 0x15000000;
        int zoneBorder = isPermaLocked ? 0xAAC0392B : 0x55888888;
        fill(ms, leftPos + 6, topPos + 128, leftPos + 170, topPos + 152, zoneBg);
        fill(ms, leftPos + 6,  topPos + 128, leftPos + 170, topPos + 129, zoneBorder);
        fill(ms, leftPos + 6,  topPos + 151, leftPos + 170, topPos + 152, zoneBorder);
        fill(ms, leftPos + 6,  topPos + 128, leftPos + 7,   topPos + 152, zoneBorder);
        fill(ms, leftPos + 169,topPos + 128, leftPos + 170, topPos + 152, zoneBorder);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PALETTE DE COULEURS
    // ══════════════════════════════════════════════════════════════════════════

    private void renderPalette(MatrixStack ms, int mouseX, int mouseY,
                               int x, int y, char selected) {
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = x + i * (SWATCH + GAP);

            // Carré de couleur
            fill(ms, sx, y, sx + SWATCH, y + SWATCH, 0xFF000000 | PALETTE_RGB[i]);

            // Bordure blanche si sélectionné
            if (PALETTE[i] == selected) {
                fill(ms, sx - 1,         y - 1,        sx + SWATCH + 1, y,            0xFFFFFFFF);
                fill(ms, sx - 1,         y + SWATCH,   sx + SWATCH + 1, y + SWATCH + 1, 0xFFFFFFFF);
                fill(ms, sx - 1,         y - 1,        sx,              y + SWATCH + 1, 0xFFFFFFFF);
                fill(ms, sx + SWATCH,    y - 1,        sx + SWATCH + 1, y + SWATCH + 1, 0xFFFFFFFF);
            }

            // Surbrillance au survol
            if (mouseX >= sx && mouseX < sx + SWATCH
                    && mouseY >= y  && mouseY < y  + SWATCH) {
                fill(ms, sx, y, sx + SWATCH, y + SWATCH, 0x55FFFFFF);
            }
        }
    }

    /** Affiche le nom de la couleur survolée dans un tooltip. */
    private void renderSwatchTooltip(MatrixStack ms, int mouseX, int mouseY) {
        for (int pass = 0; pass < 2; pass++) {
            int y = (pass == 0) ? cityPaletteY : roadPaletteY;
            for (int i = 0; i < PALETTE.length; i++) {
                int sx = paletteX + i * (SWATCH + GAP);
                if (mouseX >= sx && mouseX < sx + SWATCH
                        && mouseY >= y  && mouseY < y  + SWATCH) {
                    this.renderComponentTooltip(ms,
                            java.util.Collections.singletonList(
                                    new StringTextComponent(PALETTE_NAMES[i])),
                            mouseX, mouseY);
                    return;
                }
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  CHECKBOX
    // ══════════════════════════════════════════════════════════════════════════

    private void renderCheckbox(MatrixStack ms, int mouseX, int mouseY) {
        boolean hovered = isHoveringCheckbox(mouseX, mouseY);

        int borderCol = isPermaLocked ? 0xFFC0392B : (hovered ? 0xFF999999 : 0xFF666666);
        fill(ms, checkboxX, checkboxY, checkboxX + CB, checkboxY + CB, borderCol);

        int innerCol = isPermaLocked ? 0xFFC0392B : 0xFFD8D8D8;
        fill(ms, checkboxX + 1, checkboxY + 1, checkboxX + CB - 1, checkboxY + CB - 1, innerCol);

        if (isPermaLocked) {
            int ck = 0xFFFFFFFF;
            fill(ms, checkboxX+2, checkboxY+5, checkboxX+3, checkboxY+7, ck);
            fill(ms, checkboxX+3, checkboxY+6, checkboxX+4, checkboxY+8, ck);
            fill(ms, checkboxX+3, checkboxY+5, checkboxX+4, checkboxY+7, ck);
            fill(ms, checkboxX+4, checkboxY+4, checkboxX+5, checkboxY+6, ck);
            fill(ms, checkboxX+5, checkboxY+3, checkboxX+6, checkboxY+5, ck);
            fill(ms, checkboxX+6, checkboxY+2, checkboxX+7, checkboxY+4, ck);
        }

        if (hovered) {
            fill(ms, checkboxX, checkboxY, checkboxX + CB, checkboxY + CB, 0x22FFFFFF);
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  INTERACTIONS SOURIS
    // ══════════════════════════════════════════════════════════════════════════

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int mx = (int) mouseX, my = (int) mouseY;

            // Clic sur un swatch de la palette "ville"
            char c = clickedSwatch(mx, my, paletteX, cityPaletteY);
            if (c != 0) {
                cityColor = c;
                cityNameField.setTextColor(paletteRGB(c));
                return true;
            }

            // Clic sur un swatch de la palette "rue"
            c = clickedSwatch(mx, my, paletteX, roadPaletteY);
            if (c != 0) {
                roadColor = c;
                roadNameField.setTextColor(paletteRGB(c));
                return true;
            }

            // Clic sur la checkbox ou son label
            if (isHoveringCheckbox(mx, my) || isHoveringLabel(mx, my)) {
                net.minecraft.tileentity.TileEntity tile = this.minecraft.level.getBlockEntity(this.menu.pos);
                if (tile instanceof PanneauRueTileEntity && PanelLockAccess.canLock(((PanneauRueTileEntity) tile).getOwnerUUID())) isPermaLocked = !isPermaLocked;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Retourne le char de couleur si un swatch est cliqué, sinon 0. */
    private char clickedSwatch(int mx, int my, int x, int y) {
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = x + i * (SWATCH + GAP);
            if (mx >= sx && mx < sx + SWATCH && my >= y && my < y + SWATCH) {
                return PALETTE[i];
            }
        }
        return 0;
    }

    // ── Détection de survol ───────────────────────────────────────────────────

    private boolean isHoveringCheckbox(int mx, int my) {
        return mx >= checkboxX && mx < checkboxX + CB
                && my >= checkboxY && my < checkboxY + CB;
    }

    private boolean isHoveringLabel(int mx, int my) {
        int lx = checkboxX + CB + 3, ly = checkboxY;
        return mx >= lx && mx < lx + 100 && my >= ly && my < ly + CB;
    }

    private boolean isHoveringHelp(int mx, int my) {
        return mx >= helpBtnX && mx < helpBtnX + HELP_W
                && my >= helpBtnY && my < helpBtnY + HELP_H;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  CLAVIER  — fix touche E (et toutes les autres lettres)
    // ══════════════════════════════════════════════════════════════════════════

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // ECHAP → ferme toujours, même si une textbox est active
        if (keyCode == 256) {
            this.minecraft.player.closeContainer();
            return true;
        }

        // Si une textbox est active, on lui passe la touche ET on consomme
        // l'événement pour éviter que E/I/etc. ferment le GUI ou ouvrent
        // l'inventaire pendant la saisie.
        if (cityNameField.isFocused()) {
            cityNameField.keyPressed(keyCode, scanCode, modifiers);
            return true; // consomme toujours
        }
        if (roadNameField.isFocused()) {
            roadNameField.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /**
     * charTyped est appelé par Minecraft pour les caractères "imprimables"
     * (lettres, chiffres, symboles). Il faut le rediriger vers la textbox active,
     * sinon les caractères n'apparaissent pas quand une textbox a le focus.
     */
    @Override
    public boolean charTyped(char c, int modifiers) {
        if (cityNameField.isFocused()) return cityNameField.charTyped(c, modifiers);
        if (roadNameField.isFocused()) return roadNameField.charTyped(c, modifiers);
        return super.charTyped(c, modifiers);
    }
}