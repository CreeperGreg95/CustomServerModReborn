package com.creepergreg.mmcustomservermod.events;

import com.creepergreg.mmcustomservermod.tileentity.PanneauRueTileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Gère la protection à la destruction des panneaux verrouillés.
 *
 * On utilise BlockEvent.BreakEvent plutôt que onBlockStartBreak()
 * car cette méthode n'est pas disponible dans toutes les versions de Forge 1.16.
 *
 * À enregistrer dans la classe principale avec :
 *   MinecraftForge.EVENT_BUS.register(new ModBlockEvents());
 * OU en ajoutant @Mod.EventBusSubscriber (voir ci-dessous).
 */
@Mod.EventBusSubscriber(modid = "minecraftmodde")
public class ModBlockEvents {

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        // On ne travaille que côté serveur
        if (!(event.getWorld() instanceof World)) return;
        World world = (World) event.getWorld();
        if (world.isClientSide) return;

        BlockPos pos = event.getPos();
        TileEntity te = world.getBlockEntity(pos);
        if (!(te instanceof PanneauRueTileEntity)) return;

        PanneauRueTileEntity panneau = (PanneauRueTileEntity) te;
        PlayerEntity player = event.getPlayer();

        // Si le panneau est verrouillé et que le joueur n'est pas le poseur → annule
        if (panneau.isPermaLocked() && !panneau.isOwner(player)) {
            event.setCanceled(true);
            player.displayClientMessage(
                    new StringTextComponent(
                            "§cLa destruction de ce panneau est impossible, "
                                    + "vous n'êtes pas §f" + panneau.getOwnerName() + "§c."),
                    true  // true = barre d'action (sous la croix)
            );
        }
    }
}