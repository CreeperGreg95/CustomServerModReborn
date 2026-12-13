package com.creepergreg.mmcustomservermod.tileentity;

import com.creepergreg.mmcustomservermod.init.ModTileEntities;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.UUID;

public class PanneauAggloTileEntity extends TileEntity {

    private String mainText = "NOM COMMUNE";
    private String subText = "";
    private String cartoucheText = "D 112";
    private boolean isExit = false;
    private boolean showCartouche = true;
    private int cartoucheType = 0;
    private int poleHeight = 1; // 1 ou 2 blocs

    // Propriétaire et Verrouillage
    private UUID ownerUUID = null;
    private boolean locked = false;

    public PanneauAggloTileEntity() {
        super(ModTileEntities.PANNEAU_AGGLO_TE.get());
    }

    @Override
    public CompoundNBT save(CompoundNBT compound) {
        super.save(compound);
        compound.putString("MainText", this.mainText);
        compound.putString("SubText", this.subText);
        compound.putString("CartoucheText", this.cartoucheText);
        compound.putBoolean("IsExit", this.isExit);
        compound.putBoolean("ShowCartouche", this.showCartouche);
        compound.putInt("CartoucheType", this.cartoucheType);
        compound.putInt("PoleHeight", this.poleHeight);
        compound.putBoolean("Locked", this.locked);

        if (this.ownerUUID != null) {
            compound.putUUID("OwnerUUID", this.ownerUUID);
        }
        return compound;
    }

    @Override
    public void load(BlockState state, CompoundNBT nbt) {
        super.load(state, nbt);
        this.mainText = nbt.getString("MainText");
        this.subText = nbt.getString("SubText");
        this.cartoucheText = nbt.getString("CartoucheText");
        this.isExit = nbt.getBoolean("IsExit");
        this.showCartouche = nbt.getBoolean("ShowCartouche");
        this.cartoucheType = nbt.getInt("CartoucheType");
        this.poleHeight = Math.max(1, Math.min(2, nbt.getInt("PoleHeight")));
        this.locked = nbt.getBoolean("Locked");

        if (nbt.hasUUID("OwnerUUID")) {
            this.ownerUUID = nbt.getUUID("OwnerUUID");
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

    public String getMainText() { return mainText; }
    public void setMainText(String mainText) { this.mainText = mainText; setChanged(); }

    public String getSubText() { return subText; }
    public void setSubText(String subText) { this.subText = subText; setChanged(); }

    public String getCartoucheText() { return cartoucheText; }
    public void setCartoucheText(String cartoucheText) { this.cartoucheText = cartoucheText; setChanged(); }

    public boolean isExit() { return isExit; }
    public void setExit(boolean exit) { isExit = exit; setChanged(); }

    public boolean isShowCartouche() { return showCartouche; }
    public void setShowCartouche(boolean showCartouche) { this.showCartouche = showCartouche; setChanged(); }

    public int getCartoucheType() { return cartoucheType; }
    public void setCartoucheType(int cartoucheType) { this.cartoucheType = cartoucheType; setChanged(); }

    public int getPoleHeight() { return poleHeight; }
    public void setPoleHeight(int poleHeight) { this.poleHeight = Math.max(1, Math.min(2, poleHeight)); setChanged(); }

    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; setChanged(); }

    public UUID getOwnerUUID() { return ownerUUID; }
    public void setOwnerUUID(UUID ownerUUID) { this.ownerUUID = ownerUUID; setChanged(); }

    // Empêche le panneau de disparaître lorsque le bloc au sol est hors de l'écran
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
    @Override
    public double getViewDistance() { return 256.0D; }
}