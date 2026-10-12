package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.gui.FlagPanelContainer;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.IBooleanFunction;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

import javax.annotation.Nullable;

public class FlagPanelBlock extends ContainerBlock {

    public static final DirectionProperty FACING =
            net.minecraft.block.HorizontalBlock.FACING;

    // ============================================================
    // HITBOX — mât uniquement (le panneau dépasse du bloc)
    // ============================================================

    // Mât : 6×16×6 pixels centrés (0.375 → 0.625)
    private static final VoxelShape SHAPE_MAST =
            Block.box(6, 0, 6, 10, 16, 10);

    public FlagPanelBlock(Properties props) {
        // noOcclusion() → corrige le vide en dessous du bloc
        super(props.noOcclusion());

        this.registerDefaultState(
                stateDefinition
                        .any()
                        .setValue(FACING, net.minecraft.util.Direction.NORTH)
        );
    }

    // ============================================================
    // TILE ENTITY
    // ============================================================

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader world) {
        return new FlagPanelTileEntity();
    }

    // ============================================================
    // RENDU — le renderer TER s'occupe de tout
    // ============================================================

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    // ============================================================
    // HITBOX
    // ============================================================

    @Override
    public VoxelShape getShape(
            BlockState state,
            IBlockReader world,
            BlockPos pos,
            ISelectionContext ctx) {

        return SHAPE_MAST;
    }

    @Override
    public VoxelShape getCollisionShape(
            BlockState state,
            IBlockReader world,
            BlockPos pos,
            ISelectionContext ctx) {

        return SHAPE_MAST;
    }

    // ============================================================
    // FIX VIDE EN DESSOUS
    // Empêche Minecraft de "culler" la face du bloc en dessous
    // ============================================================

    @Override
    public boolean propagatesSkylightDown(
            BlockState state, IBlockReader reader, BlockPos pos) {
        return true;
    }

    @Override
    public int getLightBlock(BlockState state, IBlockReader world, BlockPos pos) {
        return 0;
    }

    @Override
    public float getShadeBrightness(BlockState state, IBlockReader world, BlockPos pos) {
        return 1.0f;
    }

    // ============================================================
    // ORIENTATION
    // ============================================================

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext ctx) {
        return defaultBlockState().setValue(
                FACING,
                ctx.getHorizontalDirection().getOpposite()
        );
    }

    @Override
    protected void createBlockStateDefinition(
            StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    // ============================================================
    // GUI
    // ============================================================

    @Override
    public ActionResultType use(
            BlockState state,
            World world,
            BlockPos pos,
            PlayerEntity player,
            Hand hand,
            BlockRayTraceResult hit) {

        if (!world.isClientSide && hand == Hand.MAIN_HAND) {

            TileEntity te = world.getBlockEntity(pos);

            if (te instanceof FlagPanelTileEntity) {

                FlagPanelTileEntity flagTE = (FlagPanelTileEntity) te;

                INamedContainerProvider provider =
                        new INamedContainerProvider() {

                            @Override
                            public StringTextComponent getDisplayName() {
                                return new StringTextComponent("Panneau LED — Mât");
                            }

                            @Nullable
                            @Override
                            public Container createMenu(
                                    int id,
                                    net.minecraft.entity.player.PlayerInventory inv,
                                    PlayerEntity p) {
                                return new FlagPanelContainer(id, inv, flagTE);
                            }
                        };

                NetworkHooks.openGui(
                        (ServerPlayerEntity) player,
                        provider,
                        buf -> buf.writeBlockPos(pos)
                );
            }
        }

        return ActionResultType.sidedSuccess(world.isClientSide);
    }
}