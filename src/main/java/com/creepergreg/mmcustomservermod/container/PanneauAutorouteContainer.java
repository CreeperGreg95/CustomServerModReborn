package com.creepergreg.mmcustomservermod.container;

import com.creepergreg.mmcustomservermod.init.ContainerInit;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class PanneauAutorouteContainer extends Container {
    public final BlockPos pos;
    public final World world;

    public PanneauAutorouteContainer(int id, PlayerInventory inv, PacketBuffer extraData) {
        this(id, inv, extraData.readBlockPos());
    }

    public PanneauAutorouteContainer(int id, PlayerInventory inv, BlockPos pos) {
        super(ContainerInit.PANNEAU_AUTOROUTE_GUI.get(), id);
        this.pos = pos;
        this.world = inv.player.level;
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return true;
    }
}