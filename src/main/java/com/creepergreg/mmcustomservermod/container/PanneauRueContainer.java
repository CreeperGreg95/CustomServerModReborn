package com.creepergreg.mmcustomservermod.container;

import com.creepergreg.mmcustomservermod.init.ContainerInit;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class PanneauRueContainer extends Container {
    public final BlockPos pos;
    public final World world;

    // Constructeur pour le client (appelé par Forge)
    public PanneauRueContainer(int id, PlayerInventory inv, PacketBuffer extraData) {
        this(id, inv, extraData.readBlockPos());
    }

    // Constructeur pour le serveur
    public PanneauRueContainer(int id, PlayerInventory inv, BlockPos pos) {
        super(ContainerInit.PANNEAU_GUI.get(), id);
        this.pos = pos;
        this.world = inv.player.level;
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return true;
    }
}