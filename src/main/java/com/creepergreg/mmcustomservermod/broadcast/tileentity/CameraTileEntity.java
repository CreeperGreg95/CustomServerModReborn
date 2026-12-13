package com.creepergreg.mmcustomservermod.broadcast.tileentity;

import com.creepergreg.mmcustomservermod.broadcast.BroadcastRegistries;
import com.creepergreg.mmcustomservermod.broadcast.server.CircuitDirectorManager;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public class CameraTileEntity extends TileEntity {

    public static final Set<CameraTileEntity> CLIENT_CAMERAS = Collections.newSetFromMap(new WeakHashMap<>());

    private String cameraId = UUID.randomUUID().toString().substring(0, 8);
    private String circuitId = "";
    private float defaultYaw = 0.0F;
    private float defaultPitch = 10.0F;
    private double detectionRadius = 50.0D;
    private int targetEntityId = -1;

    public CameraTileEntity() {
        super(BroadcastRegistries.CAMERA_TILE.get());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null) {
            if (!this.level.isClientSide) {
                CircuitDirectorManager.registerCamera(this);
            } else {
                CLIENT_CAMERAS.add(this);
            }
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (this.level != null) {
            if (!this.level.isClientSide) {
                CircuitDirectorManager.unregisterCamera(this);
            } else {
                CLIENT_CAMERAS.remove(this);
            }
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null) {
            if (!this.level.isClientSide) {
                CircuitDirectorManager.unregisterCamera(this);
            } else {
                CLIENT_CAMERAS.remove(this);
            }
        }
        super.setRemoved();
    }

    public String getCameraId() { return cameraId; }
    public String getCircuitId() { return circuitId; }
    public float getDefaultYaw() { return defaultYaw; }
    public float getDefaultPitch() { return defaultPitch; }
    public double getDetectionRadius() { return detectionRadius; }
    public int getTargetEntityId() { return targetEntityId; }

    public void setDefaultOrientation(float yaw, float pitch) {
        this.defaultYaw = yaw;
        this.defaultPitch = pitch;
        setChanged();
    }

    public void setCircuitId(String newCircuitId) {
        if (this.level != null && !this.level.isClientSide) {
            CircuitDirectorManager.unregisterCamera(this);
        }
        this.circuitId = newCircuitId != null ? newCircuitId : "";
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            CircuitDirectorManager.registerCamera(this);
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setTargetEntityId(int entityId) {
        if (this.targetEntityId != entityId) {
            this.targetEntityId = entityId;
            setChanged();
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    @Override
    public double getViewDistance() {
        return 256.0D; // Visible jusqu'à 400 blocs
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        if (tag.contains("CameraId")) this.cameraId = tag.getString("CameraId");
        this.circuitId = tag.getString("CircuitId");
        this.defaultYaw = tag.getFloat("DefaultYaw");
        this.defaultPitch = tag.getFloat("DefaultPitch");
        this.detectionRadius = tag.contains("DetectionRadius") ? tag.getDouble("DetectionRadius") : 50.0D;
        this.targetEntityId = tag.contains("TargetEntityId") ? tag.getInt("TargetEntityId") : -1;
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putString("CameraId", this.cameraId);
        tag.putString("CircuitId", this.circuitId);
        tag.putFloat("DefaultYaw", this.defaultYaw);
        tag.putFloat("DefaultPitch", this.defaultPitch);
        tag.putDouble("DetectionRadius", this.detectionRadius);
        tag.putInt("TargetEntityId", this.targetEntityId);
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
}