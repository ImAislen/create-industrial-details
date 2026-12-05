package com.aislen.createindustrialdetails.content.block.conveyor;

import com.aislen.createindustrialdetails.registry.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public enum HoodMaterial implements StringRepresentable {
    INDUSTRIAL_STEEL("industrial_steel", ModItems.INDUSTRIAL_STEEL_CONVEYOR_HOOD),
    GALVANIZED_STEEL("galvanized_steel", ModItems.GALVANIZED_STEEL_CONVEYOR_HOOD);

    private final String id;
    private final Supplier<Item> item;

    HoodMaterial(String id, Supplier<Item> item) {
        this.id = id;
        this.item = item;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public Item item() {
        return item.get();
    }

    static HoodMaterial fromStack(ItemStack stack) {
        for (var material : values()) {
            if (stack.is(material.item())) return material;
        }
        return null;
    }
}
