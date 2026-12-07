package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import com.simibubi.create.content.equipment.extendoGrip.ExtendoGripItem;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.createmod.catnip.outliner.Outliner;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;
import java.util.function.Predicate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.axis;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.plane;

final class StripCurtainPlacementHelper implements IPlacementHelper {
    @Override
    public Predicate<ItemStack> getItemPredicate() {
        return stack -> stack.getItem() instanceof StripCurtainItem;
    }

    @Override
    public Predicate<BlockState> getStatePredicate() {
        return state -> state.getBlock() instanceof IndustrialStripCurtainBlock;
    }

    @Override
    public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult hit) {
        if (player == null) return PlacementOffset.fail();
        var stack = matchesItem(player.getMainHandItem()) ? player.getMainHandItem() : player.getOffhandItem();
        return getOffset(player, level, state, pos, hit, stack);
    }

    @Override
    public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult hit, ItemStack stack) {
        if (!(state.getBlock() instanceof IndustrialStripCurtainBlock curtain) || !matchesItem(stack)
                || player == null || player.isSecondaryUseActive() || !player.mayBuild() || player.isSpectator())
            return PlacementOffset.fail();
        if (stack == player.getOffhandItem() && IndustrialStripCurtainBlock.materialTarget(level, state, pos, player, hit) != null)
            return PlacementOffset.fail();

        int range = AllConfigs.server().equipment.placementAssistRange.get();
        var reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        if (reach != null && reach.hasModifier(ExtendoGripItem.singleRangeAttributeModifier.id())) range += 4;

        var normal = axis(state);
        var face = hit.getDirection();
        var directions = face.getAxis() != normal ? List.of(face)
                : IPlacementHelper.orderedByDistanceExceptAxis(pos, hit.getLocation(), normal);
        for (var direction : directions) {
            for (int distance = 1; distance <= range; distance++) {
                var target = pos.relative(direction, distance);
                if (!level.isInWorldBounds(target) || !level.hasChunkAt(target) || !level.getWorldBorder().isWithinBounds(target)) break;
                var current = level.getBlockState(target);
                if (IndustrialStripCurtainBlock.aligns(state, current)) continue;
                if (!current.canBeReplaced() || !level.mayInteract(player, target) || !player.mayUseItemAt(target, direction, stack)) break;
                var placed = curtain.placementState(level, target, state, stack);
                if (placed == null || !level.isUnobstructed(placed, target, CollisionContext.of(player))) break;
                return PlacementOffset.success(target, ignored -> placed);
            }
        }
        return PlacementOffset.fail();
    }

    @Override
    public void renderAt(BlockPos pos, BlockState state, BlockHitResult hit, PlacementOffset placement) {
        // Preview the whole target section. The baked ghost would only show its static mounting rail.
        double depth = plane(state);
        double padding = 1 / 64.0;
        var outline = switch (axis(state)) {
            case X -> new AABB(depth - padding, 0, 0, depth + padding, 1, 1);
            default -> new AABB(0, 0, depth - padding, 1, 1, depth + padding);
        };
        Outliner.getInstance().showAABB(this, outline.move(placement.getBlockPos()))
                .colored(0x73CCA6).lineWidth(1 / 48f);
    }
}
