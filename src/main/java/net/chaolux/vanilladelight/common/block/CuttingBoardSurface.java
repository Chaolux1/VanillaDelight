package net.chaolux.vanilladelight.common.block;

import java.util.Locale;

public enum CuttingBoardSurface {
    DEFAULT("default"),HORIZONTAL("horizontal"),VERTICAL("vertical"),SQUARES("squares"),HERRINGBONE("herringbone"),PATCHWORK("patchwork");
    private final String id;
    CuttingBoardSurface(String string) {
        this.id=string;
    }

    public String id() {
        return this.id;
    }

    public String translationKey() {
        return "surface.vanilladelight.modular_cutting_board." + this.id;
    }

    public CuttingBoardSurface previous(boolean value) {
        return values()[Math.floorMod(ordinal() + (value ? -1 : 1),values().length)];
    }

    public static CuttingBoardSurface boardSurface(String string) {
        if(string == null || string.isBlank()) return DEFAULT;
        String normalized=string.toLowerCase(Locale.ROOT);
        for (CuttingBoardSurface cuttingBoardSurface : values()) {
            if(cuttingBoardSurface.id.equals(normalized)) return cuttingBoardSurface;
        }
        return DEFAULT;
    }
}
