package com.creepergreg.mmcustomservermod.motogp.tileentity;

import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.blocks.TrackLightBlock;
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
    private int scale = 1;
    public int getScale() { return scale; }
    public void cycleScale(boolean reverse) {
        scale = 1 + Math.floorMod(scale - 1 + (reverse ? -1 : 1), 4);
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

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
        return new AxisAlignedBB(worldPosition).inflate(2.5 * scale);
    }

    // Enregistrement à chaque chargement de chunk, y compris après réouverture de la map.
    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            RaceStartLightingManager.registerLight(worldPosition);
            BlockState currentBlock = getBlockState();
            if (currentBlock.hasProperty(TrackLightBlock.LIGHT_LEVEL)) {
                int value = lightFor(currentState);
                if (currentBlock.getValue(TrackLightBlock.LIGHT_LEVEL) != value) {
                    level.setBlock(worldPosition, currentBlock.setValue(TrackLightBlock.LIGHT_LEVEL, value), 3);
                }
            }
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
        tag.putInt("Scale", scale);
        tag.putString("LightState", currentState.name());
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        scale = Math.max(1, Math.min(4, tag.getInt("Scale")));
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

    @Override
    public void handleUpdateTag(BlockState state, CompoundNBT tag) { load(state, tag); }

    // ─── Accesseurs ──────────────────────────────────────────────────────────

    private static int lightFor(LightState s) {
        switch (s) {
            case START_1: return 3;
            case START_2: return 6;
            case START_3: return 9;
            case START_4: return 12;
            case START_5: case GREEN: case RED_FIXED: case YELLOW_FLASHING: return 15;
            default: return 0;
        }
    }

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
        // La luminosite est un BlockState pour que le moteur d'eclairage Minecraft
        // recalcule effectivement la lumiere du monde (pas seulement le rendu).
        if (level != null && !level.isClientSide) {
            BlockState blockState = getBlockState();
            if (blockState.hasProperty(TrackLightBlock.LIGHT_LEVEL)) {
                int value = lightFor(state);
                if (blockState.getValue(TrackLightBlock.LIGHT_LEVEL) != value) {
                    level.setBlock(worldPosition, blockState.setValue(TrackLightBlock.LIGHT_LEVEL, value), 3);
                }
            }
        }
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
    @Override
    public double getViewDistance() { return 256.0D; }
}