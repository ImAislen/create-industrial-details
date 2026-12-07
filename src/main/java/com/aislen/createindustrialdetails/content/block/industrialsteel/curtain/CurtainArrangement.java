package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

public enum CurtainArrangement {
    SPACED("spaced", .8),
    STANDARD("standard", 1),
    OVERLAPPING("overlapping", 1.2);

    private final String id;
    final double width;

    CurtainArrangement(String id, double width) {
        this.id = id;
        this.width = width;
    }

    public String id() { return id; }

    static CurtainArrangement fromId(String id) {
        for (var arrangement : values()) if (arrangement.id.equals(id)) return arrangement;
        return STANDARD;
    }
}
