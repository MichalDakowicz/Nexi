package nexi.client.library;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.Nexi;
import nexi.core.library.AtomicFile;
import nexi.core.library.RecipeDefaults;
import org.jspecify.annotations.Nullable;

/** Uses the active bookmark scope, but owns a separate file so no favorites migration is necessary. */
public final class SavedRecipeDefaults {
    private static final Map<Path, State> stores = new HashMap<>();
    private static @Nullable State active;
    private static int revision;

    private SavedRecipeDefaults() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> invalidate());
        NeoForge.EVENT_BUS.addListener((RecipesReceivedEvent event) -> invalidate());
    }

    public static void invalidate() {
        stores.values().forEach(state -> state.resolved = null);
        active = null;
        revision++;
    }

    public static int revision() { state(); return revision; }

    public static @Nullable String recipe(ItemStack output) {
        State state = state();
        if (state == null || output.isEmpty() || Minecraft.getInstance().level == null) return null;
        if (state.resolved == null) {
            state.resolved = new HashMap<>();
            var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            state.defaults.entries().forEach(preference -> {
                try {
                    ItemStack stack = ItemStack.CODEC.parse(ops, preference.output()).getOrThrow();
                    if (!stack.isEmpty()) state.resolved.put(ItemResource.of(stack), preference.recipe());
                } catch (RuntimeException exception) {
                    // Keep unresolved raw data for another mod set/world; it is not a reason to discard a preference.
                }
            });
        }
        String user = state.resolved.get(ItemResource.of(output));
        return user == null ? nexi.client.data.ViewerResources.defaultRecipe(output) : user;
    }

    public static boolean toggle(ItemStack output, String recipe) {
        return recipe.equals(recipe(output)) ? clear(output) : set(output, recipe);
    }

    public static boolean set(ItemStack output, String recipe) {
        State state = state();
        if (!writable(state) || output.isEmpty()) return false;
        try {
            var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            var json = ItemStack.CODEC.encodeStart(ops, output.copyWithCount(1)).getOrThrow();
            if (!state.defaults.replace(matching(state, output), json, recipe)) {
                message("screen.nexi.default_full");
                return false;
            }
            if (changed(state)) message("screen.nexi.default_set");
            return true;
        } catch (RuntimeException exception) {
            Nexi.LOGGER.warn("NEXI could not set a recipe default", exception);
            message("screen.nexi.default_failed");
            return false;
        }
    }

    public static boolean clear(ItemStack output) {
        State state = state();
        if (!writable(state) || output.isEmpty()) return false;
        var keys = matching(state, output);
        if (keys.isEmpty()) return false;
        keys.forEach(state.defaults::remove);
        if (changed(state)) message("screen.nexi.default_cleared");
        return true;
    }

    private static List<JsonElement> matching(State state, ItemStack output) {
        List<JsonElement> matches = new ArrayList<>();
        var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (var preference : state.defaults.entries()) {
            var json = preference.output();
            try {
                ItemStack saved = ItemStack.CODEC.parse(ops, json).getOrThrow();
                if (ItemStack.isSameItemSameComponents(saved, output)) matches.add(json);
            } catch (RuntimeException exception) {
                // Unavailable outputs remain serialized even when another preference changes.
            }
        }
        return matches;
    }

    private static boolean writable(@Nullable State state) {
        if (state == null || Minecraft.getInstance().level == null) return false;
        if (!state.writable) message("screen.nexi.default_load_failed");
        return state.writable;
    }

    private static boolean changed(State state) {
        state.resolved = null;
        revision++;
        try {
            AtomicFile.write(state.path, state.defaults.write());
            return true;
        } catch (Exception exception) {
            Nexi.LOGGER.error("NEXI could not save {}", state.path, exception);
            message("screen.nexi.default_write_failed");
            return false;
        }
    }

    private static @Nullable State state() {
        Path scope = SavedItems.scopePath();
        if (scope == null) return null;
        State replacement = stores.computeIfAbsent(scope.getParent().resolve("recipe-defaults").resolve(scope.getFileName()), path -> {
            var state = new State(path);
            if (Files.exists(path)) {
                try {
                    state.defaults.read(Files.readString(path));
                } catch (Exception exception) {
                    state.writable = false;
                    Nexi.LOGGER.error("NEXI could not load {}; leaving it untouched", path, exception);
                    message("screen.nexi.default_load_failed");
                }
            }
            return state;
        });
        if (active != replacement) {
            active = replacement;
            revision++;
        }
        return replacement;
    }

    private static void message(String key) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.translatable(key));
    }

    private static final class State {
        private final Path path;
        private final RecipeDefaults defaults = new RecipeDefaults(2048);
        private @Nullable Map<ItemResource, String> resolved;
        private boolean writable = true;
        private State(Path path) { this.path = path; }
    }
}
