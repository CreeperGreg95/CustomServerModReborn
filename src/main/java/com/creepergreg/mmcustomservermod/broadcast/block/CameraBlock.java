package com.creepergreg.mmcustomservermod.broadcast.block;

import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class CameraBlock extends HorizontalBlock {

    private static final VoxelShape SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 14.0D, 12.0D);

    public CameraBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return new CameraTileEntity();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof CameraTileEntity) {
                Direction facing = state.getValue(FACING);
                ((CameraTileEntity) te).setDefaultOrientation(facing.toYRot(), 10.0F);
            }
        }
    }

    @Override
    public net.minecraft.block.BlockRenderType getRenderShape(BlockState state) {
        return net.minecraft.block.BlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (hand != Hand.MAIN_HAND) return ActionResultType.PASS;

        if (!world.isClientSide) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof CameraTileEntity) {
                CameraTileEntity cam = (CameraTileEntity) te;
                String circuit = cam.getCircuitId().isEmpty() ? "Aucun (non liée)" : cam.getCircuitId();
                player.displayClientMessage(
                        new StringTextComponent("[Caméra " + cam.getCameraId() + "] GP: " + circuit)
                                .withStyle(cam.getCircuitId().isEmpty() ? TextFormatting.YELLOW : TextFormatting.AQUA),
                        true
                );
            }
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
    }
}