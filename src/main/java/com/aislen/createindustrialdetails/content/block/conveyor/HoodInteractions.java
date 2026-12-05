package com.aislen.createindustrialdetails.content.block.conveyor;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.Set;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID)
public final class HoodInteractions {
    private static final Set<String> PROCESSORS = Set.of("mechanical_press", "mechanical_mixer", "deployer",
            "crushing_wheel_controller", "spout");
    private static final Set<String> BELT_ATTACHMENTS = Set.of("andesite_funnel", "brass_funnel", "andesite_belt_funnel",
            "brass_belt_funnel", "andesite_tunnel", "brass_tunnel");

    private HoodInteractions() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (event.getUseBlock() == TriState.FALSE || event.getUseItem() == TriState.FALSE) return;
        var level = event.getLevel();
        var clicked = event.getPos();
        var clickedState = level.getBlockState(clicked);
        boolean upper = clickedState.is(ModBlocks.CONVEYOR_HOOD_EXTENSION.get());
        var pos = upper ? clicked.below() : clicked;
        var state = level.getBlockState(pos);
        if (!AllBlocks.BELT.has(state)) return;

        HoodMaterial material = HoodMaterial.fromStack(event.getItemStack());
        boolean wrench = AllItems.WRENCH.isIn(event.getItemStack());
        if (material == null && !wrench) return;
        if (!BeltHoods.supported(state) || !(level.getBlockEntity(pos) instanceof BeltBlockEntity belt)
                || !(belt instanceof BeltHoodAccess hood)) {
            if (material != null) finish(event, InteractionResult.FAIL);
            return;
        }
        int height = hood.cidHoodHeight();
        boolean diagonal = DiagonalHoodSpaces.diagonal(state);
        if (wrench && (height == 0 || (diagonal
                ? !event.getEntity().isShiftKeyDown() || event.getFace() != Direction.UP
                : !upper && !hitsHood(event.getHitVec(), state, height)))) return;
        var player = event.getEntity();
        if (!player.mayBuild() || !level.mayInteract(player, clicked) || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(clicked, event.getFace(), event.getItemStack())) {
            finish(event, InteractionResult.FAIL);
            return;
        }

        if (wrench) {
            if (player.isShiftKeyDown() && !level.isClientSide
                    && !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, clicked, clickedState, player)).isCanceled()
                    && level.getBlockEntity(pos) == belt && hood.cidHoodHeight() == height) {
                var returned = BeltHoods.stack(hood.cidHoodMaterial(), 1);
                BeltHoods.sync(belt, hood.cidHoodMaterial(), height - 1);
                if (DiagonalHoodSpaces.diagonal(state)) DiagonalHoodSpaces.release(level, pos, state, height, height - 1);
                else if (height == 2 && level.getBlockState(pos.above()).is(ModBlocks.CONVEYOR_HOOD_EXTENSION.get()))
                    level.removeBlock(pos.above(), false);
                if (!player.isCreative()) player.getInventory().placeItemBackInInventory(returned);
                IWrenchable.playRemoveSound(level, clicked);
            }
            finish(event, InteractionResult.sidedSuccess(level.isClientSide));
            return;
        }

        if (height >= 2 || height > 0 && material != hood.cidHoodMaterial()
                || (diagonal ? !DiagonalHoodSpaces.available(level, player, pos, state, height + 1)
                : obstructed(level, pos, height) || height == 1 && !level.mayInteract(player, pos.above()))) {
            finish(event, InteractionResult.FAIL);
            return;
        }
        if (!level.isClientSide) {
            if (diagonal && !DiagonalHoodSpaces.reserve(level, player, pos, state, height + 1)) {
                finish(event, InteractionResult.FAIL);
                return;
            }
            if (!diagonal && height == 1) {
                var extension = ModBlocks.CONVEYOR_HOOD_EXTENSION.get().defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_AXIS, BeltHoods.axis(state))
                        .setValue(HoodExtensionBlock.MATERIAL, material);
                if (!level.isUnobstructed(extension, pos.above(), net.minecraft.world.phys.shapes.CollisionContext.empty())
                        || CatnipServices.HOOKS.playerPlaceSingleBlock(player, level, pos.above(), extension)
                        || level.getBlockState(pos.above()) != extension) {
                    finish(event, InteractionResult.FAIL);
                    return;
                }
                if (level.getBlockEntity(pos) != belt || !BeltHoods.supported(level.getBlockState(pos))
                        || hood.cidHoodHeight() != height) {
                    level.removeBlock(pos.above(), false);
                    finish(event, InteractionResult.FAIL);
                    return;
                }
            }
            BeltHoods.sync(belt, material, height + 1);
            if (!player.isCreative()) event.getItemStack().shrink(1);
            level.playSound(null, pos, net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK.getPlaceSound(),
                    SoundSource.BLOCKS, 1, 1);
        }
        finish(event, InteractionResult.sidedSuccess(level.isClientSide));
    }

    private static boolean hitsHood(BlockHitResult hit, BlockState state, int height) {
        Vec3 outward = Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.001);
        Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(hit.getBlockPos()));
        return BeltHoods.lowerShape(state, height).clip(local.add(outward), local.subtract(outward),
                BlockPos.ZERO) != null;
    }

    private static void finish(PlayerInteractEvent.RightClickBlock event, InteractionResult result) {
        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    private static boolean obstructed(Level level, BlockPos pos, int height) {
        var above = level.getBlockState(pos.above());
        return height == 1 && !above.isAir() || incompatible(above, false) || incompatible(level.getBlockState(pos.above(2)), true);
    }

    private static boolean incompatible(BlockState state, boolean upper) {
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("create")
                && (PROCESSORS.contains(id.getPath()) || !upper && BELT_ATTACHMENTS.contains(id.getPath()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        var pos = event.getPos();
        var placed = event.getPlacedBlock();
        if (incompatible(placed, false) && BeltHoods.height(event.getLevel(), pos.below()) != 0
                || incompatible(placed, true) && BeltHoods.height(event.getLevel(), pos.below(2)) != 0) event.setCanceled(true);
    }
}
