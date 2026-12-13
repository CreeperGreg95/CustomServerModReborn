package com.creepergreg.mmcustomservermod.motogp.tileentity;

import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;

import javax.annotation.Nullable;

public class SectorGateTileEntity extends TileEntity {

    private int sectorId = 1;
    private boolean isExit = false;

    public SectorGateTileEntity() {
        super(MotoGPBlocks.SECTOR_GATE_TILE.get());
    }

    public SectorGateTileEntity(TileEntityType<?> type) {
        super(type);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putInt("SectorId", sectorId);
        tag.putBoolean("IsExit", isExit);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.sectorId = tag.getInt("SectorId");
        this.isExit = tag.getBoolean("IsExit");
    }

    // Indispensable pour que le bloc prévienne le client et le serveur des modifications de configuration
    @Nullable
    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 1, this.save(new CompoundNBT()));
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return this.save(new CompoundNBT());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        this.load(this.getBlockState(), pkt.getTag());
    }

    public int getSectorId() { return sectorId; }
    public void setSectorId(int sectorId) {
        this.sectorId = sectorId;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public boolean isExit() { return isExit; }
    public void setExit(boolean exit) {
        isExit = exit;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    @Override
    public double getViewDistance() { return 256.0D; }
}