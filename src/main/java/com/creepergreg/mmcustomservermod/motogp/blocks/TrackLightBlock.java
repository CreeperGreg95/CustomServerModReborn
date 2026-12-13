package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class TrackLightBlock extends ContainerBlock {

    public static final DirectionProperty FACING = HorizontalBlock.FACING;
    public static final IntegerProperty LIGHT_LEVEL = IntegerProperty.create("light_level", 0, 15);

    public TrackLightBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIGHT_LEVEL, 0));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader worldIn) {
        return new TrackLightTileEntity();
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        TileEntity tile = world.getBlockEntity(pos);
        double scale = tile instanceof TrackLightTileEntity ? ((TrackLightTileEntity) tile).getScale() : 1;
        boolean eastWest = state.getValue(FACING).getAxis() == Direction.Axis.X;
        return Block.box(8 - (eastWest ? 3 : 7.5) * scale, 8 - 3 * scale, 8 - (eastWest ? 7.5 : 3) * scale,
                8 + (eastWest ? 3 : 7.5) * scale, 8 + 3 * scale, 8 + (eastWest ? 7.5 : 3) * scale);

    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIGHT_LEVEL);
    }

    // Le clic droit règle uniquement la taille ; la course commande la couleur.
    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos,
                                PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (hand != Hand.MAIN_HAND) return ActionResultType.PASS;
        if (!player.hasPermissions(2)) return ActionResultType.FAIL;
        TileEntity tile = world.getBlockEntity(pos);
        if (!world.isClientSide && tile instanceof TrackLightTileEntity) {
            ((TrackLightTileEntity) tile).cycleScale(player.isShiftKeyDown());
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Taille des feux : x" + ((TrackLightTileEntity) tile).getScale()), true);
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
    }
}
