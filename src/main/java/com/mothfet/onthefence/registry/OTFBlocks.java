package com.mothfet.onthefence.registry;

import com.mothfet.onthefence.OnTheFence;
import com.mothfet.onthefence.block.HalfFenceBlock;
import com.mothfet.onthefence.block.SwingGateBlock;
import com.mothfet.onthefence.compat.DiagonalFencesCompat;
import com.mothfet.onthefence.item.HalfFenceItem;
import com.mothfet.onthefence.item.SwingGateItem;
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
    private static final Map<ResourceLocation, SwingGateBlock> SWING_GATES = new LinkedHashMap<>();
    public static final ResourceLocation IRON_SWING_GATE = new ResourceLocation(OnTheFence.MODID, "iron_swing_gate");
    public static final ResourceLocation GOLD_SWING_GATE = new ResourceLocation(OnTheFence.MODID, "gold_swing_gate");

    private static boolean blockRegistrationStarted = false;
    private static boolean halfFencesRegistered = false;

    // -- half fences --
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

    // -- gates --
    public static Map<ResourceLocation, SwingGateBlock> getSwingGates() {
        return Collections.unmodifiableMap(SWING_GATES);
    }

    public static boolean isGateTarget(Block block) {
        return block instanceof FenceGateBlock
                && !(block instanceof SwingGateBlock)
                && block.getStateDefinition().getProperties().size() == 4;
    }

    public static ResourceLocation swingGateId(ResourceLocation gateId) {
        return new ResourceLocation(OnTheFence.MODID, gateId.getNamespace() + "/" + gateId.getPath() + "_swing");
    }

    // my turn biotch (registration)
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            blockRegistrationStarted = true;
        }
        event.register(ForgeRegistries.Keys.ITEMS, helper ->
        {
            HALF_FENCES.forEach((id, block) -> helper.register(id, new HalfFenceItem(block, new Item.Properties())));
            SWING_GATES.forEach((id, block) -> helper.register(id, new SwingGateItem(block, new Item.Properties())));
        });
    }

    public static void registerHalfFences(IForgeRegistry<Block> registry) {
        if (!blockRegistrationStarted || halfFencesRegistered) return;
        halfFencesRegistered = true;

        List<Map.Entry<ResourceKey<Block>, Block>> fences = registry.getEntries().stream()
                .filter(entry -> isTarget(entry.getValue()))
                .toList();

        List<Map.Entry<ResourceKey<Block>, Block>> gates = registry.getEntries().stream()
                .filter(entry -> isGateTarget(entry.getValue()))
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


            for (Map.Entry<ResourceKey<Block>, Block> entry : gates) {
                Block gate = entry.getValue();
                FenceGateBlockAccessor sounds = (FenceGateBlockAccessor) gate;
                ResourceLocation id = swingGateId(entry.getKey().location());
                SwingGateBlock swingGate = new SwingGateBlock(gate,
                        BlockBehaviour.Properties.copy(gate).pushReaction(PushReaction.BLOCK).dynamicShape(),
                        sounds.onthefence$getOpenSound(), sounds.onthefence$getCloseSound());
                registry.register(id, swingGate);
                SWING_GATES.put(id, swingGate);
            }

            registerMetalGate(registry, IRON_SWING_GATE, "iron", MapColor.METAL, 5.0F);
            registerMetalGate(registry, GOLD_SWING_GATE, "gold", MapColor.GOLD, 3.0F);

        } finally {
            ModLoadingContext.get().setActiveContainer(null);
        }
        OnTheFence.LOGGER.info("Made {} half fences", HALF_FENCES.size());
        OnTheFence.LOGGER.info("Made {} swing gates", SWING_GATES.size());
    }


    // strength matches the metal's block
    private static void registerMetalGate(IForgeRegistry<Block> registry, ResourceLocation id, String metal, MapColor color, float strength) {
        SwingGateBlock gate = new SwingGateBlock(metal,
                BlockBehaviour.Properties.of().mapColor(color).forceSolidOn().requiresCorrectToolForDrops()
                        .strength(strength, 6.0F).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK).dynamicShape(),
                SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE);
        registry.register(id, gate);
        SWING_GATES.put(id, gate);
    }
}
