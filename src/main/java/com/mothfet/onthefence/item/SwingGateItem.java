package com.mothfet.onthefence.item;

import com.mothfet.onthefence.block.SwingGateBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

public class SwingGateItem extends BlockItem {
    private final SwingGateBlock swingGate;

    public SwingGateItem(SwingGateBlock block, Properties properties) {
        super(block, properties);
        this.swingGate = block;
    }

    @Override
    public Component getName(ItemStack itemStack) {
        return swingGate.getName();
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
        if (swingGate.getBaseGate() == null) return 0;
        return ForgeHooks.getBurnTime(new ItemStack(swingGate.getBaseGate()), recipeType) * 2;
    }
}