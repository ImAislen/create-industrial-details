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
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock.*;
import static net.minecraft.world.level.block.Block.box;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IndustrialSteelPostGameTests {
    @GameTest(template = "empty")
    public static void industrialSteelPostSnapsWithAccurateShapes(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var support = helper.absolutePos(new BlockPos(2, 2, 2));
        var pos = support.above();
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        for (var snap : WoodenPostPosition.values()) {
            double x = .5 + snap.gridX() * .25;
            double z = .5 + snap.gridZ() * .25;
            var hit = new BlockHitResult(Vec3.atLowerCornerOf(support).add(x, 1, z), Direction.UP, support, false);
            place(helper, player, new ItemStack(post), hit);
            var state = level.getBlockState(pos);
            helper.assertTrue(state.is(post) && state.getValue(POSITION) == snap, "Post snaps to " + snap);
            assertConnections(helper, pos, false, false);
            int shaftX = 8 + 7 * snap.gridX(), shaftZ = 8 + 7 * snap.gridZ();
            int footX = 8 + 6 * snap.gridX(), footZ = 8 + 6 * snap.gridZ();
            var expected = Shapes.or(box(footX - 2, 0, footZ - 2, footX + 2, 1, footZ + 2),
                    box(shaftX - 1, 1, shaftZ - 1, shaftX + 1, 16, shaftZ + 1));
            var outline = state.getShape(level, pos);
            helper.assertTrue(outline == state.getCollisionShape(level, pos)
                    && !Shapes.joinIsNotEmpty(outline, expected, BooleanOp.NOT_SAME), "The foot and shaft match the model");
            level.removeBlock(pos, false);
        }

        for (var face : Direction.values()) {
            var hit = faceHit(support, face);
            place(helper, player, new ItemStack(post), hit);
            var placed = support.relative(face);
            helper.assertTrue(level.getBlockState(placed).getValue(POSITION)
                            == WoodenPostPosition.fromIndices(-face.getStepX(), -face.getStepZ()),
                    "Placement on " + face + " stays vertical and uses the nearest grid position");
            level.removeBlock(placed, false);
        }
        place(helper, player, new ItemStack(post), faceHit(support, Direction.UP));
        level.removeBlock(support, false);
        helper.assertTrue(level.getBlockState(pos).is(post) && level.getBlockState(pos).canSurvive(level, pos),
                "Posts remain floating when their support is removed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industrialSteelPostTracksAlignedNeighbours(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var corner = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.25, 0, .25), Direction.UP, pos.below(), false);
        place(helper, player, new ItemStack(post), corner);
        assertConnections(helper, pos, false, false);
        for (int index = 0; index < 2; index++) {
            var lower = pos.above(index);
            var hit = new BlockHitResult(Vec3.atLowerCornerOf(lower).add(1 / 16.0, 1, 1 / 16.0), Direction.UP, lower, false);
            place(helper, player, new ItemStack(post), hit);
            assertConnections(helper, lower, true, index != 0);
            assertConnections(helper, lower.above(), false, true);
        }
        var middle = pos.above();
        var middleState = level.getBlockState(middle);
        helper.assertTrue(!Shapes.joinIsNotEmpty(middleState.getShape(level, middle), box(0, 0, 0, 2, 16, 2), BooleanOp.NOT_SAME),
                "The connected shaft replaces the wider foot and spans the entire block");

        level.setBlockAndUpdate(middle, middleState.setValue(POSITION, WoodenPostPosition.SOUTH_EAST));
        for (int index = 0; index < 3; index++) assertConnections(helper, pos.above(index), false, false);
        level.setBlockAndUpdate(middle, post.defaultBlockState().setValue(POSITION, WoodenPostPosition.NORTH_WEST));
        assertConnections(helper, pos, true, false);
        assertConnections(helper, middle, true, true);
        assertConnections(helper, pos.above(2), false, true);
        level.removeBlock(middle, false);
        assertConnections(helper, pos, false, false);
        assertConnections(helper, pos.above(2), false, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industrialSteelPostWaterloggingWrenchAndPersistence(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        place(helper, player, new ItemStack(post), faceHit(pos.below(), Direction.UP));
        var state = level.getBlockState(pos);
        helper.assertTrue(state.getValue(WATERLOGGED) && state.getFluidState().isSourceOfType(Fluids.WATER),
                "Placement retains source water");
        helper.assertTrue(post.pickupBlock(player, level, pos, state).is(Items.WATER_BUCKET)
                && level.getFluidState(pos).isEmpty(), "A bucket drains the post");
        helper.assertTrue(post.placeLiquid(level, pos, level.getBlockState(pos), Fluids.WATER.getSource(false))
                && level.getFluidTicks().hasScheduledTick(pos, Fluids.WATER), "Filling schedules a vanilla water tick");

        var states = post.getStateDefinition().getPossibleStates();
        helper.assertTrue(states.size() == 72, "Nine positions, four connection combinations and two fluid states");
        var blocks = level.holderLookup(Registries.BLOCK);
        for (var saved : states) {
            helper.assertTrue(NbtUtils.readBlockState(blocks, NbtUtils.writeBlockState(saved)) == saved,
                    "Position, water and connections round-trip through blockstate serialization");
            helper.assertTrue(!saved.hasBlockEntity() && !saved.isRandomlyTicking() && !saved.canOcclude(),
                    "Posts are static decorative geometry");
        }
        var northWest = state.setValue(POSITION, WoodenPostPosition.NORTH_WEST);
        helper.assertTrue(northWest.rotate(Rotation.CLOCKWISE_90).getValue(POSITION) == WoodenPostPosition.NORTH_EAST
                        && northWest.mirror(Mirror.LEFT_RIGHT).getValue(POSITION) == WoodenPostPosition.SOUTH_WEST,
                "Structure transforms rotate and mirror the snap");

        var hit = faceHit(pos, Direction.UP);
        helper.assertTrue(state.getCloneItemStack(hit, level, pos, player).is(post.asItem()), "Pick Block returns the post item");
        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        wrench.useOn(context);
        helper.assertTrue(level.getBlockState(pos) == state, "Ordinary wrench use keeps the post in place");
        player.setShiftKeyDown(true);
        int before = player.getInventory().countItem(post.asItem());
        helper.assertTrue(wrench.useOn(context).consumesAction() && !level.getBlockState(pos).is(post)
                && player.getInventory().countItem(post.asItem()) == before + 1, "Shift-wrench returns exactly one post");
        helper.assertTrue(level.getFluidState(pos).isSourceOfType(Fluids.WATER), "Wrench removal leaves the water behind");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industrialSteelPostMeetsSteelSheets(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        place(helper, player, new ItemStack(post),
                new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.9, 0, .1), Direction.UP, pos.below(), false));
        var shaft = level.getBlockState(pos).getShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ());
        var panelPos = pos.east();
        var backing = panelPos.north();
        level.setBlockAndUpdate(backing, Blocks.STONE.defaultBlockState());
        for (var sheet : new IndustrialSteelSheetBlock[]{
                ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get(), ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get()}) {
            place(helper, player, new ItemStack(sheet), faceHit(backing, Direction.SOUTH));
            var sheetState = level.getBlockState(panelPos);
            var panel = sheetState.getShape(level, panelPos).move(panelPos.getX(), panelPos.getY(), panelPos.getZ());
            helper.assertTrue(sheetState.is(sheet) && shaft.max(Direction.Axis.X) == panel.min(Direction.Axis.X)
                            && shaft.min(Direction.Axis.Z) == panel.min(Direction.Axis.Z),
                    "A flush sheet reaches the corner shaft on the same plane");
            assertConnections(helper, pos, false, false);
            level.removeBlock(panelPos, false);
            helper.assertTrue(level.getBlockState(pos).is(post), "The post does not depend on the neighboring sheet");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industrialSteelPostPlacementHelperExtendsAlignedRuns(GameTestHelper helper) {
        var level = helper.getLevel();
        var post = ModBlocks.INDUSTRIAL_STEEL_POST.get();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var snap = WoodenPostPosition.NORTH_EAST;
        var state = post.defaultBlockState().setValue(POSITION, snap);
        level.setBlockAndUpdate(pos, state);
        level.setBlockAndUpdate(pos.above(), state.setValue(CONNECTED_BELOW, true));
        level.setBlockAndUpdate(pos.above(2), Blocks.WATER.defaultBlockState());
        var stack = new ItemStack(post, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var placement = PlacementHelpers.getHelpersView().stream()
                .filter(candidate -> candidate.matchesItem(stack) && candidate.matchesState(state)).findFirst().orElseThrow();
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(1, .85, 1 / 16.0), Direction.EAST, pos, false);
        var offset = placement.getOffset(player, level, state, pos, hit, stack);
        helper.assertTrue(offset.isSuccessful() && offset.hasGhostState() && offset.getBlockPos().equals(pos.above(2)),
                "Aiming high on the shaft previews the end of the aligned run");
        var ghost = offset.getTransform().apply(offset.getGhostState());
        helper.assertTrue(ghost.getValue(POSITION) == snap && ghost.getValue(CONNECTED_BELOW) && ghost.getValue(WATERLOGGED),
                "The ghost has the correct snap, connection and water state");
        helper.assertTrue(state.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                        && stack.getCount() == 2 && level.getBlockState(pos.above(2)) == ghost,
                "Assisted placement uses the ghost destination and consumes one post");

        hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(1, .12, 1 / 16.0), Direction.EAST, pos, false);
        offset = placement.getOffset(player, level, state, pos, hit, stack);
        helper.assertTrue(offset.isSuccessful() && offset.getBlockPos().equals(pos.below()),
                "Aiming low on the shaft extends the bottom");
        player.setShiftKeyDown(true);
        helper.assertTrue(!placement.getOffset(player, level, state, pos, hit, stack).isSuccessful(),
                "Sneaking bypasses the helper");
        player.setShiftKeyDown(false);

        level.setBlockAndUpdate(pos.above(2), state.setValue(POSITION, WoodenPostPosition.CENTER));
        var topHit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(15 / 16.0, 1, 1 / 16.0), Direction.UP, pos, false);
        helper.assertTrue(!placement.getOffset(player, level, state, pos, topHit, stack).isSuccessful(),
                "The helper stops at a post on a different snap");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelPostFinishesStackAndSupportGalvanizedSheets(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var lower = ModBlocks.GALVANIZED_STEEL_POST.get();
        var snap = WoodenPostPosition.NORTH;
        level.setBlockAndUpdate(pos, lower.defaultBlockState().setValue(POSITION, snap));
        var top = faceHit(pos, Direction.UP);
        var posts = ModBlocks.steelPosts();
        helper.assertTrue(posts.size() == 19, "Industrial, galvanized, weathered and all 16 painted finishes are registered");
        for (var finish : posts) {
            var stack = new ItemStack(finish, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var state = level.getBlockState(pos);
            helper.assertTrue(state.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, top).consumesAction(),
                    "A held post can extend a stack with another finish");
            var above = level.getBlockState(pos.above());
            helper.assertTrue(above.is(finish) && above.getValue(POSITION) == snap && above.getValue(CONNECTED_BELOW)
                            && level.getBlockState(pos).getValue(CONNECTED_ABOVE) && stack.getCount() == 1,
                    "Both posts connect at the same snap and the held finish is retained");
            level.removeBlock(pos.above(), false);
        }
        var painted = ModBlocks.PAINTED_STEEL_POSTS.get(net.minecraft.world.item.DyeColor.GREEN).get();
        for (var sheet : new IndustrialSteelSheetBlock[]{ModBlocks.PERFORATED_GALVANIZED_STEEL_SHEET.get(),
                ModBlocks.EXPANDED_GALVANIZED_STEEL_SHEET.get(),
                ModBlocks.PERFORATED_WEATHERED_GALVANIZED_STEEL_SHEET.get(),
                ModBlocks.EXPANDED_WEATHERED_GALVANIZED_STEEL_SHEET.get()}) {
            var state = sheet.defaultBlockState().setValue(IndustrialSteelSheetBlock.FACING, Direction.SOUTH);
            level.setBlockAndUpdate(pos.west(), state);
            helper.assertTrue(SteelSheetPostConnections.extensions(level, pos, level.getBlockState(pos)).size() == 1,
                    "Galvanized sheets bridge to galvanized posts");
            var held = new ItemStack(painted);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            var endHit = faceHit(pos.west(), Direction.WEST);
            helper.assertTrue(state.useItemOn(held, level, player, InteractionHand.MAIN_HAND, endHit).consumesAction()
                            && level.getBlockState(pos.west(2)).is(painted) && held.isEmpty(),
                    "A painted post snaps to the end of a galvanized sheet");
            level.removeBlock(pos.west(2), false);
            level.removeBlock(pos.west(), false);
        }
        helper.succeed();
    }

    private static void assertConnections(GameTestHelper helper, BlockPos pos, boolean above, boolean below) {
        var state = helper.getLevel().getBlockState(pos);
        helper.assertTrue(state.is(ModBlocks.INDUSTRIAL_STEEL_POST.get()) && state.getValue(CONNECTED_ABOVE) == above
                && state.getValue(CONNECTED_BELOW) == below, "Post has the expected exposed ends at " + pos);
    }

    private static BlockHitResult faceHit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, .5), face, pos, false);
    }

    private static void place(GameTestHelper helper, Player player, ItemStack stack, BlockHitResult hit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.assertTrue(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()
                && stack.isEmpty(), "Placement consumes exactly one item");
    }
}
