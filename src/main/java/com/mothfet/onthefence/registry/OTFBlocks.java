package com.mothfet.onthefence.registry;

import com.mothfet.onthefence.OnTheFence;
import com.mothfet.onthefence.block.GateStyle;
import com.mothfet.onthefence.block.HalfFenceBlock;
import com.mothfet.onthefence.block.WideGateBlock;
import com.mothfet.onthefence.compat.DiagonalFencesCompat;
import com.mothfet.onthefence.item.HalfFenceItem;
import com.mothfet.onthefence.item.WideGateItem;
import com.mothfet.onthefence.mixin.FenceGateBlockAccessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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
    private static final Map<ResourceLocation, WideGateBlock> WIDE_GATES = new LinkedHashMap<>();

    private static boolean blockRegistrationStarted = false;
    private static boolean halfFencesRegistered = false;


    public static Map<ResourceLocation, HalfFenceBlock> getHalfFences() {
        return Collections.unmodifiableMap(HALF_FENCES);
    }


    public static Map<ResourceLocation, WideGateBlock> getWideGates() {
        return Collections.unmodifiableMap(WIDE_GATES);
    }

    public static boolean isTarget(Block block) {
        return block instanceof FenceBlock
                && !(block instanceof HalfFenceBlock)
                && block.getStateDefinition().getProperties().size() == 5;
    }

    public static ResourceLocation halfFenceId(ResourceLocation fenceId) {
        return new ResourceLocation(OnTheFence.MODID, fenceId.getNamespace() + "/" + fenceId.getPath());
    }


    public static boolean isGateTarget(Block block) {
        return block instanceof FenceGateBlock
                && !(block instanceof WideGateBlock)
                && block.getStateDefinition().getProperties().size() == 4;
    }

    public static ResourceLocation wideGateId(ResourceLocation gateId, GateStyle style) {
        return new ResourceLocation(OnTheFence.MODID, gateId.getNamespace() + "/" + gateId.getPath() + "_" + style.getSerializedName());
    }

    // my turn biotch (item registration)
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            blockRegistrationStarted = true;
        }
        event.register(ForgeRegistries.Keys.ITEMS, helper -> {
                    HALF_FENCES.forEach((id, block) -> helper.register(id, new HalfFenceItem(block, new Item.Properties())));
                    WIDE_GATES.forEach((id, block) -> helper.register(id, new WideGateItem(block, new Item.Properties())));
                });
    }



    // half fence registration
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
            registerWideGates(registry);
        } finally {
            ModLoadingContext.get().setActiveContainer(null);
        }
        OnTheFence.LOGGER.info("Made {} half fences", HALF_FENCES.size());
    }

    // wide gate registration
    private static void registerWideGates(IForgeRegistry<Block> registry) {
        List<Map.Entry<ResourceKey<Block>, Block>> gates = registry.getEntries().stream()
                .filter(entry -> isGateTarget(entry.getValue()))
                .toList();

        for (Map.Entry<ResourceKey<Block>, Block> entry : gates) {
            Block gate = entry.getValue();
            FenceGateBlockAccessor sounds = (FenceGateBlockAccessor) gate;
            for (GateStyle style : GateStyle.values()) {
                ResourceLocation id = wideGateId(entry.getKey().location(), style);
                WideGateBlock wideGate = new WideGateBlock(gate, style,
                        BlockBehaviour.Properties.copy(gate).pushReaction(PushReaction.BLOCK),
                        sounds.onthefence$getOpenSound(), sounds.onthefence$getCloseSound());
                registry.register(id, wideGate);
                WIDE_GATES.put(id, wideGate);
            }
        }

        // metal gate: stone brick posts, iron frame
        for (GateStyle style : GateStyle.values()) {
            ResourceLocation id = new ResourceLocation(OnTheFence.MODID, "metal_gate_" + style.getSerializedName());
            WideGateBlock metalGate = new WideGateBlock(null, style, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).forceSolidOn().requiresCorrectToolForDrops()
                    .strength(5.0F, 6.0F).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK),
                    SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE);
            registry.register(id, metalGate);
            WIDE_GATES.put(id, metalGate);
        }
        OnTheFence.LOGGER.info("Made {} wide gates", WIDE_GATES.size());
    }

}
