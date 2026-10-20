package nexi.client.library;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.Nexi;
import nexi.core.library.AtomicFile;
import nexi.core.library.ItemJournal;
import nexi.core.library.LibraryScope;
import nexi.core.library.SavedLibraryData;
import nexi.core.ingredient.IngredientValue;
import nexi.client.ingredient.Ingredients;
import org.jspecify.annotations.Nullable;

/** Stores serialized stacks, retaining entries that cannot resolve in the current world's registry. */
public final class SavedItems {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<Path, State> stores = new HashMap<>();
    private static @Nullable State current;
    private static int revision;

    private SavedItems() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SavedItems::logout);
        NeoForge.EVENT_BUS.addListener(SavedItems::reload);
    }

    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        flushHistory();
        // Raw JSON may survive a connection, but decoded stacks/registry holders must not.
        stores.values().forEach(state -> state.decoded.clear());
        current = null;
        revision++;
    }

    private static void reload(RecipesReceivedEvent event) {
        invalidate();
    }

    public static void invalidate() {
        stores.values().forEach(state -> state.decoded.clear());
        revision++;
    }

    public static void enterScreen() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        String scope = "shared";
        if (LibraryConfig.FAVORITES_SCOPE.get() == LibraryConfig.Scope.WORLD_SERVER) {
            var server = client.getSingleplayerServer();
            if (server != null) {
                scope = LibraryScope.world(server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString());
            } else if (client.getCurrentServer() != null) {
                scope = LibraryScope.server(client.getCurrentServer().ip);
            } else if (client.getConnection() != null) {
                scope = LibraryScope.server(client.getConnection().getConnection().getRemoteAddress().toString());
            } else {
                return;
            }
        }
        Path path = FMLPaths.CONFIGDIR.get().resolve("nexi/bookmarks").resolve(scope + ".json");
        State replacement = stores.computeIfAbsent(path, SavedItems::load);
        if (current != replacement) {
            current = replacement;
            nexi.client.catalog.ItemCatalog.invalidate();
            revision++;
        }
    }

    public static int revision() { return revision; }

    static @Nullable Path scopePath() { return current == null ? null : current.path; }

    public static List<Display> entries(boolean recent) {
        return entries(recent ? 1 : 0);
    }

    public static List<Display> entries(int source) {
        if (current == null || Minecraft.getInstance().level == null) {
            return List.of();
        }
        List<Display> entries = new ArrayList<>();
        for (Entry entry : source == 3 ? current.crafted.recent()
                : source == 1 ? current.journal.recent() : current.journal.favorites()) {
            var value = current.decoded.computeIfAbsent(entry, SavedItems::decode);
            value.ifPresent(ingredient -> entries.add(Display.of(ingredient, entry.recipe(), entry.uses())));
        }
        return List.copyOf(entries);
    }

    public static int sidebarSource() { return current == null ? 0 : current.sidebarSource; }

    public static void sidebarSource(int source) {
        if (current == null || !current.writable || source < 0 || source > 4) return;
        current.sidebarSource = source;
        save(current);
    }

    public static @Nullable Path scopeIdentity() { return scopePath(); }

    public static void moveFavorite(Display entry, @Nullable Display before, boolean remove) {
        if (current == null || !current.writable || entry.planned() != null) return;
        try {
            Entry encoded = encode(entry.value(), entry.recipe(), false);
            if (remove) current.journal.removeFavorite(encoded);
            else if (!current.journal.insertBefore(encoded, before == null || before.planned() != null ? null
                    : encode(before.value(), before.recipe(), false))) {
                message("screen.nexi.favorites_full");
                return;
            }
            current.trimDecoded();
            revision++;
            save(current);
        } catch (RuntimeException exception) {
            Nexi.LOGGER.warn("NEXI could not move this favorite", exception);
            message("screen.nexi.favorite_failed");
        }
    }

    public static void crafted(ItemStack stack, @Nullable String recipe) {
        enterScreen();
        if (current == null || !current.writable || stack.isEmpty()) return;
        try {
            current.crafted.remember(encode(stack, recipe, false));
            current.trimDecoded();
            revision++;
            // A native bulk craft can emit 64 result hooks in one tick. Coalesce disk writes, not history.
            if (current.dirtySince == 0) current.dirtySince = System.nanoTime();
        } catch (RuntimeException exception) {
            Nexi.LOGGER.warn("NEXI could not record craft history", exception);
        }
    }

    public static void flushHistory() {
        for (State state : stores.values()) {
            if (state.dirtySince != 0) save(state);
        }
    }

    public static void tickHistory() {
        long now = System.nanoTime();
        for (State state : stores.values()) {
            if (state.dirtySince != 0 && now - state.dirtySince >= 250_000_000L) save(state);
        }
    }

    public static void toggle(ItemStack stack, @Nullable String recipe) {
        updateFavorite(stack, recipe, false);
    }

    public static void addFavorite(ItemStack stack, @Nullable String recipe) {
        updateFavorite(stack, recipe, true);
    }

    public static void toggle(IngredientValue value, @Nullable String recipe) { updateFavorite(value, recipe, false); }
    public static void addFavorite(IngredientValue value, @Nullable String recipe) { updateFavorite(value, recipe, true); }

    private static void updateFavorite(IngredientValue value, @Nullable String recipe, boolean addOnly) {
        if (current == null || !Ingredients.available(value)) return;
        if (!current.writable) { message("screen.nexi.saved_load_failed"); return; }
        try { toggleEncoded(encode(value, recipe, false), addOnly); }
        catch (RuntimeException exception) {
            Nexi.LOGGER.warn("NEXI could not bookmark this ingredient", exception);
            message("screen.nexi.favorite_failed");
        }
    }

    private static void updateFavorite(ItemStack stack, @Nullable String recipe, boolean addOnly) {
        if (current == null || stack.isEmpty()) {
            return;
        }
        if (!current.writable) {
            message("screen.nexi.saved_load_failed");
            return;
        }
        try {
            toggleEncoded(encode(stack, recipe, false), addOnly);
        } catch (Exception exception) {
            Nexi.LOGGER.warn("NEXI could not bookmark this item", exception);
            message("screen.nexi.favorite_failed");
        }
    }

    private static void toggleEncoded(Entry entry, boolean addOnly) {
        if (addOnly && current.journal.favorites().stream().anyMatch(entry::same)) return;
        var result = current.journal.toggle(entry);
        if (result == ItemJournal.Toggle.FULL) { message("screen.nexi.favorites_full"); return; }
        revision++;
        current.trimDecoded();
        if (save(current)) message(result == ItemJournal.Toggle.ADDED ? "screen.nexi.favorite_added" : "screen.nexi.favorite_removed");
    }

    public static void remember(IngredientValue value, boolean uses, @Nullable String recipe) {
        if (current == null || !current.writable) return;
        try {
            current.journal.remember(encode(value, recipe, uses));
            current.trimDecoded();
            revision++;
            save(current);
        } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not record ingredient lookup", exception); }
    }

    public static void remember(ItemStack stack, boolean uses, @Nullable String recipe) {
        if (current == null || !current.writable || stack.isEmpty()) {
            return;
        }
        try {
            current.journal.remember(encode(stack, recipe, uses));
            current.trimDecoded();
            revision++;
            save(current);
        } catch (Exception exception) {
            Nexi.LOGGER.warn("NEXI could not record this lookup", exception);
        }
    }

    private static Entry encode(ItemStack stack, @Nullable String recipe, boolean uses) {
        var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        JsonElement json = ItemStack.CODEC.encodeStart(ops, stack.copyWithCount(1)).getOrThrow();
        return new Entry(json, recipe != null && !recipe.startsWith("book/") ? recipe : null, uses);
    }

    private static Entry encode(IngredientValue value, @Nullable String recipe, boolean uses) {
        if (value.type().equals(IngredientValue.ITEM)) return encode(Ingredients.asItem(value), recipe, uses);
        return new Entry(value.write(), recipe != null && !recipe.startsWith("book/") ? recipe : null, uses);
    }

    private static java.util.Optional<IngredientValue> decode(Entry entry) {
        try {
            IngredientValue value = IngredientValue.read(entry.stack());
            return Ingredients.available(value) ? java.util.Optional.of(value) : java.util.Optional.empty();
        } catch (Exception exception) {
            // Keep the serialized entry. A different world/mod set may resolve it later; saving unrelated
            // favorites must never erase its components merely because this registry lacks the item.
            return java.util.Optional.empty();
        }
    }

    private static State load(Path path) {
        State state = new State(path);
        if (!Files.exists(path)) {
            return state;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            var data = SavedLibraryData.read(root);
            List<Entry> favorites = parse(data.favorites());
            List<Entry> recent = parse(data.recent());
            state.journal.restore(favorites, recent);
            List<Entry> crafted = parse(data.crafted());
            state.crafted.restore(List.of(), crafted);
            state.sidebarSource = data.sidebarSource();
        } catch (Exception exception) {
            state.writable = false;
            Nexi.LOGGER.error("NEXI could not load {}; leaving the existing file untouched", path, exception);
            message("screen.nexi.saved_load_failed");
        }
        return state;
    }

    private static List<Entry> parse(JsonArray array) {
        List<Entry> entries = new ArrayList<>();
        for (JsonElement element : array) {
            JsonObject object = element.getAsJsonObject();
            JsonElement stack = object.get("stack");
            if (stack == null || !stack.isJsonObject()) {
                throw new IllegalArgumentException("Invalid saved stack");
            }
            entries.add(new Entry(stack.deepCopy(), object.has("recipe") ? object.get("recipe").getAsString() : null,
                    object.has("uses") && object.get("uses").getAsBoolean()));
        }
        return entries;
    }

    private static JsonArray serialize(List<Entry> entries) {
        JsonArray array = new JsonArray();
        for (Entry entry : entries) {
            JsonObject json = new JsonObject();
            json.add("stack", entry.stack());
            if (entry.recipe() != null) {
                json.addProperty("recipe", entry.recipe());
            }
            json.addProperty("uses", entry.uses());
            array.add(json);
        }
        return array;
    }

    private static boolean save(State state) {
        try {
            JsonObject root = new SavedLibraryData(serialize(state.journal.favorites()), serialize(state.journal.recent()),
                    serialize(state.crafted.recent()), state.sidebarSource).write();
            AtomicFile.write(state.path, GSON.toJson(root));
            state.dirtySince = 0;
            return true;
        } catch (Exception exception) {
            Nexi.LOGGER.error("NEXI could not save {}", state.path, exception);
            message("screen.nexi.saved_write_failed");
            state.dirtySince = 0;
            return false;
        }
    }

    private static void message(String key) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.translatable(key));
        }
    }

    private record Entry(JsonElement stack, @Nullable String recipe, boolean uses) {
        private boolean same(Entry other) {
            return this.stack.equals(other.stack) && Objects.equals(this.recipe, other.recipe);
        }
    }

    private static final class State {
        private final Path path;
        private final ItemJournal<Entry> journal = new ItemJournal<>(Entry::same, 2048, 128);
        private final ItemJournal<Entry> crafted = new ItemJournal<>(Entry::same, 1, 128);
        private final Map<Entry, java.util.Optional<IngredientValue>> decoded = new HashMap<>();
        private boolean writable = true;
        private int sidebarSource;
        private long dirtySince;
        private State(Path path) { this.path = path; }
        private void trimDecoded() {
            var retained = new java.util.HashSet<>(this.journal.favorites());
            retained.addAll(this.journal.recent());
            retained.addAll(this.crafted.recent());
            this.decoded.keySet().retainAll(retained);
        }
    }

    public record Display(ItemStack stack, @Nullable String recipe, boolean uses,
            nexi.core.recipe.CraftingPlanEntries.@Nullable Entry<net.neoforged.neoforge.transfer.item.ItemResource> planned,
            @Nullable IngredientValue ingredient) {
        public Display(ItemStack stack, @Nullable String recipe, boolean uses) { this(stack, recipe, uses, null); }
        public Display(ItemStack stack, @Nullable String recipe, boolean uses,
                nexi.core.recipe.CraftingPlanEntries.@Nullable Entry<net.neoforged.neoforge.transfer.item.ItemResource> planned) {
            this(stack, recipe, uses, planned, null);
        }
        public static Display of(IngredientValue value, @Nullable String recipe, boolean uses) {
            return new Display(Ingredients.asItem(value), recipe, uses, null, value.type().equals(IngredientValue.ITEM) ? null : value);
        }
        public IngredientValue value() { return this.ingredient == null ? Ingredients.item(this.stack) : this.ingredient; }
    }
}
