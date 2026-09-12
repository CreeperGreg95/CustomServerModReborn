package com.creepergreg.mmcustomservermod.block;

import com.creepergreg.mmcustomservermod.client.gui.PanneauDirectionScreen;
import com.creepergreg.mmcustomservermod.tileentity.PanneauDirectionTileEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;

public class PanneauDirectionBlock extends HorizontalBlock {

    // Hitbox du mât par défaut (2x2 pixels au sol)
    protected static final VoxelShape SHAPE_POLE = Block.box(7.0D, 0.0D, 7.0D, 9.0D, 8.0D, 9.0D);

    public PanneauDirectionBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return new PanneauDirectionTileEntity();
    }

    // ── Hitbox de Sélection (Englobe parfaitement le mât à n'importe quel angle) ──
    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof PanneauDirectionTileEntity) {
            PanneauDirectionTileEntity tile = (PanneauDirectionTileEntity) te;
            int   poleHeight = Math.max(1, tile.getPoleHeight());
            float yaw        = tile.getRotationYaw();

            // 1. Hauteur exacte jusqu'à la bague/centre du panneau
            double maxY = 8.0D + (poleHeight - 1) * 16.0D;

            // 2. Calcul de l'enveloppe exacte avec marge pour la diagonale
            double rad      = Math.toRadians(yaw);
            double halfSize = 1.30D; // Marge pour englober la diagonale du mât à 45°
            double ext      = halfSize * (Math.abs(Math.cos(rad)) + Math.abs(Math.sin(rad)));

            double minX = 8.0D - ext;
            double maxX = 8.0D + ext;
            double minZ = 8.0D - ext;
            double maxZ = 8.0D + ext;

            return Block.box(minX, 0.0D, minZ, maxX, maxY, maxZ);
        }
        return SHAPE_POLE;
    }

    // ── Collision physique (le joueur marche autour du poteau) ──────────────
    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getShape(state, world, pos, context);
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.INVISIBLE; // Le Renderer gère le rendu dynamique
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (world.isClientSide) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof PanneauDirectionTileEntity) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                    Minecraft.getInstance().setScreen(new PanneauDirectionScreen((PanneauDirectionTileEntity) te));
                });
            }
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
    }
}