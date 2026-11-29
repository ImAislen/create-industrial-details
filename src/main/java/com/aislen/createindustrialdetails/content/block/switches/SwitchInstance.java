package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.content.block.cable.ControlChannel;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

final class SwitchInstance {
    final SwitchType type;
    final int turn;
    DyeColor color = DyeColor.GREEN;
    int signal;
    long nextTick;
    Configuration configuration = new Configuration(ItemStack.EMPTY, ItemStack.EMPTY, null, new CompoundTag());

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
        configuration.write(tag, registries);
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
        instance.configuration = new Configuration(
                ItemStack.parseOptional(registries, tag.getCompound("First")).copyWithCount(1),
                ItemStack.parseOptional(registries, tag.getCompound("Second")).copyWithCount(1),
                consoleMounted ? Configuration.readChannel(tag) : null, type.decodeSettings(tag.getCompound("Settings")));
        return instance;
    }

    ItemStack asItemStack() {
        var stack = new ItemStack(type.item());
        if (color != DyeColor.GREEN) stack.set(ModDataComponents.PUSH_BUTTON_COLOR.get(), color);
        return stack;
    }

    record Configuration(ItemStack first, ItemStack second, @Nullable ControlChannel channel, CompoundTag settings) {
        void write(CompoundTag tag, HolderLookup.Provider registries) {
            if (!first.isEmpty()) tag.put("First", first.save(registries));
            if (!second.isEmpty()) tag.put("Second", second.save(registries));
            if (channel != null) tag.putString("Channel", channel.name());
            if (!settings.isEmpty()) tag.put("Settings", settings.copy());
        }

        static @Nullable ControlChannel readChannel(CompoundTag tag) {
            if (!tag.contains("Channel", Tag.TAG_STRING)) return null;
            for (ControlChannel candidate : ControlChannel.values()) {
                if (candidate.name().equals(tag.getString("Channel"))) return candidate;
            }
            return null;
        }

        boolean sameFrequency(Configuration other) {
            return ItemStack.isSameItemSameComponents(first, other.first)
                    && ItemStack.isSameItemSameComponents(second, other.second);
        }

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
