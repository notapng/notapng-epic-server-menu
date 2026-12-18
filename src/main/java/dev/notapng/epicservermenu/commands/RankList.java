package dev.notapng.epicservermenu.commands;

import com.nexomc.nexo.NexoPlugin;
import com.nexomc.nexo.glyphs.GlyphTag;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.group.GroupManager;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.PrefixNode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

final class RankList {
    private static final Pattern GLYPH_TAG = Pattern.compile("<glyph:([a-z0-9_./-]+)(?::[^<>]+)?>");
    private static final MiniMessage GLYPH_PARSER = MiniMessage.builder().tags(TagResolver.empty()).build();

    private RankList() {
    }

    static Component render(JavaPlugin plugin, CommandSender sender, GroupManager groups, String label,
            List<String> names) {
        if (sender instanceof Player player && !names.isEmpty()
                && plugin.getServer().getPluginManager().isPluginEnabled("Nexo")) {
            try {
                var fonts = NexoPlugin.instance().fontManager();
                return render(label, names, name -> globalPrefix(groups.getGroup(name)), (id, tag) -> {
                    var glyph = fonts.glyphFromID(id);
                    return glyph != null && glyph.hasPermission(player)
                            ? GLYPH_PARSER.deserialize(tag, player, GlyphTag.INSTANCE.getRESOLVER()) : null;
                });
            } catch (LinkageError failure) {
                plugin.getLogger().log(Level.WARNING, "/rank list: Die Nexo-Glyph-API ist nicht kompatibel.", failure);
            }
        }
        return Component.text(label + (names.isEmpty() ? "keine" : String.join(", ", names)), NamedTextColor.GRAY);
    }

    static Component render(String label, List<String> names, Function<String, String> prefixByName,
            BiFunction<String, String, Component> renderGlyph) {
        var message = Component.text().append(Component.text(label, NamedTextColor.GRAY));
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                message.append(Component.text(", ", NamedTextColor.GRAY));
            }
            String name = names.get(i);
            String prefix = prefixByName.apply(name);
            var matcher = GLYPH_TAG.matcher(prefix == null ? "" : prefix);
            String glyphId = matcher.find() ? matcher.group(1) : null;
            Component glyph = glyphId == null ? null : renderGlyph.apply(glyphId, matcher.group());
            String packGlyphId = RankPackImport.glyphId(name);
            if (glyph == null && !packGlyphId.equals(glyphId)) {
                glyph = renderGlyph.apply(packGlyphId, "<glyph:" + packGlyphId + ">");
            }
            if (glyph != null) {
                message.append(glyph).append(Component.space());
            }
            message.append(Component.text(name, NamedTextColor.GRAY));
        }
        return message.build();
    }

    private static String globalPrefix(Group group) {
        if (group == null) {
            return null;
        }
        return group.data().toCollection().stream()
                .filter(NodeType.PREFIX::matches)
                .map(NodeType.PREFIX::cast)
                .filter(node -> node.getValue() && !node.hasExpired() && node.getContexts().isEmpty())
                .max(Comparator.comparingInt(PrefixNode::getPriority))
                .map(PrefixNode::getMetaValue)
                .orElse(null);
    }
}
