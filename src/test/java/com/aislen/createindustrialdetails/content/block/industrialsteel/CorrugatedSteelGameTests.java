package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.decoration.copycat.CopycatBlock;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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

import static com.aislen.createindustrialdetails.content.block.industrialsteel.CorrugatedIndustrialSteelBlock.CONTINUOUS;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.CorrugatedIndustrialSteelBlock.FACING;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CorrugatedSteelGameTests {
    @GameTest(template = "empty")
    public static void corrugatedSteelColumnsAndHorizontalRuns(GameTestHelper helper) {
        testRuns(helper, ModBlocks.CORRUGATED_INDUSTRIAL_STEEL.get(), ModBlocks.CORRUGATED_GALVANIZED_STEEL.get());
    }

    @GameTest(template = "empty")
    public static void corrugatedGalvanizedSteelColumnsAndHorizontalRuns(GameTestHelper helper) {
        testRuns(helper, ModBlocks.CORRUGATED_GALVANIZED_STEEL.get(), ModBlocks.CORRUGATED_INDUSTRIAL_STEEL.get());
    }

    @GameTest(template = "empty")
    public static void weatheredCorrugatedGalvanizedSteelColumnsAndHorizontalRuns(GameTestHelper helper) {
        testRuns(helper, ModBlocks.WEATHERED_CORRUGATED_GALVANIZED_STEEL.get(), ModBlocks.CORRUGATED_GALVANIZED_STEEL.get());
    }

    private static void testRuns(GameTestHelper helper, CorrugatedIndustrialSteelBlock block,
                                 CorrugatedIndustrialSteelBlock otherMaterial) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var center = helper.absolutePos(new BlockPos(2, 3, 2));
        helper.assertTrue(block.getStateDefinition().getPossibleStates().size() == 12,
                "Corrugated steel stores only six orientations and two reinforcement states");
        for (Direction facing : new Direction[]{Direction.UP, Direction.NORTH, Direction.EAST}) {
            var start = center.relative(facing.getOpposite());
            var rear = start.relative(facing.getOpposite());
            level.setBlockAndUpdate(rear, Blocks.STONE.defaultBlockState());
            place(helper, player, block, rear, facing);
            assertSteel(helper, block, start, facing, false);
            for (int offset = 1; offset <= 3; offset++) {
                place(helper, player, block, start.relative(facing, offset - 1), facing);
                assertSteel(helper, block, start.relative(facing, offset), facing, true);
            }
            // Extend at the reinforced end by placing against the rear face.
            level.removeBlock(rear, false);
            place(helper, player, block, start, facing.getOpposite());
            assertSteel(helper, block, start, facing, true);
            assertSteel(helper, block, rear, facing, false);
            var other = facing.getAxis() == Direction.Axis.Y ? Direction.EAST : Direction.UP;
            level.setBlockAndUpdate(rear, block.defaultBlockState().setValue(FACING, other));
            assertSteel(helper, block, start, facing, false);
            level.setBlockAndUpdate(rear, block.defaultBlockState().setValue(FACING, facing));
            assertSteel(helper, block, start, facing, true);
            level.removeBlock(rear, false);
            assertSteel(helper, block, start, facing, false);
            level.setBlockAndUpdate(rear, otherMaterial.defaultBlockState().setValue(FACING, facing));
            assertSteel(helper, block, start, facing, false);
            level.setBlockAndUpdate(rear, ModBlocks.BLOCK_OF_INDUSTRIAL_STEEL.get().defaultBlockState());
            assertSteel(helper, block, start, facing, false);
            level.setBlockAndUpdate(start.relative(other), block.defaultBlockState().setValue(FACING, facing));
            assertSteel(helper, block, start, facing, false);
            level.removeBlock(start.relative(other), false);
            level.removeBlock(rear, false);
            for (int offset = 0; offset <= 3; offset++) level.removeBlock(start.relative(facing, offset), false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void corrugatedSteelRotationAndCopycats(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var block = ModBlocks.CORRUGATED_INDUSTRIAL_STEEL.get();
        var recipe = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(
                CreateIndustrialDetails.MOD_ID, "corrugated_industrial_steel")).orElseThrow().value();
        helper.assertTrue(recipe.getResultItem(level.registryAccess()).is(block.asItem())
                        && recipe.getResultItem(level.registryAccess()).getCount() == 1
                        && recipe.getIngredients().getFirst().test(ModBlocks.BLOCK_OF_INDUSTRIAL_STEEL.toStack()),
                "Stonecutting converts one ordinary Industrial Steel block");
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var wrench = AllItems.WRENCH.asStack();
        helper.assertTrue(wrench.getItem().useOn(context(player, wrench, pos, Direction.NORTH)).consumesAction(),
                "The Create wrench rotates the corrugations");
        helper.assertTrue(level.getBlockState(pos).getValue(FACING).getAxis() == Direction.Axis.X,
                "Wrenching a side turns the local vertical axis horizontal");
        var horizontal = state.setValue(FACING, Direction.EAST);
        helper.assertTrue(horizontal.rotate(Rotation.CLOCKWISE_90).getValue(FACING) == Direction.SOUTH
                        && horizontal.mirror(Mirror.FRONT_BACK).getValue(FACING) == Direction.WEST,
                "Structure transforms preserve the direction of the reinforced end");
        var transform = new StructureTransform(BlockPos.ZERO, Direction.Axis.X, Rotation.CLOCKWISE_90, Mirror.NONE);
        helper.assertTrue(transform.apply(state).getValue(FACING).getAxis() == Direction.Axis.Z,
                "Create transforms can rotate the material around a horizontal axis");
        for (var saved : block.getStateDefinition().getPossibleStates()) {
            helper.assertTrue(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), NbtUtils.writeBlockState(saved)) == saved,
                    "Every orientation and connection state survives vanilla serialization");
        }

        for (CopycatBlock copycat : new CopycatBlock[]{AllBlocks.COPYCAT_PANEL.get(), AllBlocks.COPYCAT_STEP.get()}) {
            var copycatState = copycat.defaultBlockState();
            level.setBlockAndUpdate(pos, copycatState);
            var material = new ItemStack(block, 2);
            var use = context(player, material, pos, Direction.NORTH);
            helper.assertTrue(copycatState.useItemOn(material, level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(use.getClickLocation(), Direction.NORTH, pos, false)).consumesAction(), "Native material insertion succeeds");
            var entity = (CopycatBlockEntity) level.getBlockEntity(pos);
            helper.assertTrue(material.getCount() == 1 && entity.getMaterial().is(block)
                            && !entity.getMaterial().getValue(CONTINUOUS),
                    "Copycats store the reinforced model and consume one steel block");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            int before = player.getInventory().countItem(block.asItem());
            copycat.onWrenched(copycatState, context(player, wrench, pos, Direction.NORTH));
            helper.assertTrue(!entity.hasCustomMaterial() && player.getInventory().countItem(block.asItem()) == before + 1,
                    "The native wrench returns the applied material exactly once");
        }
        helper.succeed();
    }

    private static void place(GameTestHelper helper, Player player, CorrugatedIndustrialSteelBlock block,
                              BlockPos support, Direction direction) {
        var stack = new ItemStack(block);
        var placement = new BlockPlaceContext(context(player, stack, support, direction));
        helper.assertTrue(((BlockItem) stack.getItem()).place(placement).consumesAction(), "The native BlockItem places corrugated steel");
    }

    private static void assertSteel(GameTestHelper helper, CorrugatedIndustrialSteelBlock block,
                                    BlockPos pos, Direction facing, boolean continuous) {
        var level = helper.getLevel();
        BlockState state = level.getBlockState(pos);
        helper.assertTrue(state.is(block) && state.getValue(FACING) == facing
                        && state.getValue(CONTINUOUS) == continuous && !state.hasBlockEntity()
                        && state.getShape(level, pos).bounds().equals(Shapes.block().bounds())
                        && state.getCollisionShape(level, pos).bounds().equals(Shapes.block().bounds()),
                "Full-cube steel has the expected orientation and reinforcement state");
    }

    private static UseOnContext context(Player player, ItemStack stack, BlockPos pos, Direction direction) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(direction, .5), direction, pos, false);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
    }
}
