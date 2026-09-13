package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.logic.ImageApiService;
import com.creepergreg.mmcustomservermod.logic.ImageData;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.network.SaveScreenDataPacket;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.list.ExtendedList;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;

public class ScreenConfigScreen extends Screen {
    private final ScreenTileEntity tileEntity;

    private ImageListWidget imageListWidget;
    private TextFieldWidget widthField;
    private TextFieldWidget heightField;
    private DepthSlider depthSlider;
    private Button validateButton;

    private ImageData selectedImage = null;
    private String statusMessage = "Chargement des images...";

    public ScreenConfigScreen(ScreenTileEntity tileEntity) {
        super(new StringTextComponent("Sélection d'affichage"));
        this.tileEntity = tileEntity;
    }

    @Override
    protected void init() {
        super.init();
        int midX = this.width / 2;

        // 1. Liste des images (occupe tout le centre de l'écran)
        this.imageListWidget = new ImageListWidget(this.minecraft, this.width, this.height - 90, 30, this.height - 60, 24);
        this.children.add(this.imageListWidget);

        // 2. Contrôles du bas (Largeur, Hauteur, Profondeur, Valider, Annuler)
        int totalW = 300;
        int startX = midX - (totalW / 2);
        int bottomY = this.height - 52;

        // Champ L (Largeur)
        this.widthField = new TextFieldWidget(this.font, startX + 14, bottomY, 32, 18, new StringTextComponent("Largeur"));
        this.widthField.setValue(String.valueOf(tileEntity.getDisplayWidth()));
        this.children.add(this.widthField);

        // Champ H (Hauteur)
        this.heightField = new TextFieldWidget(this.font, startX + 60, bottomY, 32, 18, new StringTextComponent("Hauteur"));
        this.heightField.setValue(String.valueOf(tileEntity.getDisplayHeight()));
        this.children.add(this.heightField);

        // Slider Profondeur (1 à 16)
        this.depthSlider = new DepthSlider(startX + 100, bottomY, 75, 18, tileEntity.getDepthOffset());
        this.addButton(this.depthSlider);

        // Bouton Valider
        this.validateButton = this.addButton(new Button(startX + 180, bottomY, 56, 18, new StringTextComponent("Valider"), b -> {
            saveAndClose();
        }));
        this.validateButton.active = false;

        // Bouton Annuler
        this.addButton(new Button(startX + 240, bottomY, 56, 18, new StringTextComponent("Annuler"), b -> {
            this.onClose();
        }));

        loadImagesFromApi();
    }

    private void loadImagesFromApi() {
        String pseudo = this.minecraft.player.getGameProfile().getName();
        this.statusMessage = "Chargement des images...";

        ImageApiService.fetchImagesForPlayer(pseudo).thenAccept(images -> {
            this.minecraft.execute(() -> {
                this.imageListWidget.resetEntries();

                if (images == null || images.isEmpty()) {
                    this.statusMessage = "Aucune image disponible sur le site.";
                } else {
                    this.statusMessage = "";
                    for (ImageData img : images) {
                        if (!img.isPrivate() || img.getAuthor().equalsIgnoreCase(pseudo)) {
                            this.imageListWidget.addImageEntry(img);

                            if (img.getUrl().equals(tileEntity.getImageUrl())) {
                                setSelectedImage(img);
                            }
                        }
                    }
                }
            });
        });
    }

    public void setSelectedImage(ImageData image) {
        this.selectedImage = image;
        this.validateButton.active = (image != null);
    }

    private void saveAndClose() {
        if (selectedImage == null) return;

        try {
            float width = Float.parseFloat(this.widthField.getValue());
            float height = Float.parseFloat(this.heightField.getValue());
            int depth = this.depthSlider.getDepthValue();

            // 1. ACTIVE LE BOUCLIER SUR LE CLIENT INSTANTANÉMENT
            tileEntity.setLastConfiguredTime(System.currentTimeMillis());

            // 2. Envoie au serveur
            PacketHandler.INSTANCE.sendToServer(new SaveScreenDataPacket(
                    tileEntity.getBlockPos(),
                    selectedImage.getUrl(),
                    selectedImage.getAuthor(),
                    selectedImage.isPrivate(),
                    width,
                    height,
                    depth
            ));

            // 3. Relâche tous les clics
            this.minecraft.options.keyAttack.setDown(false);
            net.minecraft.client.settings.KeyBinding.set(this.minecraft.options.keyAttack.getKey(), false);
            net.minecraft.client.settings.KeyBinding.releaseAll();

            this.onClose();
        } catch (NumberFormatException e) {
            this.statusMessage = "Erreur : dimensions invalides.";
        }
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);

        this.imageListWidget.render(matrixStack, mouseX, mouseY, partialTicks);
        drawCenteredString(matrixStack, this.font, this.title, this.width / 2, 10, 0xFFFFFF);

        int totalW = 300;
        int startX = (this.width / 2) - (totalW / 2);
        int bottomY = this.height - 52;

        // Labels L et H
        drawString(matrixStack, this.font, "L", startX, bottomY + 5, 0xAAAAAA);
        drawString(matrixStack, this.font, "H", startX + 48, bottomY + 5, 0xAAAAAA);

        // Résumé de la sélection en bas
        if (selectedImage != null) {
            String label = "Sélectionné : " + font.plainSubstrByWidth(selectedImage.getFilename(), this.width - 150) + " (par " + selectedImage.getAuthor() + ")";
            drawCenteredString(matrixStack, this.font, label, this.width / 2, this.height - 24, 0x55FF55);
        } else if (!statusMessage.isEmpty()) {
            drawCenteredString(matrixStack, this.font, statusMessage, this.width / 2, this.height / 2, 0xFFAA00);
        }

        this.widthField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.heightField.render(matrixStack, mouseX, mouseY, partialTicks);

        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }

    // ==========================================
    // SLIDER PROFONDEUR
    // ==========================================
    public static class DepthSlider extends AbstractSlider {
        private int depthValue;

        public DepthSlider(int x, int y, int width, int height, int initialValue) {
            super(x, y, width, height, StringTextComponent.EMPTY, (initialValue - 1) / 15.0D);
            this.depthValue = Math.max(1, Math.min(16, initialValue));
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(new StringTextComponent("Prof: " + this.depthValue + "/16"));
        }

        @Override
        protected void applyValue() {
            this.depthValue = (int) Math.round(this.value * 15.0D) + 1;
        }

        public int getDepthValue() {
            return this.depthValue;
        }
    }

    // ==========================================
    // LISTE DES IMAGES (AFFICHAGE PROPRE)
    // ==========================================
    public class ImageListWidget extends ExtendedList<ImageListWidget.ImageEntry> {

        public ImageListWidget(Minecraft mc, int width, int height, int top, int bottom, int itemHeight) {
            super(mc, width, height, top, bottom, itemHeight);
        }

        public void resetEntries() {
            this.clearEntries();
        }

        public void addImageEntry(ImageData image) {
            this.addEntry(new ImageEntry(image));
        }

        @Override
        public int getRowWidth() {
            return 310;
        }

        public class ImageEntry extends ExtendedList.AbstractListEntry<ImageEntry> {
            private final ImageData data;

            public ImageEntry(ImageData data) {
                this.data = data;
            }

            @Override
            public void render(MatrixStack matrixStack, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean isHovered, float partialTicks) {
                // 1. Badge [PUBLIC] ou [PRIVÉ] à gauche
                String badge = data.isPrivate() ? "[PRIVÉ] " : "[PUBLIC] ";
                int badgeColor = data.isPrivate() ? 0xFFAA00 : 0x55FF55;
                drawString(matrixStack, font, badge, left + 4, top + 7, badgeColor);

                int badgeW = font.width(badge);

                // 2. Auteur aligné proprement sur la droite de la ligne
                String authorText = TextFormatting.GRAY + "par " + TextFormatting.WHITE + data.getAuthor();
                int authorW = font.width(authorText);
                int authorX = left + width - authorW - 6;
                drawString(matrixStack, font, authorText, authorX, top + 7, 0xAAAAAA);

                // 3. Nom de l'image au milieu (tronqué pour ne jamais chevaucher le nom de l'auteur)
                int maxTitleW = (authorX - 8) - (left + 4 + badgeW);
                String cleanTitle = font.plainSubstrByWidth(data.getFilename(), maxTitleW);
                int titleColor = (selectedImage == data) ? 0xFFFF55 : (isHovered ? 0xFFFFAA : 0xFFFFFF);
                drawString(matrixStack, font, cleanTitle, left + 4 + badgeW, top + 7, titleColor);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                // Clic direct sur la ligne pour sélectionner l'image
                setSelected(this);
                setSelectedImage(this.data);
                return true;
            }
        }
    }
}