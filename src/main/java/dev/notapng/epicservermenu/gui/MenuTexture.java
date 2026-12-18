package dev.notapng.epicservermenu.gui;

import java.util.Set;

/**
 * Describes the Nexo background texture of a chest menu. The texture covers the whole chest screen
 * (menu and player inventory), so its frames must match the slots the menu actually uses.
 */
public record MenuTexture(String glyphId, String texturePath, int rows, Set<Integer> framedSlots,
        Set<Integer> highlightedSlots, Palette palette) {

    public static final String NAMESPACE = "notapng";
    public static final int WIDTH = 176;
    /** Puts the top edge of the glyph on the top edge of the chest screen (title baseline sits 13px down). */
    public static final int ASCENT = 13;
    /** The chest title starts 8px from the left edge of the screen. */
    public static final int LEFT_SHIFT = -8;
    /** Moves the cursor back to the regular title position after the glyph (advance = width + 1). */
    public static final int TITLE_SHIFT = -(WIDTH + 1) - LEFT_SHIFT;

    public MenuTexture {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("rows must be between 1 and 6");
        }
        framedSlots = Set.copyOf(framedSlots);
        highlightedSlots = Set.copyOf(highlightedSlots);
    }

    public int height() {
        return 114 + rows * 18;
    }

    public String textureKey() {
        return NAMESPACE + ":" + texturePath;
    }

    public record Palette(int backgroundTop, int backgroundBottom, int headerStart, int headerEnd,
            int border, int accent, int slotFill, int slotLight, int labelStrip) {

        public static final Palette VIOLET = new Palette(
                0x24143A, 0x150C24, 0x4C1D95, 0x7C3AED, 0x8B5CF6, 0xC4B5FD, 0x120A1E, 0x5B4A75, 0xDDD6FE);
        public static final Palette EMERALD = new Palette(
                0x0F2A22, 0x08180F, 0x065F46, 0x10B981, 0x34D399, 0xA7F3D0, 0x07140E, 0x2F6B55, 0xD1FAE5);
    }
}
