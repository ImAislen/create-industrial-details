package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID)
public final class TrussInteractions {
    private TrussInteractions() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void insert(PlayerInteractEvent.RightClickBlock event) {
        if (event.getUseBlock() == TriState.FALSE || event.getUseItem() == TriState.FALSE) return;
        var state = event.getLevel().getBlockState(event.getPos());
        if (!(state.getBlock() instanceof TrussHousing truss)) return;
        var utility = Utility.fromItem(event.getItemStack());
        if (utility == null) return;

        var context = new UseOnContext(event.getEntity(), event.getHand(), event.getHitVec());
        // An occupied housing allows ordinary adjacent placement, but is never replaced by a second utility.
        if (state.hasProperty(AXIS)) return;
        var installed = TrussHousing.copyFrame(state,
                utility.encased(truss.material()).setValue(AXIS, context.getClickedFace().getAxis()));
        event.setCancellationResult(place(installed, utility.nativeState(), context, false));
        event.setCanceled(true);
    }

    private static InteractionResult place(BlockState placed, BlockState soundState, UseOnContext context, boolean encasing) {
        var player = context.getPlayer();
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var stack = context.getItemInHand();
        if (player == null || player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), stack)
                || !level.isUnobstructed(placed, pos, CollisionContext.empty())) return InteractionResult.FAIL;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        boolean carryFlow = encasing && placed.getBlock() instanceof TrussPipeBlock;
        if (encasing) {
            var bracket = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
            if (bracket != null && bracket.isBracketPresent()) return InteractionResult.FAIL;
        }
        if (carryFlow) FluidTransportBehaviour.cacheFlows(level, pos);
        // ItemStack.useOn already captures placement snapshots for the truss item. The insertion event runs before it.
        boolean capturedByItem = level.captureBlockSnapshots;
        boolean changed;
        try {
            changed = capturedByItem ? level.setBlockAndUpdate(pos, placed)
                    : !CatnipServices.HOOKS.playerPlaceSingleBlock(player, level, pos, placed);
        } finally {
            if (carryFlow) FluidTransportBehaviour.loadFlows(level, pos);
        }
        if (!changed || level.getBlockState(pos) != placed) return InteractionResult.FAIL;

        placed.getBlock().setPlacedBy(level, pos, placed, player, stack);
        TrussHousing.scheduleWater(placed, level, pos);
        var sound = soundState.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * .8F);
        level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
        if (!capturedByItem) player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    static InteractionResult convertPipe(BlockState state, UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var pos = context.getClickedPos();
        if (!mayReplace(state, context, level)) return InteractionResult.FAIL;
        var material = ((TrussHousing) state.getBlock()).material();
        var utility = state.is(material.glassPipe()) ? Utility.PIPE : Utility.GLASS;
        var replacement = utility.encased(material);
        replacement = TrussHousing.copyFrame(state, replacement.setValue(AXIS, state.getValue(AXIS)));
        FluidTransportBehaviour.cacheFlows(level, pos);
        boolean changed = level.setBlockAndUpdate(pos, replacement);
        FluidTransportBehaviour.loadFlows(level, pos);
        if (!changed) return InteractionResult.FAIL;
        IWrenchable.playRotateSound(level, pos);
        return InteractionResult.SUCCESS;
    }

    static InteractionResult extract(BlockState state, UseOnContext context, Utility utility) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var pos = context.getClickedPos();
        if (!mayReplace(state, context, level)) return InteractionResult.FAIL;
        var material = ((TrussHousing) state.getBlock()).material();
        var empty = TrussHousing.copyFrame(state, material.frame().defaultBlockState());
        if (!level.setBlockAndUpdate(pos, empty)) return InteractionResult.FAIL;
        var player = context.getPlayer();
        if (player != null && !player.isCreative()) {
            player.getInventory().placeItemBackInInventory(utility == Utility.SHAFT ? AllBlocks.SHAFT.asStack() : AllBlocks.FLUID_PIPE.asStack());
        }
        IWrenchable.playRemoveSound(level, pos);
        return InteractionResult.SUCCESS;
    }

    private static boolean mayReplace(BlockState state, UseOnContext context, ServerLevel level) {
        var player = context.getPlayer();
        var pos = context.getClickedPos();
        return player != null && level.mayInteract(player, pos)
                && !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled()
                && level.getBlockState(pos) == state;
    }

    enum Target { FRAME, UTILITY, OPEN_FACE }

    static Target target(BlockState state, UseOnContext context, int radius) {
        var face = context.getClickedFace();
        var pos = context.getClickedPos();
        int connected = IndustrialSteelTrussBlock.connectedFaces(context.getLevel(), pos);
        int visible = IndustrialSteelTrussBlock.visibleBraces(TrussHousing.manualBraces(state), connected, TrussHousing.infrastructureFaces(state));
        if ((visible & TrussHousing.faceBit(face)) != 0) return Target.FRAME;

        // Continue the player's hit ray inside the full-cube outline. Only the wrench needs the secondary test.
        Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        var player = context.getPlayer();
        Vec3 inward = Vec3.atLowerCornerOf(face.getOpposite().getNormal());
        Vec3 direction = player == null ? inward : context.getClickLocation().subtract(player.getEyePosition()).normalize();
        if (direction.dot(inward) <= 0) direction = inward;
        Vec3 start = hit.subtract(direction.scale(.001));
        Vec3 end = hit.add(direction.scale(2));
        double low = (8 - radius) / 16.0;
        double high = (8 + radius) / 16.0;
        var axis = state.getValue(AXIS);
        var tube = new AABB(axis == Direction.Axis.X ? 0 : low, axis == Direction.Axis.Y ? 0 : low, axis == Direction.Axis.Z ? 0 : low,
                axis == Direction.Axis.X ? 1 : high, axis == Direction.Axis.Y ? 1 : high, axis == Direction.Axis.Z ? 1 : high);
        var utilityHit = tube.clip(start, end);
        return TrussFramework.hitsFrame(start, end, connected, utilityHit.orElse(end))
                ? Target.FRAME : utilityHit.isPresent() ? Target.UTILITY : Target.OPEN_FACE;
    }

    enum Utility {
        PIPE, GLASS, SHAFT;

        static Utility fromItem(ItemStack stack) {
            if (AllBlocks.FLUID_PIPE.isIn(stack)) return PIPE;
            if (AllBlocks.SHAFT.isIn(stack)) return SHAFT;
            return AllBlocks.GLASS_FLUID_PIPE.asItem() != Items.AIR && AllBlocks.GLASS_FLUID_PIPE.isIn(stack) ? GLASS : null;
        }

        static Utility fromBlock(BlockState state) {
            if (AllBlocks.FLUID_PIPE.has(state)) return PIPE;
            if (AllBlocks.GLASS_FLUID_PIPE.has(state)) return GLASS;
            return AllBlocks.SHAFT.has(state) ? SHAFT : null;
        }

        BlockState encased(TrussMaterial material) {
            return switch (this) {
                case PIPE -> material.pipe().defaultBlockState();
                case GLASS -> material.glassPipe().defaultBlockState();
                case SHAFT -> material.shaft().defaultBlockState();
            };
        }

        BlockState nativeState() {
            return switch (this) {
                case PIPE -> AllBlocks.FLUID_PIPE.getDefaultState();
                case GLASS -> AllBlocks.GLASS_FLUID_PIPE.getDefaultState();
                case SHAFT -> AllBlocks.SHAFT.getDefaultState();
            };
        }
    }

    public static final class TrussItem extends BlockItem {
        public TrussItem(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            var state = context.getLevel().getBlockState(context.getClickedPos());
            var utility = Utility.fromBlock(state);
            if (utility == null) return super.useOn(context);
            var axis = utility == Utility.PIPE ? FluidPropagator.getStraightPipeAxis(state) : state.getValue(AXIS);
            if (axis == null) return InteractionResult.FAIL;
            var material = ((TrussHousing) getBlock()).material();
            var encased = utility.encased(material).setValue(AXIS, axis).setValue(WATERLOGGED, state.getValue(WATERLOGGED));
            if (utility == Utility.GLASS) encased = encased.setValue(GlassFluidPipeBlock.ALT, state.getValue(GlassFluidPipeBlock.ALT));
            return TrussInteractions.place(encased, encased, context, true);
        }
    }
}
