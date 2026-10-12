package com.creepergreg.mmcustomservermod.init;

import com.creepergreg.mmcustomservermod.item.*;
import net.minecraft.item.Item;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ItemInit {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "minecraftmodde");

    // Musiques
    public static final RegistryObject<Item> HUNGRY_FOR_THE_CHASE = ITEMS.register("hungry_for_the_chase",
            HungryForTheChaseItem::new);

    public static final RegistryObject<Item> FORGIVEME = ITEMS.register("forgive_me_spokilulu",
            ForgiveMeSpokiluluItem::new);

    // Outil Ville
    public static final RegistryObject<PanneauModifierItem> PANNEAU_MODIFIER = ITEMS.register("panneau_modifier",
            PanneauModifierItem::new);
}