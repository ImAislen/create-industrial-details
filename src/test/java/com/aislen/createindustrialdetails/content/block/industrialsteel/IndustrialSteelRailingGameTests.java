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
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelRailingBlock.*;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IndustrialSteelRailingGameTests {
    @GameTest(template = "empty")
    public static void steelRailingPlacesAtEveryOffsetAndKeepsItsVariant(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var railing = ModBlocks.INDUSTRIAL_STEEL_RAILING.get();
        var item = (IndustrialSteelRailingItem) railing.asItem();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        for (var facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(facing.getOpposite().toYRot());
            for (int pixel = 0; pixel < 16; pixel++) {
                var stack = new ItemStack(item);
                item.selectVariant(stack, IndustrialSteelRailingItem.TOE_PLATE);
                double point = (pixel + .5) / 16;
                var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(facing.getAxis() == Direction.Axis.X ? point : .5,
                        0, facing.getAxis() == Direction.Axis.Z ? point : .5), Direction.UP, pos.below(), false);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                helper.assertTrue(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()
                        && stack.isEmpty(), "Placement consumes one railing");
                var state = level.getBlockState(pos);
                helper.assertTrue(state.getValue(FACING) == facing && depth(state) == pixel && state.getValue(TOE_PLATE),
                        "The railing follows the selected plane and carries its toe plate");
                var outline = state.getShape(level, pos);
                var collision = state.getCollisionShape(level, pos);
                helper.assertTrue(outline.max(Direction.Axis.Y) == 1 && collision.max(Direction.Axis.Y) == 1.5
                                && collision.min(facing.getAxis()) <= pixel / 16.0
                                && collision.max(facing.getAxis()) >= (pixel + 1) / 16.0,
                        "Selection follows the visible railing and collision reaches fence height");
                helper.assertTrue(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), NbtUtils.writeBlockState(state)) == state,
                        "The finish, offset, and toe plate save as a blockstate");
                level.removeBlock(pos, false);
            }
        }
        level.setBlockAndUpdate(pos, railing.defaultBlockState().setValue(TOE_PLATE, true).setValue(WATERLOGGED, true));
        level.removeBlock(pos.below(), false);
        var state = level.getBlockState(pos);
        helper.assertTrue(state.is(railing) && state.getFluidState().isSourceOfType(Fluids.WATER), "Wet railings can float");
        helper.assertTrue(IndustrialSteelRailingItem.hasToePlate(state.getCloneItemStack(
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false), level, pos, player)), "Pick Block keeps the variant");
        helper.assertTrue(railing.getStateDefinition().getPossibleStates().size() == 256
                        && ModBlocks.steelRailings().size() == 18 && !state.hasBlockEntity() && !state.isRandomlyTicking(),
                "Eighteen materials share 256 states each and static placement behaviour");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelRailingsShareSupportsAndTurnAtJunctions(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 3, 2));
        var center = ModBlocks.INDUSTRIAL_STEEL_RAILING.get().defaultBlockState()
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.CENTER).setValue(TOE_PLATE, true);
        var west = ModBlocks.GALVANIZED_STEEL_RAILING.get().defaultBlockState()
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.CENTER).setValue(TOE_PLATE, true);
        var east = ModBlocks.PAINTED_STEEL_RAILINGS.get(DyeColor.RED).get().defaultBlockState()
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.CENTER);
        var branch = ModBlocks.PAINTED_STEEL_RAILINGS.get(DyeColor.GREEN).get().defaultBlockState()
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.CENTER).setValue(FACING, Direction.EAST);
        level.setBlockAndUpdate(origin, center);
        helper.assertTrue(SteelRailingGeometry.layout(level, origin, center).supports() == 0x8001,
                "A standalone railing keeps both supports");
        level.setBlockAndUpdate(origin.west(), west);
        var joined = SteelRailingGeometry.layout(level, origin, center);
        helper.assertTrue(joined.first() == SteelRailingGeometry.End.STRAIGHT && joined.supports() == 0x8000
                        && SteelRailingGeometry.layout(level, origin.west(), west).supports() == 0x8001,
                "The negative-coordinate block owns the shared support, regardless of material");
        level.setBlockAndUpdate(origin.south(), branch);
        var corner = SteelRailingGeometry.layout(level, origin, center);
        helper.assertTrue(corner.supports() == 1 << 8 && corner.runs().stream().noneMatch(run ->
                        run.axis() == Direction.Axis.X && run.end() > 9),
                "An incoming perpendicular rail meets one support and turns the unused end into an elbow");
        level.setBlockAndUpdate(origin.east(), east);
        var tee = SteelRailingGeometry.layout(level, origin, center);
        helper.assertTrue(tee.last() == SteelRailingGeometry.End.STRAIGHT && tee.runs().size() == 3
                && !level.getBlockState(origin.east()).getValue(TOE_PLATE), "A third arm forms a T without copying the toe plate");
        level.setBlockAndUpdate(origin.north(), branch);
        var cross = SteelRailingGeometry.layout(level, origin, center);
        helper.assertTrue(cross.runs().size() == 4 && Integer.bitCount(cross.supports() & 0x7ffe) == 1,
                "Opposing perpendicular arms share one junction support");
        level.setBlockAndUpdate(origin.east(), east.cycle(IndustrialSteelSheetBlock.POSITION));
        helper.assertTrue(SteelRailingGeometry.layout(level, origin, center).last() == SteelRailingGeometry.End.OPEN,
                "Parallel railings at different depths stay separate");
        level.removeBlock(origin.west(), false);
        level.removeBlock(origin.north(), false);
        level.removeBlock(origin.south(), false);
        helper.assertTrue(SteelRailingGeometry.layout(level, origin, center).supports() == 0x8001,
                "Removing neighbours restores both end supports");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelRailingPlacementAssistKeepsPlaneAndChosenPlate(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var start = ModBlocks.INDUSTRIAL_STEEL_RAILING.get().defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.PIXEL_4);
        level.setBlockAndUpdate(pos, start);
        level.setBlockAndUpdate(pos.east(), ModBlocks.GALVANIZED_STEEL_RAILING.get().defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.PIXEL_4));
        var selected = ModBlocks.PAINTED_STEEL_RAILINGS.get(DyeColor.BLUE).get();
        var item = (IndustrialSteelRailingItem) selected.asItem();
        var stack = new ItemStack(item, 2);
        item.selectVariant(stack, IndustrialSteelRailingItem.TOE_PLATE);
        player.setItemInHand(InteractionHand.OFF_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.EAST, .5), Direction.EAST, pos, false);
        var offset = assistedPlacement(player, level, start, pos, hit, stack);
        var ghost = preview(player, level, start, pos, hit, stack).state();
        helper.assertTrue(offset.isSuccessful() && offset.getBlockPos().equals(pos.east(2))
                        && ghost.is(selected) && depth(ghost) == depth(start) && ghost.getValue(TOE_PLATE),
                "Create previews the held finish and variant at the end of the aligned run");
        helper.assertTrue(start.useItemOn(stack, level, player, InteractionHand.OFF_HAND, hit).consumesAction()
                        && level.getBlockState(pos.east(2)) == ghost && stack.getCount() == 1,
                "The server places exactly the previewed railing and consumes one item");
        player.setShiftKeyDown(true);
        helper.assertTrue(!assistedPlacement(player, level, start, pos, hit, stack).isSuccessful(),
                "Sneaking bypasses the helper for manual corner placement");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelRailingsShareFourCatwalkEdgesAtTheSheetHeight(GameTestHelper helper) {
        var level = helper.getLevel();
        var floor = helper.absolutePos(new BlockPos(2, 3, 2));
        var target = floor.above();
        var sheet = ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get().defaultBlockState()
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.PIXEL_4);
        level.setBlockAndUpdate(floor, sheet);
        level.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var item = (IndustrialSteelRailingItem) ModBlocks.GALVANIZED_STEEL_RAILING.get().asItem();
        var stack = new ItemStack(item, 5);
        item.selectVariant(stack, IndustrialSteelRailingItem.TOE_PLATE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        for (var edge : Direction.Plane.HORIZONTAL) {
            var hit = new BlockHitResult(Vec3.atLowerCornerOf(floor).add(.5, 5 / 16.0, .5).relative(edge, .49),
                    Direction.UP, floor, false);
            var offset = assistedPlacement(player, level, sheet, floor, hit, stack);
            var preview = preview(player, level, sheet, floor, hit, stack);
            helper.assertTrue(offset.isSuccessful() && offset.getBlockPos().equals(target)
                            && offset.getGhostState() == null && preview.lowered() == 11
                            && preview.outline().minY == floor.getY() + 5 / 16.0,
                    "Create targets the edge at the same surface height with a simple preview");
            helper.assertTrue(sheet.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                    "Each catwalk edge accepts one railing");
        }
        var state = level.getBlockState(target);
        var bundle = (SteelRailingBundleBlockEntity) level.getBlockEntity(target);
        helper.assertTrue(stack.getCount() == 1 && bundle.layers().size() == 4
                        && state.getFluidState().isSourceOfType(Fluids.WATER) && level.getBlockState(floor) == sheet,
                "All four pieces occupy one waterlogged cell directly above the existing sheet");
        var outline = state.getShape(level, target);
        var collision = state.getCollisionShape(level, target);
        helper.assertTrue(outline.min(Direction.Axis.Y) == -11 / 16.0 && outline.max(Direction.Axis.Y) == 5 / 16.0
                        && collision.max(Direction.Axis.Y) == 13 / 16.0,
                "The visible posts meet the floor and the barrier reaches 24 pixels above it");
        var belowHost = new AABB(floor.getX() + .45, floor.getY() + .6, floor.getZ() + .01,
                floor.getX() + .55, floor.getY() + .8, floor.getZ() + .04);
        helper.assertTrue(level.getBlockCollisions(null, belowHost).iterator().hasNext(),
                "Entity collision reaches the side of the catwalk below the host block");
        var saved = bundle.saveWithoutMetadata(level.registryAccess());
        var loaded = new SteelRailingBundleBlockEntity(target, state);
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(bundle.layers().equals(loaded.layers()), "The saved bundle retains finishes, toe plates, planes, and height");
        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        player.setShiftKeyDown(true);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(target).add(.5, 4.5 / 16, 0), Direction.NORTH, target, false);
        helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()
                        && bundle.layers().size() == 3 && player.getInventory().contains(stack),
                "Wrenching a selected edge returns only that railing, with the toe plate intact");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelRailingsAcceptFourDistinctManualPlacements(GameTestHelper helper) {
        var level = helper.getLevel();
        var floor = helper.absolutePos(new BlockPos(2, 3, 2));
        var pos = floor.above();
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(Direction.NORTH.toYRot());
        var railing = ModBlocks.INDUSTRIAL_STEEL_RAILING.get();
        var stack = new ItemStack(railing, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        for (int offset = 0; offset < 5; offset++) {
            var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.5, 0, (offset + .5) / 16), Direction.UP, floor, false);
            boolean placed = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
            helper.assertTrue(placed == (offset < 4), "Four distinct planes are accepted and the fifth is rejected");
        }
        helper.assertTrue(stack.getCount() == 1 && SteelRailingGeometry.layers(level, pos).size() == 4, "Only successful placements consume railings");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelRailingsBridgeToMetalPostsAcrossChunkEdges(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 3, 2));
        var railPos = new BlockPos(origin.getX() | 15, origin.getY() + 32, origin.getZ());
        var postPos = railPos.east();
        level.getChunk(railPos);
        level.getChunk(postPos);
        var railing = ModBlocks.PAINTED_STEEL_RAILINGS.get(DyeColor.YELLOW).get();
        var state = railing.defaultBlockState().setValue(IndustrialSteelSheetBlock.POSITION,
                IndustrialSteelSheetBlock.Position.CENTER).setValue(TOE_PLATE, true);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (var post : new IndustrialSteelPostBlock[]{ModBlocks.INDUSTRIAL_STEEL_POST.get(), ModBlocks.GALVANIZED_STEEL_POST.get(),
                ModBlocks.WEATHERED_GALVANIZED_STEEL_POST.get(), ModBlocks.PAINTED_STEEL_POSTS.get(DyeColor.GREEN).get()}) {
            level.setBlockAndUpdate(railPos, state);
            level.setBlockAndUpdate(postPos, post.defaultBlockState());
            var postState = level.getBlockState(postPos);
            var layout = SteelRailingGeometry.layout(level, railPos, state);
            var bridges = SteelRailingGeometry.atPost(level, postPos, postState);
            helper.assertTrue(layout.last() == SteelRailingGeometry.End.POST && layout.supports() == 1
                            && bridges.size() == 1 && bridges.getFirst().run().end() == 7 && bridges.getFirst().run().toe(),
                    "The separate metal post replaces the end support and hosts the rail and toe extension");
            var selection = postState.getShape(level, postPos);
            var collision = postState.getCollisionShape(level, postPos);
            helper.assertTrue(selection.min(Direction.Axis.X) == 0 && selection.max(Direction.Axis.Y) == 1
                            && collision.max(Direction.Axis.Y) == 1.5 && collision.min(Direction.Axis.X) == 0,
                    "The adjoining cell supplies solid fence-height collision and a visual outline");
            var obstacle = new AABB(postPos.getX() + .25, postPos.getY() + 1.25, postPos.getZ() + .51,
                    postPos.getX() + .3, postPos.getY() + 1.4, postPos.getZ() + .55);
            helper.assertTrue(level.getBlockCollisions(null, obstacle).iterator().hasNext(),
                    "The barrier reaches above the post cell through vanilla entity collision");
            level.setBlockAndUpdate(postPos, postState.setValue(IndustrialSteelPostBlock.POSITION, WoodenPostPosition.NORTH));
            helper.assertTrue(SteelRailingGeometry.layout(level, railPos, state).last() == SteelRailingGeometry.End.OPEN
                            && level.getBlockState(postPos).getCollisionShape(level, postPos).max(Direction.Axis.Y) == 1,
                    "A post snap change removes the extension");
            level.setBlockAndUpdate(postPos, postState);
            level.removeBlock(railPos, false);
            helper.assertTrue(postState.getCollisionShape(level, postPos).max(Direction.Axis.Y) == 1,
                    "Removing a railing clears the cached post collision");
            level.setBlockAndUpdate(railPos, state);
            var hit = new BlockHitResult(Vec3.atLowerCornerOf(postPos).add(.25, 15.5 / 16, .5), Direction.NORTH, postPos, false);
            var wrench = AllItems.WRENCH.asStack();
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            player.setShiftKeyDown(true);
            var drop = new ItemStack(railing);
            ((IndustrialSteelRailingItem) drop.getItem()).selectVariant(drop, IndustrialSteelRailingItem.TOE_PLATE);
            int before = player.getInventory().countItem(railing.asItem());
            helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()
                            && level.isEmptyBlock(railPos) && level.getBlockState(postPos).is(post)
                            && player.getInventory().countItem(railing.asItem()) == before + 1
                            && player.getInventory().contains(drop),
                    "Wrenching the extension returns one railing of the correct finish and variant");
        }
        helper.succeed();
    }
}
