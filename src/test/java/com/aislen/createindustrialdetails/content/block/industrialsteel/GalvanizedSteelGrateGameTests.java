package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GalvanizedSteelGrateGameTests {
    @GameTest(template = "empty")
    public static void galvanizedGrateRotatesOnPlacementAndWaterlogs(GameTestHelper helper) {
        var level = helper.getLevel();
        var grate = ModBlocks.GALVANIZED_STEEL_GRATE.get();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var support = helper.absolutePos(new BlockPos(2, 2, 2));
        var pos = support.above();
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atCenterOf(support).relative(Direction.UP, .5), Direction.UP, support, false);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
            player.setYRot(direction.toYRot());
            var held = new ItemStack(grate);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            helper.assertTrue(held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                    "The grate places into a water source");
            var placed = level.getBlockState(pos);
            helper.assertTrue(placed.is(grate) && placed.getValue(IndustrialSteelGrateBlock.AXIS) == direction.getAxis()
                            && placed.getFluidState().isSourceOfType(Fluids.WATER)
                            && placed.getCollisionShape(level, pos).bounds().equals(Shapes.block().bounds())
                            && !placed.canOcclude(),
                    "The grate follows the player's axis, keeps source water, and uses full collision with open rendering");
            helper.assertTrue(grate.pickupBlock(player, level, pos, placed).is(Items.WATER_BUCKET)
                            && level.getFluidState(pos).isEmpty(),
                    "A bucket can drain the grate");
            helper.assertTrue(grate.placeLiquid(level, pos, level.getBlockState(pos), Fluids.WATER.getSource(false))
                            && level.getFluidTicks().hasScheduledTick(pos, Fluids.WATER),
                    "Refilling the grate schedules vanilla water updates");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void encasedFanPassesThroughGalvanizedGrate(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var gratePos = pos.east();
        var grate = ModBlocks.GALVANIZED_STEEL_GRATE.get().defaultBlockState();
        level.setBlockAndUpdate(pos.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos, AllBlocks.ENCASED_FAN.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(gratePos, grate);
        var fan = (EncasedFanBlockEntity) level.getBlockEntity(pos);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(fan.getSpeed() != 0, "The fan is powered"))
                .thenExecute(() -> {
                    var current = fan.getAirCurrent();
                    current.rebuild();
                    helper.assertTrue(current.maxDistance > 1, "Native airflow travels beyond the dry grate");
                    level.setBlockAndUpdate(gratePos, grate.setValue(IndustrialSteelGrateBlock.WATERLOGGED, true));
                    current.rebuild();
                    helper.assertTrue(current.maxDistance > 1 && FanProcessingType.getAt(level, gratePos) == AllFanProcessingTypes.SPLASHING,
                            "Air still passes through and Create recognizes the water as a washing catalyst");
                    level.setBlockAndUpdate(gratePos, Blocks.STONE.defaultBlockState());
                    current.rebuild();
                    helper.assertTrue(current.maxDistance == 0, "A solid substitute blocks the same airflow");
                }).thenSucceed();
    }
}
