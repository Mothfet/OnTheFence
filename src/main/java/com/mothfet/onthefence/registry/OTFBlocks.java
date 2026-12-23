package com.mothfet.onthefence.registry;

import com.mothfet.onthefence.OnTheFence;
import com.mothfet.onthefence.block.HalfFenceBlock;
import com.mothfet.onthefence.compat.DiagonalFencesCompat;
import com.mothfet.onthefence.item.HalfFenceItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OTFBlocks {
    private static final Map<ResourceLocation, HalfFenceBlock> HALF_FENCES = new LinkedHashMap<>();

    private static boolean blockRegistrationStarted = false;
    private static boolean halfFencesRegistered = false;

    public static Map<ResourceLocation, HalfFenceBlock> getHalfFences() {
        return Collections.unmodifiableMap(HALF_FENCES);
    }

    public static boolean isTarget(Block block) {
        return block instanceof FenceBlock
                && !(block instanceof HalfFenceBlock)
                && block.getStateDefinition().getProperties().size() == 5;
    }

    public static ResourceLocation halfFenceId(ResourceLocation fenceId) {
        return new ResourceLocation(OnTheFence.MODID, fenceId.getNamespace() + "/" + fenceId.getPath());
    }

    // my turn biotch
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            blockRegistrationStarted = true;
        }
        event.register(ForgeRegistries.Keys.ITEMS, helper ->
                HALF_FENCES.forEach((id, block) -> helper.register(id, new HalfFenceItem(block, new Item.Properties()))));
    }

    public static void registerHalfFences(IForgeRegistry<Block> registry) {
        if (!blockRegistrationStarted || halfFencesRegistered) return;
        halfFencesRegistered = true;

        List<Map.Entry<ResourceKey<Block>, Block>> fences = registry.getEntries().stream()
                .filter(entry -> isTarget(entry.getValue()))
                .toList();

        boolean diagonalFences = ModList.get().isLoaded("diagonalfences");

        ModContainer ourMod = ModList.get().getModContainerById(OnTheFence.MODID).orElseThrow();
        ModLoadingContext.get().setActiveContainer(ourMod);
        try {
            for (Map.Entry<ResourceKey<Block>, Block> entry : fences) {
                Block fence = entry.getValue();
                ResourceLocation id = halfFenceId(entry.getKey().location());
                HalfFenceBlock halfFence = new HalfFenceBlock(fence, BlockBehaviour.Properties.copy(fence));
                if (diagonalFences) {
                    DiagonalFencesCompat.useHalfFenceFactory(id);
                }
                registry.register(id, halfFence);
                HALF_FENCES.put(id, halfFence);
            }
        } finally {
            ModLoadingContext.get().setActiveContainer(null);
        }
        OnTheFence.LOGGER.info("Made {} half fences", HALF_FENCES.size());
    }

    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            HALF_FENCES.values().forEach(event::accept);
        }
    }
}
