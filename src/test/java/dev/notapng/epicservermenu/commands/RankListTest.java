package dev.notapng.epicservermenu.commands;

import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankListTest {
    @Test
    void showsTheConfiguredGlyphBeforeTheGroupNameAndKeepsItsFont() {
        Component badge = Component.text("\uE001").font(Key.key("rankpack", "badges"));

        Component list = RankList.render("Verfügbare Gruppen: ", List.of("admin"),
                name -> "<red><glyph:custom_admin:2> ", (id, tag) -> {
                    assertEquals("custom_admin", id);
                    assertEquals("<glyph:custom_admin:2>", tag);
                    return badge;
                });

        assertTrue(list.children().contains(badge));
        assertEquals("Verfügbare Gruppen: \uE001 admin", PlainTextComponentSerializer.plainText().serialize(list));
    }

    @Test
    void usesThePackGlyphIfNeededAndLeavesUnknownGlyphsOut() {
        var prefixes = Map.of("vip_plus", "&aVIP+", "member", "<glyph:missing>");
        var glyphs = Map.of("rank_vip_plus", Component.text("\uE002").font(Key.key("rankpack", "badges")));

        Component list = RankList.render("Direkte Gruppen von Alex: ", List.of("vip_plus", "member"),
                prefixes::get, (id, tag) -> glyphs.get(id));

        assertEquals("Direkte Gruppen von Alex: \uE002 vip_plus, member",
                PlainTextComponentSerializer.plainText().serialize(list));
    }
}
