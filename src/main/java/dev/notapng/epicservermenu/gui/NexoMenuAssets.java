package dev.notapng.epicservermenu.gui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Writes the menu glyphs, their generated textures and the menu item models into the Nexo data folder. */
public final class NexoMenuAssets {

    public static final String GLYPH_FILE = "notapng-epic-server-menu.yml";

    private NexoMenuAssets() {
    }

    /** @return {@code true} if a file was created or changed, so Nexo has to reload its pack. */
    public static boolean install(Path nexoFolder, List<MenuTexture> textures) throws IOException {
        boolean changed = write(nexoFolder.resolve("glyphs").resolve(GLYPH_FILE),
                glyphConfig(textures).getBytes(StandardCharsets.UTF_8));
        Path assets = nexoFolder.resolve("pack").resolve("assets").resolve(MenuTexture.NAMESPACE);
        for (MenuTexture texture : textures) {
            changed |= write(assets.resolve("textures").resolve(texture.texturePath() + ".png"),
                    MenuTextureRenderer.renderPng(texture));
        }
        for (MenuIcon icon : MenuIcon.values()) {
            changed |= write(assets.resolve("items").resolve("gui").resolve(icon.id() + ".json"),
                    icon.itemDefinition().getBytes(StandardCharsets.UTF_8));
            if (icon.hasTexture()) {
                changed |= write(assets.resolve("models").resolve("gui").resolve("icons").resolve(icon.id() + ".json"),
                        icon.model().getBytes(StandardCharsets.UTF_8));
                changed |= write(assets.resolve("textures").resolve("item").resolve("gui").resolve(icon.id() + ".png"),
                        MenuTextureRenderer.png(icon.render()));
            }
        }
        return changed;
    }

    static String glyphConfig(List<MenuTexture> textures) {
        StringBuilder yaml = new StringBuilder()
                .append("# Automatisch erzeugt von notapng-epic-server-menu.\n")
                .append("# Eigene Texturen: in config.yml menu.nexo.install-assets auf false setzen.\n");
        for (MenuTexture texture : textures) {
            yaml.append(texture.glyphId()).append(":\n")
                    .append("  texture: ").append(texture.textureKey()).append('\n')
                    .append("  ascent: ").append(MenuTexture.ASCENT).append('\n')
                    .append("  height: ").append(texture.height()).append('\n');
        }
        return yaml.toString();
    }

    private static boolean write(Path file, byte[] content) throws IOException {
        if (Files.isRegularFile(file) && Arrays.equals(Files.readAllBytes(file), content)) {
            return false;
        }
        Files.createDirectories(file.getParent());
        Files.write(file, content);
        return true;
    }
}
