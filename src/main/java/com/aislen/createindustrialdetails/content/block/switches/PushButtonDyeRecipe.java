package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.registry.ModDataComponents;
import com.aislen.createindustrialdetails.registry.ModItems;
import com.aislen.createindustrialdetails.registry.ModRecipeSerializers;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class PushButtonDyeRecipe extends CustomRecipe {
    public PushButtonDyeRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return ingredients(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        var ingredients = ingredients(input);
        if (ingredients == null) return ItemStack.EMPTY;

        ItemStack result = ingredients.button().copyWithCount(1);
        var component = ModDataComponents.PUSH_BUTTON_COLOR.get();
        if (ingredients.color() == DyeColor.GREEN) result.remove(component);
        else result.set(component, ingredients.color());
        return result;
    }

    private static @Nullable Ingredients ingredients(CraftingInput input) {
        if (input.ingredientCount() != 2) return null;
        ItemStack button = ItemStack.EMPTY;
        DyeColor color = null;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            if (button.isEmpty() && stack.is(ModItems.PUSH_BUTTON.get())) {
                button = stack;
            } else if (color == null && stack.getItem() instanceof DyeItem dye
                    && DyeItem.byColor(dye.getDyeColor()) == dye) {
                color = dye.getDyeColor();
            } else {
                return null;
            }
        }
        return !button.isEmpty() && color != null ? new Ingredients(button, color) : null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.PUSH_BUTTON_DYE.get();
    }

    private record Ingredients(ItemStack button, DyeColor color) {}
}
