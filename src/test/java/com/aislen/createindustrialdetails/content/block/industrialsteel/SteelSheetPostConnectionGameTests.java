package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.woodenpost.WoodenPostPosition;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock.POSITION;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock.WATERLOGGED;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock.FACING;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SteelSheetPostConnectionGameTests {
    @GameTest(template = "empty")
    public static void steelSheetPostAlignmentMatrix(GameTestHelper helper) {
        var level = helper.getLevel();
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        int[] minima = {0, 7, 14};
        for (var sheet : new IndustrialSteelSheetBlock[]{
                ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get(), ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get()}) {
            for (var facing : Direction.Plane.HORIZONTAL) {
                for (var offset : IndustrialSteelSheetBlock.Position.values()) {
                    int depth = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE
                            ? offset.ordinal() : 15 - offset.ordinal();
                    var panel = sheet.defaultBlockState().setValue(FACING, facing).setValue(IndustrialSteelSheetBlock.POSITION, offset);
                    for (var side : Direction.Plane.HORIZONTAL) {
                        var sheetPos = pos.relative(side);
                        for (var snap : WoodenPostPosition.values()) {
                            var state = post.defaultBlockState().setValue(POSITION, snap);
                            var base = state.getShape(level, pos);
                            int normal = facing.getAxis() == Direction.Axis.X ? snap.gridX() : snap.gridZ();
                            int lateral = side.getAxis() == Direction.Axis.X ? snap.gridX() : snap.gridZ();
                            int min = minima[lateral + 1];
                            int length = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? min : 14 - min;
                            int normalMin = minima[normal + 1];
                            boolean expected = facing.getAxis() != side.getAxis() && depth >= normalMin && depth < normalMin + 2 && length > 0;
                            var connection = SteelSheetPostConnections.between(state, panel, side);
                            helper.assertTrue((connection != null) == expected, "The extension requires an intersecting shaft and a lateral gap");
                            level.setBlockAndUpdate(pos, state);
                            level.setBlockAndUpdate(sheetPos, panel);
                            var combined = state.getShape(level, pos);
                            helper.assertTrue(combined == state.getCollisionShape(level, pos),
                                    "Collision and outline share the cached connected shape");
                            if (expected) {
                                helper.assertTrue(connection.depth() == depth && connection.length() == length
                                                && connection.perforated() == sheet.isPerforated(),
                                        "Both sheet materials use their actual physical offset and stop at the shaft");
                                var expectedShape = Shapes.or(base, connection.collision());
                                helper.assertTrue(!Shapes.joinIsNotEmpty(combined, expectedShape, BooleanOp.NOT_SAME),
                                        "The post supplies the entire extension collision within its own cell");
                            } else {
                                helper.assertTrue(combined == base, "Misalignment and flush contact add no extension geometry");
                            }
                            level.removeBlock(sheetPos, false);
                        }
                    }
                }
            }
        }
        level.setBlockAndUpdate(pos.west(), ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get().defaultBlockState());
        helper.assertTrue(SteelSheetPostConnections.extensions(level, pos, level.getBlockState(pos)).isEmpty(),
                "A horizontal sheet never extends");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelSheetPostConnectionsRebuildAcrossChunkSeams(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 3, 2));
        // The seam can fall outside this test's template. Keep its ray and blocks above the shared test floor.
        var west = new BlockPos(origin.getX() | 15, origin.getY() + 32, origin.getZ());
        var panelPos = west.east();
        var east = panelPos.east();
        level.getChunk(west);
        level.getChunk(panelPos);
        var posts = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var sheets = ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get();
        var westState = posts.defaultBlockState().setValue(POSITION, WoodenPostPosition.NORTH_WEST).setValue(WATERLOGGED, true);
        var eastState = posts.defaultBlockState().setValue(POSITION, WoodenPostPosition.NORTH);
        var panel = sheets.defaultBlockState().setValue(FACING, Direction.SOUTH);
        level.setBlockAndUpdate(west, westState);
        var empty = westState.getShape(level, west);
        level.setBlockAndUpdate(panelPos, panel);
        level.setBlockAndUpdate(east, eastState);
        var extended = westState.getShape(level, west);
        var eastShape = eastState.getShape(level, east);
        helper.assertTrue(extended != empty && eastShape.min(Direction.Axis.X) == 0,
                "Both placement orders extend the two ends independently across a chunk boundary");
        helper.assertTrue(SteelSheetPostConnections.between(westState, panel, Direction.EAST).length() == 14
                        && SteelSheetPostConnections.between(eastState, panel, Direction.WEST).length() == 7,
                "Opposite ends can bridge different gaps");
        helper.assertTrue(level.getFluidState(west).isSourceOfType(Fluids.WATER), "The wet host keeps its water");

        var rayStart = Vec3.atLowerCornerOf(west).add(.7, .5, -.5);
        var rayEnd = rayStart.add(0, 0, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = level.clip(new ClipContext(rayStart, rayEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        helper.assertTrue(hit.getBlockPos().equals(west) && hit.getDirection() == Direction.NORTH,
                "A ray hitting the gap targets the extension inside the post cell");
        var obstacle = new AABB(rayStart.add(0, 0, .49), rayStart.add(.05, .25, .54));
        helper.assertTrue(level.getBlockCollisions(null, obstacle).iterator().hasNext(), "Entities collide with the filled gap");

        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        var wrenchContext = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(wrench.useOn(wrenchContext).consumesAction()
                        && IndustrialSteelSheetBlock.depth(level.getBlockState(panelPos)) == 1,
                "The wrench on the extension moves the owning sheet");
        helper.assertTrue(westState.getShape(level, west) != extended, "A depth change invalidates cached collision");
        player.setShiftKeyDown(true);
        int before = player.getInventory().countItem(sheets.asItem());
        var adjustedHit = level.clip(new ClipContext(rayStart, rayEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, adjustedHit)).consumesAction()
                        && level.isEmptyBlock(panelPos) && level.getBlockState(west).is(posts)
                        && player.getInventory().countItem(sheets.asItem()) == before + 1,
                "Shift-wrench removes the owning sheet and returns exactly one item");
        helper.assertTrue(westState.getShape(level, west) == empty, "Removing the sheet clears the cached extension");

        var lookup = level.holderLookup(Registries.BLOCK);
        level.setBlockAndUpdate(panelPos, NbtUtils.readBlockState(lookup, NbtUtils.writeBlockState(panel)));
        level.setBlockAndUpdate(west, NbtUtils.readBlockState(lookup, NbtUtils.writeBlockState(westState)));
        helper.assertTrue(westState.getShape(level, west) != empty, "Saved blockstates are sufficient to reconstruct the gap");
        var unaffected = eastState.getShape(level, east);
        level.setBlockAndUpdate(west, westState.setValue(POSITION, WoodenPostPosition.SOUTH_WEST));
        helper.assertTrue(SteelSheetPostConnections.extensions(level, west, level.getBlockState(west)).isEmpty(),
                "A post snap change restores the original sheet edge");
        helper.assertTrue(eastState.getShape(level, east) == unaffected,
                "Changing one post leaves the shape cache on the other end intact");

        level.setBlockAndUpdate(west, westState);
        level.setBlockAndUpdate(west.above(), westState.setValue(IndustrialSteelPostBlock.CONNECTED_BELOW, true));
        level.setBlockAndUpdate(panelPos.above(), panel);
        helper.assertTrue(SteelSheetPostConnections.extensions(level, west.above(), level.getBlockState(west.above())).size() == 1,
                "Upper posts and sheets bridge independently at their own height");
        level.removeBlock(west, false);
        helper.assertTrue(SteelSheetPostConnections.extensions(level, west.above(), level.getBlockState(west.above())).size() == 1
                        && level.getBlockState(panelPos).is(sheets), "Removing a lower post leaves the upper connection and source sheet");
        helper.succeed();
    }
}
