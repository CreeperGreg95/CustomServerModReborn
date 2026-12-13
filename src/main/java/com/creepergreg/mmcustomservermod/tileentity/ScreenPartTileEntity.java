package com.creepergreg.mmcustomservermod.tileentity;

import com.creepergreg.mmcustomservermod.init.ModTileEntities;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

public class ScreenPartTileEntity extends TileEntity {
    private BlockPos mainScreenPos = null;

    public ScreenPartTileEntity() {
        super(ModTileEntities.SCREEN_PART_TILE.get());
    }

    public void setMainScreenPos(BlockPos mainPos) {
        this.mainScreenPos = mainPos;
        setChanged();
    }

    public BlockPos getMainScreenPos() {
        return mainScreenPos;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("MainPos")) {
            this.mainScreenPos = NBTUtil.readBlockPos(tag.getCompound("MainPos"));
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        if (this.mainScreenPos != null) {
            tag.put("MainPos", NBTUtil.writeBlockPos(this.mainScreenPos));
        }
        return tag;
    }

    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        load(getBlockState(), pkt.getTag());
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Override
    public void handleUpdateTag(BlockState state, CompoundNBT tag) {
        load(state, tag);
    }
    @Override
    public double getViewDistance() { return 256.0D; }
}