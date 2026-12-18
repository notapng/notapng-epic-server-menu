package dev.notapng.epicservermenu.gui;

import java.util.List;

/**
 * Describes the Nexo background texture of a chest menu as a list of elements laid out on the vanilla
 * slot grid. The texture covers the whole chest screen (menu and player inventory).
 */
public record MenuTexture(String glyphId, String texturePath, int rows, List<Element> elements) {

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
        elements = List.copyOf(elements);
        for (Element element : elements) {
            for (int slot : element.slots()) {
                if (slot < 0 || slot >= rows * 9) {
                    throw new IllegalArgumentException("Element " + element + " lies outside the menu");
                }
            }
        }
    }

    public int height() {
        return 114 + rows * 18;
    }

    public String textureKey() {
        return NAMESPACE + ":" + texturePath;
    }

    /** Left pixel of a slot cell (including its 1px frame). */
    public static int cellX(int slot) {
        return 7 + (slot % 9) * 18;
    }

    /** Top pixel of a slot cell (including its 1px frame). */
    public static int cellY(int slot) {
        return 17 + (slot / 9) * 18;
    }

    public enum Tone {
        PRIMARY, MUTED, ACCENT, DANGER
    }

    public sealed interface Element permits Card, Well, Label, Tab, CloseTab, Track, Divider {

        /** Slots that anchor the element; used to validate the layout. */
        List<Integer> slots();
    }

    /** A raised panel spanning the rectangle between two slots. */
    public record Card(int fromSlot, int toSlot, boolean highlighted) implements Element {
        @Override
        public List<Integer> slots() {
            return List.of(fromSlot, toSlot);
        }
    }

    /** A recessed vanilla-style slot frame. */
    public record Well(int slot) implements Element {
        @Override
        public List<Integer> slots() {
            return List.of(slot);
        }
    }

    /** Pixel-font text centered over the columns of two slots, {@code offsetY} pixels below the row top. */
    public record Label(int fromSlot, int toSlot, int offsetY, String text, Tone tone) implements Element {
        public Label {
            PixelFont.width(text);
        }

        /** A single line vertically centered in the row. */
        public static Label centered(int fromSlot, int toSlot, String text, Tone tone) {
            return new Label(fromSlot, toSlot, 6, text, tone);
        }

        @Override
        public List<Integer> slots() {
            return List.of(fromSlot, toSlot);
        }
    }

    /** A navigation tab; the active tab is drawn raised and lit. */
    public record Tab(int fromSlot, int toSlot, String label, boolean active) implements Element {
        public Tab {
            PixelFont.width(label);
        }

        @Override
        public List<Integer> slots() {
            return List.of(fromSlot, toSlot);
        }
    }

    public record CloseTab(int slot) implements Element {
        @Override
        public List<Integer> slots() {
            return List.of(slot);
        }
    }

    /** The groove of a progress bar; segment items fill it. */
    public record Track(int fromSlot, int toSlot) implements Element {
        @Override
        public List<Integer> slots() {
            return List.of(fromSlot, toSlot);
        }
    }

    /** A vertical line through the middle of a column between two slots. */
    public record Divider(int fromSlot, int toSlot) implements Element {
        @Override
        public List<Integer> slots() {
            return List.of(fromSlot, toSlot);
        }
    }
}
