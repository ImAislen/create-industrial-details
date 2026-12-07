package com.aislen.createindustrialdetails.client.variant;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.paintedsteel.PaintedSteelBlockItem;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelRailingItem;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainItem;
import com.aislen.createindustrialdetails.content.block.supports.SmallSteelWallBracketBlockItem;
import com.aislen.createindustrialdetails.content.block.supports.SmallSteelWallBracketStyle;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import com.aislen.createindustrialdetails.registry.ModItems;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID, value = Dist.CLIENT)
public final class VariantItemModels {
    private VariantItemModels() {
    }

    @SubscribeEvent
    public static void registerItemProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(ModBlocks.SMALL_STEEL_WALL_BRACKET.asItem(),
                ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, "small_steel_wall_bracket_straight"),
                (ClampedItemPropertyFunction) (stack, level, entity, seed) ->
                        SmallSteelWallBracketBlockItem.style(stack) == SmallSteelWallBracketStyle.STRAIGHT ? 1.0F : 0.0F);
            var paintedSteelConnected = ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, "painted_steel_connected");
            for (var entry : ModBlocks.PAINTED_STEELS.values()) {
                ItemProperties.register(entry.asItem(), paintedSteelConnected,
                        (ClampedItemPropertyFunction) (stack, level, entity, seed) ->
                                PaintedSteelBlockItem.isConnected(stack) ? 1.0F : 0.0F);
            }
            var toePlate = ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, "railing_toe_plate");
            for (var railing : ModBlocks.steelRailings()) {
                ItemProperties.register(railing.asItem(), toePlate,
                        (ClampedItemPropertyFunction) (stack, level, entity, seed) ->
                                IndustrialSteelRailingItem.hasToePlate(stack) ? 1 : 0);
            }
            ItemProperties.register(ModBlocks.INDUSTRIAL_STRIP_CURTAIN.asItem(),
                    ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, "strip_curtain_finish"),
                    (ClampedItemPropertyFunction) (stack, level, entity, seed) ->
                            (StripCurtainItem.flap(stack).ordinal() * 12 + StripCurtainItem.rail(stack).ordinal() * 3
                                    + StripCurtainItem.arrangement(stack).ordinal() + .5f) / 108f);
            ItemProperties.register(ModItems.PUSH_BUTTON.get(),
                    ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, "push_button_dyed"),
                    (ClampedItemPropertyFunction) (stack, level, entity, seed) ->
                            stack.getOrDefault(ModDataComponents.PUSH_BUTTON_COLOR.get(), DyeColor.GREEN) == DyeColor.GREEN
                                    ? 0 : 1);
        });
    }
}
