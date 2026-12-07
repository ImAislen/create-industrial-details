package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import com.aislen.createindustrialdetails.content.variant.VariantItem;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class StripCurtainItem extends BlockItem implements VariantItem {
    private static final String LABEL = "variant.create_industrial_details.strip_curtain.";
    private static final List<Variant> STYLES = Arrays.stream(CurtainFlapStyle.values())
            .map(style -> new Variant(style.itemName(), LABEL + style.itemName())).toList();
    private static final Page RAIL = new Page("rail", LABEL + "rail_page",
            Arrays.stream(CurtainRailStyle.values()).map(rail -> new Variant(rail.id(), LABEL + rail.id())).toList());
    private static final Page ARRANGEMENT = new Page("arrangement", LABEL + "arrangement_page",
            Arrays.stream(CurtainArrangement.values())
                    .map(arrangement -> new Variant(arrangement.id(), LABEL + "arrangement." + arrangement.id())).toList(),
            CurtainArrangement.STANDARD.id());
    private static final Page WEIGHT = new Page("weight", LABEL + "weight_page", List.of(
            new Variant("standard", LABEL + "weight.standard"), new Variant("weighted", LABEL + "weight.weighted")));
    private static final List<Page> PAGES = List.of(new Page("", LABEL + "flap_page", STYLES), RAIL, ARRANGEMENT, WEIGHT);

    public StripCurtainItem(IndustrialStripCurtainBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public List<Variant> variants() {
        return STYLES;
    }

    @Override
    public List<Page> pages() {
        return PAGES;
    }

    public static CurtainFlapStyle flap(ItemStack stack) {
        return CurtainFlapStyle.fromItem(stack.get(ModDataComponents.ITEM_VARIANT.get()));
    }

    public static boolean galvanized(ItemStack stack) {
        return rail(stack) == CurtainRailStyle.GALVANIZED;
    }

    public static CurtainRailStyle rail(ItemStack stack) {
        Map<String, String> pages = stack.getOrDefault(ModDataComponents.ITEM_VARIANT_PAGES.get(), Map.of());
        return CurtainRailStyle.fromId(pages.get(RAIL.id()));
    }

    public static CurtainArrangement arrangement(ItemStack stack) {
        Map<String, String> pages = stack.getOrDefault(ModDataComponents.ITEM_VARIANT_PAGES.get(), Map.of());
        return CurtainArrangement.fromId(pages.get(ARRANGEMENT.id()));
    }

    public static boolean weighted(ItemStack stack) {
        return "weighted".equals(stack.getOrDefault(ModDataComponents.ITEM_VARIANT_PAGES.get(), Map.of()).get(WEIGHT.id()));
    }

    static boolean isTranslucent(ItemStack stack) {
        return flap(stack).translucent();
    }

    ItemStack configuredStack(CurtainFlapStyle style, CurtainRailStyle rail, CurtainArrangement arrangement) {
        return configuredStack(style, rail, arrangement, false);
    }

    ItemStack configuredStack(CurtainFlapStyle style, CurtainRailStyle rail, CurtainArrangement arrangement, boolean weighted) {
        var stack = getDefaultInstance();
        selectVariant(stack, style.itemName());
        selectVariant(stack, RAIL, rail.id());
        selectVariant(stack, ARRANGEMENT, arrangement.id());
        if (weighted) selectVariant(stack, WEIGHT, "weighted");
        return stack;
    }
}
