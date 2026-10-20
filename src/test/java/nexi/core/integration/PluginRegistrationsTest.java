package nexi.core.integration;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PluginRegistrationsTest {
    private static final class Registry {
        private final List<String> entries = new ArrayList<>();
        private boolean closed;
        void add(String value) { if (this.closed) throw new IllegalStateException(); this.entries.add(value); }
    }

    @Test void failureDiscardsPartialPluginAndContinuesInOrder() {
        var created = new ArrayList<Registry>();
        var failures = new ArrayList<String>();
        var committed = PluginRegistrations.build(List.of("first", "broken", "last"), () -> {
            var registry = new Registry();
            created.add(registry);
            return registry;
        }, (plugin, registry) -> {
            registry.add(plugin);
            if (plugin.equals("broken")) throw new IllegalArgumentException("broken callback");
        }, registry -> registry.closed = true, (plugin, exception) -> failures.add(plugin));
        assertEquals(List.of("first", "last"), committed.stream().flatMap(registry -> registry.entries.stream()).toList());
        assertEquals(List.of("broken"), failures);
        assertTrue(created.stream().allMatch(registry -> registry.closed));
        assertThrows(IllegalStateException.class, () -> created.get(1).add("late"));
        assertThrows(UnsupportedOperationException.class, committed::clear);
    }

    @Test void missingOptionalApiDoesNotDisableOtherPlugins() {
        var failures = new ArrayList<Throwable>();
        var committed = PluginRegistrations.build(List.of("missing", "working"), ArrayList<String>::new,
                (plugin, registry) -> {
                    if (plugin.equals("missing")) throw new NoClassDefFoundError("OptionalModApi");
                    registry.add(plugin);
                }, registry -> {}, (plugin, exception) -> failures.add(exception));
        assertEquals(List.of(List.of("working")), committed);
        assertInstanceOf(NoClassDefFoundError.class, failures.getFirst());
    }
}
