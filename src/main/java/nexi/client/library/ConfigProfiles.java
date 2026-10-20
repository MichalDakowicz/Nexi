package nexi.client.library;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;
import nexi.Nexi;
import nexi.core.data.ConfigLayers;
import nexi.core.library.AtomicFile;

/** Opt-in global defaults; instance overrides win. Corrupt/future files stay untouched and unwritable. */
public final class ConfigProfiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path GLOBAL = Path.of(System.getProperty("user.home"), ".nexi", "client-defaults.json");
    private static final Path INSTANCE = FMLPaths.CONFIGDIR.get().resolve("nexi/client-overrides.json");
    private static JsonObject global = new JsonObject(), instance = new JsonObject();
    private static boolean globalWritable = true, instanceWritable = true;
    private ConfigProfiles() {}
    public static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener((ModConfigEvent.Loading event) -> {
            if (event.getConfig().getSpec() != LibraryConfig.SPEC) return;
            try { global = read(GLOBAL); } catch (Exception exception) { globalWritable = false; Nexi.LOGGER.error("NEXI global config preserved after load failure", exception); }
            try { instance = read(INSTANCE); } catch (Exception exception) { instanceWritable = false; Nexi.LOGGER.error("NEXI instance config preserved after load failure", exception); }
            apply();
        });
    }
    private static JsonObject read(Path path) throws java.io.IOException {
        return Files.exists(path) ? ConfigLayers.read(JsonParser.parseString(Files.readString(path)).getAsJsonObject()) : new JsonObject();
    }
    private static Map<String, ModConfigSpec.ConfigValue<?>> values() {
        Map<String, ModConfigSpec.ConfigValue<?>> result = new LinkedHashMap<>();
        for (var field : LibraryConfig.class.getFields()) try {
            if (field.get(null) instanceof ModConfigSpec.ConfigValue<?> value && value != LibraryConfig.GLOBAL_DEFAULTS) result.put(String.join(".", value.getPath()), value);
        } catch (ReflectiveOperationException exception) { throw new IllegalStateException(exception); }
        return result;
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void applyValue(ModConfigSpec.ConfigValue value, JsonElement raw) {
        Object current = value.get(); Object replacement;
        if (current instanceof Enum<?> enumeration) replacement = Enum.valueOf((Class) enumeration.getDeclaringClass(), raw.getAsString());
        else if (current instanceof Integer) replacement = raw.getAsBigDecimal().intValueExact();
        else if (current instanceof Boolean) { if (!raw.isJsonPrimitive() || !raw.getAsJsonPrimitive().isBoolean()) throw new IllegalArgumentException("Expected boolean"); replacement = raw.getAsBoolean(); }
        else return;
        var spec = (ModConfigSpec.ValueSpec) LibraryConfig.SPEC.getSpec().get(value.getPath());
        if (spec.test(replacement)) value.set(replacement);
        else throw new IllegalArgumentException("Invalid configuration value");
    }
    public static void apply() {
        if (!LibraryConfig.GLOBAL_DEFAULTS.get()) return;
        var base = new JsonObject(); values().forEach((key, value) -> base.add(key, GSON.toJsonTree(value.getDefault())));
        var resolved = ConfigLayers.resolve(base, global, instance);
        values().forEach((key, value) -> {
            try { applyValue(value, resolved.get(key)); }
            catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI skipped invalid configuration profile key {}", key, exception); }
        });
        nexi.client.recipe.RecipeCatalog.invalidate();
    }
    public static void changed(ModConfigSpec.ConfigValue<?> value) {
        if (value == LibraryConfig.GLOBAL_DEFAULTS) { apply(); return; }
        if (!LibraryConfig.GLOBAL_DEFAULTS.get() || !instanceWritable) return;
        instance.add(String.join(".", value.getPath()), GSON.toJsonTree(value.get())); save(INSTANCE, instance);
    }
    public static boolean exportGlobal() {
        if (!globalWritable) return false;
        var next = global.deepCopy(); values().forEach((key, value) -> next.add(key, GSON.toJsonTree(value.get())));
        if (!save(GLOBAL, next)) return false; global = next; return true;
    }
    public static boolean inheritAll() {
        if (!instanceWritable) return false;
        instance = new JsonObject(); if (!save(INSTANCE, instance)) return false; apply(); return true;
    }
    private static boolean save(Path path, JsonObject values) {
        try { AtomicFile.write(path, GSON.toJson(ConfigLayers.write(values))); return true; }
        catch (Exception exception) { Nexi.LOGGER.error("NEXI could not save configuration profile {}", path, exception); return false; }
    }
}
