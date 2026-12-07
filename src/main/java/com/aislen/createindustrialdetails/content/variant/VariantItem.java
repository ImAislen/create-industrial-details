package com.aislen.createindustrialdetails.content.variant;

import com.aislen.createindustrialdetails.registry.ModDataComponents;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public interface VariantItem {
    List<Variant> variants();

    default List<Page> pages() {
        return List.of(new Page("", "", variants()));
    }

    default String selectedVariant(ItemStack stack, Page page) {
        if (page.id().isEmpty()) return selectedVariant(stack);
        Map<String, String> values = stack.getOrDefault(ModDataComponents.ITEM_VARIANT_PAGES.get(), Map.of());
        String stored = values.get(page.id());
        return page.options().stream().anyMatch(option -> option.id().equals(stored)) ? stored : page.defaultId();
    }

    default boolean selectVariant(ItemStack stack, Page page, String id) {
        if (page.id().isEmpty()) return selectVariant(stack, id);
        if (stack.getItem() != this || page.options().stream().noneMatch(option -> option.id().equals(id))) return false;
        var values = new HashMap<>(stack.getOrDefault(ModDataComponents.ITEM_VARIANT_PAGES.get(), Map.of()));
        if (page.defaultId().equals(id)) values.remove(page.id());
        else values.put(page.id(), id);
        if (values.isEmpty()) stack.remove(ModDataComponents.ITEM_VARIANT_PAGES.get());
        else stack.set(ModDataComponents.ITEM_VARIANT_PAGES.get(), Map.copyOf(values));
        return true;
    }

    default String selectedVariant(ItemStack stack) {
        String stored = stack.get(ModDataComponents.ITEM_VARIANT.get());
        return variants().stream().anyMatch(variant -> variant.id().equals(stored))
                ? stored : variants().getFirst().id();
    }

    default boolean selectVariant(ItemStack stack, String id) {
        if (stack.getItem() != this || variants().stream().noneMatch(variant -> variant.id().equals(id))) {
            return false;
        }
        if (variants().getFirst().id().equals(id)) {
            stack.remove(ModDataComponents.ITEM_VARIANT.get());
        } else {
            stack.set(ModDataComponents.ITEM_VARIANT.get(), id);
        }
        return true;
    }

    default ItemStack previewStack(ItemStack stack, Variant variant) {
        ItemStack preview = stack.copyWithCount(1);
        selectVariant(preview, variant.id());
        return preview;
    }

    record Page(String id, String title, List<Variant> options, String defaultId) {
        public Page(String id, String title, List<Variant> options) {
            this(id, title, options, options.getFirst().id());
        }
    }

    record Variant(String id, String translationKey) {}
}
