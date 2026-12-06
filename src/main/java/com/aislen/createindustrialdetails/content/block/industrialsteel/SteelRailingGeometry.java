package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelRailingBlock.TOE_PLATE;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingBundleBlockEntity.Layer;

public final class SteelRailingGeometry {
    private static final LoadingCache<Layout, SteelSheetPostConnections.ShapePair> SHAPES =
            CacheBuilder.newBuilder().maximumSize(1024).build(CacheLoader.from(Layout::buildShapes));

    private SteelRailingGeometry() {}

    public enum End { OPEN, STRAIGHT, CORNER, POST }

    public static Direction.Axis axis(BlockState state) {
        return state.getValue(IndustrialSteelRailingBlock.FACING).getClockWise().getAxis();
    }

    public static Layout standalone(Direction.Axis axis, int depth, boolean toe) {
        return new Layout(axis, depth, 0x8001, End.OPEN, End.OPEN, List.of(new Run(axis, depth, 1, 15, toe)));
    }

    public static List<Layer> layers(BlockGetter level, BlockPos pos) {
        return layers(level, pos, SteelSheetPostConnections.neighbour(level, pos));
    }

    static List<Layer> layers(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof SteelRailingBundleBlock) {
            if (level instanceof Level world) {
                var chunk = world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
                return chunk != null && chunk.getBlockEntity(pos) instanceof SteelRailingBundleBlockEntity bundle
                        ? bundle.layers() : List.of();
            }
            return level.getBlockEntity(pos) instanceof SteelRailingBundleBlockEntity bundle ? bundle.layers() : List.of();
        }
        return state.getBlock() instanceof IndustrialSteelRailingBlock ? List.of(new Layer(state, 0)) : List.of();
    }

    static SteelSheetPostConnections.ShapePair shapes(BlockGetter level, BlockPos pos, Layer layer) {
        var pair = layout(level, pos, layer).shapes();
        if (layer.lowered() == 0) return pair;
        double shift = -layer.lowered() / 16.0;
        return new SteelSheetPostConnections.ShapePair(pair.outline().move(0, shift, 0), pair.collision().move(0, shift, 0));
    }

    public static Layout layout(BlockGetter level, BlockPos pos, BlockState state) {
        return layout(level, pos, new Layer(state, 0));
    }

    public static Layout layout(BlockGetter level, BlockPos pos, Layer layer) {
        var state = layer.state();
        var normal = state.getValue(IndustrialSteelRailingBlock.FACING).getAxis();
        var axis = axis(state);
        int depth = IndustrialSteelRailingBlock.depth(state);
        boolean toe = state.getValue(TOE_PLATE);
        var low = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
        var high = low.getOpposite();
        var first = endFor(level, pos.relative(low), layer, low);
        var last = endFor(level, pos.relative(high), layer, high);
        int supports = 0;
        var branches = new ArrayList<Run>(2);
        var local = layers(level, pos);
        for (var side : Direction.Plane.HORIZONTAL) {
            if (side.getAxis() != normal) continue;
            var peerPos = pos.relative(side);
            var peers = layers(level, peerPos);
            if (peers.isEmpty()) continue;
            boolean fromLow = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
            var closest = closestCrossing(local, normal, layer.lowered(), fromLow);
            if (closest != null && IndustrialSteelRailingBlock.depth(closest.state()) != depth) continue;
            for (var peer : peers) {
                var neighbour = peer.state();
                if (peer.lowered() != layer.lowered() || axis(neighbour) != normal
                        || local.stream().anyMatch(existing -> existing.lowered() == peer.lowered() && existing.samePlane(peer))) continue;
                int joint = IndustrialSteelRailingBlock.depth(neighbour);
                supports |= 1 << joint;
                int start = fromLow ? 0 : depth + 1;
                int stop = fromLow ? depth : 16;
                branches.add(new Run(normal, joint, start, stop, toe && neighbour.getValue(TOE_PLATE)));
            }
        }
        int crossings = 0;
        for (var other : local) {
            if (other.lowered() == layer.lowered() && axis(other.state()) != axis)
                crossings |= 1 << IndustrialSteelRailingBlock.depth(other.state());
        }
        if (first == End.OPEN && last == End.OPEN && branches.isEmpty() && crossings == 0)
            return standalone(axis, depth, toe);
        int start = 0, stop = 16;
        // An incoming branch can end the unused side of an otherwise connected run, forming an elbow.
        if (supports != 0) {
            if (first == End.OPEN && last != End.OPEN) start = Integer.numberOfTrailingZeros(supports);
            if (last == End.OPEN && first != End.OPEN) stop = Integer.SIZE - Integer.numberOfLeadingZeros(supports);
        }
        if (first == End.OPEN) supports |= 1 << start;
        // The negative-coordinate railing owns the support at a straight shared boundary.
        if (last == End.OPEN || last == End.STRAIGHT) supports |= 1 << (stop - 1);
        // Same-space crossings have one support, owned by the X span. Both rails stop at that support.
        if (axis == Direction.Axis.X) supports |= crossings;
        else supports &= ~crossings;
        int occupied = supports | crossings;
        var runs = new ArrayList<Run>(branches.size() + 4);
        int cursor = start;
        for (int joint = start; joint < stop; joint++) {
            if ((occupied & (1 << joint)) == 0) continue;
            if (cursor < joint) runs.add(new Run(axis, depth, cursor, joint, toe));
            cursor = joint + 1;
        }
        if (cursor < stop) runs.add(new Run(axis, depth, cursor, stop, toe));
        runs.addAll(branches);
        int span = ((1 << stop) - 1) & ~((1 << start) - 1);
        return new Layout(axis, depth, supports & span, first, last, List.copyOf(runs));
    }

    private static Layer closestCrossing(List<Layer> layers, Direction.Axis axis, int lowered, boolean fromLow) {
        Layer closest = null;
        for (var layer : layers) {
            if (layer.lowered() != lowered || axis(layer.state()) == axis) continue;
            int depth = IndustrialSteelRailingBlock.depth(layer.state());
            if (closest == null || (depth < IndustrialSteelRailingBlock.depth(closest.state())) == fromLow)
                closest = layer;
        }
        return closest;
    }

    private static End endFor(BlockGetter level, BlockPos pos, Layer layer, Direction toward) {
        var railing = layer.state();
        var other = SteelSheetPostConnections.neighbour(level, pos);
        var peers = layers(level, pos, other);
        for (var peer : peers) {
            if (peer.lowered() == layer.lowered() && layer.samePlane(peer)) return End.STRAIGHT;
        }
        if (closestCrossing(peers, axis(railing), layer.lowered(), toward.getAxisDirection() == Direction.AxisDirection.POSITIVE) != null)
            return End.CORNER;
        var normal = railing.getValue(IndustrialSteelRailingBlock.FACING).getAxis();
        return layer.lowered() == 0 && SteelSheetPostConnections.shaftIntersects(other, normal, IndustrialSteelRailingBlock.depth(railing))
                ? End.POST : End.OPEN;
    }

    public static List<PostRun> atPost(BlockGetter level, BlockPos pos, BlockState post) {
        var runs = new ArrayList<PostRun>(4);
        for (var side : Direction.Plane.HORIZONTAL) {
            for (var layer : layers(level, pos.relative(side))) {
                var neighbour = layer.state();
                if (layer.lowered() != 0 || axis(neighbour) != side.getAxis()) continue;
                var railing = (IndustrialSteelRailingBlock) neighbour.getBlock();
                int depth = IndustrialSteelRailingBlock.depth(neighbour);
                if (!SteelSheetPostConnections.shaftIntersects(post, neighbour.getValue(IndustrialSteelRailingBlock.FACING).getAxis(), depth))
                    continue;
                var extension = SteelSheetPostConnections.extension(post, depth, side, true);
                int length = extension == null ? 0 : extension.length();
                int start = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0 : 16 - length;
                runs.add(new PostRun(railing, side, new Run(side.getAxis(), depth, start, start + length, neighbour.getValue(TOE_PLATE))));
            }
        }
        return List.copyOf(runs);
    }

    public static void changed(Level level, BlockPos pos, BlockState before, BlockState after) {
        if (before == after) return;
        boolean railing = before.getBlock() instanceof IndustrialSteelRailingBlock || after.getBlock() instanceof IndustrialSteelRailingBlock;
        boolean post = before.getBlock() instanceof IndustrialSteelPostBlock || after.getBlock() instanceof IndustrialSteelPostBlock;
        if (!railing && !post) return;
        if (!railing && before.getBlock() instanceof IndustrialSteelPostBlock && after.getBlock() instanceof IndustrialSteelPostBlock
                && before.getValue(IndustrialSteelPostBlock.POSITION) == after.getValue(IndustrialSteelPostBlock.POSITION)) return;
        invalidate(level, pos);
    }

    static void invalidate(Level level, BlockPos pos) {
        SteelSheetPostConnections.invalidate(level, pos);
        for (var side : Direction.Plane.HORIZONTAL) SteelSheetPostConnections.invalidate(level, pos.relative(side));
    }

    public record PostRun(IndustrialSteelRailingBlock railing, Direction towardRailing, Run run) {}

    public record Layout(Direction.Axis axis, int depth, int supports, End first, End last, List<Run> runs) {
        SteelSheetPostConnections.ShapePair shapes() {
            return SHAPES.getUnchecked(this);
        }

        private SteelSheetPostConnections.ShapePair buildShapes() {
            var outline = Shapes.empty();
            var collision = Shapes.empty();
            for (int pixel = 0; pixel < 16; pixel++) {
                if ((supports & (1 << pixel)) == 0) continue;
                var support = new Run(axis, depth, pixel, pixel + 1, false);
                outline = Shapes.or(outline, support.box(0, 16, 0));
                collision = Shapes.or(collision, support.collision());
            }
            for (var run : runs) {
                outline = Shapes.or(outline, run.outline());
                collision = Shapes.or(collision, run.collision());
            }
            return new SteelSheetPostConnections.ShapePair(outline, collision);
        }


    }

    public record Run(Direction.Axis axis, int depth, int start, int end, boolean toe) {
        public boolean empty() {
            return start == end;
        }

        VoxelShape outline() {
            if (empty()) return Shapes.empty();
            var shape = Shapes.or(box(15, 16, 0), box(9, 9.5, .25));
            return toe ? Shapes.or(shape, box(1, 3, 0)) : shape;
        }

        VoxelShape collision() {
            return empty() ? Shapes.empty() : box(0, 24, 0);
        }

        private VoxelShape box(double y0, double y1, double inset) {
            return axis == Direction.Axis.X
                    ? Block.box(start, y0, depth + inset, end, y1, depth + 1 - inset)
                    : Block.box(depth + inset, y0, start, depth + 1 - inset, y1, end);
        }

    }
}
