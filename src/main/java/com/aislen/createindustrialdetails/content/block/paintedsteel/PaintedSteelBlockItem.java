package com.aislen.createindustrialdetails.content.block.paintedsteel;

import com.aislen.createindustrialdetails.content.variant.VariantItem;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class PaintedSteelBlockItem extends BlockItem implements VariantItem {
    static final String CONNECTED = "connected";
    private static final List<Variant> VARIANTS = List.of(
            new Variant("standard", "variant.create_industrial_details.painted_steel.standard"),
            new Variant(CONNECTED, "variant.create_industrial_details.painted_steel.connected"));

    public PaintedSteelBlockItem(PaintedSteelBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public List<Variant> variants() {
        return VARIANTS;
    }

    public static boolean isConnected(ItemStack stack) {
        return CONNECTED.equals(stack.get(ModDataComponents.ITEM_VARIANT.get()));
    }
}
