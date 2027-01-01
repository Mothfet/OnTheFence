package com.mothfet.onthefence.client;

import com.mothfet.onthefence.block.SwingGateBlock;
import com.mothfet.onthefence.registry.OTFBlocks;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SwingGateModels {

    private static volatile int goldTint = 0xFFFFFF;

    public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        Block gold = ForgeRegistries.BLOCKS.getValue(OTFBlocks.GOLD_SWING_GATE);
        event.register((state, level, pos, tintIndex) -> tintIndex == 0 ? goldTint : -1, gold);
    }

    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? goldTint : -1, ForgeRegistries.ITEMS.getValue(OTFBlocks.GOLD_SWING_GATE));
    }

    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> models = event.getModels();
        for (Map.Entry<ResourceLocation, SwingGateBlock> entry : OTFBlocks.getSwingGates().entrySet()) {
            SwingGateBlock gate = entry.getValue();
            SwingGateBakedModel model = new SwingGateBakedModel(textures(models, gate), fencePost(models, gate), gate.getBaseGate() == null);
            for (BlockState state : gate.getStateDefinition().getPossibleStates()) {
                models.put(BlockModelShaper.stateToModelLocation(state), model);
            }
            models.put(new ModelResourceLocation(entry.getKey(), "inventory"), model);
        }
    }

    private static SwingGateBakedModel.Textures textures(Map<ResourceLocation, BakedModel> models, SwingGateBlock gate) {
        if ("gold".equals(gate.getMetalName())) {
            TextureAtlasSprite gold = sprite(models, Blocks.GOLD_BLOCK);
            // Supplementaries' gold bars if it's installed, otherwise iron bars tinted like the gold block
            TextureAtlasSprite goldBars = sprite(models, new ResourceLocation("supplementaries", "gold_bars"));
            if (goldBars == null) goldTint = averageColour(gold);
            return new SwingGateBakedModel.Textures(sprite(models, Blocks.POLISHED_BLACKSTONE_BRICKS), gold, gold, gold,
                    goldBars != null ? goldBars : sprite(models, Blocks.IRON_BARS), goldBars == null);
        }
        if (gate.getBaseGate() == null) {
            TextureAtlasSprite iron = sprite(models, Blocks.IRON_BLOCK);
            return new SwingGateBakedModel.Textures(sprite(models, Blocks.STONE_BRICKS), iron, iron, iron,
                    sprite(models, Blocks.IRON_BARS), false);
        }
        // oak_fence_gate -> oak_planks, oak_log
        Block baseGate = gate.getBaseGate();
        ResourceLocation gateId = ForgeRegistries.BLOCKS.getKey(baseGate);
        String wood = gateId.getPath().replaceFirst("(_fence)?_gate$", "");

        Block planks = find(gateId.getNamespace(), wood + "_planks");
        TextureAtlasSprite planksSprite = sprite(models, planks != null ? planks : baseGate);

        Block log = find(gateId.getNamespace(), wood + "_log");
        if (log == null) log = find(gateId.getNamespace(), wood + "_stem");
        if (log == null) log = find(gateId.getNamespace(), wood + "_block");
        TextureAtlasSprite logSprite = log != null ? sprite(models, log) : planksSprite;

        return new SwingGateBakedModel.Textures(planksSprite, logSprite, planksSprite, planksSprite, null, false);
    }

    // the matching fence's post
    @Nullable
    private static List<BakedQuad> fencePost(Map<ResourceLocation, BakedModel> models, SwingGateBlock gate) {
        if (gate.getBaseGate() == null) return null;
        ResourceLocation gateId = ForgeRegistries.BLOCKS.getKey(gate.getBaseGate());
        String wood = gateId.getPath().replaceFirst("(_fence)?_gate$", "");
        if (!(find(gateId.getNamespace(), wood + "_fence") instanceof FenceBlock fence)) return null;

        BlockState post = fence.defaultBlockState();
        BakedModel model = models.get(BlockModelShaper.stateToModelLocation(post));
        if (model == null || model == models.get(ModelBakery.MISSING_MODEL_LOCATION)) return null;

        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(post, null, random, ModelData.EMPTY, null));
        for (Direction side : Direction.values()) {
            quads.addAll(model.getQuads(post, side, random, ModelData.EMPTY, null));
        }
        return quads;
    }

    @Nullable
    private static Block find(String namespace, String path) {
        ResourceLocation id = new ResourceLocation(namespace, path);
        return ForgeRegistries.BLOCKS.containsKey(id) ? ForgeRegistries.BLOCKS.getValue(id) : null;
    }

    // the block's own particle texture, so resource packs apply
    private static TextureAtlasSprite sprite(Map<ResourceLocation, BakedModel> models, Block block) {
        BakedModel model = models.get(BlockModelShaper.stateToModelLocation(block.defaultBlockState()));
        if (model == null) model = models.get(ModelBakery.MISSING_MODEL_LOCATION);
        return model.getParticleIcon(ModelData.EMPTY);
    }


    // a block's texture by its id, if that block exists
    @Nullable
    private static TextureAtlasSprite sprite(Map<ResourceLocation, BakedModel> models, ResourceLocation blockId) {
        Block block = find(blockId.getNamespace(), blockId.getPath());
        return block == null ? null : sprite(models, block);
    }

    // average colour of the opaque pixels, brightened so its strongest channel is full
    private static int averageColour(TextureAtlasSprite sprite) {
        long red = 0, green = 0, blue = 0, count = 0;
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int pixel = sprite.getPixelRGBA(0, x, y);
                if ((pixel >>> 24) < 128) continue;
                red += pixel & 0xFF;
                green += (pixel >> 8) & 0xFF;
                blue += (pixel >> 16) & 0xFF;
                count++;
            }
        }
        if (count == 0) return 0xFFFFFF;

        double strongest = Math.max(red, Math.max(green, blue)) / (double) count;
        if (strongest <= 0) return 0xFFFFFF;
        double scale = 255.0 / strongest;
        int r = (int) Math.min(255, red / (double) count * scale);
        int g = (int) Math.min(255, green / (double) count * scale);
        int b = (int) Math.min(255, blue / (double) count * scale);
        return (r << 16) | (g << 8) | b;
    }
}
