package com.aislen.createindustrialdetails.registry;

import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainRailStyle;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainItem;
import com.aislen.createindustrialdetails.content.block.switches.SwitchType;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;

import net.createmod.catnip.lang.FontHelper;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class ModTooltips {

    private ModTooltips() {
    }

    public static void register() {
        registerDescription(ModBlocks.INDUSTRIAL_STEEL_GRATE.asItem());
        var galvanizedGrate = ModBlocks.GALVANIZED_STEEL_GRATE.asItem();
        ItemDescription.useKey(galvanizedGrate, ModBlocks.INDUSTRIAL_STEEL_GRATE.asItem().getDescriptionId());
        registerDescription(galvanizedGrate);
        registerDescription(ModBlocks.CONTROL_CONSOLE.asItem());
        var curtain = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.asItem();
        TooltipModifier.REGISTRY.register(curtain, new CurtainDescription(curtain));

        for (SwitchType type : SwitchType.values()) {
            Item item = type.item();
            ItemDescription.useKey(item, "item.create_industrial_details.switch");
            registerDescription(item);
        }
    }

    private static void registerDescription(Item item) {
        TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
    }

    private static final class CurtainDescription extends ItemDescription.Modifier {
        private final ItemDescription[] descriptions = new ItemDescription[CurtainRailStyle.values().length];

        CurtainDescription(Item item) {
            super(item, FontHelper.Palette.STANDARD_CREATE);
        }

        @Override
        public void modify(ItemTooltipEvent event) {
            if (checkLocale()) java.util.Arrays.fill(descriptions, null);
            var rail = StripCurtainItem.rail(event.getItemStack());
            var current = descriptions[rail.ordinal()];
            if (current == null) {
                var key = ItemDescription.getTooltipTranslationKey(item);
                if (!ItemDescription.canFillBuilder(key + ".summary")) return;
                var builder = new ItemDescription.Builder(palette);
                ItemDescription.fillBuilder(builder, key);
                var railKey = key + "." + rail.id();
                if (ItemDescription.canFillBuilder(railKey + ".title"))
                    builder.addBehaviour(I18n.get(railKey + ".title"), I18n.get(railKey + ".description"));
                current = descriptions[rail.ordinal()] = builder.build();
            }
            event.getToolTip().addAll(1, current.getCurrentLines());
        }
    }
}
