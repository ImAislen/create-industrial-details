package com.aislen.createindustrialdetails.registry;

import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticLauncherBlockEntity;
import com.aislen.createindustrialdetails.content.block.switches.SwitchContainerBlockEntity;
import com.aislen.createindustrialdetails.content.block.cable.individual.IndividualCableBlockEntity;
import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.cable.ControlBoxBlockEntity;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainBlockEntity;
import com.aislen.createindustrialdetails.content.block.industrialsteel.trench.*;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingBundleBlockEntity;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussPipeBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.aislen.createindustrialdetails.content.block.industrialsteel.lighting.cagedlamp.IndustrialSteelCagedLampBlockEntity;
import com.aislen.createindustrialdetails.content.block.woodenbeam.WoodenBeamBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(
                    Registries.BLOCK_ENTITY_TYPE,
                    CreateIndustrialDetails.MOD_ID
            );

    public static final DeferredHolder<
            BlockEntityType<?>,
            BlockEntityType<IndustrialSteelCagedLampBlockEntity>
            > INDUSTRIAL_STEEL_CAGED_LAMP =
            BLOCK_ENTITY_TYPES.register(
                    "industrial_steel_caged_lamp",
                    () -> BlockEntityType.Builder.of(
                            IndustrialSteelCagedLampBlockEntity::new,
                            ModBlocks.INDUSTRIAL_STEEL_CAGED_LAMP.get()
                    ).build(null)
            );

    public static final DeferredHolder<
            BlockEntityType<?>,
            BlockEntityType<WoodenBeamBlockEntity>
            > WOODEN_BEAM =
            BLOCK_ENTITY_TYPES.register(
                    "wooden_beam",
                    () -> BlockEntityType.Builder.of(
                            WoodenBeamBlockEntity::new,
                            ModBlocks.WOODEN_BEAMS.values().stream()
                                    .map(DeferredHolder::get)
                                    .toArray(net.minecraft.world.level.block.Block[]::new)
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServiceTrenchPipeBlockEntity>> SERVICE_TRENCH_PIPE =
            BLOCK_ENTITY_TYPES.register("service_trench_pipe", () -> BlockEntityType.Builder.of(
                    ServiceTrenchPipeBlockEntity::new, ModBlocks.SERVICE_TRENCH_PIPE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServiceTrenchShaftBlockEntity>> SERVICE_TRENCH_SHAFT =
            BLOCK_ENTITY_TYPES.register("service_trench_shaft", () -> BlockEntityType.Builder.of(
                    ServiceTrenchShaftBlockEntity::new, ModBlocks.SERVICE_TRENCH_SHAFT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServiceTrenchGlassPipeBlockEntity>> SERVICE_TRENCH_GLASS_PIPE =
            BLOCK_ENTITY_TYPES.register("service_trench_glass_pipe", () -> BlockEntityType.Builder.of(
                    ServiceTrenchGlassPipeBlockEntity::new, ModBlocks.SERVICE_TRENCH_GLASS_PIPE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrussPipeBlockEntity>> TRUSS_PIPE =
            BLOCK_ENTITY_TYPES.register("industrial_steel_truss_pipe", () -> BlockEntityType.Builder.of(
                    ModBlockEntities::newTrussPipe, ModBlocks.TRUSS_PIPE.get(), ModBlocks.GALVANIZED_TRUSS_PIPE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrussPipeBlockEntity>> TRUSS_GLASS_PIPE =
            BLOCK_ENTITY_TYPES.register("industrial_steel_truss_glass_pipe", () -> BlockEntityType.Builder.of(
                    ModBlockEntities::newTrussGlassPipe, ModBlocks.TRUSS_GLASS_PIPE.get(), ModBlocks.GALVANIZED_TRUSS_GLASS_PIPE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KineticBlockEntity>> TRUSS_SHAFT =
            BLOCK_ENTITY_TYPES.register("industrial_steel_truss_shaft", () -> BlockEntityType.Builder.of(
                    ModBlockEntities::newTrussShaft, ModBlocks.TRUSS_SHAFT.get(), ModBlocks.GALVANIZED_TRUSS_SHAFT.get()).build(null));

    private static TrussPipeBlockEntity newTrussPipe(BlockPos pos, BlockState state) {
        return new TrussPipeBlockEntity(TRUSS_PIPE.get(), pos, state);
    }

    private static TrussPipeBlockEntity newTrussGlassPipe(BlockPos pos, BlockState state) {
        return new TrussPipeBlockEntity(TRUSS_GLASS_PIPE.get(), pos, state);
    }

    private static KineticBlockEntity newTrussShaft(BlockPos pos, BlockState state) {
        return new KineticBlockEntity(TRUSS_SHAFT.get(), pos, state);
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CopycatBlockEntity>> COPYCAT_DIAGONAL_BYTE =
            BLOCK_ENTITY_TYPES.register("copycat_diagonal_byte", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new CopycatBlockEntity(ModBlockEntities.COPYCAT_DIAGONAL_BYTE.get(), pos, state),
                    ModBlocks.COPYCAT_DIAGONAL_BYTE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ControlBoxBlockEntity>> CONTROL_BOX =
            BLOCK_ENTITY_TYPES.register("control_box", () -> BlockEntityType.Builder.of(
                    ControlBoxBlockEntity::new, ModBlocks.CONTROL_BOX.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IndividualCableBlockEntity>> INDIVIDUAL_CONTROL_CABLE =
            BLOCK_ENTITY_TYPES.register("individual_control_cable", () -> BlockEntityType.Builder.of(
                    IndividualCableBlockEntity::new, ModBlocks.INDIVIDUAL_CONTROL_CABLE.get(), ModBlocks.SERVICE_TRENCH_CABLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SwitchContainerBlockEntity>> SWITCH_CONTAINER =
            BLOCK_ENTITY_TYPES.register("switch_container", () -> BlockEntityType.Builder.of(
                    SwitchContainerBlockEntity::new, ModBlocks.SWITCH_CONTAINER.get(), ModBlocks.CONTROL_CONSOLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PneumaticLauncherBlockEntity>> PNEUMATIC_LAUNCHER =
            BLOCK_ENTITY_TYPES.register("pneumatic_launcher", () -> BlockEntityType.Builder.of(
                    PneumaticLauncherBlockEntity::new, ModBlocks.PNEUMATIC_LAUNCHER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SteelRailingBundleBlockEntity>> STEEL_RAILING_BUNDLE =
            BLOCK_ENTITY_TYPES.register("steel_railing_bundle", () -> BlockEntityType.Builder.of(
                    SteelRailingBundleBlockEntity::new, ModBlocks.STEEL_RAILING_BUNDLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StripCurtainBlockEntity>> STRIP_CURTAIN =
            BLOCK_ENTITY_TYPES.register("industrial_strip_curtain", () -> BlockEntityType.Builder.of(
                    StripCurtainBlockEntity::new, ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get()).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITY_TYPES.register(modEventBus);
    }
}
