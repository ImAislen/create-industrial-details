package com.aislen.createindustrialdetails.registry;

import com.aislen.createindustrialdetails.content.block.conveyor.HoodExtensionBlock;
import com.aislen.createindustrialdetails.content.block.conveyor.DiagonalHoodSpaceBlock;

import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticStationBlock;
import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticSupportBlock;
import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticLauncherBlock;
import com.aislen.createindustrialdetails.content.block.switches.SwitchContainerBlock;
import com.aislen.createindustrialdetails.content.block.switches.ControlConsoleBlock;
import com.aislen.createindustrialdetails.content.block.cable.individual.IndividualCableBlock;
import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainItem;
import com.aislen.createindustrialdetails.content.block.industrialsteel.trench.*;
import net.minecraft.world.level.block.Blocks;
import com.aislen.createindustrialdetails.content.block.MooringBollardBlock;
import com.aislen.createindustrialdetails.content.block.airduct.AirDuctBlock;
import com.aislen.createindustrialdetails.content.block.airduct.AirIntakeBlock;
import com.aislen.createindustrialdetails.content.block.airduct.AirVentBlock;
import com.aislen.createindustrialdetails.content.block.cable.CableTrayBlock;
import com.aislen.createindustrialdetails.content.block.cable.ControlBoxBlock;
import com.aislen.createindustrialdetails.content.block.copycat.CopycatDiagonalByteBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.CorrugatedIndustrialSteelBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelGrateBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelRailingBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelRailingItem;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingBundleBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock;
import com.aislen.createindustrialdetails.content.block.paintedsteel.PaintedSteelBlock;
import com.aislen.createindustrialdetails.content.block.paintedsteel.PaintedSteelBlockItem;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelHatchBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.beam.IndustrialSteelBeamBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.panel.IndustrialSteelPanelBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.panel.IndustrialSteelPanelShaftPenetrationBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.IndustrialSteelTrussBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussMaterial;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussInteractions.TrussItem;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussPipeBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussShaftBlock;
import com.aislen.createindustrialdetails.content.block.supports.SmallSteelWallBracketBlock;
import com.aislen.createindustrialdetails.content.block.supports.SmallSteelWallBracketBlockItem;
import com.aislen.createindustrialdetails.content.block.supports.SteelWallBracketBlock;
import com.aislen.createindustrialdetails.content.block.supports.SteelWallBracketBlockItem;
import com.aislen.createindustrialdetails.content.block.supports.SteelWallCornerBracketBlock;
import com.aislen.createindustrialdetails.content.item.industrialsteel.IndustrialSteelPanelItem;
import com.aislen.createindustrialdetails.content.block.industrialsteel.lighting.cagedlamp.IndustrialSteelCagedLampBlock;
import com.aislen.createindustrialdetails.content.block.plankedplanks.PlankedPlanksBlock;
import com.aislen.createindustrialdetails.content.block.plankedplanks.PlankedPlanksPanelBlock;
import com.aislen.createindustrialdetails.content.block.plankeddirtpath.PlankedDirtPathBlock;
import com.aislen.createindustrialdetails.content.block.singleplank.SinglePlankBlock;
import com.aislen.createindustrialdetails.content.block.singleplank.SinglePlankBlockItem;
import com.aislen.createindustrialdetails.content.block.woodenbeam.WoodenBeamBlock;
import com.aislen.createindustrialdetails.content.block.woodenbeam.WoodenBeamBlockItem;
import com.aislen.createindustrialdetails.content.block.woodenbeam.WoodenBeamMaterial;
import com.aislen.createindustrialdetails.content.block.woodenbeam.structure.WoodenBeamStructureBlock;
import com.aislen.createindustrialdetails.content.block.woodenpost.WoodenPostBlock;
import com.aislen.createindustrialdetails.content.block.woodenpost.WoodenPostBlockItem;
import com.cake.struts.content.StrutModelType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CreateIndustrialDetails.MOD_ID);


    private static <T extends Block> DeferredBlock<T> registerBlockWithItem(
            String name,
            Supplier<? extends T> blockFactory,
            BiFunction<T, Item.Properties, ? extends BlockItem> itemFactory
    ) {
        DeferredBlock<T> block = BLOCKS.register(name, blockFactory);
        ModItems.registerBlockItem(name, block, itemFactory);
        return block;
    }


    public static final DeferredBlock<SwitchContainerBlock> SWITCH_CONTAINER =
            BLOCKS.register("switch_container", () -> new SwitchContainerBlock(BlockBehaviour.Properties.of()
                    .strength(.5f).sound(SoundType.METAL).noCollission().noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<ControlConsoleBlock> CONTROL_CONSOLE =
            registerBlockWithItem("control_console", () -> new ControlConsoleBlock(BlockBehaviour.Properties.of()
                    .strength(2).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<PneumaticLauncherBlock> PNEUMATIC_LAUNCHER =
            registerBlockWithItem("pneumatic_launcher", () -> new PneumaticLauncherBlock(pneumaticProperties()));
    public static final DeferredBlock<PneumaticStationBlock> PNEUMATIC_TUBE_SUPPORT =
            registerBlockWithItem("pneumatic_tube_support", () -> new PneumaticSupportBlock(pneumaticProperties()));
    public static final DeferredBlock<PneumaticStationBlock> PNEUMATIC_BOOSTER =
            registerPneumaticStation("pneumatic_booster", PneumaticStationBlock.Kind.BOOSTER);
    public static final DeferredBlock<PneumaticStationBlock> PNEUMATIC_RECEIVER =
            registerPneumaticStation("pneumatic_receiver", PneumaticStationBlock.Kind.RECEIVER);

    private static DeferredBlock<PneumaticStationBlock> registerPneumaticStation(String id, PneumaticStationBlock.Kind kind) {
        return registerBlockWithItem(id, () -> new PneumaticStationBlock(pneumaticProperties(), kind));
    }

    private static BlockBehaviour.Properties pneumaticProperties() {
        return BlockBehaviour.Properties.of().strength(3).sound(SoundType.METAL).noOcclusion()
                .requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK);
    }

    public static final DeferredBlock<CopycatDiagonalByteBlock> COPYCAT_DIAGONAL_BYTE =
            registerBlockWithItem("copycat_diagonal_byte", () -> new CopycatDiagonalByteBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK).noOcclusion().mapColor(MapColor.NONE)
                            .isValidSpawn((state, level, pos, type) -> false)));

    public static final DeferredBlock<ServiceTrenchBlock> SERVICE_TRENCH =
            registerBlockWithItem("service_trench", () -> new ServiceTrenchBlock(serviceTrenchProperties()), ServiceTrenchBlockItem::new);
    public static final DeferredBlock<ServiceTrenchPipeBlock> SERVICE_TRENCH_PIPE =
            BLOCKS.register("service_trench_pipe", () -> new ServiceTrenchPipeBlock(serviceTrenchProperties()));
    public static final DeferredBlock<ServiceTrenchShaftBlock> SERVICE_TRENCH_SHAFT =
            BLOCKS.register("service_trench_shaft", () -> new ServiceTrenchShaftBlock(serviceTrenchProperties()));

    public static final DeferredBlock<ServiceTrenchGlassPipeBlock> SERVICE_TRENCH_GLASS_PIPE =
            BLOCKS.register("service_trench_glass_pipe", () -> new ServiceTrenchGlassPipeBlock(serviceTrenchProperties()));

    public static final DeferredBlock<ServiceTrenchCableBlock> SERVICE_TRENCH_CABLE =
            BLOCKS.register("service_trench_cable", () -> new ServiceTrenchCableBlock(serviceTrenchProperties()));

    private static BlockBehaviour.Properties serviceTrenchProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 6.0F)
                .requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).noOcclusion();
    }

    public static final DeferredBlock<Block> BLOCK_OF_INDUSTRIAL_STEEL =
            registerBlockWithItem("block_of_industrial_steel", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK)
                            .mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
            ));

    public static final Map<DyeColor, DeferredBlock<PaintedSteelBlock>> PAINTED_STEELS = registerPaintedSteels();
    public static final DeferredBlock<PaintedSteelBlock> GREEN_PAINTED_STEEL = PAINTED_STEELS.get(DyeColor.GREEN);

    private static Map<DyeColor, DeferredBlock<PaintedSteelBlock>> registerPaintedSteels() {
        var blocks = new EnumMap<DyeColor, DeferredBlock<PaintedSteelBlock>>(DyeColor.class);
        for (DyeColor dye : DyeColor.values()) {
            blocks.put(dye, registerPaintedSteel(dye.getName(), dye.getMapColor()));
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static DeferredBlock<PaintedSteelBlock> registerPaintedSteel(String color, MapColor mapColor) {
        String name = color + "_painted_steel";
        return registerBlockWithItem(name, () -> new PaintedSteelBlock(
                BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get()).mapColor(mapColor),
                ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
                        "block/painted_steel/" + color + "/" + name)), PaintedSteelBlockItem::new);
    }

    public static final DeferredBlock<Block> GALVANIZED_STEEL_BLOCK =
            registerBlockWithItem("galvanized_steel_block", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get())
            ));

    public static final DeferredBlock<Block> SMOOTH_GALVANIZED_STEEL_BLOCK =
            registerBlockWithItem("smooth_galvanized_steel_block", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(GALVANIZED_STEEL_BLOCK.get())
            ));

    public static final DeferredBlock<Block> WEATHERED_GALVANIZED_STEEL_BLOCK =
            registerBlockWithItem("weathered_galvanized_steel_block", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(GALVANIZED_STEEL_BLOCK.get())));
    public static final DeferredBlock<Block> WEATHERED_SMOOTH_GALVANIZED_STEEL_BLOCK =
            registerBlockWithItem("weathered_smooth_galvanized_steel_block", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(SMOOTH_GALVANIZED_STEEL_BLOCK.get())));

    public static final DeferredBlock<Block> GALVANIZED_TREAD_PLATE =
            registerBlockWithItem("galvanized_tread_plate", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(GALVANIZED_STEEL_BLOCK.get())));

    public static final DeferredBlock<Block> WEATHERED_GALVANIZED_TREAD_PLATE =
            registerBlockWithItem("weathered_galvanized_tread_plate", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(GALVANIZED_TREAD_PLATE.get())));

    public static final DeferredBlock<DiagonalHoodSpaceBlock> DIAGONAL_HOOD_SPACE =
            BLOCKS.register("diagonal_hood_space", () -> new DiagonalHoodSpaceBlock(
                    BlockBehaviour.Properties.of().strength(-1, 3600000).noOcclusion().noLootTable().noCollission()
                            .isViewBlocking((state, level, pos) -> false)
                            .isSuffocating((state, level, pos) -> false)
                            .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<HoodExtensionBlock> CONVEYOR_HOOD_EXTENSION =
            BLOCKS.register("conveyor_hood_extension", () -> new HoodExtensionBlock(
                    BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get()).noOcclusion()
                            .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<CorrugatedIndustrialSteelBlock> CORRUGATED_INDUSTRIAL_STEEL =
            registerBlockWithItem("corrugated_industrial_steel", () -> new CorrugatedIndustrialSteelBlock(
                    BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get())
            ));

    public static final DeferredBlock<CorrugatedIndustrialSteelBlock> CORRUGATED_GALVANIZED_STEEL =
            registerBlockWithItem("corrugated_galvanized_steel", () -> new CorrugatedIndustrialSteelBlock(
                    BlockBehaviour.Properties.ofFullCopy(CORRUGATED_INDUSTRIAL_STEEL.get())
            ));

    public static final DeferredBlock<CorrugatedIndustrialSteelBlock> WEATHERED_CORRUGATED_GALVANIZED_STEEL =
            registerBlockWithItem("weathered_corrugated_galvanized_steel", () -> new CorrugatedIndustrialSteelBlock(
                    BlockBehaviour.Properties.ofFullCopy(CORRUGATED_GALVANIZED_STEEL.get())
            ));

    public static final Map<DyeColor, DeferredBlock<CorrugatedIndustrialSteelBlock>> CORRUGATED_PAINTED_STEELS =
            registerCorrugatedPaintedSteels();

    private static Map<DyeColor, DeferredBlock<CorrugatedIndustrialSteelBlock>> registerCorrugatedPaintedSteels() {
        var blocks = new EnumMap<DyeColor, DeferredBlock<CorrugatedIndustrialSteelBlock>>(DyeColor.class);
        PAINTED_STEELS.forEach((dye, paintedSteel) -> blocks.put(dye,
                registerBlockWithItem("corrugated_" + dye.getName() + "_painted_steel",
                        () -> new CorrugatedIndustrialSteelBlock(
                                BlockBehaviour.Properties.ofFullCopy(paintedSteel.get())))));
        return Collections.unmodifiableMap(blocks);
    }

    public static final DeferredBlock<Block> BLOCK_OF_PLATED_INDUSTRIAL_STEEL =
            registerBlockWithItem("block_of_plated_industrial_steel", () -> new Block(
                    BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get())
            ));

    public static final DeferredBlock<Block> CAST_IRON_BLOCK =
            registerBlockWithItem(
                    "cast_iron_block",
                    () -> new Block(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.COLOR_BLACK)
                                    .strength(5.0F, 6.0F)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.NETHERITE_BLOCK)
                    )
            );


    public static final DeferredBlock<IndustrialSteelCagedLampBlock> INDUSTRIAL_STEEL_CAGED_LAMP =
            registerBlockWithItem(
                    "industrial_steel_caged_lamp",
                    () -> new IndustrialSteelCagedLampBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(1.5F, 6.0F)
                                    .sound(SoundType.NETHERITE_BLOCK)
                                    .noOcclusion()
                                    .lightLevel(state -> state.getValue(IndustrialSteelCagedLampBlock.LIT) ? 12 : 0)
                    )
            );

    public static final Map<String, DeferredBlock<WoodenBeamBlock>> WOODEN_BEAMS = registerWoodenBeams();

    public static final DeferredBlock<WoodenBeamBlock> OAK_WOODEN_BEAM =
            WOODEN_BEAMS.get("oak_wooden_beam");

    public static final Map<String, DeferredBlock<WoodenPostBlock>> WOODEN_POSTS = registerWoodenPosts();

    public static final DeferredBlock<WoodenPostBlock> OAK_WOODEN_POST =
            WOODEN_POSTS.get("oak_wooden_post");

    public static final DeferredBlock<WoodenBeamStructureBlock> WOODEN_BEAM_STRUCTURE =
            BLOCKS.register(
                    "wooden_beam_structure",
                    () -> new WoodenBeamStructureBlock(
                            BlockBehaviour.Properties.of()
                                    .noLootTable()
                                    .replaceable()
                                    .noOcclusion()
                                    .noCollission()
                            .dynamicShape()
                                    .pushReaction(PushReaction.DESTROY)
                                    .mapColor(MapColor.WOOD)
                                    .strength(2.0F)
                                    .sound(SoundType.WOOD)
                    )
            );

    public static final DeferredBlock<IndustrialSteelBeamBlock>
            INDUSTRIAL_STEEL_BEAM =
            registerBlockWithItem(
                    "industrial_steel_beam",
                    () -> new IndustrialSteelBeamBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.NETHERITE_BLOCK)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion()
                    )
            );

    public static final DeferredBlock<IndustrialSteelPostBlock> INDUSTRIAL_STEEL_POST =
            registerSteelPost("industrial_steel_post", BLOCK_OF_INDUSTRIAL_STEEL);
    public static final DeferredBlock<IndustrialSteelPostBlock> GALVANIZED_STEEL_POST =
            registerSteelPost("galvanized_steel_post", GALVANIZED_STEEL_BLOCK);
    public static final DeferredBlock<IndustrialSteelPostBlock> WEATHERED_GALVANIZED_STEEL_POST =
            registerSteelPost("weathered_galvanized_steel_post", WEATHERED_GALVANIZED_STEEL_BLOCK);
    public static final Map<DyeColor, DeferredBlock<IndustrialSteelPostBlock>> PAINTED_STEEL_POSTS =
            registerPaintedSteelPosts();

    private static DeferredBlock<IndustrialSteelPostBlock> registerSteelPost(String name, Supplier<? extends Block> material) {
        return registerBlockWithItem(name, () -> new IndustrialSteelPostBlock(
                BlockBehaviour.Properties.ofFullCopy(material.get()).noOcclusion().dynamicShape()));
    }

    private static Map<DyeColor, DeferredBlock<IndustrialSteelPostBlock>> registerPaintedSteelPosts() {
        var posts = new EnumMap<DyeColor, DeferredBlock<IndustrialSteelPostBlock>>(DyeColor.class);
        PAINTED_STEELS.forEach((dye, block) -> posts.put(dye, registerSteelPost(dye.getName() + "_painted_steel_post", block)));
        return Collections.unmodifiableMap(posts);
    }

    public static List<IndustrialSteelPostBlock> steelPosts() {
        var posts = new ArrayList<IndustrialSteelPostBlock>();
        posts.add(INDUSTRIAL_STEEL_POST.get());
        posts.add(GALVANIZED_STEEL_POST.get());
        posts.add(WEATHERED_GALVANIZED_STEEL_POST.get());
        PAINTED_STEEL_POSTS.values().forEach(post -> posts.add(post.get()));
        return posts;
    }

    public static final DeferredBlock<IndustrialStripCurtainBlock> INDUSTRIAL_STRIP_CURTAIN =
            registerBlockWithItem("industrial_strip_curtain", () -> new IndustrialStripCurtainBlock(
                    BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get())
                            .strength(1.5f).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)), StripCurtainItem::new);

    public static final DeferredBlock<IndustrialSteelRailingBlock> INDUSTRIAL_STEEL_RAILING =
            registerRailing("industrial_steel_railing", BLOCK_OF_INDUSTRIAL_STEEL);
    public static final DeferredBlock<IndustrialSteelRailingBlock> GALVANIZED_STEEL_RAILING =
            registerRailing("galvanized_steel_railing", GALVANIZED_STEEL_BLOCK);
    public static final Map<DyeColor, DeferredBlock<IndustrialSteelRailingBlock>> PAINTED_STEEL_RAILINGS = registerPaintedRailings();

    public static final DeferredBlock<SteelRailingBundleBlock> STEEL_RAILING_BUNDLE =
            BLOCKS.register("steel_railing_bundle", () -> new SteelRailingBundleBlock(
                    BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get()).noOcclusion().dynamicShape()));

    private static DeferredBlock<IndustrialSteelRailingBlock> registerRailing(String name, Supplier<? extends Block> material) {
        return registerBlockWithItem(name, () -> new IndustrialSteelRailingBlock(
                BlockBehaviour.Properties.ofFullCopy(material.get()).noOcclusion().dynamicShape()), IndustrialSteelRailingItem::new);
    }

    private static Map<DyeColor, DeferredBlock<IndustrialSteelRailingBlock>> registerPaintedRailings() {
        var railings = new EnumMap<DyeColor, DeferredBlock<IndustrialSteelRailingBlock>>(DyeColor.class);
        PAINTED_STEELS.forEach((dye, block) -> railings.put(dye, registerRailing(dye.getName() + "_painted_steel_railing", block)));
        return Collections.unmodifiableMap(railings);
    }

    public static List<IndustrialSteelRailingBlock> steelRailings() {
        var railings = new ArrayList<IndustrialSteelRailingBlock>();
        railings.add(INDUSTRIAL_STEEL_RAILING.get());
        railings.add(GALVANIZED_STEEL_RAILING.get());
        PAINTED_STEEL_RAILINGS.values().forEach(railing -> railings.add(railing.get()));
        return railings;
    }

    public static final DeferredBlock<IndustrialSteelTrussBlock> INDUSTRIAL_STEEL_TRUSS_BLOCK =
            registerBlockWithItem("industrial_steel_truss_block",
                    () -> new IndustrialSteelTrussBlock(trussProperties(), TrussMaterial.INDUSTRIAL_STEEL), TrussItem::new);
    public static final DeferredBlock<TrussPipeBlock> TRUSS_PIPE =
            BLOCKS.register("industrial_steel_truss_pipe", () -> new TrussPipeBlock(trussProperties(), TrussMaterial.INDUSTRIAL_STEEL));
    public static final DeferredBlock<TrussPipeBlock.Glass> TRUSS_GLASS_PIPE =
            BLOCKS.register("industrial_steel_truss_glass_pipe", () -> new TrussPipeBlock.Glass(trussProperties(), TrussMaterial.INDUSTRIAL_STEEL));
    public static final DeferredBlock<TrussShaftBlock> TRUSS_SHAFT =
            BLOCKS.register("industrial_steel_truss_shaft", () -> new TrussShaftBlock(trussProperties(), TrussMaterial.INDUSTRIAL_STEEL));

    public static final DeferredBlock<IndustrialSteelTrussBlock> GALVANIZED_STEEL_TRUSS_BLOCK =
            registerBlockWithItem("galvanized_steel_truss_block",
                    () -> new IndustrialSteelTrussBlock(trussProperties(), TrussMaterial.GALVANIZED_STEEL), TrussItem::new);
    public static final DeferredBlock<TrussPipeBlock> GALVANIZED_TRUSS_PIPE =
            BLOCKS.register("galvanized_steel_truss_pipe", () -> new TrussPipeBlock(trussProperties(), TrussMaterial.GALVANIZED_STEEL));
    public static final DeferredBlock<TrussPipeBlock.Glass> GALVANIZED_TRUSS_GLASS_PIPE =
            BLOCKS.register("galvanized_steel_truss_glass_pipe", () -> new TrussPipeBlock.Glass(trussProperties(), TrussMaterial.GALVANIZED_STEEL));
    public static final DeferredBlock<TrussShaftBlock> GALVANIZED_TRUSS_SHAFT =
            BLOCKS.register("galvanized_steel_truss_shaft", () -> new TrussShaftBlock(trussProperties(), TrussMaterial.GALVANIZED_STEEL));

    private static BlockBehaviour.Properties trussProperties() {
        return BlockBehaviour.Properties.ofFullCopy(BLOCK_OF_INDUSTRIAL_STEEL.get()).noOcclusion()
                .isViewBlocking((state, level, pos) -> false);
    }

    public static final DeferredBlock<SmallSteelWallBracketBlock> SMALL_STEEL_WALL_BRACKET =
            registerBlockWithItem(
                    "small_steel_wall_bracket",
                    () -> new SmallSteelWallBracketBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.METAL)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion()
                    ),
                    SmallSteelWallBracketBlockItem::new
            );

    public static final DeferredBlock<SteelWallBracketBlock> STEEL_WALL_BRACKET =
            registerBlockWithItem(
                    "steel_wall_bracket",
                    () -> new SteelWallBracketBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.METAL)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion()
                    ),
                    SteelWallBracketBlockItem::new
            );

    public static final DeferredBlock<SteelWallCornerBracketBlock> STEEL_WALL_CORNER_BRACKET =
            registerBlockWithItem(
                    "steel_wall_corner_bracket",
                    () -> new SteelWallCornerBracketBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.METAL)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion()
                    )
            );

    public static final DeferredBlock<IndustrialSteelHatchBlock>
            INDUSTRIAL_STEEL_HATCH =
            registerBlockWithItem(
                    "industrial_steel_hatch",
                    () -> new IndustrialSteelHatchBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.NETHERITE_BLOCK)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion()
                    )
            );

    public static final DeferredBlock<IndustrialSteelGrateBlock>
            INDUSTRIAL_STEEL_GRATE =
            registerBlockWithItem(
                    "industrial_steel_grate",
                    () -> new IndustrialSteelGrateBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.NETHERITE_BLOCK)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion()
                    )

            );



    public static final DeferredBlock<IndustrialSteelSheetBlock> PERFORATED_INDUSTRIAL_STEEL_SHEET =
            registerSteelSheet("perforated_industrial_steel_sheet", BLOCK_OF_INDUSTRIAL_STEEL, true);
    public static final DeferredBlock<IndustrialSteelSheetBlock> EXPANDED_INDUSTRIAL_STEEL_SHEET =
            registerSteelSheet("expanded_industrial_steel_sheet", BLOCK_OF_INDUSTRIAL_STEEL, false);
    public static final DeferredBlock<IndustrialSteelSheetBlock> PERFORATED_GALVANIZED_STEEL_SHEET =
            registerSteelSheet("perforated_galvanized_steel_sheet", GALVANIZED_STEEL_BLOCK, true);
    public static final DeferredBlock<IndustrialSteelSheetBlock> EXPANDED_GALVANIZED_STEEL_SHEET =
            registerSteelSheet("expanded_galvanized_steel_sheet", GALVANIZED_STEEL_BLOCK, false);
    public static final DeferredBlock<IndustrialSteelSheetBlock> PERFORATED_WEATHERED_GALVANIZED_STEEL_SHEET =
            registerSteelSheet("perforated_weathered_galvanized_steel_sheet", WEATHERED_GALVANIZED_STEEL_BLOCK, true);
    public static final DeferredBlock<IndustrialSteelSheetBlock> EXPANDED_WEATHERED_GALVANIZED_STEEL_SHEET =
            registerSteelSheet("expanded_weathered_galvanized_steel_sheet", WEATHERED_GALVANIZED_STEEL_BLOCK, false);

    private static DeferredBlock<IndustrialSteelSheetBlock> registerSteelSheet(String name, Supplier<? extends Block> material,
                                                                                boolean perforated) {
        return registerBlockWithItem(name, () ->
                new IndustrialSteelSheetBlock(BlockBehaviour.Properties.ofFullCopy(material.get()).noOcclusion(), perforated));
    }

    public static final DeferredBlock<IndustrialSteelGrateBlock> GALVANIZED_STEEL_GRATE =
            registerBlockWithItem("galvanized_steel_grate", () -> new IndustrialSteelGrateBlock(
                    BlockBehaviour.Properties.ofFullCopy(INDUSTRIAL_STEEL_GRATE.get())));

    public static final DeferredBlock<MooringBollardBlock> MOORING_BOLLARD =
            registerBlockWithItem(
                    "mooring_bollard",
                    () -> new MooringBollardBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.COLOR_BLACK)
                                    .strength(5.0F, 6.0F)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.METAL)
                                    .noOcclusion()
                    )
            );

    public static final DeferredBlock<IndustrialSteelPanelBlock> INDUSTRIAL_STEEL_PANEL =
            registerBlockWithItem(
                    "industrial_steel_panel",
                    () -> new IndustrialSteelPanelBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.METAL)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion(),
                            () -> ModBlocks.INDUSTRIAL_STEEL_PANEL_SHAFT_PENETRATION.get()
                    ),
                    IndustrialSteelPanelItem::new
            );
    public static final DeferredBlock<IndustrialSteelPanelShaftPenetrationBlock> INDUSTRIAL_STEEL_PANEL_SHAFT_PENETRATION =
            BLOCKS.register(
                    "industrial_steel_panel_shaft_penetration",
                    () -> new IndustrialSteelPanelShaftPenetrationBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.METAL)
                                    .noOcclusion(),
                            INDUSTRIAL_STEEL_PANEL
                    )
            );

    public static final DeferredBlock<IndustrialSteelPanelBlock> GALVANIZED_STEEL_PANEL =
            registerBlockWithItem("galvanized_steel_panel",
                    () -> new IndustrialSteelPanelBlock(BlockBehaviour.Properties.ofFullCopy(INDUSTRIAL_STEEL_PANEL.get()),
                            () -> ModBlocks.GALVANIZED_STEEL_PANEL_SHAFT_PENETRATION.get()), IndustrialSteelPanelItem::new);
    public static final DeferredBlock<IndustrialSteelPanelShaftPenetrationBlock> GALVANIZED_STEEL_PANEL_SHAFT_PENETRATION =
            BLOCKS.register("galvanized_steel_panel_shaft_penetration",
                    () -> new IndustrialSteelPanelShaftPenetrationBlock(
                            BlockBehaviour.Properties.ofFullCopy(INDUSTRIAL_STEEL_PANEL_SHAFT_PENETRATION.get()), GALVANIZED_STEEL_PANEL));

    public static final DeferredBlock<AirDuctBlock> AIR_DUCT =
            registerBlockWithItem(
                    "air_duct",
                    () -> new AirDuctBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.NETHERITE_BLOCK)
                                    .requiresCorrectToolForDrops()
                    ),
                    BlockItem::new
            );




    public static final DeferredBlock<AirVentBlock> AIR_VENT =
            registerBlockWithItem(
                    "air_vent",
                    () -> new AirVentBlock(BlockBehaviour.Properties.ofFullCopy(AIR_DUCT.get()).noOcclusion()),
                    BlockItem::new
            );

    public static final DeferredBlock<AirIntakeBlock> AIR_INTAKE =
            registerBlockWithItem(
                    "air_intake",
                    () -> new AirIntakeBlock(BlockBehaviour.Properties.ofFullCopy(AIR_DUCT.get()).noOcclusion()),
                    BlockItem::new
            );

    public static final DeferredBlock<ControlBoxBlock> CONTROL_BOX =
            registerBlockWithItem("control_box", () -> new ControlBoxBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                            .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredBlock<IndividualCableBlock> INDIVIDUAL_CONTROL_CABLE =
            BLOCKS.register("individual_control_cable", () -> new IndividualCableBlock(
                    BlockBehaviour.Properties.of().strength(.5F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<CableTrayBlock> CABLE_TRAY =
            registerBlockWithItem(
                    "cable_tray",
                    () -> new CableTrayBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.METAL)
                                    .strength(3.5F, 6.0F)
                                    .sound(SoundType.METAL)
                                    .requiresCorrectToolForDrops()
                                    .noOcclusion()
                    )
            );


    public static final DeferredBlock<PlankedPlanksBlock> ACACIA_PLANKED_PLANKS =
            registerPlankedPlanks("acacia_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> BAMBOO_PLANKED_PLANKS =
            registerPlankedPlanks("bamboo_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> BIRCH_PLANKED_PLANKS =
            registerPlankedPlanks("birch_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> CHERRY_PLANKED_PLANKS =
            registerPlankedPlanks("cherry_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> CRIMSON_PLANKED_PLANKS =
            registerPlankedPlanks("crimson_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> DARKOAK_PLANKED_PLANKS =
            registerPlankedPlanks("darkoak_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> JUNGLE_PLANKED_PLANKS =
            registerPlankedPlanks("jungle_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> MANGROVE_PLANKED_PLANKS =
            registerPlankedPlanks("mangrove_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> OAK_PLANKED_PLANKS =
            registerPlankedPlanks("oak_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> SPRUCE_PLANKED_PLANKS =
            registerPlankedPlanks("spruce_planked_planks");

    public static final DeferredBlock<PlankedPlanksBlock> WARPED_PLANKED_PLANKS =
            registerPlankedPlanks("warped_planked_planks");

    public static final DeferredBlock<PlankedPlanksPanelBlock> ACACIA_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(ACACIA_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> BAMBOO_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(BAMBOO_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> BIRCH_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(BIRCH_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> CHERRY_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(CHERRY_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> CRIMSON_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(CRIMSON_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> DARKOAK_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(DARKOAK_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> JUNGLE_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(JUNGLE_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> MANGROVE_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(MANGROVE_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> OAK_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(OAK_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> SPRUCE_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(SPRUCE_PLANKED_PLANKS);

    public static final DeferredBlock<PlankedPlanksPanelBlock> WARPED_PLANKED_PLANKS_PANEL =
            registerPlankedPlanksPanel(WARPED_PLANKED_PLANKS);


    public static final DeferredBlock<SinglePlankBlock> ACACIA_SINGLE_PLANK =
            registerSinglePlank("acacia_single_plank", () -> ModBlocks.ACACIA_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> BAMBOO_SINGLE_PLANK =
            registerSinglePlank("bamboo_single_plank", () -> ModBlocks.BAMBOO_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> BIRCH_SINGLE_PLANK =
            registerSinglePlank("birch_single_plank", () -> ModBlocks.BIRCH_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> CHERRY_SINGLE_PLANK =
            registerSinglePlank("cherry_single_plank", () -> ModBlocks.CHERRY_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> CRIMSON_SINGLE_PLANK =
            registerSinglePlank("crimson_single_plank", () -> ModBlocks.CRIMSON_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> DARKOAK_SINGLE_PLANK =
            registerSinglePlank("darkoak_single_plank", () -> ModBlocks.DARKOAK_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> JUNGLE_SINGLE_PLANK =
            registerSinglePlank("jungle_single_plank", () -> ModBlocks.JUNGLE_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> MANGROVE_SINGLE_PLANK =
            registerSinglePlank("mangrove_single_plank", () -> ModBlocks.MANGROVE_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> OAK_SINGLE_PLANK =
            registerSinglePlank("oak_single_plank", () -> ModBlocks.OAK_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> SPRUCE_SINGLE_PLANK =
            registerSinglePlank("spruce_single_plank", () -> ModBlocks.SPRUCE_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<SinglePlankBlock> WARPED_SINGLE_PLANK =
            registerSinglePlank("warped_single_plank", () -> ModBlocks.WARPED_PLANKED_DIRT_PATH.get());

    public static final DeferredBlock<PlankedDirtPathBlock> ACACIA_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("acacia_planked_dirt_path", ACACIA_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> BAMBOO_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("bamboo_planked_dirt_path", BAMBOO_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> BIRCH_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("birch_planked_dirt_path", BIRCH_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> CHERRY_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("cherry_planked_dirt_path", CHERRY_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> CRIMSON_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("crimson_planked_dirt_path", CRIMSON_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> DARKOAK_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("darkoak_planked_dirt_path", DARKOAK_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> JUNGLE_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("jungle_planked_dirt_path", JUNGLE_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> MANGROVE_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("mangrove_planked_dirt_path", MANGROVE_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> OAK_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("oak_planked_dirt_path", OAK_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> SPRUCE_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("spruce_planked_dirt_path", SPRUCE_SINGLE_PLANK);

    public static final DeferredBlock<PlankedDirtPathBlock> WARPED_PLANKED_DIRT_PATH =
            registerPlankedDirtPath("warped_planked_dirt_path", WARPED_SINGLE_PLANK);


    private ModBlocks() {
    }

    private static Map<String, DeferredBlock<WoodenBeamBlock>> registerWoodenBeams() {
        Map<String, DeferredBlock<WoodenBeamBlock>> registered = new LinkedHashMap<>();
        for (WoodenBeamMaterial.Variant variant : WoodenBeamMaterial.allVariants()) {
            DeferredBlock<WoodenBeamBlock> block = registerBlockWithItem(
                    variant.registryName(),
                    () -> new WoodenBeamBlock(
                            structuralTimberProperties(variant).dynamicShape(),
                            new StrutModelType(
                                    ResourceLocation.fromNamespaceAndPath(
                                            CreateIndustrialDetails.MOD_ID,
                                            variant.segmentModelPath()
                                    ),
                                    variant.capTexture(),
                                    8,
                                    8
                            ),
                            variant.fireSpreadSpeed(),
                            variant.flammability()
                    ),
                    WoodenBeamBlockItem::new
            );
            registered.put(variant.registryName(), block);
        }
        return Collections.unmodifiableMap(registered);
    }

    private static Map<String, DeferredBlock<WoodenPostBlock>> registerWoodenPosts() {
        Map<String, DeferredBlock<WoodenPostBlock>> registered = new LinkedHashMap<>();
        for (WoodenBeamMaterial.Variant variant : WoodenBeamMaterial.allVariants()) {
            String registryName = variant.postRegistryName();
            DeferredBlock<WoodenPostBlock> block = registerBlockWithItem(
                    registryName,
                    () -> new WoodenPostBlock(
                            structuralTimberProperties(variant),
                            variant.fireSpreadSpeed(),
                            variant.flammability()
                    ),
                    WoodenPostBlockItem::new
            );
            registered.put(registryName, block);
        }
        return Collections.unmodifiableMap(registered);
    }

    private static BlockBehaviour.Properties structuralTimberProperties(WoodenBeamMaterial.Variant variant) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .mapColor(variant.mapColor())
                .instrument(NoteBlockInstrument.BASS)
                .strength(variant.destroyTime(), variant.explosionResistance())
                .sound(variant.sound())
                .noOcclusion();
        return variant.ignitedByLava() ? properties.ignitedByLava() : properties;
    }

    private static DeferredBlock<PlankedPlanksBlock> registerPlankedPlanks(String name) {
        return registerBlockWithItem(name, () -> new PlankedPlanksBlock(plankedPlanksProperties()), BlockItem::new);
    }

    private static DeferredBlock<PlankedPlanksPanelBlock> registerPlankedPlanksPanel(
            DeferredBlock<PlankedPlanksBlock> plankedPlanks
    ) {
        String name = plankedPlanks.getId().getPath() + "_panel";
        return registerBlockWithItem(name, () -> new PlankedPlanksPanelBlock(plankedPlanksProperties()));
    }

    private static BlockBehaviour.Properties plankedPlanksProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion();
    }


    private static DeferredBlock<SinglePlankBlock> registerSinglePlank(String name, Supplier<PlankedDirtPathBlock> path) {
        return registerBlockWithItem(
                name,
                () -> new SinglePlankBlock(
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
                                .noOcclusion()
                ),
                (block, properties) -> new SinglePlankBlockItem(block, properties, path)
        );
    }

    private static DeferredBlock<PlankedDirtPathBlock> registerPlankedDirtPath(
            String name, Supplier<SinglePlankBlock> plank
    ) {
        return BLOCKS.register(name, () -> new PlankedDirtPathBlock(plank.get(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT_PATH).noOcclusion()));
    }

    private static <T extends Block> DeferredBlock<T> registerBlockWithItem(
            String name,
            Supplier<? extends T> blockFactory
    ) {
        DeferredBlock<T> block = BLOCKS.register(name, blockFactory);
        ModItems.registerBlockItem(name, block);

        return block;
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
