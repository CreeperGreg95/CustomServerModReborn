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
import net.minecraft.client.gui.widget.button.CheckboxButton;
import net.minecraft.client.gui.widget.list.ExtendedList;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;

public class ScreenConfigScreen extends Screen {
    private final ScreenTileEntity tileEntity;

    private ImageListWidget imageListWidget;
    private boolean motoTab;
    private Button unlinkButton;
    private TextFieldWidget widthField;
    private TextFieldWidget heightField;
    private DepthSlider depthSlider;
    private CheckboxButton lockedCheckbox;
    private Button validateButton;

    private ImageData selectedImage = null;
    private String statusMessage = "Chargement des images...";
    private boolean statusIsError = false;

    public ScreenConfigScreen(ScreenTileEntity tileEntity) {
        super(new StringTextComponent("Sélection d'affichage"));
        this.tileEntity = tileEntity;
        this.motoTab = tileEntity.isBroadcastMode();
    }

    @Override
    protected void init() {
        super.init();
        int midX = this.width / 2;

        // 3e argument = this.height (hauteur totale de l'écran) pour que le masque bas recouvre bien le débordement
        // y1 = this.height - 84 pour laisser une marge nette au-dessus de "Bloquer définitivement"
        this.imageListWidget = new ImageListWidget(this.minecraft, this.width, this.height, 58, this.height - 84, 24);
        this.children.add(this.imageListWidget);

        int totalW = 300;
        int startX = midX - (totalW / 2);
        int bottomY = this.height - 50;

        // Coche "Bloquer définitivement" (y = height - 74, bien en dessous de y1 = height - 84)
        this.lockedCheckbox = this.addButton(new CheckboxButton(
                startX,
                bottomY - 24,
                140,
                20,
                new StringTextComponent("Bloquer définitivement"),
                tileEntity.isLocked()
        ));
        this.lockedCheckbox.active = tileEntity != null && PanelLockAccess.canLock(tileEntity.getOwnerUUID());

        // Champs de réglage
        this.widthField = new TextFieldWidget(this.font, startX + 14, bottomY, 32, 18, new StringTextComponent("Largeur"));
        this.widthField.setValue(String.valueOf(tileEntity.getDisplayWidth()));
        this.widthField.setResponder(s -> {
            this.widthField.setTextColor(0xFFFFFF);
            this.statusIsError = false;
        });
        this.children.add(this.widthField);

        this.heightField = new TextFieldWidget(this.font, startX + 60, bottomY, 32, 18, new StringTextComponent("Hauteur"));
        this.heightField.setValue(String.valueOf(tileEntity.getDisplayHeight()));
        this.heightField.setResponder(s -> {
            this.heightField.setTextColor(0xFFFFFF);
            this.statusIsError = false;
        });
        this.children.add(this.heightField);

        this.depthSlider = new DepthSlider(startX + 100, bottomY, 75, 18, tileEntity.getDepthOffset());
        this.addButton(this.depthSlider);

        this.validateButton = this.addButton(new Button(startX + 180, bottomY, 56, 18, new StringTextComponent("Valider"), b -> {
            saveAndClose();
        }));
        this.validateButton.active = false;

        this.addButton(new Button(startX + 240, bottomY, 56, 18, new StringTextComponent("Annuler"), b -> {
            this.onClose();
        }));

        this.addButton(new Button(midX - 105, 30, 100, 20, new StringTextComponent("Images"), button -> selectTab(false)));
        this.addButton(new Button(midX + 5, 30, 100, 20, new StringTextComponent("MotoGP"), button -> selectTab(true)));
        this.unlinkButton = this.addButton(new Button(midX - 85, 100, 170, 20, new StringTextComponent("Délier et afficher l’image"), button -> {
            PacketHandler.INSTANCE.sendToServer(new com.creepergreg.mmcustomservermod.network.UnlinkScreenPacket(tileEntity.getBlockPos()));
            this.onClose();
        }));
        selectTab(motoTab);
        loadImagesFromApi();
    }

    private void selectTab(boolean moto) {
        this.motoTab = moto;
        this.children.remove(imageListWidget);
        if (!moto) this.children.add(imageListWidget);
        if (unlinkButton != null) { unlinkButton.visible = moto; unlinkButton.active = tileEntity.isBroadcastMode(); }
        this.validateButton.active = !moto && selectedImage != null;
    }

    private void loadImagesFromApi() {
        String pseudo = this.minecraft.player.getGameProfile().getName();
        this.statusMessage = "Chargement des images...";
        this.statusIsError = false;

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
        this.validateButton.active = !motoTab && (image != null);
    }

    private void saveAndClose() {
        if (selectedImage == null) return;

        boolean hasError = false;

        try {
            float width = Float.parseFloat(this.widthField.getValue());
            float height = Float.parseFloat(this.heightField.getValue());

            if (!Float.isFinite(width) || width <= 0 || width > 50) {
                this.widthField.setTextColor(0xFF5555);
                hasError = true;
            }
            if (!Float.isFinite(height) || height <= 0 || height > 50) {
                this.heightField.setTextColor(0xFF5555);
                hasError = true;
            }

            if (hasError) {
                this.statusMessage = "Erreur : dimensions (max 50).";
                this.statusIsError = true;
                return;
            }

            int depth = this.depthSlider.getDepthValue();
            boolean locked = this.lockedCheckbox.selected();

            tileEntity.setLastConfiguredTime(System.currentTimeMillis());

            PacketHandler.INSTANCE.sendToServer(new SaveScreenDataPacket(
                    tileEntity.getBlockPos(),
                    selectedImage.getUrl(),
                    selectedImage.getAuthor(),
                    selectedImage.isPrivate(),
                    width,
                    height,
                    depth,
                    locked
            ));

            this.minecraft.options.keyAttack.setDown(false);
            net.minecraft.client.settings.KeyBinding.set(this.minecraft.options.keyAttack.getKey(), false);
            net.minecraft.client.settings.KeyBinding.releaseAll();

            this.onClose();
        } catch (NumberFormatException e) {
            this.widthField.setTextColor(0xFF5555);
            this.heightField.setTextColor(0xFF5555);
            this.statusMessage = "Erreur : dimensions invalides.";
            this.statusIsError = true;
        }
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);

        if (!motoTab) this.imageListWidget.render(matrixStack, mouseX, mouseY, partialTicks);
        else {
            int phase = (int)((System.currentTimeMillis() / 35) % 40);
            fill(matrixStack, 0, 55, this.width, this.height - 85, 0xFF101218);
            for(int x=-40+phase;x<this.width;x+=40) fill(matrixStack,x,55,x+2,this.height-85,0xFF242A35);
            drawCenteredString(matrixStack,this.font,"Gérer les liaisons de diffusion",this.width/2,65,0xFFFFFFFF);
            drawCenteredString(matrixStack,this.font,"/broadcast link <nom_gp> : choisir le Grand Prix",this.width/2,84,0xFFB3B7C4);
            drawCenteredString(matrixStack,this.font,"Avec le Broadcast Linker, clique la caméra puis cet écran",this.width/2,101,0xFFB3B7C4);
            drawCenteredString(matrixStack,this.font,"Regarde un bloc puis /broadcast inspect ou /broadcast unlink",this.width/2,118,0xFFB3B7C4);
        }
        drawCenteredString(matrixStack, this.font, this.title, this.width / 2, 10, 0xFFFFFF);

        int totalW = 300;
        int startX = (this.width / 2) - (totalW / 2);
        int bottomY = this.height - 50;

        drawString(matrixStack, this.font, "L", startX, bottomY + 5, 0xAAAAAA);
        drawString(matrixStack, this.font, "H", startX + 48, bottomY + 5, 0xAAAAAA);

        if (statusIsError && !statusMessage.isEmpty()) {
            drawCenteredString(matrixStack, this.font, statusMessage, this.width / 2, this.height - 18, 0xFF5555);
        } else if (!motoTab && selectedImage != null) {
            String label = "Sélectionné : " + font.plainSubstrByWidth(selectedImage.getFilename(), Math.max(40, this.width - 150))
                    + " (par " + selectedImage.getAuthor() + ")";
            drawCenteredString(matrixStack, this.font, label, this.width / 2, this.height - 18, 0x55FF55);
        } else if (!motoTab && !statusMessage.isEmpty()) {
            drawCenteredString(matrixStack, this.font, statusMessage, this.width / 2, this.height / 2, 0xFFAA00);
        }

        this.widthField.render(matrixStack, mouseX, mouseY, partialTicks);
        this.heightField.render(matrixStack, mouseX, mouseY, partialTicks);

        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }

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

    public class ImageListWidget extends ExtendedList<ImageListWidget.ImageEntry> {
        public ImageListWidget(Minecraft mc, int width, int height, int top, int bottom, int itemHeight) {
            super(mc, width, height, top, bottom, itemHeight);
        }

        public void resetEntries() { this.clearEntries(); }
        public void addImageEntry(ImageData image) { this.addEntry(new ImageEntry(image)); }

        @Override
        public int getRowWidth() {
            return Math.min(310, Math.max(180, this.width - 36));
        }

        @Override
        protected int getScrollbarPosition() {
            return Math.min(this.width - 8, (this.width / 2) + (this.getRowWidth() / 2) + 8);
        }

        public class ImageEntry extends ExtendedList.AbstractListEntry<ImageEntry> {
            private final ImageData data;

            public ImageEntry(ImageData data) { this.data = data; }

            @Override
            public void render(MatrixStack matrixStack, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean isHovered, float partialTicks) {
                String badge = data.isPrivate() ? "[PRIVÉ] " : "[PUBLIC] ";
                int badgeColor = data.isPrivate() ? 0xFFAA00 : 0x55FF55;
                drawString(matrixStack, font, badge, left + 4, top + 7, badgeColor);

                int badgeW = font.width(badge);
                String authorText = TextFormatting.GRAY + "par " + TextFormatting.WHITE + data.getAuthor();
                int authorW = font.width(authorText);
                int authorX = left + width - authorW - 6;
                drawString(matrixStack, font, authorText, authorX, top + 7, 0xAAAAAA);

                int maxTitleW = Math.max(20, (authorX - 8) - (left + 4 + badgeW));
                String cleanTitle = font.plainSubstrByWidth(data.getFilename(), maxTitleW);
                int titleColor = (selectedImage == data) ? 0xFFFF55 : (isHovered ? 0xFFFFAA : 0xFFFFFF);
                drawString(matrixStack, font, cleanTitle, left + 4 + badgeW, top + 7, titleColor);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                setSelected(this);
                setSelectedImage(this.data);
                return true;
            }
        }
    }
}
