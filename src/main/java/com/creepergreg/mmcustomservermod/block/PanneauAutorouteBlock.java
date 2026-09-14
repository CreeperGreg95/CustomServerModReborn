package com.creepergreg.mmcustomservermod.block;

import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAutorouteTileEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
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
import net.minecraftforge.fml.network.NetworkHooks;

import javax.annotation.Nullable;

public class PanneauAutorouteBlock extends Block {
    public static final DirectionProperty FACING = HorizontalBlock.FACING;

    public PanneauAutorouteBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return new PanneauAutorouteTileEntity();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (placer instanceof PlayerEntity) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof PanneauAutorouteTileEntity) {
                ((PanneauAutorouteTileEntity) te).setOwnerUUID(placer.getUUID());
            }
        }
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (hand != Hand.MAIN_HAND) return ActionResultType.PASS;

        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof PanneauAutorouteTileEntity) {
            PanneauAutorouteTileEntity panneau = (PanneauAutorouteTileEntity) te;

            boolean hasKey = player.getMainHandItem().getItem() instanceof PanneauModifierItem
                    || player.getOffhandItem().getItem() instanceof PanneauModifierItem;

            boolean isOwner = panneau.getOwnerUUID() == null || panneau.getOwnerUUID().equals(player.getUUID());

            if (panneau.isLocked()) {
                if (!isOwner) {
                    if (world.isClientSide) {
                        player.displayClientMessage(new StringTextComponent("Ce panneau est verrouillé par son propriétaire.").withStyle(TextFormatting.RED), true);
                    }
                    return ActionResultType.sidedSuccess(world.isClientSide);
                }
                if (!hasKey) {
                    if (world.isClientSide) {
                        player.displayClientMessage(new StringTextComponent("Tenez la Clé de panneau en main pour modifier ce panneau.").withStyle(TextFormatting.YELLOW), true);
                    }
                    return ActionResultType.sidedSuccess(world.isClientSide);
                }
            }

            if (!world.isClientSide) {
                NetworkHooks.openGui((ServerPlayerEntity) player, panneau, pos);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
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
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirrorIn) {
        return state.rotate(mirrorIn.getRotation(state.getValue(FACING)));
    }

    protected static final VoxelShape SHAPE_N = Block.box(0.0D, 0.0D, 15.0D, 16.0D, 16.0D, 16.0D);
    protected static final VoxelShape SHAPE_S = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 1.0D);
    protected static final VoxelShape SHAPE_E = Block.box(0.0D, 0.0D, 0.0D, 1.0D, 16.0D, 16.0D);
    protected static final VoxelShape SHAPE_W = Block.box(15.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader worldIn, BlockPos pos, ISelectionContext context) {
        switch (state.getValue(FACING)) {
            case NORTH: return SHAPE_N;
            case SOUTH: return SHAPE_S;
            case EAST:  return SHAPE_E;
            case WEST:  return SHAPE_W;
            default: return SHAPE_N;
        }
    }
}