package com.creepergreg.mmcustomservermod.block;

import com.creepergreg.mmcustomservermod.init.ModTileEntities;
import com.creepergreg.mmcustomservermod.init.ItemInit;
import com.creepergreg.mmcustomservermod.tileentity.PanneauRueTileEntity;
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
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

import javax.annotation.Nullable;

public class PanneauRueBlock extends HorizontalBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected static final VoxelShape SHAPE_NORTH = Block.box(0, 0, 15, 16, 10, 16);
    protected static final VoxelShape SHAPE_SOUTH = Block.box(0, 0,  0, 16, 10,  1);
    protected static final VoxelShape SHAPE_EAST  = Block.box(0, 0,  0,  1, 10, 16);
    protected static final VoxelShape SHAPE_WEST  = Block.box(15, 0, 0, 16, 10, 16);

    public PanneauRueBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    // ── Hitbox ────────────────────────────────────────────────────────────────

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world,
                               BlockPos pos, ISelectionContext ctx) {
        switch (state.getValue(FACING)) {
            case SOUTH: return SHAPE_SOUTH;
            case EAST:  return SHAPE_EAST;
            case WEST:  return SHAPE_WEST;
            default:    return SHAPE_NORTH;
        }
    }

    // ── Placement — enregistre le propriétaire ────────────────────────────────

    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        if (!world.isClientSide && placer instanceof PlayerEntity) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof PanneauRueTileEntity) {
                PlayerEntity player = (PlayerEntity) placer;
                ((PanneauRueTileEntity) te).setOwner(
                        player.getUUID(),
                        player.getName().getString()
                );
            }
        }
    }

    // ── Clic droit — ouvre le GUI avec vérifications verrou ──────────────────

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos,
                                PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!world.isClientSide) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof PanneauRueTileEntity) {
                PanneauRueTileEntity panneau = (PanneauRueTileEntity) te;

                if (panneau.isPermaLocked()) {

                    // ── 1. Le joueur n'est pas le propriétaire ────────────────
                    if (!panneau.isOwner(player)) {
                        player.displayClientMessage(
                                new StringTextComponent(
                                        "§cLa modification de ce panneau est impossible, "
                                                + "vous n'êtes pas §f" + panneau.getOwnerName() + "§c."),
                                true  // true = barre d'action (sous la croix), pas le chat
                        );
                        return ActionResultType.FAIL;
                    }

                    // ── 2. Le joueur est le propriétaire mais n'a pas la clé ──
                    if (!hasModifierItem(player)) {
                        // On crée un composant de texte complexe qui sera traduit par le Minecraft du joueur
                        player.displayClientMessage(
                                new StringTextComponent("§6Utilisez §f")
                                        .append(new TranslationTextComponent(ItemInit.PANNEAU_MODIFIER.get().getDescriptionId()))
                                        .append(new StringTextComponent("§6 pour modifier ce panneau.")),
                                true
                        );
                        return ActionResultType.FAIL;
                    }

                    // ── 3. Propriétaire + clé en main → laisse passer ─────────
                }

                // Ouvre le GUI (chemin normal)
                NetworkHooks.openGui(
                        (ServerPlayerEntity) player,
                        panneau,
                        pos
                );
            }
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
    }

    /**
     * Vérifie si le joueur tient la Clé de panneau
     * dans sa main principale OU sa main secondaire.
     */
    private boolean hasModifierItem(PlayerEntity player) {
        return isModifierItem(player.getItemInHand(Hand.MAIN_HAND))
                || isModifierItem(player.getItemInHand(Hand.OFF_HAND));
    }

    private boolean isModifierItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == ItemInit.PANNEAU_MODIFIER.get();
    }


    // ── TileEntity ────────────────────────────────────────────────────────────

    @Override
    public boolean hasTileEntity(BlockState state) { return true; }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return ModTileEntities.PANNEAU_ROUBAIX.get().create();
    }

    // ── Rotation ──────────────────────────────────────────────────────────────

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public int getLightBlock(BlockState state, IBlockReader world, BlockPos pos) {
        return 0;
    }
}