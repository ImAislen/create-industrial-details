package com.aislen.createindustrialdetails.registry;

import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticPackageItem;
import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticTubingItem;
import com.aislen.createindustrialdetails.content.block.switches.SwitchItem;
import com.aislen.createindustrialdetails.content.block.switches.SwitchType;
import com.aislen.createindustrialdetails.content.block.cable.individual.IndividualCableColor;
import com.aislen.createindustrialdetails.content.block.cable.individual.IndividualCableItem;
import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.BiFunction;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CreateIndustrialDetails.MOD_ID);

    public static final DeferredItem<Item> INDUSTRIAL_STEEL_CONVEYOR_HOOD = ITEMS.register(
            "industrial_steel_conveyor_hood", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> GALVANIZED_STEEL_CONVEYOR_HOOD = ITEMS.register(
            "galvanized_steel_conveyor_hood", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> WEATHERED_GALVANIZED_STEEL_CONVEYOR_HOOD = ITEMS.register(
            "weathered_galvanized_steel_conveyor_hood", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PERFORATED_INDUSTRIAL_STEEL_CONVEYOR_HOOD = ITEMS.register(
            "perforated_industrial_steel_conveyor_hood", () -> new Item(new Item.Properties()));

    public static final DeferredItem<SwitchItem> TOGGLE_SWITCH = ITEMS.register("toggle_switch",
            () -> new SwitchItem(ModBlocks.SWITCH_CONTAINER.get(), new Item.Properties(), SwitchType.TOGGLE_SWITCH));
    public static final DeferredItem<SwitchItem> PUSH_BUTTON = ITEMS.register("push_button",
            () -> new SwitchItem(ModBlocks.SWITCH_CONTAINER.get(), new Item.Properties(), SwitchType.PUSH_BUTTON));

    public static final DeferredItem<PneumaticTubingItem> PNEUMATIC_TUBING =
            ITEMS.register("pneumatic_tubing", () -> new PneumaticTubingItem(new Item.Properties(), false));

    public static final DeferredItem<PneumaticTubingItem> GLASS_PNEUMATIC_TUBING =
            ITEMS.register("glass_pneumatic_tubing", () -> new PneumaticTubingItem(new Item.Properties(), true));

    public static final DeferredItem<PneumaticPackageItem> PNEUMATIC_CAPSULE =
            ITEMS.register("pneumatic_capsule", () -> new PneumaticPackageItem(12, 12, 23));
    public static final DeferredItem<PneumaticPackageItem> PNEUMATIC_CAPSULE_10X8 =
            ITEMS.register("pneumatic_capsule_10x8", () -> new PneumaticPackageItem(10, 8, 18));
    public static final DeferredItem<PneumaticPackageItem> PNEUMATIC_CAPSULE_10X12 =
            ITEMS.register("pneumatic_capsule_10x12", () -> new PneumaticPackageItem(10, 12, 22));
    public static final DeferredItem<PneumaticPackageItem> PNEUMATIC_CAPSULE_12X10 =
            ITEMS.register("pneumatic_capsule_12x10", () -> new PneumaticPackageItem(12, 10, 21));

    public static final DeferredItem<IndividualCableItem> RED_CONTROL_CABLE =
            ITEMS.register("red_control_cable", () -> new IndividualCableItem(new Item.Properties(),
                    IndividualCableColor.RED));
    public static final DeferredItem<IndividualCableItem> YELLOW_CONTROL_CABLE =
            ITEMS.register("yellow_control_cable", () -> new IndividualCableItem(new Item.Properties(),
                    IndividualCableColor.YELLOW));

    public static final DeferredItem<IndividualCableItem> GREEN_CONTROL_CABLE =
            ITEMS.register("green_control_cable", () -> new IndividualCableItem(new Item.Properties(),
                    IndividualCableColor.GREEN));
    public static final DeferredItem<IndividualCableItem> BLUE_CONTROL_CABLE =
            ITEMS.register("blue_control_cable", () -> new IndividualCableItem(new Item.Properties(),
                    IndividualCableColor.BLUE));

    private ModItems() {
    }


    static <T extends Block> DeferredItem<BlockItem> registerBlockItem(
            String name,
            DeferredBlock<T> block
    ) {
        return ITEMS.registerSimpleBlockItem(name, block);
    }
    static <T extends Block> void registerBlockItem(
            String name,
            java.util.function.Supplier<? extends T> block,
            BiFunction<T, Item.Properties, ? extends BlockItem> itemFactory
    ) {
        ITEMS.register(
                name,
                () -> itemFactory.apply(block.get(), new Item.Properties())
        );
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
