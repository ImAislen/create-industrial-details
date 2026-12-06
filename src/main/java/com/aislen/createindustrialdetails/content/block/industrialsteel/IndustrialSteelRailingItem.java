package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.content.variant.VariantItem;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class IndustrialSteelRailingItem extends BlockItem implements VariantItem {
    static final String TOE_PLATE = "toe_plate";
    private static final List<Variant> VARIANTS = List.of(
            new Variant("standard", "variant.create_industrial_details.railing.standard"),
            new Variant(TOE_PLATE, "variant.create_industrial_details.railing.toe_plate"));

    public IndustrialSteelRailingItem(IndustrialSteelRailingBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        var placement = IndustrialSteelRailingBlock.directAddition(context);
        if (placement != null && IndustrialSteelRailingBlock.install(context.getPlayer(), context.getLevel(), placement,
                context.getItemInHand(), context.getClickedFace())) return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        return super.place(context);
    }

    @Override
    public List<Variant> variants() {
        return VARIANTS;
    }

    public static boolean hasToePlate(ItemStack stack) {
        return TOE_PLATE.equals(stack.get(ModDataComponents.ITEM_VARIANT.get()));
    }
}
