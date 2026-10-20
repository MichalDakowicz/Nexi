package nexi.core.search;

import java.util.List;
import java.util.Locale;

/**
 * Search reads detached strings so tooltip callbacks and registry objects never escape onto an algorithm's
 * execution path. Normalizing once also avoids repeating allocations for every keystroke and item.
 */
public record SearchDocument(String id, String name, String modName, List<String> tags, List<String> tooltip,
        List<String> aliases) {
    public SearchDocument(String id, String name, String modName, List<String> tags, List<String> tooltip) {
        this(id, name, modName, tags, tooltip, List.of());
    }
    public SearchDocument {
        id = normalize(id);
        name = normalize(name);
        modName = normalize(modName);
        tags = tags.stream().map(SearchDocument::normalize).toList();
        tooltip = tooltip.stream().map(SearchDocument::normalize).toList();
        aliases = aliases.stream().map(SearchDocument::normalize).toList();
    }

    public String namespace() {
        int separator = this.id.indexOf(':');
        return separator < 0 ? this.id : this.id.substring(0, separator);
    }

    static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
