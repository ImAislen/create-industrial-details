package com.aislen.createindustrialdetails.registry;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.lighting.cagedlamp.IndustrialSteelCagedLampMenu;
import com.aislen.createindustrialdetails.content.block.switches.SwitchMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(
                    Registries.MENU,
                    CreateIndustrialDetails.MOD_ID
            );

    public static final DeferredHolder<
            MenuType<?>,
            MenuType<IndustrialSteelCagedLampMenu>
            > INDUSTRIAL_STEEL_CAGED_LAMP =
            MENUS.register(
                    "industrial_steel_caged_lamp",
                    () -> IMenuTypeExtension.create(
                            IndustrialSteelCagedLampMenu::new
                    )
            );

    public static final DeferredHolder<MenuType<?>, MenuType<SwitchMenu>> SWITCH_CONFIGURATION =
            MENUS.register("switch_configuration", () -> new MenuType<>(SwitchMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
