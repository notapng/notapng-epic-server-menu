package dev.notapng.epicservermenu.gui;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/** Draws emerald chest-screen textures pixel-aligned to the vanilla slot grid. */
public final class MenuTextureRenderer {

    static final int OUTLINE = 0x020806;
    static final int BACKGROUND_TOP = 0x0F2E23;
    static final int BACKGROUND_BOTTOM = 0x06140E;
    static final int HEADER_START = 0x064E3B;
    static final int HEADER_END = 0x0E9F6E;
    static final int FRAME = 0x34D399;
    static final int CARD_TOP = 0x15412F;
    static final int CARD_BOTTOM = 0x0D2D21;
    static final int CARD_BORDER = 0x226F53;
    static final int CARD_SHINE = 0x2E8F6A;
    static final int ACTIVE_TOP = 0x1F8A61;
    static final int ACTIVE_BOTTOM = 0x135F43;
    static final int ACCENT = 0x34D399;
    static final int ACCENT_LIGHT = 0xA7F3D0;
    static final int WELL_FILL = 0x06120D;
    static final int WELL_SHADOW = 0x020705;
    static final int WELL_LIGHT = 0x2F6B55;
    static final int TEXT = 0xECFDF5;
    static final int MUTED = 0x6FCFA6;
    static final int TEXT_SHADOW = 0x03110B;
    static final int DANGER_TOP = 0x6B1D1D;
    static final int DANGER_BOTTOM = 0x431111;
    static final int DANGER_BORDER = 0xDC2626;
    static final int DANGER_TEXT = 0xFCA5A5;
    static final int LABEL_STRIP = 0xD1FAE5;
    static final int TRACK_FILL = 0x03100A;

    private MenuTextureRenderer() {
    }

    public static BufferedImage render(MenuTexture texture) {
        int width = MenuTexture.WIDTH;
        int height = texture.height();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setPaint(new GradientPaint(0, 0, new Color(BACKGROUND_TOP), 0, height, new Color(BACKGROUND_BOTTOM)));
            g.fillRect(0, 0, width, height);
            g.setPaint(new GradientPaint(0, 0, new Color(HEADER_START), width, 0, new Color(HEADER_END)));
            g.fillRect(1, 1, width - 2, 15);
            fill(g, ACCENT, 1, 16, width - 2, 1);

            for (MenuTexture.Element element : texture.elements()) {
                switch (element) {
                    case MenuTexture.Card card -> card(g, Area.of(card.fromSlot(), card.toSlot()),
                            card.highlighted() ? ACCENT : CARD_BORDER, CARD_TOP, CARD_BOTTOM);
                    case MenuTexture.Well well -> well(g, MenuTexture.cellX(well.slot()), MenuTexture.cellY(well.slot()));
                    case MenuTexture.Label label -> label(image, label);
                    case MenuTexture.Tab tab -> tab(g, image, tab);
                    case MenuTexture.CloseTab close -> closeTab(g, image, close.slot());
                    case MenuTexture.Track track -> track(g, track);
                    case MenuTexture.Divider divider -> divider(g, divider);
                }
            }

            int inventoryTop = 17 + texture.rows() * 18;
            fill(g, CARD_BORDER, 2, inventoryTop, width - 4, 1);
            fill(g, LABEL_STRIP, 6, inventoryTop + 2, 56, 10);
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 9; column++) {
                    well(g, 7 + column * 18, inventoryTop + 13 + row * 18);
                }
            }
            for (int column = 0; column < 9; column++) {
                well(g, 7 + column * 18, inventoryTop + 71);
            }

            g.setColor(new Color(FRAME));
            g.drawRect(1, 1, width - 3, height - 3);
            g.setColor(new Color(OUTLINE));
            g.drawRect(0, 0, width - 1, height - 1);
        } finally {
            g.dispose();
        }
        return image;
    }

    public static byte[] renderPng(MenuTexture texture) {
        return png(render(texture));
    }

    static byte[] png(BufferedImage image) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Pixel bounds (inclusive) of the slot cells between two slots. */
    private record Area(int x0, int y0, int x1, int y1) {
        static Area of(int fromSlot, int toSlot) {
            int left = Math.min(fromSlot % 9, toSlot % 9);
            int right = Math.max(fromSlot % 9, toSlot % 9);
            int top = Math.min(fromSlot / 9, toSlot / 9);
            int bottom = Math.max(fromSlot / 9, toSlot / 9);
            return new Area(7 + left * 18, 17 + top * 18, 7 + right * 18 + 17, 17 + bottom * 18 + 17);
        }

        int width() {
            return x1 - x0 + 1;
        }

        int height() {
            return y1 - y0 + 1;
        }
    }

    private static void card(Graphics2D g, Area area, int border, int top, int bottom) {
        g.setColor(new Color(OUTLINE));
        g.drawRect(area.x0(), area.y0(), area.width() - 1, area.height() - 1);
        g.setColor(new Color(border));
        g.drawRect(area.x0() + 1, area.y0() + 1, area.width() - 3, area.height() - 3);
        g.setPaint(new GradientPaint(0, area.y0() + 2, new Color(top), 0, area.y1() - 2, new Color(bottom)));
        g.fillRect(area.x0() + 2, area.y0() + 2, area.width() - 4, area.height() - 4);
        fill(g, blend(top, 0xFFFFFF, 0.12), area.x0() + 2, area.y0() + 2, area.width() - 4, 1);
    }

    private static void well(Graphics2D g, int x, int y) {
        fill(g, WELL_SHADOW, x, y, 17, 1);
        fill(g, WELL_SHADOW, x, y, 1, 17);
        fill(g, WELL_LIGHT, x + 1, y + 17, 17, 1);
        fill(g, WELL_LIGHT, x + 17, y + 1, 1, 17);
        fill(g, WELL_FILL, x + 1, y + 1, 16, 16);
    }

    private static void label(BufferedImage image, MenuTexture.Label label) {
        Area area = Area.of(label.fromSlot(), label.toSlot());
        int x = area.x0() + (area.width() - PixelFont.width(label.text())) / 2;
        int y = area.y0() + label.offsetY();
        PixelFont.draw(image, x, y, label.text(), color(label.tone()), TEXT_SHADOW);
    }

    private static void tab(Graphics2D g, BufferedImage image, MenuTexture.Tab tab) {
        Area area = Area.of(tab.fromSlot(), tab.toSlot());
        if (tab.active()) {
            card(g, area, ACCENT, ACTIVE_TOP, ACTIVE_BOTTOM);
            fill(g, ACCENT_LIGHT, area.x0() + 2, area.y1() - 2, area.width() - 4, 1);
        } else {
            card(g, area, CARD_BORDER, CARD_BOTTOM, blend(CARD_BOTTOM, OUTLINE, 0.4));
        }
        int x = area.x0() + (area.width() - PixelFont.width(tab.label())) / 2;
        PixelFont.draw(image, x, area.y0() + 6, tab.label(), tab.active() ? TEXT : MUTED, TEXT_SHADOW);
    }

    private static void closeTab(Graphics2D g, BufferedImage image, int slot) {
        Area area = Area.of(slot, slot);
        card(g, area, DANGER_BORDER, DANGER_TOP, DANGER_BOTTOM);
        int left = area.x0() + 6;
        int top = area.y0() + 6;
        for (int i = 0; i < 6; i++) {
            image.setRGB(left + i + 1, top + i + 1, 0xFF000000 | TEXT_SHADOW);
            image.setRGB(left + 5 - i + 1, top + i + 1, 0xFF000000 | TEXT_SHADOW);
        }
        for (int i = 0; i < 6; i++) {
            image.setRGB(left + i, top + i, 0xFF000000 | DANGER_TEXT);
            image.setRGB(left + 5 - i, top + i, 0xFF000000 | DANGER_TEXT);
        }
    }

    private static void track(Graphics2D g, MenuTexture.Track track) {
        Area area = Area.of(track.fromSlot(), track.toSlot());
        int y = area.y0() + 6;
        g.setColor(new Color(CARD_BORDER));
        g.drawRect(area.x0(), y - 1, area.width() - 1, 7);
        fill(g, TRACK_FILL, area.x0() + 1, y, area.width() - 2, 6);
    }

    private static void divider(Graphics2D g, MenuTexture.Divider divider) {
        Area area = Area.of(divider.fromSlot(), divider.toSlot());
        int x = area.x0() + 8;
        fill(g, OUTLINE, x, area.y0() + 3, 1, area.height() - 6);
        fill(g, CARD_BORDER, x + 1, area.y0() + 3, 1, area.height() - 6);
    }

    private static int color(MenuTexture.Tone tone) {
        return switch (tone) {
            case PRIMARY -> TEXT;
            case MUTED -> MUTED;
            case ACCENT -> ACCENT;
            case DANGER -> DANGER_TEXT;
        };
    }

    private static void fill(Graphics2D g, int rgb, int x, int y, int width, int height) {
        g.setColor(new Color(rgb));
        g.fillRect(x, y, width, height);
    }

    static int blend(int rgb, int other, double amount) {
        int red = (int) Math.round(((rgb >> 16) & 0xFF) * (1 - amount) + ((other >> 16) & 0xFF) * amount);
        int green = (int) Math.round(((rgb >> 8) & 0xFF) * (1 - amount) + ((other >> 8) & 0xFF) * amount);
        int blue = (int) Math.round((rgb & 0xFF) * (1 - amount) + (other & 0xFF) * amount);
        return (red << 16) | (green << 8) | blue;
    }
}
