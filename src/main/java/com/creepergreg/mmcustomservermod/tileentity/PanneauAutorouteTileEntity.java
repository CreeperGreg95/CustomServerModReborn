package com.creepergreg.mmcustomservermod.tileentity;

import com.creepergreg.mmcustomservermod.container.PanneauAutorouteContainer;
import com.creepergreg.mmcustomservermod.init.ModTileEntities;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PanneauAutorouteTileEntity extends TileEntity implements INamedContainerProvider {

    // Configuration de base
    private int panneauType = 1;
    private int nbVoies = 0;
    private int largeurVoie = 0;
    private int bauGauche = 0;
    private int bauDroite = 0;

    // Nouvelles variables
    private String dest1 = "";
    private String dest2 = "";
    private String dest3 = "";
    private String cartouche = "";
    private int distance = 0;
    private boolean afficherDistance = false;

    // Propriétaire et Verrouillage
    private UUID ownerUUID = null;
    private boolean locked = false;

    // Destinations
    private List<String> destinations = new ArrayList<>();

    public PanneauAutorouteTileEntity() {
        super(ModTileEntities.PANNEAU_AUTOROUTE.get());
    }

    @Override
    public ITextComponent getDisplayName() {
        return new StringTextComponent("Configuration Panneau Autoroutier");
    }

    @Nullable
    @Override
    public Container createMenu(int id, PlayerInventory playerInv, PlayerEntity player) {
        return new PanneauAutorouteContainer(id, playerInv, this.worldPosition);
    }

    // --- NBT ---
    @Override
    public CompoundNBT save(CompoundNBT compound) {
        super.save(compound);
        compound.putString("dest1", dest1);
        compound.putString("dest2", dest2);
        compound.putString("dest3", dest3);
        compound.putString("cartouche", cartouche);
        compound.putInt("distance", distance);
        compound.putBoolean("showDist", afficherDistance);
        compound.putInt("panneauType", panneauType);
        compound.putInt("nbVoies", nbVoies);
        compound.putInt("largeurVoie", largeurVoie);
        compound.putInt("bauGauche", bauGauche);
        compound.putInt("bauDroite", bauDroite);
        compound.putBoolean("locked", locked);

        if (this.ownerUUID != null) {
            compound.putUUID("ownerUUID", ownerUUID);
        }

        // Sauvegarde des destinations
        CompoundNBT dests = new CompoundNBT();
        dests.putInt("count", destinations.size());
        for (int i = 0; i < destinations.size(); i++) {
            dests.putString("dest_" + i, destinations.get(i));
        }
        compound.put("destinations", dests);

        return compound;
    }

    @Override
    public void load(BlockState state, CompoundNBT compound) {
        super.load(state, compound);
        this.dest1 = compound.getString("dest1");
        this.dest2 = compound.getString("dest2");
        this.dest3 = compound.getString("dest3");
        this.cartouche = compound.getString("cartouche");
        this.distance = compound.getInt("distance");
        this.afficherDistance = compound.getBoolean("showDist");

        this.panneauType = compound.getInt("panneauType");
        this.nbVoies = compound.getInt("nbVoies");
        this.largeurVoie = compound.getInt("largeurVoie");
        this.bauGauche = compound.getInt("bauGauche");
        this.bauDroite = compound.getInt("bauDroite");
        this.locked = compound.getBoolean("locked");

        if (compound.hasUUID("ownerUUID")) {
            this.ownerUUID = compound.getUUID("ownerUUID");
        } else {
            this.ownerUUID = null;
        }

        this.destinations.clear();
        if (compound.contains("destinations")) {
            CompoundNBT dests = compound.getCompound("destinations");
            int count = dests.getInt("count");
            for (int i = 0; i < count; i++) {
                this.destinations.add(dests.getString("dest_" + i));
            }
        }
    }

    // --- Sync réseau ---
    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 0, this.getUpdateTag());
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
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public void sync() {
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            this.setChanged();
        }
    }

    // --- Getters / Setters ---
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; this.sync(); }

    public UUID getOwnerUUID() { return ownerUUID; }
    public void setOwnerUUID(UUID ownerUUID) { this.ownerUUID = ownerUUID; this.sync(); }

    public String getDest1() { return dest1; }
    public void setDest1(String s) { this.dest1 = s; this.sync(); }
    public String getDest2() { return dest2; }
    public void setDest2(String s) { this.dest2 = s; this.sync(); }
    public String getDest3() { return dest3; }
    public void setDest3(String s) { this.dest3 = s; this.sync(); }
    public String getCartouche() { return cartouche; }
    public void setCartouche(String s) { this.cartouche = s; this.sync(); }
    public int getDistance() { return distance; }
    public void setDistance(int i) { this.distance = i; this.sync(); }
    public boolean isShowDist() { return afficherDistance; }
    public void setShowDist(boolean b) { this.afficherDistance = b; this.sync(); }

    public int getNbVoies() { return nbVoies; }
    public void setNbVoies(int v) { this.nbVoies = v; this.sync(); }
    public int getLargeurVoie() { return largeurVoie; }
    public void setLargeurVoie(int v) { this.largeurVoie = v; this.sync(); }
    public int getBauGauche() { return bauGauche; }
    public void setBauGauche(int v) { this.bauGauche = v; this.sync(); }
    public int getBauDroite() { return bauDroite; }
    public void setBauDroite(int v) { this.bauDroite = v; this.sync(); }
    public int getPanneauType() { return panneauType; }
    public void setPanneauType(int type) { this.panneauType = type; this.sync(); }
    @Override
    public double getViewDistance() { return 256.0D; }
}