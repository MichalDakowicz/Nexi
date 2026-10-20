package nexi.core.recipe;

import java.util.function.BiPredicate;

/** An unconfigured index entry opens variant pages; configured queries retain exact resource identity. */
public final class VariantQuery {
    private VariantQuery() {}
    public static <T> boolean matches(T output, T query, T defaultValue,
            BiPredicate<T, T> sameType, BiPredicate<T, T> sameResource) {
        return sameType.test(output, query) && (sameResource.test(output, query) || sameResource.test(query, defaultValue));
    }
}
