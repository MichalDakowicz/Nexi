package nexi.core.recipe;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/** Explicit recipe components must match; unrelated user-added components do not hide the base recipe. */
public final class ComponentRequirements {
    private ComponentRequirements() {}

    public static <K> boolean matches(Iterable<? extends Map.Entry<K, ? extends Optional<?>>> requirements,
            Function<K, ?> actual) {
        for (var entry : requirements) {
            if (!Objects.equals(entry.getValue().orElse(null), actual.apply(entry.getKey()))) {
                return false;
            }
        }
        return true;
    }
}
