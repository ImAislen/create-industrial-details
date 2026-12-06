package com.aislen.createindustrialdetails.content.block.industrialsteel.panel;

import com.simibubi.create.content.decoration.bracket.BracketBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;
import java.util.function.Supplier;

public final class IndustrialSteelPanelShaftPenetrationBlock extends BracketBlock {

    private final Supplier<? extends Block> panel;

    public IndustrialSteelPanelShaftPenetrationBlock(Properties properties, Supplier<? extends Block> panel) {
        super(properties);
        this.panel = panel;
    }

    @Override
    public Optional<BlockState> getSuitableBracket(
        BlockState targetState,
        Direction clickedFace
    ) {
        if (!ShaftBlock.isShaft(targetState)) {
            return Optional.empty();
        }

        Direction.Axis shaftAxis =
            targetState.getValue(RotatedPillarKineticBlock.AXIS);

        if (clickedFace.getAxis() != shaftAxis) {
            return Optional.empty();
        }

        return Optional.of(
            defaultBlockState()
                .setValue(TYPE, BracketType.SHAFT)
                .setValue(FACING, clickedFace.getOpposite())
                .setValue(AXIS_ALONG_FIRST_COORDINATE, false)
        );
    }

    @Override
    public Item asItem() {
        return panel.get().asItem();
    }
}
