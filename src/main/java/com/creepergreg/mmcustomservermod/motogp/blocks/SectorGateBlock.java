package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.tileentity.SectorGateTileEntity;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import javax.annotation.Nullable;
import java.util.Random;

public class SectorGateBlock extends ContainerBlock {
    public static final DirectionProperty FACING = HorizontalBlock.FACING;

    public SectorGateBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader worldIn) {
        return new SectorGateTileEntity();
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
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!world.isClientSide && hand == Hand.MAIN_HAND) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof SectorGateTileEntity) {
                SectorGateTileEntity gate = (SectorGateTileEntity) te;
                if (player.isShiftKeyDown()) {
                    gate.setExit(!gate.isExit());
                    player.sendMessage(new StringTextComponent("§e[Sector Gate] Type : " + (gate.isExit() ? "SORTIE" : "ENTRÉE")).withStyle(TextFormatting.YELLOW), player.getUUID());
                } else {
                    int nextSector = (gate.getSectorId() % 4) + 1;
                    gate.setSectorId(nextSector);
                    player.sendMessage(new StringTextComponent("§b[Sector Gate] Secteur : " + nextSector).withStyle(TextFormatting.AQUA), player.getUUID());
                }
            }
        }
        return ActionResultType.SUCCESS;
    }

    @Override
    public void onPlace(BlockState state, World world, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!world.isClientSide) {
            GateSweepDetector.register((ServerWorld) world, pos, false);
            world.getBlockTicks().scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void tick(BlockState state, ServerWorld world, BlockPos pos, Random rand) {
        GateSweepDetector.register(world, pos, false);
        world.getBlockTicks().scheduleTick(pos, this, 1);
    }
}
