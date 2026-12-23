package com.mothfet.onthefence.item;

import com.mothfet.onthefence.block.HalfFenceBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;


public class HalfFenceItem extends BlockItem {
    private final HalfFenceBlock halfFence;

    public HalfFenceItem(HalfFenceBlock block, Properties properties) {
        super(block, properties);
        this.halfFence = block;
    }

    @Override
    public Component getName(ItemStack itemStack) {
        return halfFence.getName();
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
        return ForgeHooks.getBurnTime(new ItemStack(halfFence.getBaseFence()), recipeType) / 2;
    }
}
