package com.creepergreg.mmcustomservermod.item; // <--- BIEN VERIFIER CETTE LIGNE

import com.creepergreg.mmcustomservermod.ModItemGroups;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import javax.annotation.Nullable;
import java.util.List;

public class ForgiveMeSpokiluluItem extends MusicDiscItem {
    public ForgiveMeSpokiluluItem() {
        super(0, new SoundEvent(new ResourceLocation("minecraftmodde", "forgivemespokilulu")),
                new Item.Properties().tab(ModItemGroups.MUSICS_TAB).stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean isFoil(ItemStack itemstack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack itemstack, @Nullable World world, List<ITextComponent> list, ITooltipFlag flag) {
        super.appendHoverText(itemstack, world, list, flag);
        list.add(new StringTextComponent("Will266"));
    }
}