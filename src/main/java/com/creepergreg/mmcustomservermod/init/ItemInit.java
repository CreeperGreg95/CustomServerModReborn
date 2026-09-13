package com.creepergreg.mmcustomservermod.init;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import com.creepergreg.mmcustomservermod.ModItemGroups;
import com.creepergreg.mmcustomservermod.item.HungryForTheChaseItem;
import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.item.RBItemItem;
import com.creepergreg.mmcustomservermod.item.RBXItem2Item;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ItemInit {
    // À la ligne 21 de BlockInit.java, remplace par :
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "minecraftmodde");

    public static final RegistryObject<Item> HUNGRY_FOR_THE_CHASE = ITEMS.register("hungry_for_the_chase",
            HungryForTheChaseItem::new);

    public static final RegistryObject<Item> RB_ITEM = ITEMS.register("rb_item",
            RBItemItem::new);

    public static final RegistryObject<Item> RBX_ITEM_2 = ITEMS.register("rbx_item_2",
            RBXItem2Item::new);

    // Clé de panneau — permet au poseur d'un panneau verrouillé de le modifier
    public static final RegistryObject<PanneauModifierItem> PANNEAU_MODIFIER = ITEMS.register("panneau_modifier",
            PanneauModifierItem::new);

    // Item du Panneau Direction enregistré manuellement ici
    public static final RegistryObject<Item> PANNEAU_DIRECTION_ITEM = ITEMS.register("panneau_direction",
            () -> new BlockItem(BlockInit.PANNEAU_DIRECTION.get(), new Item.Properties().tab(ModItemGroups.CITY_TAB)));

    public static final RegistryObject<Item> SCREEN_BLOCK = ITEMS.register("screen_block",
            () -> new BlockItem(
                    BlockInit.SCREEN_BLOCK.get(),
                    new Item.Properties().tab(ModItemGroups.CITY_TAB) // Remplacez par le nom de votre onglet
            ));
}

/* A FAIRE */
/* -> Modifier les hitbox des blocks */
/* -> Gérer la rotation des blocs sur les axes horizontaux */
/* -> Mettre les textures des blocks en items dans la main */
/* -> Créer un nouveau répertoire créatif (Highways) et mettre dedans les poteaux d'autoroute */