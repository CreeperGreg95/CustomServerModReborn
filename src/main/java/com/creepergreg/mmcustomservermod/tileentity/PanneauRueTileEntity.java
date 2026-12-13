package com.creepergreg.mmcustomservermod.tileentity;

import com.creepergreg.mmcustomservermod.container.PanneauRueContainer;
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
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

import javax.annotation.Nullable;
import java.util.UUID;

public class PanneauRueTileEntity extends TileEntity implements INamedContainerProvider {

    // ── Données du panneau ────────────────────────────────────────────────────
    private String  cityName   = "";
    private String  roadName   = "";
    private boolean permaLocked = false;

    // ── Propriétaire (joueur qui a posé le bloc) ──────────────────────────────
    private UUID   ownerUUID = null;  // null = personne n'a encore posé / données anciennes
    private String ownerName = "";

    public PanneauRueTileEntity() {
        super(ModTileEntities.PANNEAU_ROUBAIX.get());
    }

    // ── INamedContainerProvider ───────────────────────────────────────────────

    @Override
    public ITextComponent getDisplayName() {
        return new StringTextComponent("Édition du Panneau");
    }

    @Nullable
    @Override
    public Container createMenu(int id, PlayerInventory playerInv, PlayerEntity player) {
        return new PanneauRueContainer(id, playerInv, this.worldPosition);
    }

    // ── Sérialisation NBT ─────────────────────────────────────────────────────

    @Override
    public CompoundNBT save(CompoundNBT compound) {
        super.save(compound);
        compound.putString("cityName",    cityName);
        compound.putString("roadName",    roadName);
        compound.putBoolean("permaLocked", permaLocked);
        if (ownerUUID != null) {
            // putUUID / getUUID sont dispo en 1.16.4+ (stocke deux longs)
            compound.putUUID("ownerUUID", ownerUUID);
            compound.putString("ownerName", ownerName);
        }
        return compound;
    }

    @Override
    public void load(BlockState state, CompoundNBT compound) {
        super.load(state, compound);
        this.cityName    = compound.getString("cityName");
        this.roadName    = compound.getString("roadName");
        this.permaLocked = compound.getBoolean("permaLocked");
        if (compound.hasUUID("ownerUUID")) {
            this.ownerUUID = compound.getUUID("ownerUUID");
            this.ownerName = compound.getString("ownerName");
        }
    }

    // ── Sync réseau client ────────────────────────────────────────────────────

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

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String  getCityName()    { return cityName; }
    public String  getRoadName()    { return roadName; }
    public boolean isPermaLocked()  { return permaLocked; }
    public UUID    getOwnerUUID()   { return ownerUUID; }
    public String  getOwnerName()   { return ownerName; }

    public void setCityName(String v)    { this.cityName    = v; this.setChanged(); }
    public void setRoadName(String v)    { this.roadName    = v; this.setChanged(); }
    public void setPermaLocked(boolean v){ this.permaLocked = v; this.setChanged(); }

    /**
     * Enregistre le propriétaire du panneau.
     * Appelé une seule fois dans setPlacedBy() du bloc.
     */
    public void setOwner(UUID uuid, String name) {
        this.ownerUUID = uuid;
        this.ownerName = name;
        this.setChanged();
    }

    /** Vrai si le joueur passé en paramètre est le poseur du bloc. */
    public boolean isOwner(PlayerEntity player) {
        return ownerUUID != null && ownerUUID.equals(player.getUUID());
    }
    @Override
    public double getViewDistance() { return 256.0D; }
}