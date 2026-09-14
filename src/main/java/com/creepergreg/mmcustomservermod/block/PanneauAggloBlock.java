package com.creepergreg.mmcustomservermod.block;

import com.creepergreg.mmcustomservermod.client.gui.PanneauAggloScreen;
import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAggloTileEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

public class PanneauAggloBlock extends HorizontalBlock {

    public static final DirectionProperty FACING = HorizontalBlock.FACING;

    public PanneauAggloBlock() {
        super(AbstractBlock.Properties.of(Material.METAL)
                .strength(2.0F, 3.0F)
                .sound(SoundType.METAL)
                .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return new PanneauAggloTileEntity();
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader worldIn, BlockPos pos, ISelectionContext context) {
        Direction dir = state.getValue(FACING);
        TileEntity teRaw = worldIn.getBlockEntity(pos);
        PanneauAggloTileEntity te = (teRaw instanceof PanneauAggloTileEntity) ? (PanneauAggloTileEntity) teRaw : null;

        int height = (te != null) ? te.getPoleHeight() : 1;
        boolean isNS = (dir.getAxis() != Direction.Axis.X);

        // 1. Poteau
        double poleTopY = (height == 2) ? 37.5D : 21.5D;
        VoxelShape poleShape = Block.box(7.0D, 0.0D, 7.0D, 9.0D, poleTopY, 9.0D);

        // 2. Panneau Principal
        double boardMinY = (height == 2) ? 33.5D : 17.5D;
        double boardMaxY = (height == 2) ? 41.5D : 25.5D;
        VoxelShape boardShape = isNS ? Block.box(-3.6D, boardMinY, 7.0D, 19.6D, boardMaxY, 9.0D)
                : Block.box(7.0D, boardMinY, -3.6D, 9.0D, boardMaxY, 19.6D);

        VoxelShape totalShape = VoxelShapes.or(poleShape, boardShape);

        // 3. Cartouche Supérieur adapté à la longueur du texte
        if (te != null && te.isShowCartouche() && te.getCartoucheType() != 6 && !te.getCartoucheText().trim().isEmpty()) {
            int charCount = te.getCartoucheText().trim().length();
            float approxPx = charCount * 6.5F;
            float cW = Math.max(0.44F, (approxPx * 0.012F) + 0.12F);
            double halfCW = Math.min(8.0D, cW * 8.0D);

            double cartMinY = boardMaxY;
            double cartMaxY = boardMaxY + 3.0D;

            VoxelShape cartoucheShape = isNS ? Block.box(8.0D - halfCW, cartMinY, 7.0D, 8.0D + halfCW, cartMaxY, 9.0D)
                    : Block.box(7.0D, cartMinY, 8.0D - halfCW, 9.0D, cartMaxY, 8.0D + halfCW);

            totalShape = VoxelShapes.or(totalShape, cartoucheShape);
        }

        return totalShape;
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    // Enregistre le poseur comme propriétaire initial
    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (placer instanceof PlayerEntity) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof PanneauAggloTileEntity) {
                ((PanneauAggloTileEntity) te).setOwnerUUID(placer.getUUID());
            }
        }
    }

    @Override
    public ActionResultType use(BlockState state, World worldIn, BlockPos pos, PlayerEntity player, Hand handIn, BlockRayTraceResult hit) {
        if (handIn != Hand.MAIN_HAND) return ActionResultType.PASS;

        TileEntity te = worldIn.getBlockEntity(pos);
        if (te instanceof PanneauAggloTileEntity) {
            PanneauAggloTileEntity sign = (PanneauAggloTileEntity) te;

            boolean hasKey = player.getMainHandItem().getItem() instanceof PanneauModifierItem
                    || player.getOffhandItem().getItem() instanceof PanneauModifierItem;

            boolean isOwner = sign.getOwnerUUID() == null || sign.getOwnerUUID().equals(player.getUUID());

            // Sécurité : si le panneau est verrouillé, seul le proprio tenant la clé peut ouvrir
            if (sign.isLocked()) {
                if (!isOwner) {
                    if (worldIn.isClientSide) {
                        player.displayClientMessage(new StringTextComponent("Ce panneau est verrouillé par son propriétaire.").withStyle(TextFormatting.RED), true);
                    }
                    return ActionResultType.sidedSuccess(worldIn.isClientSide);
                }
                if (!hasKey) {
                    if (worldIn.isClientSide) {
                        player.displayClientMessage(new StringTextComponent("Tenez la Clé de panneau en main pour modifier ce panneau.").withStyle(TextFormatting.YELLOW), true);
                    }
                    return ActionResultType.sidedSuccess(worldIn.isClientSide);
                }
            }

            if (worldIn.isClientSide) {
                openGui(sign);
            }
            return ActionResultType.sidedSuccess(worldIn.isClientSide);
        }
        return ActionResultType.sidedSuccess(worldIn.isClientSide);
    }

    @OnlyIn(Dist.CLIENT)
    private void openGui(PanneauAggloTileEntity te) {
        Minecraft.getInstance().setScreen(new PanneauAggloScreen(te));
    }
}