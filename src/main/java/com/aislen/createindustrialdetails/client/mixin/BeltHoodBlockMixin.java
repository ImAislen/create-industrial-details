package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoodAccess;
import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.content.block.conveyor.DiagonalHoodSpaces;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(BeltBlock.class)
abstract class BeltHoodBlockMixin {
    @Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true)
    private void cid$allowStaticHood(BlockState state, CallbackInfoReturnable<RenderShape> cir) {
        if (BeltHoods.supported(state)) cir.setReturnValue(RenderShape.MODEL);
    }

    @Inject(method = {"getShape", "getCollisionShape"}, at = @At("RETURN"), cancellable = true)
    private void cid$includeHood(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context,
                                 CallbackInfoReturnable<VoxelShape> cir) {
        cir.setReturnValue(BeltHoods.addShape(cir.getReturnValue(), level, pos, state));
    }

    @Inject(method = "isBlockCoveringBelt", at = @At("HEAD"), cancellable = true)
    private static void cid$keepNativeCasingOpen(LevelAccessor level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (level.getBlockState(pos).is(ModBlocks.CONVEYOR_HOOD_EXTENSION.get()) || level.getBlockState(pos).is(ModBlocks.DIAGONAL_HOOD_SPACE.get())) cir.setReturnValue(false);
    }

    @Inject(method = "onRemove", at = @At("HEAD"))
    private void cid$removeHood(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving, CallbackInfo ci) {
        if (!replacement.is(state.getBlock())) {
            BeltHoods.discard(level, pos, state, moving);
        } else if (!level.isClientSide && BeltHoods.supported(state) && (!BeltHoods.supported(replacement)
                || DiagonalHoodSpaces.diagonal(state) != DiagonalHoodSpaces.diagonal(replacement)
                || DiagonalHoodSpaces.diagonal(state) && DiagonalHoodSpaces.downhill(state) != DiagonalHoodSpaces.downhill(replacement))
                && level.getBlockEntity(pos) instanceof BeltBlockEntity belt
                && belt instanceof BeltHoodAccess hood && hood.cidHoodHeight() != 0) {
            BeltHoods.discard(level, pos, state, true);
            BeltHoods.sync(belt, null, 0);
        }
    }

    // Create removes the neighboring segment BE before changing its block during whole-belt teardown.
    @Redirect(method = "onRemove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;removeBlockEntity(Lnet/minecraft/core/BlockPos;)V"))
    private void cid$removeChainedHood(Level level, BlockPos pos) {
        BeltHoods.discard(level, pos, level.getBlockState(pos), true);
        level.removeBlockEntity(pos);
    }

    @Inject(method = "getDrops", at = @At("RETURN"), cancellable = true)
    private void cid$dropHood(BlockState state, LootParams.Builder params, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (!(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BeltHoodAccess hood)
                || hood.cidHoodHeight() == 0) return;
        var radius = params.getOptionalParameter(LootContextParams.EXPLOSION_RADIUS);
        if (radius != null && params.getLevel().random.nextFloat() > 1 / radius) return;
        var drops = new ArrayList<>(cir.getReturnValue());
        drops.add(BeltHoods.stack(hood.cidHoodMaterial(), hood.cidHoodHeight()));
        cir.setReturnValue(drops);
    }
}
