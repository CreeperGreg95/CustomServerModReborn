package com.creepergreg.mmcustomservermod.tileentity;

import com.creepergreg.mmcustomservermod.init.ModTileEntities;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;

import java.util.UUID;

public class PanneauDirectionTileEntity extends TileEntity {
    private float rotationYaw = 0.0F;
    private int arrowDirection = 1; // 0: Sans flèche, 1: Droite ->, 2: Gauche <-
    private int bgType = 0;         // 0: Vert, 1: Blanc, 2: Bleu
    private int cartoucheType = 1;  // 0: Aucun, 1: D, 2: A/N, 3: C, 4: E
    private String cartoucheText = "";
    private int lineCount = 1;      // 1, 2 ou 3 lignes
    private String line1 = "";
    private String line2 = "";
    private String line3 = "";
    private boolean isPointOfInterest = false;
    private int iconType = 0;
    private int poleHeight = 1;

    // Flèche intérieure personnalisée
    private int customArrowType = 0;
    private float customArrowAngle = 0.0F;

    // Propriétaire et Verrouillage
    private UUID ownerUUID = null;
    private boolean locked = false;

    public PanneauDirectionTileEntity() {
        super(ModTileEntities.PANNEAU_DIRECTION.get());
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putFloat("Yaw", rotationYaw);
        tag.putInt("Arrow", arrowDirection);
        tag.putInt("BgType", bgType);
        tag.putInt("CartoucheType", cartoucheType);
        tag.putString("CartoucheText", cartoucheText);
        tag.putInt("LineCount", lineCount);
        tag.putString("Line1", line1);
        tag.putString("Line2", line2);
        tag.putString("Line3", line3);
        tag.putBoolean("IsPOI", isPointOfInterest);
        tag.putInt("IconType", iconType);
        tag.putInt("PoleHeight", poleHeight);
        tag.putInt("CustomArrowType", customArrowType);
        tag.putFloat("CustomArrowAngle", customArrowAngle);

        tag.putBoolean("Locked", this.locked);
        if (this.ownerUUID != null) {
            tag.putUUID("OwnerUUID", this.ownerUUID);
        }
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.rotationYaw = tag.getFloat("Yaw");
        this.arrowDirection = tag.getInt("Arrow");
        this.bgType = tag.getInt("BgType");
        this.cartoucheType = tag.getInt("CartoucheType");
        this.cartoucheText = tag.getString("CartoucheText");
        this.lineCount = Math.max(1, tag.getInt("LineCount"));
        this.line1 = tag.getString("Line1");
        this.line2 = tag.getString("Line2");
        this.line3 = tag.getString("Line3");
        this.isPointOfInterest = tag.getBoolean("IsPOI");
        this.iconType = tag.getInt("IconType");
        this.poleHeight = Math.max(1, Math.min(3, tag.contains("PoleHeight") ? tag.getInt("PoleHeight") : 1));
        this.customArrowType = tag.getInt("CustomArrowType");
        this.customArrowAngle = tag.getFloat("CustomArrowAngle");

        this.locked = tag.getBoolean("Locked");
        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        } else {
            this.ownerUUID = null;
        }
    }

    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 1, this.getUpdateTag());
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return this.save(new CompoundNBT());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        this.load(this.getBlockState(), pkt.getTag());
    }

    @Override
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    // Getters & Setters
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; setChanged(); }
    public UUID getOwnerUUID() { return ownerUUID; }
    public void setOwnerUUID(UUID ownerUUID) { this.ownerUUID = ownerUUID; setChanged(); }

    public int getPoleHeight() { return poleHeight; }
    public void setPoleHeight(int height) { this.poleHeight = Math.max(1, Math.min(3, height)); }
    public float getRotationYaw() { return rotationYaw; }
    public void setRotationYaw(float yaw) { this.rotationYaw = yaw; }
    public int getArrowDirection() { return arrowDirection; }
    public void setArrowDirection(int arrow) { this.arrowDirection = arrow; }
    public int getBgType() { return bgType; }
    public void setBgType(int bg) { this.bgType = bg; }
    public int getCartoucheType() { return cartoucheType; }
    public void setCartoucheType(int type) { this.cartoucheType = type; }
    public String getCartoucheText() { return cartoucheText; }
    public void setCartoucheText(String txt) { this.cartoucheText = txt; }
    public int getLineCount() { return lineCount; }
    public void setLineCount(int count) { this.lineCount = count; }
    public String getLine(int idx) { return idx == 0 ? line1 : (idx == 1 ? line2 : line3); }
    public void setLines(String l1, String l2, String l3) { this.line1 = l1; this.line2 = l2; this.line3 = l3; }
    public boolean isPointOfInterest() { return isPointOfInterest; }
    public void setPointOfInterest(boolean poi) { this.isPointOfInterest = poi; }
    public int getIconType() { return iconType; }
    public void setIconType(int icon) { this.iconType = icon; }
    public int getCustomArrowType() { return customArrowType; }
    public void setCustomArrowType(int type) { this.customArrowType = type; }
    public float getCustomArrowAngle() { return customArrowAngle; }
    public void setCustomArrowAngle(float angle) { this.customArrowAngle = angle; }
    @Override
    public double getViewDistance() { return 256.0D; }
}