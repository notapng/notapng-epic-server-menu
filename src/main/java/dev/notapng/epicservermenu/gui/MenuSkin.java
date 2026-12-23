package dev.notapng.epicservermenu.gui;

import net.kyori.adventure.text.Component;

/** Menus use vanilla items even when Nexo is installed for rank glyphs. */
public final class MenuSkin {

    public record Look(boolean textured, Component title) {
    }

    public Look look(MenuTexture texture, Component fallbackTitle, Component texturedTitle) {
        return new Look(false, fallbackTitle);
    }
}
