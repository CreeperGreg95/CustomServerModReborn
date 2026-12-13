package com.creepergreg.mmcustomservermod.broadcast.item;

import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenPartTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

public class BroadcastLinkerItem extends Item {

    public BroadcastLinkerItem(Properties properties) {
        super(properties);
    }

    public static void setSelectedCircuit(ItemStack stack, String circuitId) {
        stack.getOrCreateTag().putString("SelectedCircuitId", circuitId);
    }

    public static String getSelectedCircuit(ItemStack stack) {
        if (!stack.hasTag()) return "";
        return stack.getTag().getString("SelectedCircuitId");
    }

    @Override
    public ActionResultType onItemUseFirst(ItemStack stack, ItemUseContext context) {
        World world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        PlayerEntity player = context.getPlayer();
        if (player == null) return ActionResultType.PASS;

        TileEntity te = world.getBlockEntity(pos);

        // Si on clique sur un ScreenPartBlock, on remonte au ScreenTileEntity principal
        if (te instanceof ScreenPartTileEntity) {
            BlockPos mainPos = ((ScreenPartTileEntity) te).getMainScreenPos();
            if (mainPos != null) {
                te = world.getBlockEntity(mainPos);
            }
        }

        // 1. Liaison sur un Écran
        if (te instanceof ScreenTileEntity) {
            ScreenTileEntity screen = (ScreenTileEntity) te;

            if (!world.isClientSide) {
                boolean isOwner = screen.getOwnerUUID() == null || screen.getOwnerUUID().equals(player.getUUID());
                if (screen.isLocked() && !isOwner) {
                    player.displayClientMessage(new StringTextComponent("Cet écran est verrouillé par son propriétaire.").withStyle(TextFormatting.RED), true);
                    return ActionResultType.SUCCESS;
                }

                if (player.isShiftKeyDown()) {
                    screen.setBroadcastLink(false, "");
                    player.displayClientMessage(new StringTextComponent("Écran repassé en mode Image normale.").withStyle(TextFormatting.YELLOW), true);
                } else {
                    String circuitId = getSelectedCircuit(stack);
                    if (circuitId.isEmpty()) {
                        player.displayClientMessage(new StringTextComponent("Définissez d'abord un circuit avec /broadcast link <nom_gp>").withStyle(TextFormatting.RED), true);
                    } else {
                        screen.setBroadcastLink(true, circuitId);
                        player.displayClientMessage(new StringTextComponent("Écran lié en direct au GP : " + circuitId).withStyle(TextFormatting.GREEN), true);
                    }
                }
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        // 2. Liaison sur une Caméra
        if (te instanceof CameraTileEntity) {
            CameraTileEntity cam = (CameraTileEntity) te;
            if (!world.isClientSide) {
                String circuitId = getSelectedCircuit(stack);
                if (circuitId.isEmpty()) {
                    player.displayClientMessage(new StringTextComponent("Définissez d'abord un circuit avec /broadcast link <nom_gp>").withStyle(TextFormatting.RED), true);
                } else {
                    cam.setCircuitId(circuitId);
                    player.displayClientMessage(new StringTextComponent("Caméra [" + cam.getCameraId() + "] liée au GP : " + circuitId).withStyle(TextFormatting.GREEN), true);
                }
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        return ActionResultType.PASS;
    }
}