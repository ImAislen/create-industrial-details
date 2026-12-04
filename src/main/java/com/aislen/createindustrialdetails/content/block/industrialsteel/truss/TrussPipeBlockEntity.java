package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.aislen.createindustrialdetails.content.block.industrialsteel.trench.ServiceTrenchFluidInspection;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class TrussPipeBlockEntity extends StraightPipeBlockEntity implements IHaveGoggleInformation {
    public TrussPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        return ServiceTrenchFluidInspection.addToTooltip(this, tooltip);
    }
}
