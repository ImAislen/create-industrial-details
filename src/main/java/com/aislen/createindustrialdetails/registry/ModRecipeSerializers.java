package com.aislen.createindustrialdetails.registry;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.switches.PushButtonDyeRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipeSerializers {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateIndustrialDetails.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PushButtonDyeRecipe>> PUSH_BUTTON_DYE =
            SERIALIZERS.register("push_button_dye", () -> new SimpleCraftingRecipeSerializer<>(PushButtonDyeRecipe::new));

    private ModRecipeSerializers() {}

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }
}
