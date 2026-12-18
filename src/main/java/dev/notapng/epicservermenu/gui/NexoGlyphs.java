package dev.notapng.epicservermenu.gui;

import com.nexomc.nexo.NexoPlugin;
import com.nexomc.nexo.glyphs.ShiftTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

/** The only class touching the Nexo API; load it only while Nexo is enabled. */
final class NexoGlyphs {

    private static final MiniMessage SHIFT_PARSER = MiniMessage.builder()
            .tags(ShiftTag.INSTANCE.getRESOLVER())
            .build();

    private NexoGlyphs() {
    }

    static Component backgroundTitle(MenuTexture texture, Component title) {
        var glyph = NexoPlugin.instance().fontManager().glyphFromID(texture.glyphId());
        if (glyph == null) {
            return null;
        }
        return Component.text()
                .append(shift(MenuTexture.LEFT_SHIFT))
                .append(glyph.glyphComponent())
                .append(shift(MenuTexture.TITLE_SHIFT))
                .append(title)
                .build();
    }

    private static Component shift(int pixels) {
        return SHIFT_PARSER.deserialize("<shift:" + pixels + ">");
    }
}
