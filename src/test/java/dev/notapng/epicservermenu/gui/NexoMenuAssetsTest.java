package dev.notapng.epicservermenu.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.notapng.epicservermenu.features.PlayerMenu;
import dev.notapng.epicservermenu.features.SigmaMenu;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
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
    void textureDrawsSlotFramesOnlyWhereTheMenuUsesSlots() {
        MenuTexture texture = new MenuTexture("test", "gui/test", 1, Set.of(0), Set.of(),
                MenuTexture.Palette.VIOLET);
        BufferedImage image = MenuTextureRenderer.render(texture);
        int slotFill = 0xFF000000 | texture.palette().slotFill();

        assertEquals(slotFill, image.getRGB(8 + 8, 18 + 8));
        assertFalse(slotFill == image.getRGB(8 + 18 + 8, 18 + 8));
    }

    @Test
    void installWritesGlyphsAndTexturesOnlyWhenTheyChange(@TempDir Path nexo) throws Exception {
        List<MenuTexture> textures = List.of(SigmaMenu.TEXTURE, PlayerMenu.TEXTURE);

        assertTrue(NexoMenuAssets.install(nexo, textures));
        String glyphs = Files.readString(nexo.resolve("glyphs").resolve(NexoMenuAssets.GLYPH_FILE));
        assertTrue(glyphs.contains("notapng_sigma_menu:\n  texture: notapng:gui/sigma_menu\n  ascent: 13\n  height: 222"));
        assertTrue(glyphs.contains("notapng_player_menu:"));
        assertTrue(Files.isRegularFile(
                nexo.resolve("pack/assets/notapng/textures/gui/player_menu.png")));

        assertFalse(NexoMenuAssets.install(nexo, textures));
    }
}
