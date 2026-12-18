package dev.notapng.epicservermenu.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.notapng.epicservermenu.features.MenuService;
import dev.notapng.epicservermenu.features.SigmaMenu;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NexoMenuAssetsTest {

    @Test
    void textureCoversTheChestScreenWithFixedGlyphAdvance() {
        BufferedImage image = MenuTextureRenderer.render(SigmaMenu.TEXTURE);

        assertEquals(MenuTexture.WIDTH, image.getWidth());
        assertEquals(114 + SigmaMenu.ROWS * 18, image.getHeight());
        // The rightmost column must be opaque so the glyph advance (and TITLE_SHIFT) stays 177px.
        assertEquals(0xFF, image.getRGB(MenuTexture.WIDTH - 1, image.getHeight() / 2) >>> 24);
        assertEquals(-169, MenuTexture.TITLE_SHIFT);
    }

    @Test
    void textureDrawsWellsAndLabelsOnlyWhereTheLayoutPlacesThem() {
        MenuTexture texture = new MenuTexture("test", "gui/test", 1, List.of(
                new MenuTexture.Well(0),
                MenuTexture.Label.centered(4, 8, "I", MenuTexture.Tone.PRIMARY)));
        BufferedImage image = MenuTextureRenderer.render(texture);
        int wellFill = 0xFF000000 | MenuTextureRenderer.WELL_FILL;
        int text = 0xFF000000 | MenuTextureRenderer.TEXT;

        assertEquals(wellFill, image.getRGB(MenuTexture.cellX(0) + 8, MenuTexture.cellY(0) + 8));
        assertNotEquals(wellFill, image.getRGB(MenuTexture.cellX(1) + 8, MenuTexture.cellY(1) + 8));
        // A one pixel wide "I" centered over columns 4-8 (90px wide, starting at x 79).
        assertEquals(text, image.getRGB(79 + 44, MenuTexture.cellY(4) + 6));
    }

    @Test
    void layoutsRejectElementsOutsideTheMenuAndUnknownCharacters() {
        assertThrows(IllegalArgumentException.class, () -> new MenuTexture("test", "gui/test", 1,
                List.of(new MenuTexture.Well(9))));
        assertThrows(IllegalArgumentException.class,
                () -> MenuTexture.Label.centered(0, 1, "€", MenuTexture.Tone.PRIMARY));
    }

    @Test
    void everyMenuLabelFitsIntoItsArea() {
        Set<String> glyphIds = new HashSet<>();
        for (MenuTexture texture : MenuService.textures()) {
            assertTrue(glyphIds.add(texture.glyphId()), texture.glyphId());
            for (MenuTexture.Element element : texture.elements()) {
                if (element instanceof MenuTexture.Label label) {
                    assertFits(texture, label.text(), label.fromSlot(), label.toSlot());
                } else if (element instanceof MenuTexture.Tab tab) {
                    assertFits(texture, tab.label(), tab.fromSlot(), tab.toSlot());
                }
            }
        }
    }

    private static void assertFits(MenuTexture texture, String text, int fromSlot, int toSlot) {
        int width = (toSlot % 9 - fromSlot % 9 + 1) * 18 - 2;
        assertTrue(PixelFont.width(text) <= width,
                () -> texture.glyphId() + ": \"" + text + "\" is wider than " + width + "px");
    }

    @Test
    void installWritesGlyphsTexturesAndIconsOnlyWhenTheyChange(@TempDir Path nexo) throws Exception {
        List<MenuTexture> textures = MenuService.textures();

        assertTrue(NexoMenuAssets.install(nexo, textures));
        String glyphs = Files.readString(nexo.resolve("glyphs").resolve(NexoMenuAssets.GLYPH_FILE));
        assertTrue(glyphs.contains("notapng_sigma_menu:\n  texture: notapng:gui/sigma_menu\n  ascent: 13\n  height: 222"));
        assertTrue(glyphs.contains("notapng_player_menu:"));
        assertTrue(glyphs.contains("notapng_profile_menu:"));
        Path assets = nexo.resolve("pack/assets/notapng");
        assertTrue(Files.isRegularFile(assets.resolve("textures/gui/player_list_menu.png")));
        assertTrue(Files.readString(assets.resolve("items/gui/blank.json")).contains("minecraft:empty"));
        assertTrue(Files.readString(assets.resolve("items/gui/toggle_on.json"))
                .contains("notapng:gui/icons/toggle_on"));
        assertTrue(Files.isRegularFile(assets.resolve("models/gui/icons/toggle_on.json")));
        assertTrue(Files.isRegularFile(assets.resolve("textures/item/gui/toggle_on.png")));
        assertFalse(Files.exists(assets.resolve("textures/item/gui/blank.png")));

        assertFalse(NexoMenuAssets.install(nexo, textures));
    }
}
