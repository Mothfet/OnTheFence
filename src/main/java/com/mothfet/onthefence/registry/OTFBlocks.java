package com.mothfet.onthefence.registry;

import com.mothfet.onthefence.OnTheFence;
import com.mothfet.onthefence.block.HalfFenceBlock;
import com.mothfet.onthefence.item.HalfFenceItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class OTFBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, OnTheFence.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, OnTheFence.MODID);

    // test block
    public static final RegistryObject<HalfFenceBlock> OAK_HALF_FENCE = BLOCKS.register("oak_half_fence",
            () -> new HalfFenceBlock(Blocks.OAK_FENCE, BlockBehaviour.Properties.copy(Blocks.OAK_FENCE)));

    public static final RegistryObject<Item> OAK_HALF_FENCE_ITEM = ITEMS.register("oak_half_fence",
            () -> new HalfFenceItem(OAK_HALF_FENCE.get(), new Item.Properties()));

    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(OAK_HALF_FENCE);
        }
    }
}
