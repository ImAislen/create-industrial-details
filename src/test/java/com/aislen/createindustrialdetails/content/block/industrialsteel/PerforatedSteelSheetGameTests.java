package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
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
