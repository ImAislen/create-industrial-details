package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.aislen.createindustrialdetails.registry.ModBlocks;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

public enum TrussMaterial {
    INDUSTRIAL_STEEL(() -> ModBlocks.INDUSTRIAL_STEEL_TRUSS_BLOCK.get(), () -> ModBlocks.TRUSS_PIPE.get(),
            () -> ModBlocks.TRUSS_GLASS_PIPE.get(), () -> ModBlocks.TRUSS_SHAFT.get()),
    GALVANIZED_STEEL(() -> ModBlocks.GALVANIZED_STEEL_TRUSS_BLOCK.get(), () -> ModBlocks.GALVANIZED_TRUSS_PIPE.get(),
            () -> ModBlocks.GALVANIZED_TRUSS_GLASS_PIPE.get(), () -> ModBlocks.GALVANIZED_TRUSS_SHAFT.get());

    private final Supplier<Block> frame;
    private final Supplier<Block> pipe;
    private final Supplier<Block> glassPipe;
    private final Supplier<Block> shaft;

    TrussMaterial(Supplier<Block> frame, Supplier<Block> pipe, Supplier<Block> glassPipe, Supplier<Block> shaft) {
        this.frame = frame;
        this.pipe = pipe;
        this.glassPipe = glassPipe;
        this.shaft = shaft;
    }

    public Block frame() { return frame.get(); }
    public Block pipe() { return pipe.get(); }
    public Block glassPipe() { return glassPipe.get(); }
    public Block shaft() { return shaft.get(); }
}
