package com.creepergreg.mmcustomservermod.init;

import com.creepergreg.mmcustomservermod.container.PanneauAutorouteContainer;
import com.creepergreg.mmcustomservermod.container.PanneauRueContainer;
import net.minecraft.inventory.container.ContainerType;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ContainerInit {
    public static final DeferredRegister<ContainerType<?>> CONTAINERS = DeferredRegister.create(ForgeRegistries.CONTAINERS, "minecraftmodde");

    public static final RegistryObject<ContainerType<PanneauRueContainer>> PANNEAU_GUI = CONTAINERS.register("panneau_gui",
            () -> IForgeContainerType.create(PanneauRueContainer::new));
    public static final RegistryObject<ContainerType<PanneauAutorouteContainer>> PANNEAU_AUTOROUTE_GUI =
            CONTAINERS.register("panneau_autoroute_gui",
                    () -> IForgeContainerType.create(PanneauAutorouteContainer::new));
}