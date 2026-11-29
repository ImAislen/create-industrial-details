package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public enum SwitchType {
    TOGGLE_SWITCH("toggle_switch", "off", "on") {
        @Override
        boolean operate(SwitchInstance instance, long gameTime) {
            instance.signal = instance.signal == 0 ? 15 : 0;
            return true;
        }

        @Override
        SoundEvent sound(boolean active) {
            return SoundEvents.LEVER_CLICK;
        }

        @Override
        public Item item() {
            return ModItems.TOGGLE_SWITCH.get();
        }

        @Override
        VoxelShape shape(SwitchMount mount, int slot, int variant, int turn) {
            return mount.box(slot, turn, 6, 0, 6, 10, .5, 10);
        }
    },
    PUSH_BUTTON("push_button", "off", "on") {
        @Override
        boolean operate(SwitchInstance instance, long gameTime) {
            if (instance.signal > 0) return false;
            instance.signal = 15;
            instance.nextTick = gameTime + 20;
            return true;
        }

        @Override
        void scheduledTick(SwitchInstance instance, long gameTime) {
            instance.signal = 0;
        }

        @Override
        SoundEvent sound(boolean active) {
            return active ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF;
        }

        @Override
        public Item item() {
            return ModItems.PUSH_BUTTON.get();
        }

        @Override
        VoxelShape shape(SwitchMount mount, int slot, int variant, int turn) {
            return mount.union(mount.box(slot, turn, 6.5, 0, 6.5, 9.5, .25, 9.5),
                    mount.box(slot, turn, 7, .25, 7, 9, .5, 9),
                    mount.box(slot, turn, 7.25, .5, 7.25, 8.75, variant == 1 ? .675 : 1.025, 8.75));
        }
    };

    private final String id;
    private final List<String> modelVariants;

    SwitchType(String id, String... modelVariants) {
        this.id = id;
        this.modelVariants = List.of(modelVariants);
    }

    public String id() {
        return id;
    }

    public List<String> modelVariants() {
        return modelVariants;
    }

    int visualVariant(SwitchInstance instance) {
        return instance.signal > 0 ? 1 : 0;
    }

    String translationKey() {
        return "item.create_industrial_details." + id;
    }

    static SwitchType byId(String id) {
        for (var type : values()) {
            if (type.id.equals(id)) return type;
        }
        return null;
    }

    public abstract Item item();

    abstract boolean operate(SwitchInstance instance, long gameTime);

    void scheduledTick(SwitchInstance instance, long gameTime) {}

    boolean acceptsSettingsFrom(SwitchType source) {
        return this == source;
    }

    // Switch types with persistent settings can decode and validate their own fields here.
    CompoundTag decodeSettings(CompoundTag input) {
        return new CompoundTag();
    }

    abstract VoxelShape shape(SwitchMount mount, int slot, int variant, int turn);

    abstract SoundEvent sound(boolean active);
}
