package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.bracket.BracketBlock;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.panel.IndustrialSteelPanelBlock.*;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GalvanizedSteelPanelGameTests {
    @GameTest(template = "empty")
    public static void galvanizedPanelJoinsEdgesAndCorners(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var galvanized = ModBlocks.GALVANIZED_STEEL_PANEL.get().defaultBlockState();
        var industrial = ModBlocks.INDUSTRIAL_STEEL_PANEL.get().defaultBlockState();
        level.setBlockAndUpdate(pos, galvanized);
        level.setBlockAndUpdate(pos.above(), galvanized);
        level.setBlockAndUpdate(pos.east(), galvanized);
        var corner = level.getBlockState(pos);
        helper.assertTrue(corner.getValue(CONNECTED_TOP) && corner.getValue(CONNECTED_RIGHT)
                        && corner.getValue(INNER_TOP_RIGHT),
                "Matching galvanized panels join their edges and form a recessed inner corner");
        helper.assertTrue(level.getBlockState(pos.above()).getValue(CONNECTED_BOTTOM)
                        && level.getBlockState(pos.east()).getValue(CONNECTED_LEFT),
                "Both edges join reciprocally");
        helper.assertTrue(corner.getCollisionShape(level, pos) == industrial.setValue(CONNECTED_TOP, true)
                        .setValue(CONNECTED_RIGHT, true).setValue(INNER_TOP_RIGHT, true).getCollisionShape(level, pos),
                "Both finishes share the same cached corner shape");

        level.setBlockAndUpdate(pos.above().east(), galvanized);
        var filled = level.getBlockState(pos);
        helper.assertTrue(!filled.getValue(INNER_TOP_RIGHT)
                        && filled.getCollisionShape(level, pos) != corner.getCollisionShape(level, pos),
                "A matching diagonal fills the corner");
        level.removeBlock(pos.above().east(), false);
        helper.assertTrue(level.getBlockState(pos).getValue(INNER_TOP_RIGHT), "Removing the diagonal restores the corner");
        level.setBlockAndUpdate(pos.east(), industrial);
        helper.assertTrue(!level.getBlockState(pos).getValue(CONNECTED_RIGHT)
                        && !level.getBlockState(pos.east()).getValue(CONNECTED_LEFT),
                "Different finishes keep their own edge trim");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void galvanizedPanelPenetrationUsesNativeShaftBracket(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var panel = ModBlocks.GALVANIZED_STEEL_PANEL.get();
        var penetration = ModBlocks.GALVANIZED_STEEL_PANEL_SHAFT_PENETRATION.get();
        for (Direction face : new Direction[]{Direction.EAST, Direction.UP, Direction.NORTH}) {
            var shaftState = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, face.getAxis());
            level.setBlockAndUpdate(pos, shaftState);
            var entity = level.getBlockEntity(pos);
            var panelItem = new ItemStack(panel, 2);
            var hit = hit(pos, face);
            helper.assertTrue(panelItem.useOn(context(player, panelItem, hit)).consumesAction() && panelItem.getCount() == 1,
                    "Adding the panel to a shaft consumes exactly one panel");
            var bracket = BlockEntityBehaviour.get(entity, BracketedBlockEntityBehaviour.TYPE);
            var attached = bracket.getBracket();
            helper.assertTrue(level.getBlockEntity(pos) == entity && attached.is(penetration)
                            && attached.getValue(BracketBlock.FACING) == face.getOpposite(),
                    "The original shaft stores the galvanized bracket in the right orientation");
            helper.assertTrue(panelItem.useOn(context(player, panelItem, hit)).consumesAction() && panelItem.getCount() == 1,
                    "An occupied shaft declines a second panel");
            var saved = entity.saveWithFullMetadata(level.registryAccess());
            var loaded = BlockEntity.loadStatic(pos, shaftState, saved, level.registryAccess());
            helper.assertTrue(BlockEntityBehaviour.get(loaded, BracketedBlockEntityBehaviour.TYPE).getBracket() == attached,
                    "Create restores the galvanized bracket and orientation from saved data");
            var wrench = AllItems.WRENCH.asStack();
            int before = player.getInventory().countItem(panel.asItem()) - panelItem.getCount();
            helper.assertTrue(wrench.getItem().useOn(context(player, wrench, hit)).consumesAction()
                            && !bracket.isBracketPresent() && level.getBlockEntity(pos) == entity
                            && player.getInventory().countItem(panel.asItem()) == before + 1,
                    "Create's wrench returns one galvanized panel and leaves the shaft intact");

            var panelState = panel.defaultBlockState().setValue(FACING, face);
            level.setBlockAndUpdate(pos, panelState);
            var shaft = AllBlocks.SHAFT.asStack();
            context(player, shaft, hit);
            helper.assertTrue(panelState.useItemOn(shaft, level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                            && shaft.isEmpty() && ShaftBlock.isShaft(level.getBlockState(pos))
                            && level.getBlockState(pos).getValue(BlockStateProperties.AXIS) == face.getAxis(),
                    "A shaft can also be inserted through an existing panel along its facing axis");
            helper.assertTrue(BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE)
                            .getBracket().is(penetration),
                    "Shaft insertion keeps the galvanized finish");
            level.removeBlock(pos, false);
        }
        helper.succeed();
    }

    private static UseOnContext context(Player player, ItemStack item, BlockHitResult hit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
    }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, .5), face, pos, false);
    }
}
