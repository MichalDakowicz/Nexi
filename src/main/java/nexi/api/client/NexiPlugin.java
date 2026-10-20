package nexi.api.client;

/** Client-only API v1. Discover through META-INF/services/nexi.api.client.NexiPlugin. */
public interface NexiPlugin {
    String id();
    default int order() { return 0; }
    default void initialize() {}
    /** Drop any registry/menu-dependent caches before the next registration revision or disconnect. */
    default void invalidate() {}
    /** Called on the client thread once per world/resource/recipe revision. Do not retain the registry. */
    void register(NexiRegistry registry);
}
