package com.aislen.createindustrialdetails;

import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticEvents;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelSheetPostConnections;
import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticArmPoint;
import com.aislen.createindustrialdetails.content.variant.SelectItemVariant;
import com.simibubi.create.api.stress.BlockStressValues;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.registry.ControlBoxAliases;
import com.aislen.createindustrialdetails.registry.IndustrialSteelAliases;
import com.aislen.createindustrialdetails.registry.ModBlockEntities;
import com.aislen.createindustrialdetails.registry.ModCreativeTabs;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import com.aislen.createindustrialdetails.registry.ModItems;
import com.aislen.createindustrialdetails.registry.ModMenus;
import com.aislen.createindustrialdetails.registry.ModParticles;
import com.aislen.createindustrialdetails.registry.ModRecipeSerializers;
import com.aislen.createindustrialdetails.registry.ModTooltips;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;



@Mod(CreateIndustrialDetails.MOD_ID)
public final class CreateIndustrialDetails {
    public static final String MOD_ID = "create_industrial_details";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateIndustrialDetails(
            IEventBus modEventBus,
            ModContainer modContainer
    ) {
        IndustrialSteelAliases.register();
        ControlBoxAliases.register();
        modEventBus.addListener(com.aislen.createindustrialdetails.content.block.cable.individual.CableSpanRemoval::register);
        modEventBus.addListener(com.aislen.createindustrialdetails.content.block.cable.individual.CableSpanSync::register);
        modEventBus.addListener(SelectItemVariant::register);
        modEventBus.addListener(PneumaticArmPoint::register);
        modEventBus.addListener(PneumaticEvents::register);
        modEventBus.addListener(PneumaticEvents::capabilities);
        ModDataComponents.register(modEventBus);
        SteelSheetPostConnections.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        ModRecipeSerializers.register(modEventBus);
        ModParticles.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        modEventBus.addListener(
                CreateIndustrialDetails::commonSetup
        );

        LOGGER.info("Create: Industrial Details initialized.");
    }
    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModTooltips.register();
            com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods.registerMovementCheck();
            BlockStressValues.IMPACTS.register(ModBlocks.PNEUMATIC_LAUNCHER.get(), () -> 4);
            com.simibubi.create.content.decoration.encasing.EncasingRegistry.addVariant(
                    com.simibubi.create.AllBlocks.FLUID_PIPE.get(), ModBlocks.SERVICE_TRENCH_PIPE.get());
            com.simibubi.create.content.decoration.encasing.EncasingRegistry.addVariant(
                    com.simibubi.create.AllBlocks.SHAFT.get(), ModBlocks.SERVICE_TRENCH_SHAFT.get());
        });
    }
}
