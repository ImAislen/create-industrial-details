package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.content.block.cable.ControlChannel;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

final class SwitchInstance {
    final SwitchType type;
    final int turn;
    DyeColor color = DyeColor.GREEN;
    int signal;
    long nextTick;
    Configuration configuration = new Configuration(ItemStack.EMPTY, ItemStack.EMPTY, null);

    SwitchInstance(SwitchType type, int turn) {
        this.type = type;
        this.turn = turn;
    }

    CompoundTag save(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putString("Type", type.id());
        if (turn != 0) tag.putInt("Turn", turn);
        if (color != DyeColor.GREEN) tag.putString("Color", color.getName());
        tag.putInt("Signal", signal);
        if (nextTick > 0) tag.putLong("NextTick", nextTick);
        if (!configuration.first.isEmpty()) tag.put("First", configuration.first.save(registries));
        if (!configuration.second.isEmpty()) tag.put("Second", configuration.second.save(registries));
        if (configuration.channel != null) tag.putString("Channel", configuration.channel.name());
        return tag;
    }

    static @Nullable SwitchInstance load(CompoundTag tag, HolderLookup.Provider registries, SwitchMount mount,
                                         boolean consoleMounted) {
        SwitchType type = SwitchType.byId(tag.getString("Type"));
        if (type == null) return null;
        int turn = Math.clamp(tag.getInt("Turn"), 0, mount.rotationCount(type) - 1);
        var instance = new SwitchInstance(type, turn);
        if (type == SwitchType.PUSH_BUTTON) instance.color = DyeColor.byName(tag.getString("Color"), DyeColor.GREEN);
        instance.signal = Math.clamp(tag.getInt("Signal"), 0, 15);
        instance.nextTick = Math.max(0, tag.getLong("NextTick"));
        ControlChannel channel = null;
        if (consoleMounted) {
            for (var candidate : ControlChannel.values()) {
                if (candidate.name().equals(tag.getString("Channel"))) channel = candidate;
            }
        }
        instance.configuration = new Configuration(
                ItemStack.parseOptional(registries, tag.getCompound("First")).copyWithCount(1),
                ItemStack.parseOptional(registries, tag.getCompound("Second")).copyWithCount(1), channel);
        return instance;
    }

    ItemStack asItemStack() {
        var stack = new ItemStack(type.item());
        if (color != DyeColor.GREEN) stack.set(ModDataComponents.PUSH_BUTTON_COLOR.get(), color);
        return stack;
    }

    record Configuration(ItemStack first, ItemStack second, @Nullable ControlChannel channel) {
        ItemStack frequency(int index) {
            return index == 0 ? first : second;
        }

        boolean wireless() {
            return !first.isEmpty() || !second.isEmpty();
        }

        boolean vanilla(boolean consoleMounted) {
            return !consoleMounted && channel == null && !wireless();
        }
    }
}
