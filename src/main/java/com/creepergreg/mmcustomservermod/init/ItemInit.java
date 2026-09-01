package com.creepergreg.mmcustomservermod.init;

import com.creepergreg.mmcustomservermod.ModItemGroups;
import com.creepergreg.mmcustomservermod.item.HungryForTheChaseItem;
import com.creepergreg.mmcustomservermod.item.PanneauModifierItem;
import com.creepergreg.mmcustomservermod.item.RBItemItem;
import com.creepergreg.mmcustomservermod.item.RBXItem2Item;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import static com.creepergreg.mmcustomservermod.init.BlockInit.HIGHWAY_ANGLE_POTEAU;

public class ItemInit {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "minecraftmodde");

    public static final RegistryObject<Item> HUNGRY_FOR_THE_CHASE = ITEMS.register("hungry_for_the_chase",
            () -> new HungryForTheChaseItem());

    public static final RegistryObject<Item> RB_ITEM = ITEMS.register("rb_item",
            () -> new RBItemItem());

    public static final RegistryObject<Item> RBX_ITEM_2 = ITEMS.register("rbx_item_2",
            () -> new RBXItem2Item());

    // Clé de panneau — permet au poseur d'un panneau verrouillé de le modifier
    public static final RegistryObject<PanneauModifierItem> PANNEAU_MODIFIER = ITEMS.register("panneau_modifier",
            () -> new PanneauModifierItem());

    public static final RegistryObject<Item> PANNEAU_DIRECTION_ITEM = ITEMS.register("panneau_direction",
            () -> new BlockItem(BlockInit.PANNEAU_DIRECTION.get(), new Item.Properties().tab(ModItemGroups.CITY_TAB)));
}

/* A FAIRE */
/* -> Modifier les hitbox des blocks */
/* -> Gérer la rotation des blocs sur les axes horizontaux */
/* -> Mettre les textures des blocks en items dans la main */
/* -> Créer un nouveau répertoire créatif (Highways) et mettre dedans les poteaux d'autoroute */
/* -> Commencer la transition des panneaux de villes vers des tile entities (Entrée / Sortie) */