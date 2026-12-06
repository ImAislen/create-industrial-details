package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class SteelRailingBundleBlockEntity extends BlockEntity {
    private volatile List<Layer> layers = List.of();

    public SteelRailingBundleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STEEL_RAILING_BUNDLE.get(), pos, state);
    }

    public List<Layer> layers() {
        return layers;
    }

    void replace(List<Layer> replacement) {
        layers = List.copyOf(replacement);
        setChanged();
        if (level != null) {
            invalidate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null) invalidate();
    }

    private void invalidate() {
        SteelRailingGeometry.invalidate(level, worldPosition);
        if (level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var entries = new ListTag();
        for (var layer : layers) {
            var entry = new CompoundTag();
            entry.put("State", NbtUtils.writeBlockState(layer.state()));
            entry.putByte("Lowered", (byte) layer.lowered());
            entries.add(entry);
        }
        tag.put("Railings", entries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var loaded = new ArrayList<Layer>(4);
        var blocks = registries.lookupOrThrow(Registries.BLOCK);
        for (var element : tag.getList("Railings", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) element;
            var state = NbtUtils.readBlockState(blocks, entry.getCompound("State"));
            int lowered = entry.getByte("Lowered");
            if (state.getBlock() instanceof IndustrialSteelRailingBlock && !(state.getBlock() instanceof SteelRailingBundleBlock)
                    && lowered >= 0 && lowered < 16 && loaded.size() < 4) {
                var layer = new Layer(state, lowered);
                if (loaded.stream().noneMatch(layer::samePlane)) loaded.add(layer);
            }
        }
        layers = List.copyOf(loaded);
        if (level != null) invalidate();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public record Layer(BlockState state, int lowered) {
        boolean samePlane(Layer other) {
            return SteelRailingGeometry.axis(state) == SteelRailingGeometry.axis(other.state())
                    && IndustrialSteelRailingBlock.depth(state) == IndustrialSteelRailingBlock.depth(other.state());
        }

        Layer withState(BlockState replacement) {
            return new Layer(replacement, lowered);
        }
    }
}
