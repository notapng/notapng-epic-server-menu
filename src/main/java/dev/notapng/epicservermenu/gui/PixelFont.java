package dev.notapng.epicservermenu.gui;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** A 5px tall bitmap font for labels baked into menu textures (upper case, digits and umlauts). */
public final class PixelFont {

    public static final int HEIGHT = 5;
    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    static {
        glyph('A', ".#./#.#/###/#.#/#.#");
        glyph('B', "##./#.#/##./#.#/##.");
        glyph('C', ".##/#../#../#../.##");
        glyph('D', "##./#.#/#.#/#.#/##.");
        glyph('E', "###/#../##./#../###");
        glyph('F', "###/#../##./#../#..");
        glyph('G', ".##/#../#.#/#.#/.##");
        glyph('H', "#.#/#.#/###/#.#/#.#");
        glyph('I', "#/#/#/#/#");
        glyph('J', "..#/..#/..#/#.#/.#.");
        glyph('K', "#.#/#.#/##./#.#/#.#");
        glyph('L', "#../#../#../#../###");
        glyph('M', "#...#/##.##/#.#.#/#...#/#...#");
        glyph('N', "#..#/##.#/#.##/#..#/#..#");
        glyph('O', ".#./#.#/#.#/#.#/.#.");
        glyph('P', "##./#.#/##./#../#..");
        glyph('Q', ".#./#.#/#.#/##./.##");
        glyph('R', "##./#.#/##./#.#/#.#");
        glyph('S', ".##/#../.#./..#/##.");
        glyph('T', "###/.#./.#./.#./.#.");
        glyph('U', "#.#/#.#/#.#/#.#/###");
        glyph('V', "#.#/#.#/#.#/#.#/.#.");
        glyph('W', "#...#/#...#/#.#.#/##.##/#...#");
        glyph('X', "#.#/#.#/.#./#.#/#.#");
        glyph('Y', "#.#/#.#/.#./.#./.#.");
        glyph('Z', "###/..#/.#./#../###");
        glyph('0', "###/#.#/#.#/#.#/###");
        glyph('1', ".#./##./.#./.#./###");
        glyph('2', "##./..#/.#./#../###");
        glyph('3', "##./..#/.#./..#/##.");
        glyph('4', "#.#/#.#/###/..#/..#");
        glyph('5', "###/#../##./..#/##.");
        glyph('6', ".##/#../###/#.#/###");
        glyph('7', "###/..#/.#./.#./.#.");
        glyph('8', "###/#.#/###/#.#/###");
        glyph('9', "###/#.#/###/..#/##.");
        glyph(' ', "../../../../..");
        glyph('-', ".../.../###/.../...");
        glyph('.', "././././#");
        glyph(':', "./#/./#/.");
        glyph('/', "..#/..#/.#./#../#..");
        glyph('!', "#/#/#/./#");
        glyph('?', "##./..#/.#./.../.#.");
        glyph('+', ".../.#./###/.#./...");
        glyph('%', "#.#/..#/.#./#../#.#");
        glyph('(', ".#/#./#./#./.#");
        glyph(')', "#./.#/.#/.#/#.");
        glyph('\'', "#/#/././.");
    }

    private PixelFont() {
    }

    private static void glyph(char character, String rows) {
        String[] split = rows.split("/");
        if (split.length != HEIGHT) {
            throw new IllegalStateException("Glyph " + character + " must have " + HEIGHT + " rows");
        }
        GLYPHS.put(character, split);
    }

    /** Width in pixels without trailing spacing. */
    public static int width(String text) {
        int width = 0;
        String upper = text.toUpperCase(Locale.ROOT);
        for (int i = 0; i < upper.length(); i++) {
            if (i > 0) {
                width++;
            }
            width += glyphOf(upper.charAt(i))[0].length();
        }
        return width;
    }

    /** Draws the text with its top-left corner at (x, y); umlaut dots sit two pixels above. */
    public static void draw(BufferedImage image, int x, int y, String text, int rgb, int shadowRgb) {
        paint(image, x + 1, y + 1, text, shadowRgb);
        paint(image, x, y, text, rgb);
    }

    private static void paint(BufferedImage image, int x, int y, String text, int rgb) {
        int argb = 0xFF000000 | rgb;
        int cursor = x;
        String upper = text.toUpperCase(Locale.ROOT);
        for (int i = 0; i < upper.length(); i++) {
            char character = upper.charAt(i);
            String[] rows = glyphOf(character);
            int glyphWidth = rows[0].length();
            for (int row = 0; row < HEIGHT; row++) {
                for (int column = 0; column < glyphWidth; column++) {
                    if (rows[row].charAt(column) == '#') {
                        set(image, cursor + column, y + row, argb);
                    }
                }
            }
            if (base(character) != character) {
                set(image, cursor, y - 2, argb);
                set(image, cursor + glyphWidth - 1, y - 2, argb);
            }
            cursor += glyphWidth + 1;
        }
    }

    private static String[] glyphOf(char character) {
        String[] glyph = GLYPHS.get(base(character));
        if (glyph == null) {
            throw new IllegalArgumentException("PixelFont cannot draw '" + character + "'");
        }
        return glyph;
    }

    private static char base(char character) {
        return switch (character) {
            case 'Ä' -> 'A';
            case 'Ö' -> 'O';
            case 'Ü' -> 'U';
            default -> character;
        };
    }

    private static void set(BufferedImage image, int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < image.getWidth() && y < image.getHeight()) {
            image.setRGB(x, y, argb);
        }
    }
}
