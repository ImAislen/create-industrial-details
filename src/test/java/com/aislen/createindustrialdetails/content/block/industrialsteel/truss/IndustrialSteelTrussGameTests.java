package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.truss.IndustrialSteelTrussBlock.*;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussHousing.*;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IndustrialSteelTrussGameTests {
    @GameTest(template = "empty")
    public static void trussPlacementAndCreateWrench(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var truss = ModBlocks.INDUSTRIAL_STEEL_TRUSS_BLOCK.get();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var stack = new ItemStack(truss);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var support = pos.below();
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        helper.assertTrue(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(support, Direction.UP))).consumesAction(),
                "The normal BlockItem places the truss");
        var initial = level.getBlockState(pos);
        helper.assertTrue(initial.is(truss) && stack.isEmpty() && manualBraces(initial) == ALL_FACES,
                "Survival placement consumes one truss and enables all six braces");
        helper.assertTrue(initial.getShape(level, pos).bounds().equals(Shapes.block().bounds())
                        && initial.getCollisionShape(level, pos).bounds().equals(Shapes.block().bounds()) && !initial.canOcclude(),
                "The truss has a full selection and collision shape with non-occluding rendering");

        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        for (Direction face : Direction.values()) {
            helper.assertTrue(wrench(player, pos, face), "Create handles wrenching the " + face + " brace");
            helper.assertTrue(manualBraces(level.getBlockState(pos)) == (ALL_FACES ^ faceBit(face)),
                    "Only the selected brace is disabled");
            helper.assertTrue(wrench(player, pos, face) && level.getBlockState(pos) == initial,
                    "A second click restores the same brace");
        }
        helper.assertTrue(player.getInventory().countItem(truss.asItem()) == 0, "Brace toggling returns no items");
        player.setShiftKeyDown(true);
        helper.assertTrue(wrench(player, pos, Direction.UP) && level.isEmptyBlock(pos)
                        && player.getInventory().countItem(truss.asItem()) == 1,
                "Create's Shift-wrench removes the block and returns exactly one truss");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void trussConnectionsPreserveManualBraces(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var original = ModBlocks.INDUSTRIAL_STEEL_TRUSS_BLOCK.get().defaultBlockState();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        level.setBlockAndUpdate(pos, original);
        level.removeBlock(pos.below(), false);
        wrench(player, pos, Direction.NORTH);
        var configured = level.getBlockState(pos);
        for (List<Direction> neighbours : List.of(
                List.of(Direction.EAST, Direction.WEST),
                List.of(Direction.NORTH, Direction.EAST),
                List.of(Direction.NORTH, Direction.EAST, Direction.WEST),
                List.of(Direction.NORTH, Direction.EAST, Direction.UP, Direction.DOWN),
                List.of(Direction.values()))) {
            int expected = 0;
            for (Direction face : neighbours) {
                var neighbour = pos.relative(face);
                level.setBlockAndUpdate(neighbour, original);
                expected |= faceBit(face);
                helper.assertTrue((connectedFaces(level, neighbour) & faceBit(face.getOpposite())) != 0,
                        "Connectivity is reciprocal across " + face);
            }
            int connected = connectedFaces(level, pos);
            helper.assertTrue(connected == expected && level.getBlockState(pos) == configured,
                    "Connection layout changes rendering without changing the saved state");
            helper.assertTrue(visibleBraces(manualBraces(configured), connected, 0) == (ALL_FACES & ~expected & ~faceBit(Direction.NORTH)),
                    "Only manually enabled, exposed braces are visible");
            for (Direction face : neighbours) level.removeBlock(pos.relative(face), false);
            helper.assertTrue(connectedFaces(level, pos) == 0
                            && level.getBlockState(pos) == configured,
                    "Removing neighbours restores the prior visible brace configuration");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void trussStateCountTransformsAndPersistence(GameTestHelper helper) {
        var truss = ModBlocks.INDUSTRIAL_STEEL_TRUSS_BLOCK.get();
        var states = truss.getStateDefinition().getPossibleStates();
        helper.assertTrue(states.size() == 128 && truss.getStateDefinition().getProperties().size() == 7,
                "The registered truss has six braces and waterlogging for 128 states");
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        for (BlockState state : states) {
            var saved = NbtUtils.writeBlockState(state);
            var loaded = NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), saved);
            helper.assertTrue(loaded == state, "All 128 frame states survive vanilla NBT serialization");
            helper.assertTrue(!state.hasBlockEntity() && !state.isRandomlyTicking(), "The truss is stateless outside its brace properties");
            for (Rotation rotation : Rotation.values()) {
                int rotated = manualBraces(state.rotate(rotation));
                checkTransform(helper, state, rotated, rotation::rotate);
            }
            for (Mirror mirror : Mirror.values()) {
                int mirrored = manualBraces(state.mirror(mirror));
                checkTransform(helper, state, mirrored, mirror::mirror);
            }
        }
        level.setBlockAndUpdate(pos, truss.defaultBlockState());
        helper.assertTrue(level.getBlockEntity(pos) == null && !level.getBlockTicks().hasScheduledTick(pos, truss),
                "Placement creates no block entity or scheduled tick");
        helper.succeed();
    }

    private static void checkTransform(GameTestHelper helper, BlockState state, int transformed,
                                       java.util.function.UnaryOperator<Direction> directionTransform) {
        int before = manualBraces(state);
        for (Direction face : Direction.values()) {
            helper.assertTrue(((transformed & faceBit(directionTransform.apply(face))) != 0) == ((before & faceBit(face)) != 0),
                    "The brace on " + face + " follows the block transform");
        }
    }

    private static boolean wrench(Player player, BlockPos pos, Direction face) {
        return AllItems.WRENCH.get().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(pos, face))).consumesAction();
    }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        Vec3 point = Vec3.atCenterOf(pos).add(face.getStepX() * .5, face.getStepY() * .5, face.getStepZ() * .5);
        return new BlockHitResult(point, face, pos, false);
    }
}
