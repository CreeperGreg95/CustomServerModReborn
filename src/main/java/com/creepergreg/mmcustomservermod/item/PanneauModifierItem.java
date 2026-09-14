package com.creepergreg.mmcustomservermod.item;

import com.creepergreg.mmcustomservermod.ModItemGroups;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Clé de panneau — item purement utilitaire.
 *
 * Il n'a pas de comportement actif propre : c'est le bloc (PanneauRueRoubaixBlock)
 * qui vérifie sa présence dans use() avant d'ouvrir le GUI.
 *
 * Pour ajouter plus tard une durabilité ou des particules, c'est ici que ça se passe.
 */
public class PanneauModifierItem extends Item {

    public PanneauModifierItem() {
        super(new Item.Properties()
                .tab(ModItemGroups.CITY_TAB)  // onglet Outils dans le créatif
                .stacksTo(1)                                   // non empilable (comme une clé)
        );
    }

    // ── Tooltip affiché dans l'inventaire ────────────────────────────────────
    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world,
                                List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new StringTextComponent("Permet de modifier un panneau")
                .withStyle(TextFormatting.GRAY));
        tooltip.add(new StringTextComponent("verrouillé dont vous êtes le poseur.")
                .withStyle(TextFormatting.GRAY));
        tooltip.add(new StringTextComponent(" "));
        tooltip.add(new StringTextComponent("Tenez-le en main et faites")
                .withStyle(TextFormatting.DARK_GRAY));
        tooltip.add(new StringTextComponent("clic droit sur le panneau.")
                .withStyle(TextFormatting.DARK_GRAY));
    }
}