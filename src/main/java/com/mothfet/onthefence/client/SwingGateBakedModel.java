package com.mothfet.onthefence.client;

import com.google.common.collect.ImmutableMap;
import com.mothfet.onthefence.block.SwingGateBlock;
import com.mothfet.onthefence.block.SwingGateLayout;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.IDynamicBakedModel;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SwingGateBakedModel implements IDynamicBakedModel {

    // post: own posts; frame: top, bottom and stiles; rail: rails; panel: metal gates' bars, tinted when tintPanel
    public record Textures(TextureAtlasSprite post, TextureAtlasSprite frame, TextureAtlasSprite rail, TextureAtlasSprite particle,
                           @Nullable TextureAtlasSprite panel, boolean tintPanel) {
    }

    private static final ModelProperty<SwingGateLayout> LAYOUT = new ModelProperty<>();
    private static final SwingGateLayout ALONE = new SwingGateLayout(SwingGateLayout.OWN_POST, SwingGateLayout.OWN_POST);
    private static final double EPSILON = 1.0E-4;
    // metal gates' panels have see-through gaps, like iron bars
    private static final ChunkRenderTypeSet SOLID = ChunkRenderTypeSet.of(RenderType.solid());
    private static final ChunkRenderTypeSet CUTOUT = ChunkRenderTypeSet.of(RenderType.cutoutMipped());

    private static final ItemTransforms TRANSFORMS = new ItemTransforms(
            transform(75, 45, 0, 0, 2.5, 0, 0.2F),
            transform(75, 45, 0, 0, 2.5, 0, 0.2F),
            transform(0, 225, 0, 0, 0, 0, 0.2F),
            transform(0, 45, 0, 0, 0, 0, 0.2F),
            ItemTransform.NO_TRANSFORM,
            transform(30, 225, 0, 0, 0, 0, 0.3F),
            transform(0, 0, 0, 0, 3, 0, 0.15F),
            transform(0, 0, 0, 0, 0, 0, 0.3F),
            ImmutableMap.of());

    private final Textures textures;
    // the matching fence's post; null: plain posts from textures.post()
    @Nullable
    private final List<BakedQuad> fencePost;
    private final boolean metal;
    private final Map<Key, List<BakedQuad>> cache = new ConcurrentHashMap<>();
    private List<BakedQuad> itemQuads;

    private record Key(BlockState state, SwingGateLayout layout) {
    }

    public SwingGateBakedModel(Textures textures, @Nullable List<BakedQuad> fencePost, boolean metal) {
        this.textures = textures;
        this.fencePost = fencePost;
        this.metal = metal;
    }

    // -- world --
    @Override
    public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ModelData modelData) {
        return modelData.derive().with(LAYOUT, SwingGateLayout.of(level, state, pos)).build();
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                             @NotNull ModelData data, @Nullable RenderType renderType) {
        if (side != null) return List.of();
        if (state == null) return itemQuads();
        if (renderType != null && renderType != (metal ? RenderType.cutoutMipped() : RenderType.solid())) return List.of();

        SwingGateLayout layout = data.get(LAYOUT);
        Key key = new Key(state, layout == null ? ALONE : layout);
        return cache.computeIfAbsent(key, k -> blockQuads(k.state(), k.layout()));
    }


    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
        return metal ? CUTOUT : SOLID;
    }

    private List<BakedQuad> blockQuads(BlockState state, SwingGateLayout layout) {
        int part = state.getValue(SwingGateBlock.PART);
        double bottom = state.getValue(SwingGateBlock.HALF) == DoubleBlockHalf.UPPER ? 16 : 0;
        Placement placement = new Placement(SwingGateBlock.along(state), state.getValue(SwingGateBlock.FACING), part * 16, bottom);
        double uMin = part == 0 ? -16 : 16;

        List<BakedQuad> quads = new ArrayList<>();
        for (Piece piece : pieces(layout, state.getValue(SwingGateBlock.OPEN), state.getValue(SwingGateBlock.SWUNG_BACK))) {
            emit(piece, placement, uMin, uMin + 32, bottom, bottom + 16, quads);
        }
        fencePosts(quads, layout, placement, part == 0, part == 1, bottom == 0, bottom == 16);
        return quads;
    }

    private List<BakedQuad> itemQuads() {
        if (itemQuads == null) {
            Placement placement = new Placement(Direction.EAST, Direction.SOUTH, 8, 4);
            List<BakedQuad> quads = new ArrayList<>();
            for (Piece piece : pieces(ALONE, false, false)) {
                emit(piece, placement, -1000, 1000, -1000, 1000, quads);
            }
            fencePosts(quads, ALONE, placement, true, true, true, true);
            itemQuads = quads;
        }
        return itemQuads;
    }

    // -- gate pieces --
    private record Piece(double u0, double u1, double f0, double f1, double y0, double y1, TextureAtlasSprite sprite, boolean grainAlong,
                         int tint, double vTop, boolean swung) {
        Piece(double u0, double u1, double f0, double f1, double y0, double y1, TextureAtlasSprite sprite, boolean grainAlong) {
            this(u0, u1, f0, f1, y0, y1, sprite, grainAlong, -1, Double.NaN, false);
        }

        Piece(double u0, double u1, double f0, double f1, double y0, double y1, TextureAtlasSprite sprite, boolean grainAlong,
              int tint, double vTop) {
            this(u0, u1, f0, f1, y0, y1, sprite, grainAlong, tint, vTop, false);
        }
    }

    private List<Piece> pieces(SwingGateLayout layout, boolean open, boolean back) {
        double start = layout.leafStart();
        double end = layout.leafEnd();
        List<Piece> leaf = new ArrayList<>();

        // frame: grain along the top and bottom, up the stiles
        leaf.add(new Piece(start, end, 7, 9, 16, 17, textures.frame(), true));
        leaf.add(new Piece(start, end, 7, 9, 4, 5, textures.frame(), true));
        leaf.add(new Piece(start, start + 2, 7, 9, 5, 16, textures.frame(), false));
        leaf.add(new Piece(end - 2, end, 7, 9, 5, 16, textures.frame(), false));

        if (metal) {
            leaf.add(new Piece(start + 2, end - 2, 7.5, 8.5, 5.5, 6.5, textures.rail(), false));
            leaf.add(new Piece(start + 2, end - 2, 7.5, 8.5, 14.5, 15.5, textures.rail(), false));
            // flat, in the middle of the leaf: the middle 8px of the bars texture fills the gap between the rails
            if (textures.panel() != null) {
                leaf.add(new Piece(start + 2, end - 2, 8, 8, 6.5, 14.5, textures.panel(), false,
                        textures.tintPanel() ? 0 : -1, 18.5));
            }
        } else {
            // inner stile a quarter of the way along
            double inner = start + layout.leafLength() / 4;
            leaf.add(new Piece(inner, inner + 2, 7, 9, 5, 16, textures.frame(), false));
            leaf.add(new Piece(start + 2, end - 2, 7.5, 8.5, 5.5, 8, textures.rail(), false));
            leaf.add(new Piece(start + 2, end - 2, 7.5, 8.5, 9, 11.5, textures.rail(), false));
            leaf.add(new Piece(start + 2, end - 2, 7.5, 8.5, 12.5, 13.5, textures.rail(), false));
            leaf.add(new Piece(start + 2, end - 2, 7.5, 8.5, 14.5, 15.5, textures.rail(), false));
        }

        List<Piece> pieces = new ArrayList<>();
        // plain posts only when there's no fence post to borrow
        if (fencePost == null) {
            if (layout.hingePost()) pieces.add(new Piece(0, 4, 6, 10, 0, 24, textures.post(), false));
            if (layout.latchPost()) pieces.add(new Piece(28, 32, 6, 10, 0, 24, textures.post(), false));
        }
        for (Piece piece : leaf) {
            pieces.add(open ? swung(piece, start, back) : piece);
        }
        return pieces;
    }

    // turned 90 degrees about the hinge end, out to the side it swung to; the same turn as the open shapes
    private static Piece swung(Piece piece, double start, boolean back) {
        double u0, u1, f0, f1;
        if (back) {
            u0 = start + (9 - piece.f1());
            u1 = start + (9 - piece.f0());
            f0 = 9 - (piece.u1() - start);
            f1 = 9 - (piece.u0() - start);
        } else {
            u0 = start + (piece.f0() - 7);
            u1 = start + (piece.f1() - 7);
            f0 = 7 + (piece.u0() - start);
            f1 = 7 + (piece.u1() - start);
        }
        return new Piece(u0, u1, f0, f1, piece.y0(), piece.y1(), piece.sprite(), piece.grainAlong(), piece.tint(), piece.vTop(), true);
    }


    // -- borrowed fence posts --
    private void fencePosts(List<BakedQuad> out, SwingGateLayout layout, Placement placement,
                            boolean hingeShare, boolean latchShare, boolean lowerShare, boolean upperShare) {
        if (fencePost == null) return;
        if (hingeShare && layout.hingePost()) fencePost(out, placement, 2, lowerShare, upperShare);
        if (latchShare && layout.latchPost()) fencePost(out, placement, 30, lowerShare, upperShare);
    }

    // the fence's own post, then its top half again on top
    private void fencePost(List<BakedQuad> out, Placement placement, double u, boolean lowerShare, boolean upperShare) {
        double[] centre = placement.toLocal(new double[]{u, 8, 0});
        double dx = centre[0] - 8;
        double dz = centre[2] - 8;
        for (BakedQuad quad : fencePost) {
            // its top face would be hidden inside the post
            if (lowerShare && quad.getDirection() != Direction.UP) {
                BakedQuad moved = moved(quad, dx, -placement.yOffset(), dz, -1);
                if (moved != null) out.add(moved);
            }
            if (upperShare) {
                BakedQuad moved = moved(quad, dx, 8 - placement.yOffset(), dz, 8);
                if (moved != null) out.add(moved);
            }
        }
    }

    @Nullable
    private static BakedQuad moved(BakedQuad quad, double dx, double dy, double dz, double cutBelow) {
        int stride = IQuadTransformer.STRIDE;
        int position = IQuadTransformer.POSITION;
        int uv = IQuadTransformer.UV0;
        int[] data = quad.getVertices().clone();
        float cut = (float) (cutBelow / 16);
        float epsilon = 1.0E-4F;

        float[] y = new float[4];
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            y[corner] = Float.intBitsToFloat(data[corner * stride + position + 1]);
            minY = Math.min(minY, y[corner]);
            maxY = Math.max(maxY, y[corner]);
        }
        if (maxY <= cut + epsilon) return null;

        // corner handling
        if (minY < cut - epsilon) {
            for (int corner = 0; corner < 4; corner++) {
                if (y[corner] >= cut - epsilon) continue;
                int next = (corner + 1) % 4;
                int previous = (corner + 3) % 4;
                int above = y[next] > cut ? next : previous;
                if (y[above] <= cut) return null;
                float t = (cut - y[corner]) / (y[above] - y[corner]);
                for (int offset : new int[]{position, position + 1, position + 2, uv, uv + 1}) {
                    float start = Float.intBitsToFloat(data[corner * stride + offset]);
                    float end = Float.intBitsToFloat(data[above * stride + offset]);
                    data[corner * stride + offset] = Float.floatToRawIntBits(start + (end - start) * t);
                }
            }
        }

        float[] shift = {(float) (dx / 16), (float) (dy / 16), (float) (dz / 16)};
        for (int corner = 0; corner < 4; corner++) {
            for (int axis = 0; axis < 3; axis++) {
                int index = corner * stride + position + axis;
                data[index] = Float.floatToRawIntBits(Float.intBitsToFloat(data[index]) + shift[axis]);
            }
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    // -- quads --
    private enum Side {U_NEG, U_POS, F_NEG, F_POS, DOWN, UP}
    private static void emit(Piece piece, Placement placement, double uMin, double uMax, double yMin, double yMax, List<BakedQuad> out) {
        double u0 = Math.max(piece.u0(), uMin);
        double u1 = Math.min(piece.u1(), uMax);
        double y0 = Math.max(piece.y0(), yMin);
        double y1 = Math.min(piece.y1(), yMax);
        boolean flatInU = piece.u1() - piece.u0() < EPSILON;
        if ((flatInU ? u1 < u0 - EPSILON : u1 - u0 < EPSILON) || y1 - y0 < EPSILON) return;
        double f0 = piece.f0();
        double f1 = piece.f1();

        if (same(u0, piece.u0())) face(out, piece, placement, Side.U_NEG, u0, f0, f1, y0, y1);
        if (same(u1, piece.u1())) face(out, piece, placement, Side.U_POS, u1, f0, f1, y0, y1);
        face(out, piece, placement, Side.F_NEG, f0, u0, u1, y0, y1);
        face(out, piece, placement, Side.F_POS, f1, u0, u1, y0, y1);
        if (same(y0, piece.y0())) face(out, piece, placement, Side.DOWN, y0, u0, u1, f0, f1);
        if (same(y1, piece.y1())) face(out, piece, placement, Side.UP, y1, u0, u1, f0, f1);
    }

    private static void face(List<BakedQuad> out, Piece piece, Placement placement, Side side, double fixed,
                             double s0, double s1, double t0, double t1) {
        for (double a = s0; a < s1 - EPSILON; ) {
            double tileS = Math.floor((a + EPSILON) / 16) * 16;
            double a1 = Math.min(s1, tileS + 16);
            for (double b = t0; b < t1 - EPSILON; ) {
                double tileT = Math.floor((b + EPSILON) / 16) * 16;
                double b1 = Math.min(t1, tileT + 16);
                out.add(quad(piece, placement, side, fixed, a, a1, b, b1, tileS, tileT));
                b = b1;
            }
            a = a1;
        }
    }

    private static BakedQuad quad(Piece piece, Placement placement, Side side, double fixed,
                                  double s0, double s1, double t0, double t1, double tileS, double tileT) {
        double[] p = placement.toLocal(gatePoint(side, fixed, s0, t0));
        double[] q = placement.toLocal(gatePoint(side, fixed, s1, t1));
        double[] min = {Math.min(p[0], q[0]), Math.min(p[1], q[1]), Math.min(p[2], q[2])};
        double[] max = {Math.max(p[0], q[0]), Math.max(p[1], q[1]), Math.max(p[2], q[2])};
        Direction direction = placement.direction(side);
        boolean vertical = side != Side.DOWN && side != Side.UP;

        QuadBakingVertexConsumer.Buffered baker = new QuadBakingVertexConsumer.Buffered();
        baker.setSprite(piece.sprite());
        baker.setDirection(direction);
        baker.setTintIndex(piece.tint());
        baker.setShade(true);
        Vec3i normal = direction.getNormal();

        for (double[] corner : corners(direction, min, max)) {
            double[] gate = placement.toGate(corner);
            double s = vertical ? (side == Side.U_NEG || side == Side.U_POS ? gate[1] : gate[0]) : gate[0];
            double t = vertical ? gate[2] : gate[1];
            double ls = clamp(s - tileS);
            double lt = clamp(t - tileT);
            if (!vertical && piece.swung()) {
                double swap = ls;
                ls = lt;
                lt = swap;
            }
            double texU;
            double texV;
            if (vertical && !Double.isNaN(piece.vTop())) {
                texU = ls;
                texV = clamp(piece.vTop() - t);
            } else if (vertical) {
                texU = piece.grainAlong() ? 16 - lt : ls;
                texV = piece.grainAlong() ? ls : 16 - lt;
            } else {
                texU = piece.grainAlong() ? lt : ls;
                texV = piece.grainAlong() ? ls : lt;
            }

            baker.vertex(corner[0] / 16, corner[1] / 16, corner[2] / 16)
                    .color(255, 255, 255, 255)
                    .uv(piece.sprite().getU(texU), piece.sprite().getV(texV))
                    .uv2(0, 0)
                    .normal(normal.getX(), normal.getY(), normal.getZ())
                    .endVertex();
        }
        return baker.getQuad();
    }

    private static double[] gatePoint(Side side, double fixed, double s, double t) {
        return switch (side) {
            case U_NEG, U_POS -> new double[]{fixed, s, t};
            case F_NEG, F_POS -> new double[]{s, fixed, t};
            case DOWN, UP -> new double[]{s, t, fixed};
        };
    }

    private static double[][] corners(Direction direction, double[] min, double[] max) {
        double x0 = min[0], y0 = min[1], z0 = min[2], x1 = max[0], y1 = max[1], z1 = max[2];
        return switch (direction) {
            case DOWN -> new double[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
            case UP -> new double[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case NORTH -> new double[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
            case SOUTH -> new double[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
            case WEST -> new double[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
            case EAST -> new double[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
        };
    }

    private record Placement(Direction along, Direction facing, double uOffset, double yOffset) {

        private boolean alongPositive() {
            return along.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        }

        private boolean facingPositive() {
            return facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        }

        double[] toLocal(double[] gate) {
            double a = alongPositive() ? gate[0] - uOffset : 16 - (gate[0] - uOffset);
            double c = facingPositive() ? gate[1] : 16 - gate[1];
            double y = gate[2] - yOffset;
            return along.getAxis() == Direction.Axis.X ? new double[]{a, y, c} : new double[]{c, y, a};
        }

        double[] toGate(double[] local) {
            double a = along.getAxis() == Direction.Axis.X ? local[0] : local[2];
            double c = along.getAxis() == Direction.Axis.X ? local[2] : local[0];
            double u = (alongPositive() ? a : 16 - a) + uOffset;
            double f = facingPositive() ? c : 16 - c;
            return new double[]{u, f, local[1] + yOffset};
        }

        Direction direction(Side side) {
            return switch (side) {
                case U_NEG -> along.getOpposite();
                case U_POS -> along;
                case F_NEG -> facing.getOpposite();
                case F_POS -> facing;
                case DOWN -> Direction.DOWN;
                case UP -> Direction.UP;
            };
        }
    }

    private static boolean same(double a, double b) {
        return Math.abs(a - b) < EPSILON;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(16, value));
    }

    // translation in pixels, like a model file
    private static ItemTransform transform(float rx, float ry, float rz, float tx, double ty, float tz, float scale) {
        return new ItemTransform(new Vector3f(rx, ry, rz), new Vector3f(tx / 16, (float) ty / 16, tz / 16), new Vector3f(scale, scale, scale));
    }

    // -- the rest of BakedModel --
    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon() {
        return textures.particle();
    }

    @Override
    public @NotNull ItemTransforms getTransforms() {
        return TRANSFORMS;
    }

    @Override
    public @NotNull ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}