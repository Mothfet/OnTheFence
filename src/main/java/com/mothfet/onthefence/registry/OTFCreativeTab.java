package com.mothfet.onthefence.registry;

import com.mothfet.onthefence.OnTheFence;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class OTFCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OnTheFence.MODID);

    public static final RegistryObject<CreativeModeTab> ON_THE_FENCE = TABS.register("on_the_fence", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.onthefence"))
            .icon(OTFCreativeTab::icon)
            .displayItems((parameters, output) -> {
                OTFBlocks.getHalfFences().values().forEach(output::accept);
                OTFBlocks.getSwingGates().values().forEach(output::accept);
            })
            .build());

    // dark oak half fence icon
    private static ItemStack icon() {
        Item item = ForgeRegistries.ITEMS.getValue(OTFBlocks.halfFenceId(new ResourceLocation("dark_oak_fence")));
        return new ItemStack(item == null || item == Items.AIR ? Items.DARK_OAK_FENCE : item);
    }
}