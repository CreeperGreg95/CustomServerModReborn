package com.creepergreg.mmcustomservermod.block;

import com.creepergreg.mmcustomservermod.client.gui.ScreenClientAccess;
import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalBlock;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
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
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class ScreenBlock extends HorizontalBlock {

    public ScreenBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof ScreenTileEntity) {
            ScreenTileEntity master = (ScreenTileEntity) te;
            Direction facing = state.getValue(FACING);
            return ScreenPartBlock.calculateCroppedHitbox(pos, pos, facing, master.getDisplayWidth(), master.getDisplayHeight(), master.getDepthOffset());
        }
        return VoxelShapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getShape(state, world, pos, context);
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return new ScreenTileEntity();
    }

    // Enregistrement du poseur comme propriétaire du panneau
    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (placer instanceof PlayerEntity) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof ScreenTileEntity) {
                ((ScreenTileEntity) te).setOwnerUUID(placer.getUUID());
            }
        }
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (hand != Hand.MAIN_HAND) return ActionResultType.PASS;

        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof ScreenTileEntity) {
            ScreenTileEntity screen = (ScreenTileEntity) te;

            boolean hasKey = player.getMainHandItem().getItem() instanceof PanneauModifierItem
                    || player.getOffhandItem().getItem() instanceof PanneauModifierItem;

            boolean isOwner = screen.getOwnerUUID() == null || screen.getOwnerUUID().equals(player.getUUID());

            // Si le panneau est verrouillé : vérification du propriétaire et de la clé
            if (screen.isLocked()) {
                if (!isOwner) {
                    if (world.isClientSide) {
                        player.displayClientMessage(new StringTextComponent("Cet écran est verrouillé par son propriétaire.").withStyle(TextFormatting.RED), true);
                    }
                    return ActionResultType.sidedSuccess(world.isClientSide);
                }
                if (!hasKey) {
                    if (world.isClientSide) {
                        player.displayClientMessage(new StringTextComponent("Tenez la Clé de panneau en main pour modifier cet écran.").withStyle(TextFormatting.YELLOW), true);
                    }
                    return ActionResultType.sidedSuccess(world.isClientSide);
                }
            }

            if (world.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ScreenClientAccess.open(screen));
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
    }

    // Bouclier d'1 seconde après validation
    @Override
    public boolean removedByPlayer(BlockState state, World world, BlockPos pos, PlayerEntity player, boolean willHarvest, FluidState fluid) {
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof ScreenTileEntity) {
            long timeSinceConfig = System.currentTimeMillis() - ((ScreenTileEntity) te).getLastConfiguredTime();
            if (timeSinceConfig < 1000) {
                return false;
            }
        }
        return world.setBlock(pos, fluid.createLegacyBlock(), world.isClientSide ? 11 : 3);
    }
}