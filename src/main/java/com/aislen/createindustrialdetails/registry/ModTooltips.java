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
        registerDescription(ModBlocks.INDUSTRIAL_STEEL_GRATE.asItem());
        var galvanizedGrate = ModBlocks.GALVANIZED_STEEL_GRATE.asItem();
        ItemDescription.useKey(galvanizedGrate, ModBlocks.INDUSTRIAL_STEEL_GRATE.asItem().getDescriptionId());
        registerDescription(galvanizedGrate);
        registerDescription(ModBlocks.CONTROL_CONSOLE.asItem());

        for (SwitchType type : SwitchType.values()) {
            Item item = type.item();
            ItemDescription.useKey(item, "item.create_industrial_details.switch");
            registerDescription(item);
        }
    }

    private static void registerDescription(Item item) {
        TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
    }
}
