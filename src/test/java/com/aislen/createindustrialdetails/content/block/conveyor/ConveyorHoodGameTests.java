package com.aislen.createindustrialdetails.content.block.conveyor;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.registry.ModItems;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConveyorHoodGameTests {
    @GameTest(template = "empty")
    public static void conveyorHoodAndNativeCasings(GameTestHelper helper) {
        testNativeCasings(helper, HoodMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty")
    public static void galvanizedHoodAndNativeCasings(GameTestHelper helper) {
        testNativeCasings(helper, HoodMaterial.GALVANIZED_STEEL);
    }

    @GameTest(template = "empty")
    public static void weatheredGalvanizedHoodAndNativeCasings(GameTestHelper helper) {
        testNativeCasings(helper, HoodMaterial.WEATHERED_GALVANIZED_STEEL);
    }

    @GameTest(template = "empty")
    public static void perforatedHoodAndNativeCasings(GameTestHelper helper) {
        testNativeCasings(helper, HoodMaterial.PERFORATED_INDUSTRIAL_STEEL);
    }

    private static void testNativeCasings(GameTestHelper helper, HoodMaterial material) {
        var level = helper.getLevel();
        var player = new HoodPlayer(helper, GameType.SURVIVAL);
        BlockPos middle = helper.absolutePos(new BlockPos(2, 3, 2));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var start = middle.relative(facing.getOpposite());
            var end = middle.relative(facing);
            setup(helper, start, facing, BeltPart.MIDDLE);
            var andesite = AllBlocks.ANDESITE_CASING.asStack();
            var brass = AllBlocks.BRASS_CASING.asStack();
            helper.assertTrue(player.click(andesite, side(start, facing)).consumesAction(), "Native andesite casing installs first");
            helper.assertTrue(player.click(brass, side(end, facing)).consumesAction(), "Native brass casing installs first");
            var hoods = new ItemStack(material.item(), 3);
            for (BlockPos pos : new BlockPos[]{start, middle, end}) {
                helper.assertTrue(player.click(hoods, side(pos, facing)).consumesAction()
                        && BeltHoods.height(level, pos) == 1, "A horizontal belt segment accepts a hood");
            }
            helper.assertTrue(hoods.isEmpty(), "Survival installs exactly one item per segment");
            helper.assertTrue(belt(helper, start).casing == BeltBlockEntity.CasingType.ANDESITE
                    && belt(helper, end).casing == BeltBlockEntity.CasingType.BRASS, "The hood preserves both native casing types");
            helper.assertTrue(player.click(AllBlocks.BRASS_CASING.asStack(), side(middle, facing)).consumesAction()
                    && BeltHoods.height(level, middle) == 1
                    && belt(helper, middle).casing == BeltBlockEntity.CasingType.BRASS, "Native casing can be applied after a hood");
            helper.assertTrue(player.click(AllItems.WRENCH.asStack(), side(middle, facing)).consumesAction()
                    && BeltHoods.height(level, middle) == 1
                    && belt(helper, middle).casing == BeltBlockEntity.CasingType.NONE, "Wrenching an exposed belt side removes casing only");
            level.destroyBlock(middle, true);
            helper.assertTrue(!AllBlocks.BELT.has(level.getBlockState(start)) && !AllBlocks.BELT.has(level.getBlockState(end)),
                    "Native teardown still removes the remaining run");
            level.removeBlock(start, false);
            level.removeBlock(end, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void conveyorHoodExtensionLifecycle(GameTestHelper helper) {
        testExtensionLifecycle(helper, HoodMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty")
    public static void galvanizedHoodExtensionLifecycle(GameTestHelper helper) {
        testExtensionLifecycle(helper, HoodMaterial.GALVANIZED_STEEL);
    }

    @GameTest(template = "empty")
    public static void weatheredGalvanizedHoodExtensionLifecycle(GameTestHelper helper) {
        testExtensionLifecycle(helper, HoodMaterial.WEATHERED_GALVANIZED_STEEL);
    }

    @GameTest(template = "empty")
    public static void perforatedHoodExtensionLifecycle(GameTestHelper helper) {
        testExtensionLifecycle(helper, HoodMaterial.PERFORATED_INDUSTRIAL_STEEL);
    }

    private static void testExtensionLifecycle(GameTestHelper helper, HoodMaterial material) {
        var level = helper.getLevel();
        var player = new HoodPlayer(helper, GameType.SURVIVAL);
        var middle = helper.absolutePos(new BlockPos(2, 3, 2));
        setup(helper, middle.west(), Direction.EAST, BeltPart.PULLEY);
        var hoods = new ItemStack(material.item(), 3);
        var middleHit = side(middle, Direction.EAST);
        helper.assertTrue(player.click(AllBlocks.BRASS_CASING.asStack(), middleHit).consumesAction(), "A pulley may use native brass casing");
        helper.assertTrue(player.click(hoods, middleHit).consumesAction(), "Install the standard hood");
        var other = material == HoodMaterial.GALVANIZED_STEEL ? HoodMaterial.INDUSTRIAL_STEEL : HoodMaterial.GALVANIZED_STEEL;
        var otherHood = new ItemStack(other.item());
        helper.assertTrue(player.click(otherHood, middleHit) == InteractionResult.FAIL && otherHood.getCount() == 1,
                "A segment can be extended only with its original hood material");
        level.setBlockAndUpdate(middle.above(), Blocks.STONE.defaultBlockState());
        helper.assertTrue(player.click(hoods, middleHit) == InteractionResult.FAIL && hoods.getCount() == 2,
                "An obstruction rejects the extension without consuming an item");
        level.removeBlock(middle.above(), false);
        helper.assertTrue(player.click(hoods, middleHit).consumesAction() && hoods.getCount() == 1, "Extend the hood by one item");
        helper.assertTrue(player.click(hoods, middleHit) == InteractionResult.FAIL && hoods.getCount() == 1,
                "A third hood is rejected");
        var upper = middle.above();
        var extension = level.getBlockState(upper);
        helper.assertTrue(extension.is(ModBlocks.CONVEYOR_HOOD_EXTENSION.get())
                && extension.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X
                && extension.getValue(HoodExtensionBlock.MATERIAL) == material, "The upper block stores the matching axis and finish");
        var shape = extension.getCollisionShape(level, upper, CollisionContext.empty());
        helper.assertTrue(shape.bounds().maxY == 1 && shape.toAabbs().stream().noneMatch(box -> box.contains(.5, .5, .5)),
                "The upper block has a roof and walls around a hollow interior");
        var nativeBelt = belt(helper, middle);
        var loaded = BlockEntity.loadStatic(middle, level.getBlockState(middle),
                nativeBelt.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(loaded instanceof BeltHoodAccess hood && hood.cidHoodHeight() == 2
                && hood.cidHoodMaterial() == material
                && ((BeltBlockEntity) loaded).casing == BeltBlockEntity.CasingType.BRASS,
                "Native NBT persists the independent hood and casing");
        helper.assertTrue(!BlockMovementChecks.isMovementAllowed(level.getBlockState(middle), level, middle)
                        && !BlockMovementChecks.isMovementAllowed(extension, level, upper), "Contraptions reject either half");
        player.setShiftKeyDown(true);
        int before = player.getInventory().countItem(material.item()) - hoods.getCount();
        helper.assertTrue(player.click(AllItems.WRENCH.asStack(), top(upper)).consumesAction()
                && level.isEmptyBlock(upper) && BeltHoods.height(level, middle) == 1, "Wrenching the upper roof removes one level");
        helper.assertTrue(player.click(AllItems.WRENCH.asStack(), top(middle)).consumesAction()
                && BeltHoods.height(level, middle) == 0 && belt(helper, middle).casing == BeltBlockEntity.CasingType.BRASS,
                "Wrenching the lower roof removes only the standard hood");
        helper.assertTrue(player.getInventory().countItem(material.item()) == before + 2,
                "Survival recovers both levels exactly once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void conveyorHoodBeltTeardownReturnsBothLevels(GameTestHelper helper) {
        var level = helper.getLevel();
        var creative = new HoodPlayer(helper, GameType.CREATIVE);
        var middle = helper.absolutePos(new BlockPos(2, 3, 2));
        var start = middle.north();
        setup(helper, start, Direction.SOUTH, BeltPart.MIDDLE);
        var stack = new ItemStack(ModItems.INDUSTRIAL_STEEL_CONVEYOR_HOOD.get());
        helper.assertTrue(creative.click(stack, side(middle, Direction.SOUTH)).consumesAction()
                && creative.click(stack, side(middle, Direction.SOUTH)).consumesAction()
                && stack.getCount() == 1, "Creative extension keeps its item");
        helper.assertTrue(creative.click(stack, side(start, Direction.SOUTH)).consumesAction(), "Install a hood on the neighboring segment");
        level.destroyBlock(start, true);
        var bounds = new AABB(start).inflate(2);
        int count = level.getEntitiesOfClass(ItemEntity.class, bounds).stream().map(ItemEntity::getItem)
                .filter(item -> item.is(ModItems.INDUSTRIAL_STEEL_CONVEYOR_HOOD.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(count == 3 && level.isEmptyBlock(middle.above()), "Belt teardown drops all three items and removes the extension");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void conveyorHoodKeepsBeltTransporting(GameTestHelper helper) {
        var level = helper.getLevel();
        var start = helper.absolutePos(new BlockPos(1, 3, 2));
        setup(helper, start, Direction.EAST, BeltPart.MIDDLE);
        level.setBlockAndUpdate(start.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        var player = new HoodPlayer(helper, GameType.CREATIVE);
        var hoods = new ItemStack(ModItems.INDUSTRIAL_STEEL_CONVEYOR_HOOD.get());
        var transported = new TransportedItemStack(new ItemStack(Items.IRON_INGOT));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(belt(helper, start).getSpeed() != 0, "The Create motor drives the belt"))
                .thenExecute(() -> {
                    helper.assertTrue(player.click(hoods, side(start.east(), Direction.EAST)).consumesAction(), "Install a hood on the powered run");
                    transported.beltPosition = transported.prevBeltPosition = 1.5f;
                    belt(helper, start).getInventory().addItem(transported);
                }).thenIdle(4).thenExecute(() -> helper.assertTrue(transported.beltPosition != 1.5f
                        && transported.stack.is(Items.IRON_INGOT) && belt(helper, start).getSpeed() != 0,
                        "The original Create inventory still transports the unchanged item"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void conveyorHoodRejectsObstructingAttachments(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new HoodPlayer(helper, GameType.SURVIVAL);
        var middle = helper.absolutePos(new BlockPos(2, 3, 2));
        setup(helper, middle.west(), Direction.EAST, BeltPart.MIDDLE);
        var hoods = new ItemStack(ModItems.INDUSTRIAL_STEEL_CONVEYOR_HOOD.get(), 3);
        var upper = middle.above();
        level.setBlockAndUpdate(upper, AllBlocks.BRASS_TUNNEL.getDefaultState());
        helper.assertTrue(player.click(hoods, side(middle, Direction.EAST)) == InteractionResult.FAIL && hoods.getCount() == 3,
                "A native tunnel occupying the belt clearance blocks installation");
        level.removeBlock(upper, false);
        helper.assertTrue(player.click(hoods, side(middle, Direction.EAST)).consumesAction(), "An unobstructed segment accepts its hood");
        helper.assertTrue(CatnipServices.HOOKS.playerPlaceSingleBlock(player, level, upper, AllBlocks.BRASS_TUNNEL.getDefaultState())
                && level.isEmptyBlock(upper), "A native tunnel cannot be placed over a hood");
        helper.assertTrue(player.click(hoods, side(middle, Direction.EAST)).consumesAction(), "Extend the hood before breaking its upper block");
        level.destroyBlock(upper, true);
        helper.assertTrue(BeltHoods.height(level, middle) == 1 && level.isEmptyBlock(upper),
                "Breaking the extension leaves a standard hood");
        level.setBlockAndUpdate(middle, level.getBlockState(middle).setValue(BeltBlock.SLOPE, BeltSlope.VERTICAL));
        helper.assertTrue(BeltHoods.height(level, middle) == 0
                && player.click(hoods, side(middle, Direction.EAST)) == InteractionResult.FAIL && hoods.getCount() == 1,
                "A vertical belt stays uncovered and declines the item");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void diagonalHoodFitsBothAxesAndSlopes(GameTestHelper helper) {
        testDiagonalHood(helper, HoodMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty")
    public static void galvanizedDiagonalHoodFitsBothAxesAndSlopes(GameTestHelper helper) {
        testDiagonalHood(helper, HoodMaterial.GALVANIZED_STEEL);
    }

    @GameTest(template = "empty")
    public static void weatheredGalvanizedDiagonalHoodFitsBothAxesAndSlopes(GameTestHelper helper) {
        testDiagonalHood(helper, HoodMaterial.WEATHERED_GALVANIZED_STEEL);
    }

    @GameTest(template = "empty")
    public static void perforatedDiagonalHood(GameTestHelper helper) {
        testDiagonalHood(helper, HoodMaterial.PERFORATED_INDUSTRIAL_STEEL);
    }

    private static void testDiagonalHood(GameTestHelper helper, HoodMaterial material) {
        var level = helper.getLevel();
        var player = new HoodPlayer(helper, GameType.SURVIVAL);
        var first = helper.absolutePos(new BlockPos(2, 4, 2));
        for (var axis : new Direction[]{Direction.SOUTH, Direction.EAST}) {
            for (var slope : new BeltSlope[]{BeltSlope.UPWARD, BeltSlope.DOWNWARD}) {
                int rise = slope == BeltSlope.UPWARD ? 1 : -1;
                var start = first.relative(axis.getOpposite()).above(-rise);
                var second = first.relative(axis).above(rise);
                var end = second.relative(axis).above(rise);
                var state = AllBlocks.BELT.getDefaultState().setValue(BeltBlock.HORIZONTAL_FACING, axis)
                        .setValue(BeltBlock.SLOPE, slope);
                level.setBlockAndUpdate(start, state.setValue(BeltBlock.PART, BeltPart.START));
                level.setBlockAndUpdate(first, state.setValue(BeltBlock.PART, BeltPart.MIDDLE));
                level.setBlockAndUpdate(second, state.setValue(BeltBlock.PART, BeltPart.MIDDLE));
                level.setBlockAndUpdate(end, state.setValue(BeltBlock.PART, BeltPart.END));
                BeltBlock.initBelt(level, start);

                var items = new ItemStack(material.item(), 5);
                helper.assertTrue(player.click(items, side(start, axis)) == InteractionResult.FAIL
                        && player.click(items, side(end, axis)) == InteractionResult.FAIL && items.getCount() == 5,
                        "Both diagonal endpoints reject the item");
                helper.assertTrue(player.click(AllBlocks.ANDESITE_CASING.asStack(), side(first, axis)).consumesAction(),
                        "Native andesite casing can be applied before the hood");
                helper.assertTrue(player.click(items, side(first, axis)).consumesAction()
                        && player.click(items, side(second, axis)).consumesAction(), "Consecutive standard diagonal hoods coexist");
                helper.assertTrue(player.click(AllBlocks.BRASS_CASING.asStack(), side(second, axis)).consumesAction()
                        && belt(helper, second).casing == BeltBlockEntity.CasingType.BRASS
                        && belt(helper, first).casing == BeltBlockEntity.CasingType.ANDESITE,
                        "Native brass casing can be applied to a hooded diagonal segment");

                Direction downhill = DiagonalHoodSpaces.downhill(state);
                var blocked = first.relative(downhill).above(2);
                level.setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
                helper.assertTrue(player.click(items, side(first, axis)) == InteractionResult.FAIL && items.getCount() == 3,
                        "A cell reached only by the tall hood blocks extension");
                level.removeBlock(blocked, false);
                helper.assertTrue(player.click(items, side(first, axis)).consumesAction()
                        && BeltHoods.height(level, second) == 1, "Standard and extended hoods can adjoin");
                helper.assertTrue(player.click(items, side(second, axis)).consumesAction()
                        && player.click(items, side(first, axis)) == InteractionResult.FAIL && items.getCount() == 1,
                        "Two consecutive extended hoods coexist and a third layer is refused");
                var fixture = belt(helper, first);
                var loaded = BlockEntity.loadStatic(first, fixture.getBlockState(),
                        fixture.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
                helper.assertTrue(loaded instanceof BeltHoodAccess saved && saved.cidHoodHeight() == 2
                        && saved.cidHoodMaterial() == material
                        && ((BeltBlockEntity) loaded).casing == BeltBlockEntity.CasingType.ANDESITE, "Diagonal hood and casing serialize independently");

                var marker = first.relative(downhill).above();
                var markerState = level.getBlockState(marker);
                helper.assertTrue(markerState.is(ModBlocks.DIAGONAL_HOOD_SPACE.get()), "The raised roof has an occupied block cell");
                helper.assertTrue(markerState.getShape(level, marker).isEmpty()
                        && markerState.getCollisionShape(level, marker).isEmpty()
                        && level.getBlockState(first).getShape(level, first)
                        == com.simibubi.create.content.kinetics.belt.BeltShapes.getShape(level.getBlockState(first)),
                        "The diagonal hood adds neither collision nor a selection outline");
                player.setShiftKeyDown(true);
                int before = player.getInventory().countItem(material.item()) - 1;
                helper.assertTrue(player.click(AllItems.WRENCH.asStack(), top(first)).consumesAction()
                        && BeltHoods.height(level, first) == 1 && BeltHoods.height(level, second) == 2
                        && player.getInventory().countItem(material.item()) == before + 1,
                        "Shift-wrenching the belt top recovers one item and preserves the adjacent attachment");
                player.setShiftKeyDown(false);
                var drops = new AABB(first).inflate(4);
                int droppedBefore = droppedHoods(helper, drops, material);
                level.setBlockAndUpdate(first, level.getBlockState(first).setValue(BeltBlock.PART, BeltPart.START));
                helper.assertTrue(BeltHoods.height(level, first) == 0 && BeltHoods.height(level, second) == 2,
                        "Changing a middle to an endpoint removes only its own hood");

                level.destroyBlock(second, true);
                helper.assertTrue(droppedHoods(helper, drops, material) == droppedBefore + 3,
                        "Changing the segment type and destroying the neighbouring belt recover all installed hoods");
                for (var position : new BlockPos[]{start, first, second, end}) level.removeBlock(position, false);
                helper.assertTrue(BlockPos.betweenClosedStream(first.offset(-2, 0, -2), first.offset(2, 3, 2))
                        .noneMatch(pos -> level.getBlockState(pos).is(ModBlocks.DIAGONAL_HOOD_SPACE.get())),
                        "Belt teardown clears the remaining space reservations");
            }
        }
        helper.succeed();
    }

    private static int droppedHoods(GameTestHelper helper, AABB bounds, HoodMaterial material) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).stream().map(ItemEntity::getItem)
                .filter(item -> item.is(material.item())).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void diagonalHoodKeepsNativeItemTransport(GameTestHelper helper) {
        var level = helper.getLevel();
        var start = helper.absolutePos(new BlockPos(1, 2, 2));
        var middle = start.east().above();
        var end = middle.east().above();
        var state = AllBlocks.BELT.getDefaultState().setValue(BeltBlock.HORIZONTAL_FACING, Direction.EAST)
                .setValue(BeltBlock.SLOPE, BeltSlope.UPWARD);
        level.setBlockAndUpdate(start, state.setValue(BeltBlock.PART, BeltPart.START));
        level.setBlockAndUpdate(middle, state.setValue(BeltBlock.PART, BeltPart.MIDDLE));
        level.setBlockAndUpdate(end, state.setValue(BeltBlock.PART, BeltPart.END));
        BeltBlock.initBelt(level, start);
        level.setBlockAndUpdate(start.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        var player = new HoodPlayer(helper, GameType.CREATIVE);
        var items = new ItemStack(ModItems.INDUSTRIAL_STEEL_CONVEYOR_HOOD.get());
        var transported = new TransportedItemStack(new ItemStack(Items.IRON_INGOT));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(belt(helper, start).getSpeed() != 0, "The diagonal belt is powered"))
                .thenExecute(() -> {
                    helper.assertTrue(player.click(items, side(middle, Direction.EAST)).consumesAction(), "Install a standard diagonal hood");
                    transported.beltPosition = transported.prevBeltPosition = 1.5f;
                    belt(helper, start).getInventory().addItem(transported);
                }).thenIdle(4).thenExecute(() -> helper.assertTrue(transported.beltPosition != 1.5f
                        && transported.stack.is(Items.IRON_INGOT), "Native transport advances the unchanged item"))
                .thenSucceed();
    }

    private static void setup(GameTestHelper helper, BlockPos start, Direction facing, BeltPart center) {
        var level = helper.getLevel();
        var belt = AllBlocks.BELT.getDefaultState().setValue(BeltBlock.HORIZONTAL_FACING, facing)
                .setValue(BeltBlock.SLOPE, BeltSlope.HORIZONTAL);
        level.setBlockAndUpdate(start, belt.setValue(BeltBlock.PART, BeltPart.START));
        level.setBlockAndUpdate(start.relative(facing), belt.setValue(BeltBlock.PART, center));
        level.setBlockAndUpdate(start.relative(facing, 2), belt.setValue(BeltBlock.PART, BeltPart.END));
        BeltBlock.initBelt(level, start);
    }

    private static BeltBlockEntity belt(GameTestHelper helper, BlockPos pos) {
        return (BeltBlockEntity) helper.getLevel().getBlockEntity(pos);
    }

    private static BlockHitResult side(BlockPos pos, Direction facing) {
        var side = facing.getClockWise();
        return new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.5, .32, .5).relative(side, .5), side, pos, false);
    }

    private static BlockHitResult top(BlockPos pos) {
        return new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.5, 1, .5), Direction.UP, pos, false);
    }

    private static final class HoodPlayer extends FakePlayer {
        HoodPlayer(GameTestHelper helper, GameType type) {
            super(helper.getLevel(), new GameProfile(UUID.randomUUID(), "hood-test"));
            gameMode.changeGameModeForPlayer(type);
        }

        InteractionResult click(ItemStack stack, BlockHitResult hit) {
            getInventory().selected = 0;
            setItemInHand(InteractionHand.MAIN_HAND, stack);
            var point = hit.getLocation().relative(hit.getDirection(), 1);
            setPos(point.x, point.y - getEyeHeight(), point.z);
            return gameMode.useItemOn(this, level(), stack, InteractionHand.MAIN_HAND, hit);
        }
    }
}
