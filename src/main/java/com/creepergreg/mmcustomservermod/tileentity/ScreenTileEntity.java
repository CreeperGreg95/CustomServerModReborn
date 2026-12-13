package com.creepergreg.mmcustomservermod.tileentity;

import com.creepergreg.mmcustomservermod.init.BlockInit;
import com.creepergreg.mmcustomservermod.init.ModTileEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public class ScreenTileEntity extends TileEntity {
    // Registre client pour le rendu de secours longue distance (contourne le culling de Rubidium)
    public static final Set<ScreenTileEntity> CLIENT_SCREENS = Collections.newSetFromMap(new WeakHashMap<>());
    public long lastRenderedFrame = -1L;

    private String imageUrl = "";
    private String author = "";
    private boolean isPrivate = false;
    private float width = 1.0f;
    private float height = 1.0f;
    private int depthOffset = 16;
    private long lastConfiguredTime = 0;

    // Mode Broadcast Caméra Live (F1 / MotoGP)
    private boolean broadcastMode = false;
    private String broadcastCircuitId = "";

    // Propriétaire et Verrouillage
    private UUID ownerUUID = null;
    private boolean locked = false;

    // Flag pour empêcher la destruction en boucle lors de la régénération
    private boolean isUpdatingParts = false;

    // Liste des blocs invisibles créés pour la collision et le clic
    private final List<BlockPos> createdParts = new ArrayList<>();

    public ScreenTileEntity() {
        super(ModTileEntities.SCREEN_TILE.get());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && this.level.isClientSide) {
            CLIENT_SCREENS.add(this);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (this.level != null && this.level.isClientSide) {
            CLIENT_SCREENS.remove(this);
        }
    }

    public void loadFromPacket(String url, String author, boolean isPrivate, float width, float height, int depthOffset, boolean locked) {
        this.imageUrl = url;
        this.author = author;
        this.isPrivate = isPrivate;
        this.width = com.creepergreg.mmcustomservermod.motogp.logic.RaceSessionRules.dimension(width);
        this.height = com.creepergreg.mmcustomservermod.motogp.logic.RaceSessionRules.dimension(height);
        this.depthOffset = Math.max(1, Math.min(16, depthOffset));
        this.locked = locked;

        this.lastConfiguredTime = System.currentTimeMillis();

        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            updatePartBlocks();
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public boolean isBroadcastMode() {
        return broadcastMode;
    }

    public String getBroadcastCircuitId() {
        return broadcastCircuitId;
    }

    public void setBroadcastLink(boolean enabled, String circuitId) {
        this.broadcastMode = enabled;
        this.broadcastCircuitId = circuitId != null ? circuitId : "";
        this.lastConfiguredTime = System.currentTimeMillis();
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public long getLastConfiguredTime() {
        return lastConfiguredTime;
    }

    public void setLastConfiguredTime(long time) {
        this.lastConfiguredTime = time;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
        setChanged();
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setOwnerUUID(UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
        setChanged();
    }

    public boolean isUpdatingParts() {
        return isUpdatingParts;
    }

    public void updatePartBlocks() {
        if (this.level == null || this.level.isClientSide) return;

        this.isUpdatingParts = true;
        try {
            clearPartBlocks();

            Direction facing = getBlockState().getValue(HorizontalBlock.FACING);
            Direction hDir;
            switch (facing) {
                case NORTH: hDir = Direction.EAST; break;
                case SOUTH: hDir = Direction.WEST; break;
                case EAST:  hDir = Direction.SOUTH; break;
                case WEST:  hDir = Direction.NORTH; break;
                default:    hDir = Direction.EAST; break;
            }

            int minK = (int) Math.floor(-this.width / 2.0D + 0.5001D);
            int maxK = (int) Math.floor(this.width / 2.0D + 0.4999D);
            int totalH = (int) Math.ceil(this.height);

            for (int dy = 0; dy < totalH; dy++) {
                for (int k = minK; k <= maxK; k++) {
                    BlockPos targetPos = this.worldPosition.relative(hDir, k).above(dy);

                    if (!targetPos.equals(this.worldPosition)) {
                        BlockState current = this.level.getBlockState(targetPos);
                        if (current.isAir() || current.getMaterial().isReplaceable()) {
                            this.level.setBlock(targetPos, BlockInit.SCREEN_PART_BLOCK.get().defaultBlockState(), 3);
                            TileEntity te = this.level.getBlockEntity(targetPos);
                            if (te instanceof ScreenPartTileEntity) {
                                ((ScreenPartTileEntity) te).setMainScreenPos(this.worldPosition);
                            }
                            this.createdParts.add(targetPos);
                        }
                    }
                }
            }
        } finally {
            this.isUpdatingParts = false;
        }
    }

    public void clearPartBlocks() {
        if (this.level == null || this.level.isClientSide) return;

        List<BlockPos> toClear = new ArrayList<>(this.createdParts);
        this.createdParts.clear();

        for (BlockPos pos : toClear) {
            if (this.level.getBlockState(pos).is(BlockInit.SCREEN_PART_BLOCK.get())) {
                this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && this.level.isClientSide) {
            CLIENT_SCREENS.remove(this);
        }
        clearPartBlocks();
        super.setRemoved();
    }

    public String getImageUrl() { return imageUrl; }
    public String getAuthor() { return author; }
    public boolean isPrivate() { return isPrivate; }
    public float getDisplayWidth() { return width; }
    public float getDisplayHeight() { return height; }
    public int getDepthOffset() { return depthOffset; }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.imageUrl = tag.getString("ImageUrl");
        this.author = tag.getString("Author");
        this.isPrivate = tag.getBoolean("IsPrivate");
        this.width = tag.contains("Width") ? tag.getFloat("Width") : 1.0f;
        this.height = tag.contains("Height") ? tag.getFloat("Height") : 1.0f;
        this.depthOffset = tag.contains("DepthOffset") ? tag.getInt("DepthOffset") : 16;
        this.locked = tag.getBoolean("Locked");

        this.broadcastMode = tag.getBoolean("BroadcastMode");
        this.broadcastCircuitId = tag.getString("BroadcastCircuitId");

        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        } else {
            this.ownerUUID = null;
        }

        this.createdParts.clear();
        if (tag.contains("Parts")) {
            ListNBT list = tag.getList("Parts", 10);
            for (int i = 0; i < list.size(); i++) {
                this.createdParts.add(NBTUtil.readBlockPos(list.getCompound(i)));
            }
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putString("ImageUrl", this.imageUrl);
        tag.putString("Author", this.author);
        tag.putBoolean("IsPrivate", this.isPrivate);
        tag.putFloat("Width", this.width);
        tag.putFloat("Height", this.height);
        tag.putInt("DepthOffset", this.depthOffset);
        tag.putBoolean("Locked", this.locked);

        tag.putBoolean("BroadcastMode", this.broadcastMode);
        tag.putString("BroadcastCircuitId", this.broadcastCircuitId);

        if (this.ownerUUID != null) {
            tag.putUUID("OwnerUUID", this.ownerUUID);
        }

        ListNBT list = new ListNBT();
        for (BlockPos pos : this.createdParts) {
            list.add(NBTUtil.writeBlockPos(pos));
        }
        tag.put("Parts", list);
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
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    @Override
    public double getViewDistance() {
        return 256.0D;
    }
}