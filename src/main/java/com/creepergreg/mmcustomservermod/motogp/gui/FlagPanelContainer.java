package com.creepergreg.mmcustomservermod.motogp.gui;

import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

public class FlagPanelContainer extends Container {

    public final FlagPanelTileEntity tileEntity;

    // Constructeur serveur
    public FlagPanelContainer(int windowId, PlayerInventory inv, FlagPanelTileEntity te) {
        super(MotoGPBlocks.FLAG_PANEL_CONTAINER.get(), windowId);
        this.tileEntity = te;
    }

    // Constructeur client (via PacketBuffer)
    public FlagPanelContainer(int windowId, PlayerInventory inv, PacketBuffer data) {
        this(windowId, inv, getTe(inv, data));
    }

    private static FlagPanelTileEntity getTe(PlayerInventory inv, PacketBuffer data) {
        BlockPos pos = data.readBlockPos();
        TileEntity te = inv.player.level.getBlockEntity(pos);
        if (te instanceof FlagPanelTileEntity) return (FlagPanelTileEntity) te;
        throw new IllegalStateException("FlagPanelTileEntity introuvable à " + pos);
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return tileEntity.getBlockState().is(MotoGPBlocks.FLAG_PANEL.get())
                && player.distanceToSqr(
                tileEntity.getBlockPos().getX() + 0.5,
                tileEntity.getBlockPos().getY() + 0.5,
                tileEntity.getBlockPos().getZ() + 0.5) <= 64.0;
    }
}