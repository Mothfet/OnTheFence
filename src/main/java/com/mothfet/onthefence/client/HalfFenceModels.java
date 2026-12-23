package com.mothfet.onthefence.client;

import com.mothfet.onthefence.OnTheFence;
import com.mothfet.onthefence.block.HalfFenceBlock;
import com.mothfet.onthefence.compat.DiagonalFencesCompat;
import com.mothfet.onthefence.item.HalfFenceItem;
import com.mothfet.onthefence.registry.OTFBlocks;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

public class HalfFenceModels {

    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> models = event.getModels();
        BakedModel missing = models.get(ModelBakery.MISSING_MODEL_LOCATION);
        boolean diagonalFences = ModList.get().isLoaded("diagonalfences");
        int built = 0;

        for (Map.Entry<ResourceLocation, HalfFenceBlock> entry : OTFBlocks.getHalfFences().entrySet()) {
            HalfFenceBlock halfFence = entry.getValue();
            Block fence = halfFence.getBaseFence();

            //straight
            built += wrapStates(models, missing, halfFence, fence);

            //diagonal
            if (diagonalFences) {
                Block diagonalHalf = DiagonalFencesCompat.diagonalOf(halfFence);
                Block diagonalFence = DiagonalFencesCompat.diagonalOf(fence);
                if (diagonalHalf != null && diagonalFence != null) {
                    built += wrapStates(models, missing, diagonalHalf, diagonalFence);
                }
            }

            //item
            if (fence.asItem() != Items.AIR) {
                ResourceLocation fenceItemId = ForgeRegistries.ITEMS.getKey(fence.asItem());
                BakedModel fenceItemModel = models.get(new ModelResourceLocation(fenceItemId, "inventory"));
                if (fenceItemModel != null && fenceItemModel != missing) {
                    models.put(new ModelResourceLocation(entry.getKey(), "inventory"), new HalfFenceBakedModel(fenceItemModel, null));
                }
            }
        }

        OnTheFence.LOGGER.info("Built {} half fence models from their fences' models", built);
    }

    private static int wrapStates(Map<ResourceLocation, BakedModel> models, BakedModel missing, Block halfBlock, Block fullBlock) {
        int count = 0;
        for (BlockState halfState : halfBlock.getStateDefinition().getPossibleStates()) {
            BlockState fullState = matchingState(fullBlock, halfState);
            BakedModel fullModel = models.get(BlockModelShaper.stateToModelLocation(fullState));
            if (fullModel == null || fullModel == missing) continue;
            models.put(BlockModelShaper.stateToModelLocation(halfState), new HalfFenceBakedModel(fullModel, fullState));
            count++;
        }
        return count;
    }

    private static BlockState matchingState(Block fence, BlockState halfState) {
        BlockState state = fence.defaultBlockState();
        for (Property<?> property : halfState.getProperties()) {
            if (state.hasProperty(property)) {
                state = copyValue(state, halfState, property);
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState copyValue(BlockState target, BlockState source, Property<T> property) {
        return target.setValue(property, source.getValue(property));
    }
}
