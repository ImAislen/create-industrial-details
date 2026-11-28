package com.aislen.createindustrialdetails.registry;

import com.aislen.createindustrialdetails.content.block.switches.SwitchType;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;

import net.createmod.catnip.lang.FontHelper;
import net.minecraft.world.item.Item;

public final class ModTooltips {

    private ModTooltips() {
    }

    public static void register() {
        Item grateItem =
                ModBlocks.INDUSTRIAL_STEEL_GRATE.get().asItem();

        TooltipModifier.REGISTRY.register(
                grateItem,
                new ItemDescription.Modifier(
                        grateItem,
                        FontHelper.Palette.STANDARD_CREATE
                )
        );

        for (SwitchType type : SwitchType.values()) {
            Item item = type.item();
            ItemDescription.useKey(item, "item.create_industrial_details.switch");
            TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
        }
    }
}
