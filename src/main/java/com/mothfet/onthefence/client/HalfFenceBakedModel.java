package com.mothfet.onthefence.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class HalfFenceBakedModel extends BakedModelWrapper<BakedModel> {

    //tuning
    private static final float CUT = 9.0F / 16.0F;
    private static final float SHIFT = 8.0F / 16.0F;
    private static final float EPSILON = 1.0E-4F;

    private static final int STRIDE = IQuadTransformer.STRIDE;
    private static final int POSITION = IQuadTransformer.POSITION;
    private static final int UV0 = IQuadTransformer.UV0;
    private static final int NORMAL = IQuadTransformer.NORMAL;
    private static final int DOWN_NORMAL = ((byte) -127 & 0xFF) << 8;

    private static final Direction[] ALL_FACE_LISTS = {null, Direction.DOWN, Direction.UP,
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    @Nullable
    private final BlockState fenceState;

    public HalfFenceBakedModel(BakedModel fenceModel, @Nullable BlockState fenceState) {
        super(fenceModel);
        this.fenceState = fenceState;
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                             @NotNull ModelData data, @Nullable RenderType renderType) {
        if (side == Direction.UP) return List.of();

        BlockState askState = state == null ? null : fenceState;
        List<BakedQuad> result = new ArrayList<>();
        addTransformed(originalModel.getQuads(askState, side, rand, data, renderType), result, null, null);
        if (side == null) {
            addTransformed(originalModel.getQuads(askState, Direction.UP, rand, data, renderType), result, null, null);
        }
        if (side == Direction.DOWN) {
            result.addAll(bottomFaces(askState, rand, data, renderType));
        }
        return result;
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand) {
        return getQuads(state, side, rand, ModelData.EMPTY, null);}
    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
        return originalModel.getRenderTypes(fenceState == null ? state : fenceState, rand, data);}
    @Override
    public boolean useAmbientOcclusion(BlockState state) {
        return originalModel.useAmbientOcclusion(fenceState == null ? state : fenceState);}
    @Override
    public boolean useAmbientOcclusion(BlockState state, RenderType renderType) {
        return originalModel.useAmbientOcclusion(fenceState == null ? state : fenceState, renderType);}

    private record Transformed(BakedQuad quad, boolean wasCut) {
    }

    private static void addTransformed(List<BakedQuad> quads, @Nullable List<BakedQuad> out, @Nullable List<BakedQuad> topFaces, @Nullable List<BakedQuad> cutFaces) {
        for (BakedQuad quad : quads) {
            Transformed transformed = transform(quad);
            if (transformed == null) continue;
            if (out != null) out.add(transformed.quad());
            if (topFaces != null && transformed.quad().getDirection() == Direction.UP) topFaces.add(transformed.quad());
            if (cutFaces != null && transformed.wasCut()) cutFaces.add(transformed.quad());
        }
    }

    @Nullable
    private static Transformed transform(BakedQuad quad) {
        int[] data = quad.getVertices().clone();
        float[] y = new float[4];
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            y[corner] = Float.intBitsToFloat(data[corner * STRIDE + POSITION + 1]);
            minY = Math.min(minY, y[corner]);
            maxY = Math.max(maxY, y[corner]);
        }

        if (maxY <= CUT + EPSILON) {
            boolean bottomFaceOnCut = maxY - minY < EPSILON && Math.abs(maxY - CUT) < EPSILON
                    && quad.getDirection() == Direction.DOWN;
            if (!bottomFaceOnCut) return null;
        }
        boolean wasCut = minY < CUT - EPSILON;
        if (wasCut) {
            for (int corner = 0; corner < 4; corner++) {
                if (y[corner] >= CUT - EPSILON) continue;
                int next = (corner + 1) % 4;
                int previous = (corner + 3) % 4;
                int above = y[next] > CUT ? next : previous;
                if (y[above] <= CUT) return null;
                float t = (CUT - y[corner]) / (y[above] - y[corner]);
                moveCornerToward(data, corner, above, t);
            }
        }

        for (int corner = 0; corner < 4; corner++) {
            int index = corner * STRIDE + POSITION + 1;
            float cornerY = Float.intBitsToFloat(data[index]);
            float newY = Math.abs(cornerY - CUT) < EPSILON ? 0.0F : cornerY - SHIFT;
            data[index] = Float.floatToRawIntBits(newY);
        }

        return new Transformed(new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade()), wasCut);
    }

    private static void moveCornerToward(int[] data, int from, int to, float t) {
        int a = from * STRIDE;
        int b = to * STRIDE;
        for (int offset : new int[]{POSITION, POSITION + 1, POSITION + 2, UV0, UV0 + 1}) {
            float start = Float.intBitsToFloat(data[a + offset]);
            float end = Float.intBitsToFloat(data[b + offset]);
            data[a + offset] = Float.floatToRawIntBits(start + (end - start) * t);
        }
    }

    private List<BakedQuad> bottomFaces(@Nullable BlockState askState, RandomSource rand, ModelData data, @Nullable RenderType renderType) {
        List<BakedQuad> topFaces = new ArrayList<>();
        List<BakedQuad> cutFaces = new ArrayList<>();
        for (Direction list : ALL_FACE_LISTS) {
            addTransformed(originalModel.getQuads(askState, list, rand, data, renderType), null, topFaces, cutFaces);
        }

        List<BakedQuad> bottoms = new ArrayList<>();
        for (BakedQuad top : topFaces) {
            if (hasCutFacesUnder(top, cutFaces)) {
                bottoms.add(copyToBottom(top));
            }
        }
        return bottoms;
    }

    private static boolean hasCutFacesUnder(BakedQuad top, List<BakedQuad> cutFaces) {
        float[] outline = outlineFromAbove(top);
        for (BakedQuad cut : cutFaces) {
            float[] c = outlineFromAbove(cut);
            if (c[0] >= outline[0] - EPSILON && c[1] <= outline[1] + EPSILON && c[2] >= outline[2] - EPSILON && c[3] <= outline[3] + EPSILON) {
                return true;
            }
        }
        return false;
    }

    private static float[] outlineFromAbove(BakedQuad quad) {
        int[] data = quad.getVertices();
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            float x = Float.intBitsToFloat(data[corner * STRIDE + POSITION]);
            float z = Float.intBitsToFloat(data[corner * STRIDE + POSITION + 2]);
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
        }
        return new float[]{minX, maxX, minZ, maxZ};
    }

    private static BakedQuad copyToBottom(BakedQuad top) {
        int[] source = top.getVertices();
        int[] data = new int[source.length];
        for (int corner = 0; corner < 4; corner++) {
            System.arraycopy(source, (3 - corner) * STRIDE, data, corner * STRIDE, STRIDE);
            data[corner * STRIDE + POSITION + 1] = Float.floatToRawIntBits(0.0F);
            data[corner * STRIDE + NORMAL] = DOWN_NORMAL;
        }
        return new BakedQuad(data, top.getTintIndex(), Direction.DOWN, top.getSprite(), top.isShade());
    }

    @Override
    public @NotNull BakedModel applyTransform(@NotNull ItemDisplayContext context, @NotNull PoseStack poseStack, boolean applyLeftHandTransform) {
        originalModel.applyTransform(context, poseStack, applyLeftHandTransform);
        return this;
    }

    @Override
    public @NotNull List<BakedModel> getRenderPasses(@NotNull ItemStack itemStack, boolean fabulous) {return List.of(this);}

}


