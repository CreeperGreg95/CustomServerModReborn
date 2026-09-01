package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.init.BlockInit;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAutorouteTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class PanneauAutorouteGenerator {

    public static void build(PanneauAutorouteTileEntity te) {
        World world = te.getLevel();
        if (world == null || world.isClientSide) return;

        BlockPos masterPos = te.getBlockPos();
        Direction facing = te.getBlockState().getValue(net.minecraft.block.HorizontalBlock.FACING);
        Direction extensionDir = facing.getClockWise();

        int largeurTotale = te.getBauGauche() + (te.getNbVoies() * te.getLargeurVoie()) + te.getBauDroite();
        int hauteur = 3;

        // 1. NETTOYAGE COMPLET DE LA ZONE (32 de large, 5 de haut)
        for (int h = 0; h < 5; h++) {
            for (int l = 0; l < 32; l++) {
                BlockPos p = masterPos.relative(extensionDir, l).above(h);
                if (p.equals(masterPos)) continue;
                if (world.getBlockState(p).getBlock() == BlockInit.PANNEAU_AUTOROUTE_EXTENSION.get()) {
                    world.removeBlock(p, false);
                }
            }
        }

        // 2. CONSTRUCTION + CASSAGE D'OBSTACLES
        for (int h = 0; h < hauteur; h++) {
            for (int l = 0; l < largeurTotale; l++) {
                BlockPos targetPos = masterPos.relative(extensionDir, l).above(h);

                if (targetPos.equals(masterPos)) continue;

                // CASSER TOUT CE QUI GÊNE (Terre, Herbe, Arbres)
                if (!world.isEmptyBlock(targetPos) && world.getBlockState(targetPos).getBlock() != BlockInit.PANNEAU_AUTOROUTE_EXTENSION.get()) {
                    world.destroyBlock(targetPos, false);
                }

                // PLACER L'EXTENSION
                BlockState state = BlockInit.PANNEAU_AUTOROUTE_EXTENSION.get().defaultBlockState()
                        .setValue(net.minecraft.block.HorizontalBlock.FACING, facing);
                world.setBlock(targetPos, state, 3);
            }
        }
    }
}