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
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SwingGateModels {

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
            return new SwingGateBakedModel.Textures(sprite(models, Blocks.POLISHED_BLACKSTONE_BRICKS), gold, gold, gold);
        }
        if (gate.getBaseGate() == null) {
            TextureAtlasSprite iron = sprite(models, Blocks.IRON_BLOCK);
            return new SwingGateBakedModel.Textures(sprite(models, Blocks.STONE_BRICKS), iron, iron, iron);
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

        return new SwingGateBakedModel.Textures(planksSprite, logSprite, planksSprite, planksSprite);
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
}
