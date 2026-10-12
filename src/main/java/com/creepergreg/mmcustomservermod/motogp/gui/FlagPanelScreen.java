package com.creepergreg.mmcustomservermod.motogp.gui;

import com.creepergreg.mmcustomservermod.motogp.network.ModNetworkMotoGP;
import com.creepergreg.mmcustomservermod.motogp.network.SetCircuitIdPacket;
import com.creepergreg.mmcustomservermod.motogp.network.SetFlagStatePacket;
import com.creepergreg.mmcustomservermod.motogp.network.SetMastHeightPacket;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

public class FlagPanelScreen
        extends ContainerScreen<FlagPanelContainer> {

    private MastSlider slider;

    public FlagPanelScreen(
            FlagPanelContainer container,
            PlayerInventory inv,
            ITextComponent title
    ) {

        super(
                container,
                inv,
                title
        );

        this.imageWidth = 230;
        this.imageHeight = 145;
    }

    @Override
    protected void init() {

        super.init();

        int x = this.leftPos;
        int y = this.topPos;

        addButton(new Button(x + 10, y + 5, 100, 20, new StringTextComponent("Circuit: " + menu.tileEntity.getCircuitId()), btn -> {
            java.util.List<String> gps = com.creepergreg.mmcustomservermod.motogp.logic.GPManager.getCreatedGPs();
            if (!gps.isEmpty()) {
                int currentIndex = gps.indexOf(menu.tileEntity.getCircuitId());
                String nextGp = gps.get((currentIndex + 1) % gps.size());

                // Envoi du paquet (à créer si manquant)
                ModNetworkMotoGP.CHANNEL.sendToServer(new SetCircuitIdPacket(menu.tileEntity.getBlockPos(), nextGp));
                btn.setMessage(new StringTextComponent("Circuit: " + nextGp));
                // Mise à jour locale pour retour immédiat
                menu.tileEntity.setCircuitId(nextGp);
            }
        }));

                // ─────────────────────────────────────────
        // DRAPEAUX
        // ─────────────────────────────────────────

        addFlagButton(
                x + 10,
                y + 30,
                65,
                20,
                "§aVert",
                FlagPanelTileEntity.FlagState.GREEN_FLASHING
        );

        addFlagButton(
                x + 82,
                y + 30,
                65,
                20,
                "§eJaune",
                FlagPanelTileEntity.FlagState.YELLOW_FLASHING
        );

        addFlagButton(
                x + 154,
                y + 30,
                65,
                20,
                "§cRouge",
                FlagPanelTileEntity.FlagState.RED_FLASHING
        );

        addFlagButton(
                x + 46,
                y + 54,
                65,
                20,
                "§fBlanc",
                FlagPanelTileEntity.FlagState.WHITE_FLASHING
        );

        addFlagButton(
                x + 118,
                y + 54,
                65,
                20,
                "§9Bleu",
                FlagPanelTileEntity.FlagState.BLUE_FLASHING
        );

        addFlagButton(
                x + 82,
                y + 78,
                65,
                20,
                "§7Éteint",
                FlagPanelTileEntity.FlagState.OFF
        );



        // ─────────────────────────────────────────
        // SLIDER DU MÂT
        // ─────────────────────────────────────────

        this.slider =
                new MastSlider(
                        x + 16,
                        y + 101,
                        198,
                        20,
                        menu.tileEntity.getMastHeight()
                );

        addButton(
                this.slider
        );

        // ─────────────────────────────────────────
        // CONFIRMATION
        // ─────────────────────────────────────────

        addButton(
                new Button(
                        x + 75,
                        y + 124,
                        80,
                        20,
                        new StringTextComponent(
                                "✔ Confirmer"
                        ),
                        btn -> {

                            BlockPos pos =
                                    menu.tileEntity
                                            .getBlockPos();

                            ModNetworkMotoGP.CHANNEL.sendToServer(
                                    new SetMastHeightPacket(
                                            pos,
                                            slider.getMastHeight()
                                    )
                            );

                            this.onClose();
                        }
                )
        );
    }

    private void addFlagButton(
            int x,
            int y,
            int width,
            int height,
            String text,
            FlagPanelTileEntity.FlagState state
    ) {

        addButton(
                new Button(
                        x,
                        y,
                        width,
                        height,
                        new StringTextComponent(text),
                        btn -> {

                            BlockPos pos =
                                    menu.tileEntity
                                            .getBlockPos();

                            ModNetworkMotoGP.CHANNEL.sendToServer(
                                    new SetFlagStatePacket(
                                            pos,
                                            state
                                    )
                            );
                        }
                )
        );
    }

    // ─────────────────────────────────────────────
    // BACKGROUND
    // ─────────────────────────────────────────────

    @Override
    protected void renderBg(
            MatrixStack ms,
            float pt,
            int mx,
            int my
    ) {

        int x = this.leftPos;
        int y = this.topPos;

        fill(
                ms,
                x,
                y,
                x + imageWidth,
                y + imageHeight,
                0xEE111318
        );

        fill(
                ms,
                x,
                y,
                x + imageWidth,
                y + 3,
                0xFF4A90D9
        );

        fill(
                ms,
                x + 10,
                y + 25,
                x + imageWidth - 10,
                y + 26,
                0x55AAAAAA
        );
    }

    // ─────────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────────

    @Override
    public void render(
            MatrixStack ms,
            int mx,
            int my,
            float pt
    ) {

        this.renderBackground(ms);

        super.render(
                ms,
                mx,
                my,
                pt
        );

        this.renderTooltip(
                ms,
                mx,
                my
        );
    }

    // ─────────────────────────────────────────────
    // LABELS
    // ─────────────────────────────────────────────

    @Override
    protected void renderLabels(
            MatrixStack ms,
            int mx,
            int my
    ) {

        this.font.draw(
                ms,
                "§b⚑ Panneau LED",
                10,
                8,
                0xFFFFFFFF
        );

        this.font.draw(
                ms,
                "Drapeaux :",
                10,
                20,
                0xFFBBBBBB
        );

        this.font.draw(
                ms,
                "Hauteur :",
                16,
                91,
                0xFFBBBBBB
        );

        this.font.draw(
                ms,
                String.format(
                        "§a%.1f blocs",
                        slider.getMastHeight()
                ),
                130,
                91,
                0xFFFFFFFF
        );
    }

    // ─────────────────────────────────────────────
    // SLIDER
    // ─────────────────────────────────────────────

    public static class MastSlider
            extends AbstractSlider {

        private static final float MIN = 0.5f;
        private static final float MAX = 5.0f;

        public MastSlider(
                int x,
                int y,
                int width,
                int height,
                float init
        ) {

            super(
                    x,
                    y,
                    width,
                    height,
                    StringTextComponent.EMPTY,
                    (init - MIN) /
                            (MAX - MIN)
            );

            this.updateMessage();
        }

        public float getMastHeight() {

            return MIN +
                    (float) this.value *
                            (MAX - MIN);
        }

        @Override
        protected void updateMessage() {

            this.setMessage(
                    new StringTextComponent(
                            String.format(
                                    "%.1f bl.",
                                    getMastHeight()
                            )
                    )
            );
        }

        @Override
        protected void applyValue() {
            // Appliqué avec le bouton Confirmer
        }
    }
}