package com.creepergreg.mmcustomservermod.motogp.tileentity;

import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceStartLightingManager;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.data.ModelDataMap;
import net.minecraftforge.client.model.data.ModelProperty;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class TrackLightTileEntity extends TileEntity {

    public enum LightState {
        OFF, GREEN, YELLOW_FLASHING, RED_FIXED,
        START_1, START_2, START_3, START_4, START_5
    }

    public static final ModelProperty<LightState> LIGHT_STATE_PROPERTY = new ModelProperty<>();

    private LightState currentState = LightState.OFF;

    public TrackLightTileEntity() {
        super(MotoGPBlocks.TRACK_LIGHT_TILE.get());
    }

    public TrackLightTileEntity(TileEntityType<?> type) {
        super(type);
    }

    @Nonnull
    @Override
    public IModelData getModelData() {
        return new ModelDataMap.Builder()
                .withInitial(LIGHT_STATE_PROPERTY, currentState)
                .build();
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(worldPosition).inflate(2.5);
    }

    // Enregistrement à chaque chargement de chunk, y compris après réouverture de la map.
    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            RaceStartLightingManager.registerLight(worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            RaceStartLightingManager.unregisterLight(worldPosition);
        }
        super.setRemoved();
    }

    // ─── NBT ─────────────────────────────────────────────────────────────────

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putString("LightState", currentState.name());
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("LightState")) {
            try {
                currentState = LightState.valueOf(tag.getString("LightState"));
            } catch (IllegalArgumentException e) {
                currentState = LightState.OFF;
            }
        }
    }

    // ─── Réseau ──────────────────────────────────────────────────────────────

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
        requestModelDataUpdate();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ─── Accesseurs ──────────────────────────────────────────────────────────

    public LightState getCurrentState() {
        return currentState;
    }

    public void setCurrentState(LightState state) {
        // Garde anti-spam réseau : ne synchronise que si l'état a réellement changé
        if (this.currentState == state) {
            return;
        }
        this.currentState = state;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
}