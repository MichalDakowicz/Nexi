package nexi.core.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A failed plugin never publishes partial registrations; every builder closes, including retained builders. */
public final class PluginRegistrations {
    private PluginRegistrations() {}

    public static <P, R> List<R> build(List<P> plugins, Supplier<R> builder, BiConsumer<P, R> register,
            Consumer<R> close, BiConsumer<P, Throwable> failure) {
        List<R> committed = new ArrayList<>();
        for (P plugin : plugins) {
            R registry = builder.get();
            try {
                try { register.accept(plugin, registry); }
                finally { close.accept(registry); }
                committed.add(registry);
            } catch (RuntimeException | LinkageError exception) { failure.accept(plugin, exception); }
        }
        return List.copyOf(committed);
    }
}
