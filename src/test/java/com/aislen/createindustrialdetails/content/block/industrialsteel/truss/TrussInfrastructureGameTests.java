package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.trench.ServiceTrenchPipeFlanges;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.truss.IndustrialSteelTrussBlock.connectedFaces;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.truss.IndustrialSteelTrussBlock.visibleBraces;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussHousing.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrussInfrastructureGameTests {
    @GameTest(template = "empty")
    public static void trussWaterBucketsInsertionAndExtraction(GameTestHelper helper) {
        waterBucketsInsertionAndExtraction(helper, TrussMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty")
    public static void galvanizedTrussWaterBucketsInsertionAndExtraction(GameTestHelper helper) {
        waterBucketsInsertionAndExtraction(helper, TrussMaterial.GALVANIZED_STEEL);
    }

    private static void waterBucketsInsertionAndExtraction(GameTestHelper helper, TrussMaterial material) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var truss = (IndustrialSteelTrussBlock) material.frame();
        helper.assertTrue(truss.getStateDefinition().getPossibleStates().size() == 128, "The frame only stores braces and water");
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        helper.assertTrue(use(player, new ItemStack(truss), hit(pos.below(), Direction.UP)).consumesAction(),
                "A truss can be placed into existing water");
        var wet = level.getBlockState(pos);
        helper.assertTrue(wet.is(truss) && wet.getValue(WATERLOGGED) && wet.getFluidState().isSource(),
                "The placed truss reports source water");
        helper.assertTrue(truss.pickupBlock(player, level, pos, wet).is(Items.WATER_BUCKET)
                && !level.getBlockState(pos).getValue(WATERLOGGED), "The bucket drains the empty truss");
        helper.assertTrue(truss.placeLiquid(level, pos, level.getBlockState(pos), Fluids.WATER.getSource(false))
                && level.getFluidTicks().hasScheduledTick(pos, Fluids.WATER), "Refilling schedules a vanilla fluid tick");
        wrench(player, hit(pos, Direction.WEST), false);
        var configured = level.getBlockState(pos);
        int savedBraces = manualBraces(configured);
        for (Direction axisEnd : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.UP}) {
            for (var utility : new ItemStack[]{AllBlocks.SHAFT.asStack(), AllBlocks.FLUID_PIPE.asStack()}) {
                boolean shaft = AllBlocks.SHAFT.isIn(utility);
                helper.assertTrue(insert(player, utility, hit(pos, axisEnd)).consumesAction() && utility.isEmpty(),
                        "Insertion consumes one utility along " + axisEnd.getAxis());
                var installed = level.getBlockState(pos);
                helper.assertTrue(installed.is(shaft ? material.shaft() : material.pipe())
                                && installed.getValue(AXIS) == axisEnd.getAxis() && installed.getValue(WATERLOGGED),
                        "Insertion preserves the water and sets the clicked axis");
                helper.assertTrue(manualBraces(installed) == savedBraces && visibleBraces(savedBraces, 0, infrastructureFaces(installed))
                                == (savedBraces & ~(faceBit(axisEnd) | faceBit(axisEnd.getOpposite()))),
                        "Only the installed axis suppresses otherwise enabled braces");
                var entity = level.getBlockEntity(pos);
                helper.assertTrue(entity != null && BlockEntity.loadStatic(pos, installed,
                                entity.saveWithFullMetadata(level.registryAccess()), level.registryAccess()).getBlockState() == installed,
                        "The native block entity reloads with the saved occupied state");
                var conflicting = AllBlocks.SHAFT.asStack();
                helper.assertTrue(insert(player, conflicting, hit(pos, axisEnd)) == InteractionResult.PASS
                        && conflicting.getCount() == 1 && level.getBlockState(pos) == installed, "An occupied truss declines insertion");
                level.setBlockAndUpdate(pos.relative(axisEnd), truss.defaultBlockState());
                helper.assertTrue((connectedFaces(level, pos) & faceBit(axisEnd)) != 0
                        && (connectedFaces(level, pos.relative(axisEnd)) & faceBit(axisEnd.getOpposite())) != 0,
                        "Dry empty and wet occupied frames connect reciprocally");
                level.setBlockAndUpdate(pos.relative(axisEnd), (material == TrussMaterial.GALVANIZED_STEEL
                        ? TrussMaterial.INDUSTRIAL_STEEL : TrussMaterial.GALVANIZED_STEEL).frame().defaultBlockState());
                helper.assertTrue((connectedFaces(level, pos) & faceBit(axisEnd)) != 0
                        && (connectedFaces(level, pos.relative(axisEnd)) & faceBit(axisEnd.getOpposite())) != 0,
                        "The two finishes connect reciprocally");
                level.removeBlock(pos.relative(axisEnd), false);

                var returned = shaft ? AllBlocks.SHAFT.asItem() : AllBlocks.FLUID_PIPE.asItem();
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                int before = player.getInventory().countItem(returned);
                helper.assertTrue(wrench(player, hit(pos, axisEnd), true).consumesAction()
                                && level.getBlockState(pos) == configured && level.getBlockEntity(pos) == null
                                && player.getInventory().countItem(returned) == before + 1,
                        "Extraction returns one utility and restores the exact waterlogged frame state");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void trussEncasesNativePipesShaftsAndGlass(GameTestHelper helper) {
        encasesNativePipesShaftsAndGlass(helper, TrussMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty")
    public static void galvanizedTrussEncasesNativePipesShaftsAndGlass(GameTestHelper helper) {
        encasesNativePipesShaftsAndGlass(helper, TrussMaterial.GALVANIZED_STEEL);
    }

    private static void encasesNativePipesShaftsAndGlass(GameTestHelper helper, TrussMaterial material) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var truss = material.frame();
        helper.assertTrue(material.pipe().getStateDefinition().getPossibleStates().size() == 384
                && material.glassPipe().getStateDefinition().getPossibleStates().size() == 768
                && material.shaft().getStateDefinition().getPossibleStates().size() == 384,
                "Occupied hosts only add the native axis and the glass variant property");
        for (Direction.Axis axis : Direction.Axis.values()) {
            for (var source : new BlockState[]{AllBlocks.FLUID_PIPE.get().getAxisState(axis),
                    AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue(AXIS, axis).setValue(GlassFluidPipeBlock.ALT, true),
                    AllBlocks.SHAFT.getDefaultState().setValue(AXIS, axis)}) {
                level.setBlockAndUpdate(pos, source.setValue(WATERLOGGED, true));
                var stack = new ItemStack(truss);
                helper.assertTrue(use(player, stack, hit(pos, Direction.NORTH)).consumesAction() && stack.isEmpty(),
                        "Encasing existing infrastructure consumes exactly one truss");
                var encased = level.getBlockState(pos);
                boolean glass = AllBlocks.GLASS_FLUID_PIPE.has(source);
                boolean shaft = AllBlocks.SHAFT.has(source);
                helper.assertTrue(encased.is(shaft ? material.shaft() : glass ? material.glassPipe() : material.pipe())
                                && encased.getValue(AXIS) == axis && encased.getValue(WATERLOGGED) && manualBraces(encased) == ALL_FACES
                                && (!glass || encased.getValue(GlassFluidPipeBlock.ALT)),
                        "Existing infrastructure type, orientation, waterlogging and glass variant are preserved");
                var waterlogged = (TrussHousing) encased.getBlock();
                var entity = level.getBlockEntity(pos);
                helper.assertTrue(waterlogged.pickupBlock(player, level, pos, encased).is(Items.WATER_BUCKET)
                        && waterlogged.placeLiquid(level, pos, level.getBlockState(pos), Fluids.WATER.getSource(false))
                        && level.getBlockEntity(pos) == entity, "Buckets preserve the existing native entity");
                var drops = Block.getDrops(encased, level, pos, entity);
                helper.assertTrue(drops.size() == 2 && drops.stream().anyMatch(drop -> drop.is(truss.asItem()))
                                && drops.stream().anyMatch(shaft ? AllBlocks.SHAFT::isIn : AllBlocks.FLUID_PIPE::isIn),
                        "Breaking an encased truss drops a frame and one utility");
                helper.assertTrue(wrench(player, hit(pos, Direction.NORTH, 0.0625, 0.0625), true).consumesAction()
                        && level.getBlockState(pos).is(Blocks.WATER), "Shift-wrenching a rail removes the full waterlogged housing");
            }
        }
        var elbow = AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X).setValue(EAST, false).setValue(SOUTH, true);
        level.setBlockAndUpdate(pos, elbow);
        var unused = new ItemStack(truss);
        helper.assertTrue(use(player, unused, hit(pos, Direction.UP)) == InteractionResult.FAIL
                && unused.getCount() == 1 && level.getBlockState(pos) == elbow, "An elbow refuses encasing and consumes nothing");
        var creative = helper.makeMockPlayer(GameType.CREATIVE);
        level.setBlockAndUpdate(pos, truss.defaultBlockState());
        var shaft = AllBlocks.SHAFT.asStack();
        helper.assertTrue(insert(creative, shaft, hit(pos, Direction.NORTH)).consumesAction() && shaft.getCount() == 1,
                "Creative insertion keeps the held item");
        helper.assertTrue(wrench(creative, hit(pos, Direction.NORTH), true).consumesAction()
                && creative.getInventory().countItem(AllBlocks.SHAFT.asItem()) == 0, "Creative extraction grants no extra shaft");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void trussShaftsCarryKinetics(GameTestHelper helper) {
        shaftsCarryKinetics(helper, TrussMaterial.INDUSTRIAL_STEEL, TrussMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void galvanizedTrussShaftsCarryKinetics(GameTestHelper helper) {
        shaftsCarryKinetics(helper, TrussMaterial.GALVANIZED_STEEL, TrussMaterial.INDUSTRIAL_STEEL);
    }

    private static void shaftsCarryKinetics(GameTestHelper helper, TrussMaterial first, TrussMaterial second) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var shaft = AllBlocks.SHAFT.getDefaultState().setValue(AXIS, Direction.Axis.X);
        level.setBlockAndUpdate(pos.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(FACING, Direction.EAST));
        level.setBlockAndUpdate(pos, shaft);
        level.setBlockAndUpdate(pos.east(), second.frame().defaultBlockState());
        level.setBlockAndUpdate(pos.east(2), shaft);
        helper.startSequence().thenExecute(() -> {
            helper.assertTrue(use(player, new ItemStack(first.frame()), hit(pos, Direction.UP)).consumesAction(),
                    "Encasing the driven ordinary shaft succeeds");
            helper.assertTrue(insert(player, AllBlocks.SHAFT.asStack(), hit(pos.east(), Direction.EAST)).consumesAction(),
                    "The adjacent truss receives a shaft");
        }).thenWaitUntil(() -> assertSpeed(helper, pos.east(2), 16)).thenExecute(() -> {
            var entity = level.getBlockEntity(pos);
            wrench(player, hit(pos, Direction.NORTH), false);
            helper.assertTrue(level.getBlockEntity(pos) == entity, "Bracing keeps the kinetic entity");
        }).thenIdle(5).thenExecute(() -> {
            assertSpeed(helper, pos.east(2), 16);
            helper.assertTrue(wrench(player, hit(pos.east(), Direction.EAST), true).consumesAction(), "Extracting the shaft breaks the run");
        }).thenWaitUntil(() -> assertSpeed(helper, pos.east(2), 0)).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void trussPipesPumpLavaThroughWater(GameTestHelper helper) {
        pumping(helper, Direction.EAST, Direction.UP, TrussMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void trussPipesPumpVertically(GameTestHelper helper) {
        pumping(helper, Direction.UP, Direction.EAST, TrussMaterial.INDUSTRIAL_STEEL);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void galvanizedTrussPipesPumpLavaThroughWater(GameTestHelper helper) {
        pumping(helper, Direction.EAST, Direction.UP, TrussMaterial.GALVANIZED_STEEL);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void galvanizedTrussPipesPumpVertically(GameTestHelper helper) {
        pumping(helper, Direction.UP, Direction.EAST, TrussMaterial.GALVANIZED_STEEL);
    }

    private static void pumping(GameTestHelper helper, Direction flow, Direction driveOffset, TrussMaterial material) {
        var level = helper.getLevel();
        var source = helper.absolutePos(new BlockPos(1, 1, 2));
        var pump = source.relative(flow, 2);
        var copper = source.relative(flow, 3);
        var glass = source.relative(flow, 4);
        var target = source.relative(flow, 5);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        level.setBlockAndUpdate(source, AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(target, AllBlocks.FLUID_TANK.getDefaultState());
        var ordinary = AllBlocks.FLUID_PIPE.get().getAxisState(flow.getAxis());
        level.setBlockAndUpdate(source.relative(flow), ordinary);
        level.setBlockAndUpdate(copper, ordinary.setValue(WATERLOGGED, true));
        level.setBlockAndUpdate(glass, ordinary);
        level.setBlockAndUpdate(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(FACING, flow));
        var gear = pump.relative(driveOffset);
        level.setBlockAndUpdate(gear, AllBlocks.COGWHEEL.getDefaultState().setValue(AXIS, flow.getAxis()));
        level.setBlockAndUpdate(gear.relative(flow.getOpposite()), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(FACING, flow));
        var input = (FluidTankBlockEntity) level.getBlockEntity(source);
        var output = (FluidTankBlockEntity) level.getBlockEntity(target);
        input.getTankInventory().fill(new FluidStack(Fluids.LAVA, 8000), FluidAction.EXECUTE);

        int[] before = {0};
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(output.getTankInventory().getFluidAmount() > 0,
                "The ordinary pump and pipe run transfers lava")).thenExecute(() -> {
            var interfaces = FluidPropagator.getPipe(level, copper).interfaces;
            helper.assertTrue(use(player, new ItemStack(material.frame()), hit(copper, driveOffset)).consumesAction()
                    && FluidPropagator.getPipe(level, copper).interfaces == interfaces, "Encasing an active pipe preserves native flow");
            helper.assertTrue(use(player, new ItemStack(material.frame()), hit(glass, driveOffset)).consumesAction(),
                    "A second truss encases the adjacent pipe");
            wrench(player, hit(glass, driveOffset), false);
            var frame = level.getBlockState(glass);
            helper.assertTrue((manualBraces(frame) & faceBit(driveOffset)) == 0 && frame.is(material.pipe()),
                    "First wrench click opens the braced side");
            helper.assertTrue(wrench(player, hit(glass, driveOffset), false).consumesAction()
                            && level.getBlockState(glass).is(material.glassPipe())
                            && manualBraces(level.getBlockState(glass)) == manualBraces(frame),
                    "A wrench on the exposed copper converts it to glass without changing the frame");
            helper.assertTrue(FluidPipeBlock.canConnectTo(level, copper, level.getBlockState(copper), flow)
                            && ServiceTrenchPipeFlanges.exposedEnds(level, copper, level.getBlockState(copper)) == 0,
                    "The encased copper pipe connects at both ends without visible flanges");
            before[0] = output.getTankInventory().getFluidAmount();
        }).thenWaitUntil(() -> helper.assertTrue(output.getTankInventory().getFluidAmount() > before[0],
                "Mixed encased pipes continue transferring through the Create pump")).thenExecute(() -> {
            helper.assertTrue(output.getTankInventory().getFluid().getFluid() == Fluids.LAVA
                            && level.getFluidState(copper).getType() == Fluids.WATER,
                    "External water and internal lava remain independent");
            helper.assertTrue(wrench(player, hit(glass, driveOffset), false).consumesAction()
                            && level.getBlockState(glass).is(material.pipe()),
                    "Wrenching the exposed glass converts it back to copper");
        }).thenSucceed();
    }

    private static void assertSpeed(GameTestHelper helper, BlockPos pos, float speed) {
        helper.assertTrue(((KineticBlockEntity) helper.getLevel().getBlockEntity(pos)).getSpeed() == speed,
                "Downstream shaft speed is " + speed);
    }

    private static InteractionResult use(Player player, ItemStack stack, BlockHitResult hit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static InteractionResult insert(Player player, ItemStack stack, BlockHitResult hit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var event = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, hit.getBlockPos(), hit));
        return event.isCanceled() ? event.getCancellationResult() : InteractionResult.PASS;
    }

    private static InteractionResult wrench(Player player, BlockHitResult hit, boolean sneak) {
        var eye = hit.getLocation().relative(hit.getDirection(), 2);
        player.setPos(eye.x, eye.y - player.getEyeHeight(), eye.z);
        player.setShiftKeyDown(sneak);
        var result = use(player, AllItems.WRENCH.asStack(), hit);
        player.setShiftKeyDown(false);
        return result;
    }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, .5), face, pos, false);
    }

    private static BlockHitResult hit(BlockPos pos, Direction face, double x, double y) {
        return new BlockHitResult(Vec3.atLowerCornerOf(pos).add(x, y, 0), face, pos, false);
    }
}
