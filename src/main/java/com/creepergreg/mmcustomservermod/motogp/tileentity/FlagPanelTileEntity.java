package com.creepergreg.mmcustomservermod.motogp.tileentity;

import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.logic.CircuitFlagManager;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;

import javax.annotation.Nullable;

public class FlagPanelTileEntity extends TileEntity implements ITickableTileEntity {

    public enum FlagState {
        OFF, GREEN_FLASHING, YELLOW_FLASHING, RED_FLASHING, WHITE_FLASHING, BLUE_FLASHING
    }

    private FlagState flagState = FlagState.OFF;
    private float mastHeight = 2.0f;
    private String circuitId = "Default";
    private int blinkTicks = 0;

    public FlagPanelTileEntity() {
        this(MotoGPBlocks.FLAG_PANEL_TILE.get());
    }

    protected FlagPanelTileEntity(net.minecraft.tileentity.TileEntityType<?> type) {
        super(type);
    }

    @Override
    public void tick() {
        if (level == null || !level.isClientSide) return;

        if (isFlashing()) {
            blinkTicks = (blinkTicks + 1) % 20;
        } else {
            blinkTicks = 0;
        }
    }

    public boolean isFlashing() {
        return flagState != FlagState.OFF;
    }

    public boolean isBlinkOn() {
        return isFlashing() && (blinkTicks / 10) % 2 == 0;
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putString("FlagState", flagState.name());
        tag.putFloat("MastHeight", mastHeight);
        tag.putString("CircuitId", circuitId);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("FlagState")) {
            try {
                flagState = FlagState.valueOf(tag.getString("FlagState"));
            } catch (Exception e) {
                flagState = FlagState.OFF;
            }
        }
        if (tag.contains("MastHeight")) mastHeight = tag.getFloat("MastHeight");
        if (tag.contains("CircuitId")) circuitId = tag.getString("CircuitId");
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (managesCircuit() && level != null && !level.isClientSide) {
            // Enregistrement propre dans le manager
            CircuitFlagManager.registerPanel(this.circuitId, this.worldPosition);

            // CORRECTION ANTI-DEADLOCK : Mise à jour interne de la variable sans appeler sendBlockUpdated pendant le chargement
            FlagState activeState = CircuitFlagManager.getCircuitFlag(this.circuitId);
            if (activeState != null && activeState != this.flagState) {
                this.flagState = activeState;
                this.setChanged();
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (managesCircuit() && level != null && !level.isClientSide) {
            CircuitFlagManager.unregisterPanel(this.circuitId, this.worldPosition);
        }
    }

    @Nullable
    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(worldPosition, 1, save(new CompoundNBT()));
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        load(getBlockState(), pkt.getTag());
    }

    protected boolean managesCircuit() { return true; }

    public FlagState getFlagState() { return flagState; }
    public float getMastHeight() { return mastHeight; }
    public String getCircuitId() { return circuitId; }

    public void setFlagState(FlagState state) {
        this.flagState = state != null ? state : FlagState.OFF;
        this.blinkTicks = 0;
        this.setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setMastHeight(float h) {
        this.mastHeight = Math.max(0.5f, Math.min(5.0f, h));
        this.setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setCircuitId(String id) {
        String newId = (id != null && !id.trim().isEmpty()) ? id.trim() : "Default";

        if (managesCircuit() && level != null && !level.isClientSide) {
            CircuitFlagManager.unregisterPanel(this.circuitId, this.worldPosition);
            CircuitFlagManager.registerPanel(newId, this.worldPosition);
        }

        this.circuitId = newId;
        this.setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);

            FlagState activeState = CircuitFlagManager.getCircuitFlag(this.circuitId);
            if (activeState != null) {
                this.setFlagState(activeState);
            }
        }
    }
    @Override
    public double getViewDistance() { return 256.0D; }
}