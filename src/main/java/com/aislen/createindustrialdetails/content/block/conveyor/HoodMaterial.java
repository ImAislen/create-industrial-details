package com.aislen.createindustrialdetails.content.block.conveyor;

import com.aislen.createindustrialdetails.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum HoodMaterial {
    INDUSTRIAL_STEEL;

    public Item item() {
        return ModItems.INDUSTRIAL_STEEL_CONVEYOR_HOOD.get();
    }

    static HoodMaterial fromStack(ItemStack stack) {
        for (var material : values()) {
            if (stack.is(material.item())) return material;
        }
        return null;
    }
}
