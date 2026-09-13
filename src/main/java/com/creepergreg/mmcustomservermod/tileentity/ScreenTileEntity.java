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
import java.util.List;

public class ScreenTileEntity extends TileEntity {
    private String imageUrl = "";
    private String author = "";
    private boolean isPrivate = false;
    private float width = 1.0f;
    private float height = 1.0f;
    private int depthOffset = 16;
    // Mémorise quand l'écran a été validé pour le protéger
    private long lastConfiguredTime = 0;

    // Liste des blocs invisibles créés pour la collision et le clic
    private final List<BlockPos> createdParts = new ArrayList<>();

    public ScreenTileEntity() {
        super(ModTileEntities.SCREEN_TILE.get());
    }

    public void loadFromPacket(String url, String author, boolean isPrivate, float width, float height, int depthOffset) {
        this.imageUrl = url;
        this.author = author;
        this.isPrivate = isPrivate;
        this.width = Math.max(1.0f, width);
        this.height = Math.max(1.0f, height);
        this.depthOffset = Math.max(1, Math.min(16, depthOffset));

        this.lastConfiguredTime = System.currentTimeMillis(); // <-- AJOUTEZ CETTE LIGNE

        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            updatePartBlocks();
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public long getLastConfiguredTime() {
        return lastConfiguredTime;
    }

    public void updatePartBlocks() {
        if (this.level == null || this.level.isClientSide) return;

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
    }

    public void clearPartBlocks() {
        if (this.level == null || this.level.isClientSide) return;
        for (BlockPos pos : this.createdParts) {
            if (this.level.getBlockState(pos).is(BlockInit.SCREEN_PART_BLOCK.get())) {
                this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        this.createdParts.clear();
    }

    @Override
    public void setRemoved() {
        clearPartBlocks(); // Nettoie les parties quand l'écran est détruit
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

    // Ajoutez cette méthode dans ScreenTileEntity.java
    public void setLastConfiguredTime(long time) {
        this.lastConfiguredTime = time;
    }

    // Empêche le jeu de faire disparaître l'écran quand on s'éloigne ou qu'on regarde le haut
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}