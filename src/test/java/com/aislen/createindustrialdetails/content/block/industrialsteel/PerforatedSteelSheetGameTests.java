package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.woodenpost.WoodenPostPosition;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllItems;
import net.createmod.catnip.placement.PlacementHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock.FACING;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock.POSITION;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock.Position.NEAR;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PerforatedSteelSheetGameTests {
    @GameTest(template = "empty")
    public static void sheetMountsFlushOnEveryFaceAndSupportsWrench(GameTestHelper helper) {
        testPlacementAndWrench(helper, ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void expandedSheetMountsFlushOnEveryFaceAndSupportsWrench(GameTestHelper helper) {
        testPlacementAndWrench(helper, ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get());
        helper.succeed();
    }

    private static void testPlacementAndWrench(GameTestHelper helper, IndustrialSteelSheetBlock sheet) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var backing = helper.absolutePos(new BlockPos(2, 3, 2));
        level.setBlockAndUpdate(backing, Blocks.STONE.defaultBlockState());
        for (Direction face : Direction.values()) {
            var pos = backing.relative(face);
            var stack = new ItemStack(sheet);
            var hit = new BlockHitResult(Vec3.atCenterOf(backing).relative(face, .5), face, backing, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.assertTrue(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()
                    && stack.isEmpty(), "Normal placement consumes one sheet");
            var state = level.getBlockState(pos);
            helper.assertTrue(state.is(sheet) && state.getValue(FACING) == face && state.getValue(POSITION) == NEAR
                            && !state.canOcclude(),
                    "The sheet follows the clicked face and allows neighboring faces to render");
            var shape = state.getShape(level, pos);
            double min = shape.min(face.getAxis()), max = shape.max(face.getAxis());
            double expectedMin = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 15 / 16.0;
            helper.assertTrue(shape == state.getCollisionShape(level, pos) && min == expectedMin && max - min == 1 / 16.0,
                    "The selection and collision shape is one pixel thick and sits against the clicked face");
            var wrench = AllItems.WRENCH.asStack();
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            var wrenchHit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
            var wrenchContext = new UseOnContext(player, InteractionHand.MAIN_HAND, wrenchHit);
            var holder = level.holderLookup(Registries.BLOCK);
            CompoundTag legacy = NbtUtils.writeBlockState(state);
            legacy.getCompound("Properties").remove("position");
            helper.assertTrue(NbtUtils.readBlockState(holder, legacy) == state, "An existing sheet defaults to the near face");
            var positions = IndustrialSteelSheetBlock.Position.values();
            helper.assertTrue(positions.length == 16, "One position per model pixel");
            for (int click = 1; click <= positions.length; click++) {
                int depth = click % positions.length;
                double expectedDepth = face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                        ? depth / 16.0 : (15 - depth) / 16.0;
                helper.assertTrue(wrench.useOn(wrenchContext).consumesAction(), "Wrenching moves the sheet");
                var moved = level.getBlockState(pos);
                helper.assertTrue(moved.is(sheet) && moved.getValue(FACING) == face && moved.getValue(POSITION) == positions[depth],
                        "The wrench cycles the depth while preserving orientation");
                var movedShape = moved.getShape(level, pos);
                helper.assertTrue(movedShape == moved.getCollisionShape(level, pos)
                                && movedShape.min(face.getAxis()) == expectedDepth
                                && movedShape.max(face.getAxis()) - movedShape.min(face.getAxis()) == 1 / 16.0,
                        "Selection and collision follow the sheet to its new position");
                helper.assertTrue(NbtUtils.readBlockState(holder, NbtUtils.writeBlockState(moved)) == moved,
                        "The position survives saving and loading");
            }
            player.setShiftKeyDown(true);
            int before = player.getInventory().countItem(sheet.asItem());
            helper.assertTrue(wrench.useOn(wrenchContext).consumesAction() && level.isEmptyBlock(pos)
                    && player.getInventory().countItem(sheet.asItem()) == before + 1, "Shift-wrench pickup returns the sheet");
            player.setShiftKeyDown(false);
        }
    }

    @GameTest(template = "empty")
    public static void sheetPlacementAssistExtendsInTheSamePlane(GameTestHelper helper) {
        testPlacementAssist(helper, ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void expandedSheetPlacementAssistExtendsInTheSamePlane(GameTestHelper helper) {
        testPlacementAssist(helper, ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sheetPlacementAssistContinuesPastAlignedPosts(GameTestHelper helper) {
        for (var sheet : new IndustrialSteelSheetBlock[]{ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get(),
                ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get()}) {
            testPostPassThrough(helper, sheet, Direction.SOUTH, Direction.EAST, IndustrialSteelSheetBlock.Position.CENTER,
                    WoodenPostPosition.CENTER);
            testPostPassThrough(helper, sheet, Direction.EAST, Direction.SOUTH, NEAR, WoodenPostPosition.NORTH_WEST);
        }
        helper.succeed();
    }

    private static void testPostPassThrough(GameTestHelper helper, IndustrialSteelSheetBlock sheet, Direction facing,
                                            Direction along, IndustrialSteelSheetBlock.Position depth,
                                            WoodenPostPosition snap) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var origin = helper.absolutePos(new BlockPos(1, 3, 1));
        var second = origin.relative(along);
        var post = origin.relative(along, 2);
        var next = origin.relative(along, 3);
        var state = sheet.defaultBlockState().setValue(FACING, facing).setValue(POSITION, depth);
        var postState = ModBlocks.INDUSTRIAL_STEEL_POST.get().defaultBlockState()
                .setValue(IndustrialSteelPostBlock.POSITION, snap);
        level.setBlockAndUpdate(origin, state);
        level.setBlockAndUpdate(second, state);
        level.setBlockAndUpdate(post, postState);
        var stack = new ItemStack(sheet, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(origin).relative(along, .48), facing, origin, false);
        var placement = PlacementHelpers.getHelpersView().stream()
                .filter(candidate -> candidate.matchesItem(stack) && candidate.matchesState(state)).findFirst().orElseThrow();
        var offset = placement.getOffset(player, level, state, origin, hit, stack);
        helper.assertTrue(offset.isSuccessful() && offset.getBlockPos().equals(next)
                        && offset.getTransform().apply(offset.getGhostState()) == state,
                "The Create preview carries the sheet plane past the aligned post");
        helper.assertTrue(state.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                        && level.getBlockState(next) == state && stack.getCount() == 1 && level.getBlockState(post) == postState,
                "Assisted placement resumes the run and consumes only one sheet");

        level.removeBlock(next, false);
        level.setBlockAndUpdate(post, postState.setValue(IndustrialSteelPostBlock.POSITION, WoodenPostPosition.SOUTH_EAST));
        offset = placement.getOffset(player, level, state, origin, hit, stack);
        helper.assertTrue(!offset.isSuccessful() || !offset.getBlockPos().equals(next),
                "A misaligned post blocks the run in that direction");
        for (var pos : new BlockPos[]{origin, second, post}) level.removeBlock(pos, false);
    }

    @GameTest(template = "empty")
    public static void sheetPlacementAssistStartsFromPostMesh(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 3, 2));
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get().defaultBlockState()
                .setValue(IndustrialSteelPostBlock.POSITION, WoodenPostPosition.NORTH);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        level.setBlockAndUpdate(origin, post);
        for (var sheet : new IndustrialSteelSheetBlock[]{ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get(),
                ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get()}) {
            var state = sheet.defaultBlockState().setValue(FACING, Direction.SOUTH)
                    .setValue(POSITION, IndustrialSteelSheetBlock.Position.PIXEL_1);
            for (var toward : new Direction[]{Direction.EAST, Direction.WEST}) {
                var owner = origin.relative(toward);
                var beyond = origin.relative(toward.getOpposite());
                level.setBlockAndUpdate(owner, state);
                var stack = new ItemStack(sheet, 2);
                player.setItemInHand(InteractionHand.OFF_HAND, stack);
                var start = Vec3.atLowerCornerOf(origin).add(toward == Direction.EAST ? .8 : .2, .5, -.5);
                var ray = new ClipContext(start, start.add(0, 0, 1), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
                var hit = level.clip(ray);
                helper.assertTrue(hit.getBlockPos().equals(origin), "The extension is targeted inside the post cell");
                var placement = PlacementHelpers.getHelpersView().stream()
                        .filter(candidate -> candidate.matchesItem(stack) && candidate.matchesState(post)).findFirst().orElseThrow();
                var offset = placement.getOffset(player, level, post, origin, hit, stack);
                helper.assertTrue(offset.isSuccessful() && offset.getBlockPos().equals(beyond)
                                && offset.getTransform().apply(offset.getGhostState()) == state,
                        "The ghost keeps the source sheet's offset and extends away from it");
                var shaftHit = new BlockHitResult(Vec3.atLowerCornerOf(origin).add(.5, .5, 0), Direction.NORTH, origin, false);
                helper.assertTrue(!placement.getOffset(player, level, post, origin, shaftHit, stack).isSuccessful(),
                        "Targeting the post shaft does not select the sheet helper");
                level.setBlockAndUpdate(beyond, Blocks.STONE.defaultBlockState());
                helper.assertTrue(!placement.getOffset(player, level, post, origin, hit, stack).isSuccessful(),
                        "An obstruction blocks the run beyond the post");
                level.removeBlock(beyond, false);
                helper.assertTrue(post.useItemOn(stack, level, player, InteractionHand.OFF_HAND, hit).consumesAction()
                                && level.getBlockState(beyond) == state && level.getBlockState(origin) == post
                                && stack.getCount() == 1,
                        "Placing from the extension consumes one sheet and leaves the post in place");
                level.removeBlock(beyond, false);
                level.removeBlock(owner, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelPostPlacementAssistSnapsToSheetEnd(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 3, 2));
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (var sheet : new IndustrialSteelSheetBlock[]{ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get(),
                ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get()}) {
            for (var facing : Direction.Plane.HORIZONTAL) {
                for (var depth : IndustrialSteelSheetBlock.Position.values()) {
                    var along = facing.getClockWise();
                    var second = origin.relative(along);
                    var end = second.relative(along);
                    var state = sheet.defaultBlockState().setValue(FACING, facing).setValue(POSITION, depth);
                    level.setBlockAndUpdate(origin, state);
                    level.setBlockAndUpdate(second, state);
                    var stack = new ItemStack(post, 2);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    var hit = new BlockHitResult(Vec3.atCenterOf(origin).relative(along, .5), along, origin, false);
                    var placement = PlacementHelpers.getHelpersView().stream()
                            .filter(candidate -> candidate.matchesItem(stack) && candidate.matchesState(state)).findFirst().orElseThrow();
                    var offset = placement.getOffset(player, level, state, origin, hit, stack);
                    int pixel = IndustrialSteelSheetBlock.depth(state);
                    boolean aligns = pixel < 2 || pixel == 7 || pixel == 8 || pixel >= 14;
                    helper.assertTrue(offset.isSuccessful() == aligns, "Assistance is limited to depths the post can meet");
                    if (aligns) {
                        var ghost = offset.getTransform().apply(offset.getGhostState());
                        helper.assertTrue(offset.getBlockPos().equals(end)
                                        && SteelSheetPostConnections.aligns(ghost, state, along.getOpposite())
                                        && SteelSheetPostConnections.between(ghost, state, along.getOpposite()) == null,
                                "The preview finds the end of the run and snaps flush to the sheet");
                        helper.assertTrue(state.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                                        && level.getBlockState(end) == ghost && stack.getCount() == 1,
                                "Assisted placement uses the previewed snap and consumes one post");
                        helper.assertTrue(!placement.getOffset(player, level, state, origin, hit, stack).isSuccessful(),
                                "The helper stops at an occupied end");
                        level.removeBlock(end, false);
                    }
                    level.removeBlock(origin, false);
                    level.removeBlock(second, false);
                }
            }
        }
        helper.succeed();
    }

    private static void testPlacementAssist(GameTestHelper helper, IndustrialSteelSheetBlock sheet) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var origin = helper.absolutePos(new BlockPos(2, 3, 2));
        for (Direction facing : Direction.values()) {
            for (var position : IndustrialSteelSheetBlock.Position.values()) {
                testPlacementAssist(helper, sheet, player, origin, facing, position);
            }
        }
    }

    private static void testPlacementAssist(GameTestHelper helper, IndustrialSteelSheetBlock sheet,
                                            Player player, BlockPos origin,
                                            Direction facing, IndustrialSteelSheetBlock.Position position) {
        var level = helper.getLevel();
        var stack = new ItemStack(sheet, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var state = sheet.defaultBlockState().setValue(FACING, facing).setValue(POSITION, position);
        var edge = facing.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        level.setBlockAndUpdate(origin, state);
        level.setBlockAndUpdate(origin.relative(edge), state);
        var hit = new BlockHitResult(Vec3.atCenterOf(origin).relative(edge, .48), facing, origin, false);
        var helperApi = PlacementHelpers.getHelpersView().stream()
                .filter(candidate -> candidate.matchesItem(stack) && candidate.matchesState(state)).findFirst().orElseThrow();
        var next = origin.relative(edge, 2);
        var offset = helperApi.getOffset(player, level, state, origin, hit);
        helper.assertTrue(offset.isSuccessful() && offset.getBlockPos().equals(next),
                "Create's preview points to the end of the coplanar run");
        helper.assertTrue(state.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                        && level.getBlockState(next) == state && stack.getCount() == 2,
                "Assisted placement extends the same plane and consumes one sheet");
        helper.assertTrue(state.skipRendering(state, edge)
                && !state.skipRendering(state.cycle(POSITION), edge),
                "Only coplanar neighbors remove a joined side face");
        player.setShiftKeyDown(true);
        helper.assertTrue(!helperApi.getOffset(player, level, state, origin, hit).isSuccessful(),
                "Sneaking bypasses placement assistance");
        player.setShiftKeyDown(false);
        level.removeBlock(origin, false);
        level.removeBlock(origin.relative(edge), false);
        level.removeBlock(next, false);
    }
}
