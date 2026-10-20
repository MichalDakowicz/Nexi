package nexi.client.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.Nexi;
import nexi.api.client.RecipeWidgets;
import nexi.client.ingredient.Ingredients;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.recipe.CostFraction;
import nexi.core.recipe.GeneratedRecipeId;
import nexi.core.recipe.MobLootSummary.Drop;
import nexi.core.recipe.ProcessingFacts.Notice;
import nexi.core.recipe.RecipeGrid;
import nexi.network.MobLootPayload;
import nexi.client.recipe.RecipeView.Ingredient;

/** Loot is informational: probabilities depend on entity state, tool, killer, luck and server hooks. */
public final class MobDropRecipes {
    private static Map<String, List<Drop>> current = Map.of();
    private static Map<String, List<Drop>> receiving;
    private static net.minecraft.network.Connection connection;
    private static net.minecraft.network.Connection receivingConnection;
    private static int receivedDrops;
    private MobDropRecipes() {}
    public static void register(IEventBus bus) {
        bus.addListener(MobDropRecipes::payloads);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            current = Map.of(); receiving = null; connection = null; receivingConnection = null; receivedDrops = 0;
        });
    }
    private static void payloads(RegisterClientPayloadHandlersEvent event) {
        event.register(MobLootPayload.TYPE, (payload, context) -> {
            var client = Minecraft.getInstance();
            if (client.getConnection() == null || client.getConnection().getConnection() != context.connection()) return;
            if (payload.reset()) {
                receiving = new LinkedHashMap<>(); receivedDrops = 0; receivingConnection = context.connection();
            }
            if (receiving == null || receivingConnection != context.connection()) return;
            if (!payload.entity().isEmpty()) {
                try {
                    Identifier.parse(payload.entity());
                    var entries = JsonParser.parseString(payload.json()).getAsJsonArray();
                    if (receiving.size() >= 4096 || entries.size() > 16 || receivedDrops + entries.size() > 32768) { receiving = null; return; }
                    var drops = receiving.computeIfAbsent(payload.entity(), key -> new ArrayList<>());
                    for (var entry : entries) {
                        var object = entry.getAsJsonObject();
                        String id = object.get("id").getAsString(); Identifier.parse(id);
                        String details = object.get("details").getAsString();
                        if (details.length() > 2048 || drops.size() >= 512) continue;
                        drops.add(new Drop(id, object.get("tag").getAsBoolean(), details, object.has("smelt") && object.get("smelt").getAsBoolean())); receivedDrops++;
                    }
                } catch (RuntimeException exception) {
                    receiving = null; Nexi.LOGGER.warn("NEXI rejected malformed mob loot summary", exception); return;
                }
            }
            if (payload.complete()) {
                var snapshot = new LinkedHashMap<String, List<Drop>>();
                receiving.forEach((id, drops) -> snapshot.put(id, List.copyOf(drops)));
                current = Map.copyOf(snapshot); connection = context.connection(); receiving = null; receivingConnection = null;
                RecipeCatalog.invalidate();
            }
        });
    }
    static List<RecipeView> build(net.minecraft.world.item.crafting.RecipeMap recipes) {
        var client = Minecraft.getInstance();
        if (client.getConnection() == null || connection != client.getConnection().getConnection()) return List.of();
        var result = new ArrayList<RecipeView>();
        current.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            try { pages(result, entry.getKey(), entry.getValue(), recipes); }
            catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not display mob drops {}", entry.getKey(), exception); }
        });
        return List.copyOf(result);
    }
    private static void pages(List<RecipeView> result, String id, List<Drop> drops, net.minecraft.world.item.crafting.RecipeMap recipes) {
        var entity = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id));
        if (entity.isEmpty()) return;
        var egg = SpawnEggItem.byId(entity.get()).map(holder -> holder.value().getDefaultInstance()).orElse(ItemStack.EMPTY);
        var input = exact(egg);
        var resolved = new ArrayList<Ingredient>();
        var facts = new ArrayList<Drop>();
        for (var drop : drops) {
            Ingredient output = drop.tag() ? Ingredient.typed(List.of(Ingredients.tag(false, drop.id(), CostFraction.ONE)))
                    : BuiltInRegistries.ITEM.getOptional(Identifier.parse(drop.id()))
                        .map(item -> exact(item.getDefaultInstance())).orElse(Ingredient.EMPTY);
            if (!output.empty()) { resolved.add(output); facts.add(drop); }
            if (drop.smelt()) for (var raw : output.stacks()) {
                var inputStack = new net.minecraft.world.item.crafting.SingleRecipeInput(raw);
                recipes.getRecipesFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, inputStack, Minecraft.getInstance().level).findFirst().ifPresent(holder -> {
                    var cooked = holder.value().assemble(inputStack);
                    if (!cooked.isEmpty() && !ItemStack.isSameItemSameComponents(raw, cooked)) {
                        resolved.add(exact(cooked.copyWithCount(1)));
                        facts.add(new Drop(drop.id(), false, "Smelted variant under the table's smelting conditions.\n" + drop.details()));
                    }
                });
            }
        }
        for (int start = 0; start < resolved.size(); start += 24) {
            var widgets = new ArrayList<RecipeWidgets.Widget>();
            if (!input.empty()) widgets.add(new RecipeWidgets.Slot(new Bounds(0, 0, 18, 18), input, false, 0));
            widgets.add(new RecipeWidgets.Text(new Bounds(22, 0, 122, 20), entity.get().getDescription(), 0xFFFFFFFF));
            JsonArray identity = new JsonArray();
            for (int index = start; index < Math.min(start + 24, resolved.size()); index++) {
                var output = resolved.get(index); var drop = facts.get(index);
                int cell = index - start;
                var bounds = new Bounds(cell % 8 * 18, 24 + cell / 8 * 18, 18, 18);
                widgets.add(new RecipeWidgets.Slot(bounds, output, true, -1));
                var lines = new ArrayList<Component>();
                var value = output.valueAt(0);
                if (value != null) lines.addAll(Ingredients.tooltip(value));
                lines.add(Component.translatable("screen.nexi.mob_drop_possible"));
                for (var line : drop.details().split("\n")) lines.add(Component.literal(line));
                lines.add(Component.translatable("screen.nexi.mob_drop_modifiers"));
                widgets.add(new RecipeWidgets.Region(bounds, lines, button -> false));
                var encoded = new com.google.gson.JsonObject(); encoded.addProperty("item", drop.id());
                encoded.addProperty("tag", drop.tag()); encoded.addProperty("details", drop.details());
                if (value != null) encoded.add("shown", value.write()); identity.add(encoded);
            }
            var pageIdentity = new com.google.gson.JsonObject(); pageIdentity.addProperty("entity", id); pageIdentity.addProperty("page", start / 24); pageIdentity.add("drops", identity);
            String key = GeneratedRecipeId.of("mob-drops", pageIdentity);
            result.add(new RecipeView(key, RecipeView.Kind.MOB_DROPS, input.empty() ? List.of() : List.of(input), Ingredient.EMPTY,
                    resolved.get(start), Ingredient.EMPTY, new RecipeGrid(1, 1, input.empty() ? 0 : 1, true), 0, 0,
                    input.accepts(), null, new Notice("screen.nexi.mob_drop_possible", true,
                    "Server entity loot: " + id + "; native loot conditions/functions retained; global loot modifiers are runtime-only."))
                    .withWidgets(new RecipeWidgets.Layout(144, 24 + (Math.min(24, resolved.size() - start) + 7) / 8 * 18, widgets)));
        }
    }
    private static Ingredient exact(ItemStack stack) {
        return stack.isEmpty() ? Ingredient.EMPTY : new Ingredient(List.of(stack), candidate -> ItemStack.isSameItemSameComponents(stack, candidate));
    }
}
