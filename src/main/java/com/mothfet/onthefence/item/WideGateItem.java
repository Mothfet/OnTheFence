package com.mothfet.onthefence.item;

import com.mothfet.onthefence.block.WideGateBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

public class WideGateItem extends BlockItem {
    private final WideGateBlock wideGate;

    public WideGateItem(WideGateBlock block, Properties properties) {
        super(block, properties);
        this.wideGate = block;
    }

    @Override
    public Component getName(ItemStack itemStack) {return wideGate.getName();}

    // burn baby burn
    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
        Block baseGate = wideGate.getBaseGate();
        if (baseGate == null) return 0;
        return ForgeHooks.getBurnTime(new ItemStack(baseGate), recipeType) * wideGate.getWidth();
    }
}
