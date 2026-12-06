package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock.CONNECTED_BELOW;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock.POSITION;

public final class SteelSheetPostConnections {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CreateIndustrialDetails.MOD_ID);
    private static final Supplier<AttachmentType<Map<BlockPos, CachedShape>>> SHAPES =
            ATTACHMENTS.register("steel_post_shapes", () -> AttachmentType.<Map<BlockPos, CachedShape>>builder(() -> new HashMap<>()).build());

    private SteelSheetPostConnections() {}

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
    }

    static boolean aligns(BlockState post, BlockState sheet, Direction towardSheet) {
        if (!(post.getBlock() instanceof IndustrialSteelPostBlock)
                || !(sheet.getBlock() instanceof IndustrialSteelSheetBlock) || !towardSheet.getAxis().isHorizontal()) return false;
        var normal = sheet.getValue(IndustrialSteelSheetBlock.FACING).getAxis();
        if (!normal.isHorizontal() || normal == towardSheet.getAxis()) return false;
        // An expanded sheet is halfway through this pixel. A perforated sheet fills the pixel.
        return shaftIntersects(post, normal, IndustrialSteelSheetBlock.depth(sheet));
    }

    @Nullable
    public static Extension between(BlockState post, BlockState sheet, Direction towardSheet) {
        if (!(sheet.getBlock() instanceof IndustrialSteelSheetBlock panel) || !aligns(post, sheet, towardSheet)) return null;

        return extension(post, IndustrialSteelSheetBlock.depth(sheet), towardSheet, panel.isPerforated());
    }

    static boolean shaftIntersects(BlockState post, Direction.Axis normal, int depth) {
        if (!(post.getBlock() instanceof IndustrialSteelPostBlock)) return false;
        var snap = post.getValue(POSITION);
        int perpendicular = normal == Direction.Axis.X ? snap.gridX() : snap.gridZ();
        int shaftMin = IndustrialSteelPostBlock.shaftCenter(perpendicular) - 1;
        return depth >= shaftMin && depth < shaftMin + 2;
    }

    static Extension extension(BlockState post, int depth, Direction towardSheet, boolean perforated) {
        var snap = post.getValue(POSITION);
        int lateral = towardSheet.getAxis() == Direction.Axis.X ? snap.gridX() : snap.gridZ();
        int center = IndustrialSteelPostBlock.shaftCenter(lateral);
        boolean low = towardSheet.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
        int length = low ? center - 1 : 15 - center;
        if (length == 0) return null;

        int footLength = length;
        if (!post.getValue(CONNECTED_BELOW)) {
            int foot = IndustrialSteelPostBlock.footCenter(lateral);
            footLength = low ? foot - 2 : 14 - foot;
        }
        return new Extension(towardSheet, depth, length, footLength, perforated);
    }

    public static List<Extension> extensions(BlockGetter level, BlockPos pos, BlockState post) {
        var extensions = new ArrayList<Extension>(4);
        for (var direction : Direction.Plane.HORIZONTAL) {
            var extension = between(post, neighbour(level, pos.relative(direction)), direction);
            if (extension != null) extensions.add(extension);
        }
        return List.copyOf(extensions);
    }

    public static BlockState neighbour(BlockGetter level, BlockPos pos) {
        if (!(level instanceof Level world)) return level.getBlockState(pos);
        var chunk = loadedChunk(world, pos);
        return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(pos);
    }

    static ShapePair shapes(BlockGetter getter, BlockPos pos, BlockState state,
                            java.util.function.Supplier<ShapePair> build) {
        if (!(getter instanceof Level world)) return build.get();
        var chunk = loadedChunk(world, pos);
        if (chunk == null) return build.get();
        // Within a chunk, state-change hooks invalidate cached shapes. Along a seam, also track which
        // neighbouring chunk instances are available so loading/unloading works without a border scan.
        int x = pos.getX() & 15, z = pos.getZ() & 15;
        var acrossX = x == 0 ? loadedChunk(world, pos.west()) : x == 15 ? loadedChunk(world, pos.east()) : null;
        var acrossZ = z == 0 ? loadedChunk(world, pos.north()) : z == 15 ? loadedChunk(world, pos.south()) : null;
        var cache = chunk.getData(SHAPES);
        var cached = cache.get(pos);
        if (cached != null && cached.state == state && matches(cached.acrossX, acrossX) && matches(cached.acrossZ, acrossZ))
            return cached.shapes;
        var pair = build.get();
        if (chunk.getBlockState(pos) == state)
            cache.put(pos.immutable(), new CachedShape(state, reference(acrossX), reference(acrossZ), pair));
        return pair;
    }

    static ShapePair postShapes(BlockGetter level, BlockPos pos, BlockState post, VoxelShape base) {
        return shapes(level, pos, post, () -> {
            var outline = base;
            for (var extension : extensions(level, pos, post)) outline = Shapes.or(outline, extension.collision());
            var railings = SteelRailingGeometry.atPost(level, pos, post);
            if (railings.isEmpty()) return new ShapePair(outline, outline);
            var collision = outline;
            var snap = post.getValue(POSITION);
            int x = IndustrialSteelPostBlock.shaftCenter(snap.gridX()), z = IndustrialSteelPostBlock.shaftCenter(snap.gridZ());
            collision = Shapes.or(collision, Block.box(x - 1, 0, z - 1, x + 1, 24, z + 1));
            for (var connected : railings) {
                var run = connected.run();
                outline = Shapes.or(outline, run.outline());
                collision = Shapes.or(collision, run.collision());
            }
            return new ShapePair(outline, collision);
        });
    }

    public static void sheetChanged(Level level, BlockPos pos, BlockState before, BlockState after) {
        if (before == after) return;
        invalidateSheet(level, pos, before);
        if (!(before.getBlock() instanceof IndustrialSteelSheetBlock)
                || !(after.getBlock() instanceof IndustrialSteelSheetBlock)
                || before.getValue(IndustrialSteelSheetBlock.FACING).getAxis()
                != after.getValue(IndustrialSteelSheetBlock.FACING).getAxis()) invalidateSheet(level, pos, after);
    }

    private static void invalidateSheet(Level level, BlockPos pos, BlockState sheet) {
        if (!(sheet.getBlock() instanceof IndustrialSteelSheetBlock)) return;
        var facing = sheet.getValue(IndustrialSteelSheetBlock.FACING);
        if (!facing.getAxis().isHorizontal()) return;
        invalidate(level, pos.relative(facing.getClockWise()));
        invalidate(level, pos.relative(facing.getCounterClockWise()));
    }

    public static void invalidate(Level level, BlockPos pos) {
        var chunk = loadedChunk(level, pos);
        if (chunk == null) return;
        var cache = chunk.getExistingDataOrNull(SHAPES.get());
        if (cache != null) cache.remove(pos);
    }

    @Nullable
    private static LevelChunk loadedChunk(Level level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static WeakReference<LevelChunk> reference(LevelChunk chunk) {
        return chunk == null ? null : new WeakReference<>(chunk);
    }

    private static boolean matches(WeakReference<LevelChunk> reference, LevelChunk chunk) {
        return reference == null ? chunk == null : chunk != null && reference.get() == chunk;
    }

    record ShapePair(VoxelShape outline, VoxelShape collision) {}

    private record CachedShape(BlockState state, WeakReference<LevelChunk> acrossX, WeakReference<LevelChunk> acrossZ,
                               ShapePair shapes) {}

    public record Extension(Direction towardSheet, int depth, int length, int footLength, boolean perforated) {
        public VoxelShape collision() {
            int low = towardSheet.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0 : 16 - length;
            int high = low + length;
            return towardSheet.getAxis() == Direction.Axis.X
                    ? Block.box(low, 0, depth, high, 16, depth + 1)
                    : Block.box(depth, 0, low, depth + 1, 16, high);
        }
    }
}
