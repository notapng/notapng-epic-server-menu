package dev.notapng.epicservermenu.gui;

import java.awt.image.BufferedImage;
import java.util.Locale;
import org.bukkit.NamespacedKey;

/**
 * Item models generated into the Nexo pack. They are only applied while the menu texture is active,
 * because clients without the pack would show a missing-model cube.
 */
public enum MenuIcon {
    /** Renders nothing, so the texture underneath becomes the button. */
    BLANK,
    TOGGLE_ON,
    TOGGLE_OFF,
    ARROW_LEFT,
    ARROW_RIGHT,
    BAR_FULL;

    private static final int SIZE = 16;
    private static final int OUTLINE = 0xFF022C22;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The {@code item_model} component value, e.g. {@code notapng:gui/toggle_on}. */
    public NamespacedKey key() {
        return new NamespacedKey(MenuTexture.NAMESPACE, "gui/" + id());
    }

    /** Item definition under {@code assets/notapng/items/gui/}. */
    String itemDefinition() {
        if (this == BLANK) {
            return "{\"model\":{\"type\":\"minecraft:empty\"}}\n";
        }
        return "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + MenuTexture.NAMESPACE + ":gui/icons/" + id()
                + "\"}}\n";
    }

    /** Model under {@code assets/notapng/models/gui/icons/}; textures must live in {@code item/} for the atlas. */
    String model() {
        return "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + MenuTexture.NAMESPACE
                + ":item/gui/" + id() + "\"}}\n";
    }

    boolean hasTexture() {
        return this != BLANK;
    }

    BufferedImage render() {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        switch (this) {
            case TOGGLE_ON -> toggle(image, 0xFF22C55E, 0xFF86EFAC, 0xFF15803D, true);
            case TOGGLE_OFF -> toggle(image, 0xFF7F1D1D, 0xFFB45353, 0xFF4C1010, false);
            case ARROW_LEFT -> arrow(image, true);
            case ARROW_RIGHT -> arrow(image, false);
            case BAR_FULL -> {
                rect(image, 0, 5, 16, 6, 0xFF22C55E);
                rect(image, 0, 5, 16, 1, 0xFF86EFAC);
                rect(image, 0, 10, 16, 1, 0xFF15803D);
            }
            case BLANK -> {
            }
        }
        return image;
    }

    private static void toggle(BufferedImage image, int fill, int light, int dark, boolean on) {
        roundedRect(image, 0, 3, 16, 10, OUTLINE);
        roundedRect(image, 1, 4, 14, 8, fill);
        rect(image, 2, 4, 12, 1, light);
        rect(image, 2, 11, 12, 1, dark);
        int knobX = on ? 8 : 2;
        roundedRect(image, knobX, 4, 6, 8, OUTLINE);
        roundedRect(image, knobX + 1, 5, 4, 6, on ? 0xFFF0FDF4 : 0xFFD4D4D8);
        rect(image, knobX + 1, 10, 4, 1, on ? 0xFFBBF7D0 : 0xFF9CA3AF);
    }

    private static void arrow(BufferedImage image, boolean left) {
        int[][] shape = new int[SIZE][SIZE];
        for (int x = 3; x <= 8; x++) {
            for (int y = 6; y <= 9; y++) {
                shape[x][y] = 1;
            }
        }
        for (int i = 0; i <= 5; i++) {
            for (int y = 2 + i; y <= 13 - i; y++) {
                shape[8 + i][y] = 1;
            }
        }
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                if (shape[x][y] == 1) {
                    int px = left ? SIZE - 1 - x : x;
                    plot(image, px, y + 1, OUTLINE);
                }
            }
        }
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                if (shape[x][y] == 1) {
                    int px = left ? SIZE - 1 - x : x;
                    plot(image, px, y, y <= 7 ? 0xFF6EE7B7 : 0xFF10B981);
                }
            }
        }
    }

    private static void roundedRect(BufferedImage image, int x, int y, int width, int height, int argb) {
        for (int px = x; px < x + width; px++) {
            for (int py = y; py < y + height; py++) {
                boolean cornerX = px == x || px == x + width - 1;
                boolean cornerY = py == y || py == y + height - 1;
                if (!(cornerX && cornerY)) {
                    plot(image, px, py, argb);
                }
            }
        }
    }

    private static void rect(BufferedImage image, int x, int y, int width, int height, int argb) {
        for (int px = x; px < x + width; px++) {
            for (int py = y; py < y + height; py++) {
                plot(image, px, py, argb);
            }
        }
    }

    private static void plot(BufferedImage image, int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) {
            image.setRGB(x, y, argb);
        }
    }
}
