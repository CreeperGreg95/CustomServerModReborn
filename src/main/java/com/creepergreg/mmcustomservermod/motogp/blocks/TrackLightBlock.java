package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class TrackLightBlock extends ContainerBlock {

    public static final DirectionProperty FACING = HorizontalBlock.FACING;

    private static final VoxelShape SHAPE_NORTH = Block.box(0.5, 5.0, 5.0, 15.5, 11.0, 11.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0.5, 5.0, 5.0, 15.5, 11.0, 11.0);
    private static final VoxelShape SHAPE_EAST  = Block.box(5.0, 5.0, 0.5, 11.0, 11.0, 15.5);
    private static final VoxelShape SHAPE_WEST  = Block.box(5.0, 5.0, 0.5, 11.0, 11.0, 15.5);

    public TrackLightBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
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
        Direction dir = state.getValue(FACING);
        switch (dir) {
            case EAST:  return SHAPE_EAST;
            case WEST:  return SHAPE_WEST;
            case SOUTH: return SHAPE_SOUTH;
            case NORTH:
            default:    return SHAPE_NORTH;
        }
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos,
                                PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!world.isClientSide && hand == Hand.MAIN_HAND) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof TrackLightTileEntity) {
                TrackLightTileEntity light = (TrackLightTileEntity) te;
                TrackLightTileEntity.LightState nextState;
                switch (light.getCurrentState()) {
                    case OFF:     nextState = TrackLightTileEntity.LightState.START_1; break;
                    case START_1: nextState = TrackLightTileEntity.LightState.START_2; break;
                    case START_2: nextState = TrackLightTileEntity.LightState.START_3; break;
                    case START_3: nextState = TrackLightTileEntity.LightState.START_4; break;
                    case START_4: nextState = TrackLightTileEntity.LightState.START_5; break;
                    case START_5: nextState = TrackLightTileEntity.LightState.GREEN;   break;
                    case GREEN:   nextState = TrackLightTileEntity.LightState.RED_FIXED; break;
                    default:      nextState = TrackLightTileEntity.LightState.OFF;      break;
                }
                light.setCurrentState(nextState);
                player.sendMessage(
                        new StringTextComponent("§e[Track Light] État : " + nextState.name())
                                .withStyle(TextFormatting.YELLOW),
                        player.getUUID()
                );
            }
        }
        return ActionResultType.SUCCESS;
    }
}