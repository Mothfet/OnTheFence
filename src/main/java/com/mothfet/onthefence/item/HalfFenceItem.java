package com.mothfet.onthefence.item;

import com.mothfet.onthefence.block.HalfFenceBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;


public class HalfFenceItem extends BlockItem {
    public HalfFenceItem(HalfFenceBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return this.getBlock().getName();
    }

    @Override
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        HalfFenceBlock block = (HalfFenceBlock)this.getBlock();
        return ForgeHooks.getBurnTime(new ItemStack(block.getBaseFence()), recipeType) / 2;
    }
}
