package dev.notapng.epicservermenu.gui;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/** Draws chest-screen background textures pixel-aligned to the vanilla slot grid. */
public final class MenuTextureRenderer {

    private static final int OUTLINE = 0x07040C;
    private static final int SLOT_SHADOW = 0x05030A;

    private MenuTextureRenderer() {
    }

    public static BufferedImage render(MenuTexture texture) {
        int width = MenuTexture.WIDTH;
        int height = texture.height();
        MenuTexture.Palette palette = texture.palette();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setPaint(new GradientPaint(0, 0, new Color(palette.backgroundTop()),
                    0, height, new Color(palette.backgroundBottom())));
            g.fillRect(0, 0, width, height);

            g.setPaint(new GradientPaint(0, 0, new Color(palette.headerStart()),
                    width, 0, new Color(palette.headerEnd())));
            g.fillRect(1, 1, width - 2, 15);
            line(g, palette.accent(), 1, 16, width - 2, 16);

            int footerY = 17 + (texture.rows() - 1) * 18;
            if (texture.rows() > 2) {
                g.setColor(withAlpha(palette.backgroundBottom(), 200));
                g.fillRect(2, footerY, width - 4, 18);
            }

            g.setColor(new Color(palette.border()));
            for (int slot : texture.highlightedSlots()) {
                g.drawRect(6 + (slot % 9) * 18, 16 + (slot / 9) * 18, 19, 19);
            }
            for (int slot : texture.framedSlots()) {
                slotFrame(g, palette, 7 + (slot % 9) * 18, 17 + (slot / 9) * 18);
            }

            int inventoryTop = 17 + texture.rows() * 18;
            line(g, palette.border(), 2, inventoryTop, width - 3, inventoryTop);
            g.setColor(new Color(palette.labelStrip()));
            g.fillRect(6, inventoryTop + 2, 56, 10);
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 9; column++) {
                    slotFrame(g, palette, 7 + column * 18, inventoryTop + 13 + row * 18);
                }
            }
            for (int column = 0; column < 9; column++) {
                slotFrame(g, palette, 7 + column * 18, inventoryTop + 71);
            }

            g.setColor(new Color(palette.border()));
            g.drawRect(1, 1, width - 3, height - 3);
            g.setColor(new Color(OUTLINE));
            g.drawRect(0, 0, width - 1, height - 1);
        } finally {
            g.dispose();
        }
        return image;
    }

    public static byte[] renderPng(MenuTexture texture) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(render(texture), "png", out);
            return out.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static void slotFrame(Graphics2D g, MenuTexture.Palette palette, int x, int y) {
        g.setColor(new Color(SLOT_SHADOW));
        g.fillRect(x, y, 17, 1);
        g.fillRect(x, y, 1, 17);
        g.setColor(new Color(palette.slotLight()));
        g.fillRect(x + 1, y + 17, 17, 1);
        g.fillRect(x + 17, y + 1, 1, 17);
        g.setColor(new Color(palette.slotFill()));
        g.fillRect(x + 1, y + 1, 16, 16);
    }

    private static void line(Graphics2D g, int rgb, int x1, int y1, int x2, int y2) {
        g.setColor(new Color(rgb));
        g.drawLine(x1, y1, x2, y2);
    }

    private static Color withAlpha(int rgb, int alpha) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, alpha);
    }
}
