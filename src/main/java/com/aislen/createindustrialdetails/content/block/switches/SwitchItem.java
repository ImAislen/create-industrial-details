package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class SwitchItem extends BlockItem {
    private final SwitchType type;

    public SwitchItem(SwitchContainerBlock block, Properties properties, SwitchType type) {
        super(block, properties);
        this.type = type;
    }

    @Override
    public String getDescriptionId() {
        return type.translationKey();
    }

    @Override
    public void registerBlocks(Map<Block, Item> blockToItemMap, Item item) {
        // Both items use this hidden block. Pick-block and drops resolve through its occupied slots.
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        if (level.getBlockEntity(clicked) instanceof SwitchContainerBlockEntity container) {
            return addToMount(context, container);
        }
        if (level.getBlockEntity(clicked.relative(face)) instanceof SwitchContainerBlockEntity container) {
            if (container.isConsoleMounted() || container.mount().face() != face) return InteractionResult.FAIL;
            return addToMount(context, container);
        }
        return super.useOn(context);
    }

    private InteractionResult addToMount(UseOnContext context, SwitchContainerBlockEntity container) {
        Level level = context.getLevel();
        BlockPos pos = container.getBlockPos();
        Player player = context.getPlayer();
        BlockState state = container.getBlockState();
        if ((player != null && !level.mayInteract(player, pos)) || !state.canSurvive(level, pos)
                || (!container.isConsoleMounted() && !supports(container.mount().face()))
                || !addSwitch(context, container)) return InteractionResult.FAIL;

        var sound = state.getSoundType(level, pos, player);
        level.playSound(player, pos, sound.getPlaceSound(), SoundSource.BLOCKS,
                (sound.getVolume() + 1) / 2, sound.getPitch() * .8f);
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
        context.getItemInHand().consume(1, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        return supports(context.getClickedFace()) ? super.getPlacementState(context) : null;
    }

    private boolean supports(Direction face) {
        return face != Direction.DOWN || type == SwitchType.TOGGLE_SWITCH;
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        if (!super.placeBlock(context, state)) return false;
        BlockPos pos = context.getClickedPos();
        return context.getLevel().getBlockEntity(pos) instanceof SwitchContainerBlockEntity container
                && addSwitch(context, container);
    }

    private boolean addSwitch(UseOnContext context, SwitchContainerBlockEntity container) {
        BlockState state = container.getBlockState();
        Vec3 origin = Vec3.atLowerCornerOf(container.getBlockPos());
        Vec3 point = context.getClickLocation().subtract(origin);
        Player player = context.getPlayer();
        Vec3 eye = player == null ? point.add(0, 1, 0) : player.getEyePosition().subtract(origin);
        int slot = ((SwitchContainerBlock) state.getBlock()).placementSlot(state, point, eye);
        if (slot < 0) return false;
        int turn = player == null ? 0 : container.mount().placementTurn(type, player.getDirection().getOpposite());
        return container.add(slot, type, turn, context.getItemInHand().getOrDefault(
                ModDataComponents.PUSH_BUTTON_COLOR.get(), DyeColor.GREEN));
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player,
                                                 ItemStack stack, BlockState state) {
        return false;
    }
}
