package com.aislen.createindustrialdetails.content.block.pneumatic;

import com.aislen.createindustrialdetails.registry.ModItems;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageStyles;
import com.simibubi.create.content.logistics.box.PackageStyles.PackageStyle;
import net.minecraft.world.item.ItemStack;

public final class PneumaticPackageItem extends PackageItem {
    public PneumaticPackageItem(int width, int height, float riggingOffset) {
        super(new Properties().stacksTo(1), new PackageStyle("pneumatic_capsule", width, height, riggingOffset, false));
        // The Receiver produces this style. Create's default and random packages stay cardboard.
        PackageStyles.ALL_BOXES.remove(this);
        PackageStyles.STANDARD_BOXES.remove(this);
    }

    @Override
    public String getDescriptionId() {
        return "item.create_industrial_details.pneumatic_capsule";
    }

    static ItemStack asCapsule(ItemStack stack) {
        if (!(stack.getItem() instanceof PackageItem box) || box instanceof PneumaticPackageItem) return stack.copy();
        var style = box.style;
        // Keep Create's standard package footprints and rigging offsets.
        var capsule = style.width() == 10
                ? (style.height() == 8 ? ModItems.PNEUMATIC_CAPSULE_10X8 : ModItems.PNEUMATIC_CAPSULE_10X12)
                : (style.height() == 10 ? ModItems.PNEUMATIC_CAPSULE_12X10 : ModItems.PNEUMATIC_CAPSULE);
        return stack.transmuteCopy(capsule.get());
    }
}
