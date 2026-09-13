package com.creepergreg.mmcustomservermod.block;

import com.creepergreg.mmcustomservermod.client.gui.ScreenConfigScreen;
import com.creepergreg.mmcustomservermod.tileentity.ScreenPartTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.fluid.FluidState;

import javax.annotation.Nullable;

public class ScreenPartBlock extends Block {

    public ScreenPartBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof ScreenPartTileEntity) {
            BlockPos mainPos = ((ScreenPartTileEntity) te).getMainScreenPos();
            if (mainPos != null) {
                TileEntity mainTe = world.getBlockEntity(mainPos);
                if (mainTe instanceof ScreenTileEntity) {
                    ScreenTileEntity master = (ScreenTileEntity) mainTe;
                    Direction facing = master.getBlockState().getValue(HorizontalBlock.FACING);
                    return calculateCroppedHitbox(pos, mainPos, facing, master.getDisplayWidth(), master.getDisplayHeight(), master.getDepthOffset());
                }
            }
        }
        return VoxelShapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getShape(state, world, pos, context);
    }

    /**
     * Calcule la forme 3D découpée précisément aux dimensions de l'écran pour ce bloc spécifique
     */
    public static VoxelShape calculateCroppedHitbox(BlockPos currentPos, BlockPos mainPos, Direction facing, float width, float height, int depth) {
        // Vecteur horizontal de gauche à droite vue de face
        Direction hDir;
        switch (facing) {
            case NORTH: hDir = Direction.EAST; break;
            case SOUTH: hDir = Direction.WEST; break;
            case EAST:  hDir = Direction.SOUTH; break;
            case WEST:  hDir = Direction.NORTH; break;
            default:    hDir = Direction.EAST; break;
        }

        // Décalage horizontal (k) et vertical (dy) par rapport au bloc d'ancrage principal
        int k = (currentPos.getX() - mainPos.getX()) * hDir.getStepX() + (currentPos.getZ() - mainPos.getZ()) * hDir.getStepZ();
        int dy = currentPos.getY() - mainPos.getY();

        if (dy < 0 || dy >= Math.ceil(height)) return VoxelShapes.empty();

        // Découpage horizontal dans ce bloc local [0.0 à 1.0]
        double uMin = Math.max(0.0D, (-width / 2.0D) - (k - 0.5D));
        double uMax = Math.min(1.0D, (width / 2.0D) - (k - 0.5D));

        if (uMin >= uMax - 0.0001D) return VoxelShapes.empty();

        // Découpage vertical dans ce bloc local [0.0 à 1.0]
        double yMin = 0.0D;
        double yMax = Math.min(1.0D, height - dy);

        if (yMin >= yMax - 0.0001D) return VoxelShapes.empty();

        // Position de l'épaisseur en Z
        double zPos = Math.max(1, Math.min(16, depth)) / 16.0D;
        double thick = 0.06D;
        double zMin = Math.max(0.0D, zPos - thick);
        double zMax = Math.min(1.0D, zPos + thick);

        switch (facing) {
            case NORTH:
                double zNMin = Math.max(0.0D, 1.0D - zPos - thick);
                double zNMax = Math.min(1.0D, 1.0D - zPos + thick);
                return VoxelShapes.box(uMin, yMin, zNMin, uMax, yMax, zNMax);

            case SOUTH:
                return VoxelShapes.box(1.0D - uMax, yMin, zMin, 1.0D - uMin, yMax, zMax);

            case EAST:
                return VoxelShapes.box(zMin, yMin, uMin, zMax, yMax, uMax);

            case WEST:
                double zWMin = Math.max(0.0D, 1.0D - zPos - thick);
                double zWMax = Math.min(1.0D, 1.0D - zPos + thick);
                return VoxelShapes.box(zWMin, yMin, 1.0D - uMax, zWMax, yMax, 1.0D - uMin);

            default:
                return VoxelShapes.empty();
        }
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return new ScreenPartTileEntity();
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof ScreenPartTileEntity) {
            BlockPos mainPos = ((ScreenPartTileEntity) te).getMainScreenPos();
            if (mainPos != null) {
                TileEntity mainTe = world.getBlockEntity(mainPos);
                if (mainTe instanceof ScreenTileEntity) {
                    if (world.isClientSide && hand == Hand.MAIN_HAND) {
                        Minecraft.getInstance().setScreen(new ScreenConfigScreen((ScreenTileEntity) mainTe));
                    }
                    return ActionResultType.sidedSuccess(world.isClientSide);
                }
            }
        }
        return ActionResultType.PASS;
    }

    @Override
    public void onRemove(BlockState state, World world, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof ScreenPartTileEntity) {
                BlockPos mainPos = ((ScreenPartTileEntity) te).getMainScreenPos();
                if (mainPos != null && !pos.equals(mainPos)) {
                    world.destroyBlock(mainPos, true);
                }
            }
            super.onRemove(state, world, pos, newState, isMoving);
        }
    }

    // Bouclier d'1 seconde sur toutes les parties de l'écran
    @Override
    public boolean removedByPlayer(BlockState state, World world, BlockPos pos, PlayerEntity player, boolean willHarvest, FluidState fluid) {
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof ScreenPartTileEntity) {
            BlockPos mainPos = ((ScreenPartTileEntity) te).getMainScreenPos();
            if (mainPos != null) {
                TileEntity mainTe = world.getBlockEntity(mainPos);
                if (mainTe instanceof ScreenTileEntity) {
                    long timeSinceConfig = System.currentTimeMillis() - ((ScreenTileEntity) mainTe).getLastConfiguredTime();
                    if (timeSinceConfig < 1000) {
                        return false; // REFUSE la destruction par clic accidentel !
                    }
                }
            }
        }
        return world.setBlock(pos, fluid.createLegacyBlock(), world.isClientSide ? 11 : 3);
    }
}