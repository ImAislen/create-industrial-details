package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

enum CurtainCollection {
    LEFT, CENTRE, RIGHT;

    String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    static CurtainCollection parse(String id) {
        for (var direction : values()) if (direction.id().equals(id)) return direction;
        return null;
    }
}
