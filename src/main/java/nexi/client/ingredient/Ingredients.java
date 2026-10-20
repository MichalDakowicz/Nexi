package nexi.client.ingredient;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import nexi.Nexi;
import nexi.client.integration.NexiPlugins;
import nexi.client.library.LibraryConfig;
import nexi.core.ingredient.IngredientValue;
import nexi.core.recipe.CostFraction;
import nexi.core.search.SearchDocument;
import org.jspecify.annotations.Nullable;

/** Registry/render adapters are revision-scoped; persisted IngredientValue objects never contain game holders. */
public final class Ingredients {
    private static final Map<IngredientValue, ItemStack> items = new HashMap<>();
    private static final Map<IngredientValue, FluidStack> fluids = new HashMap<>();
    private static final Map<IngredientValue, List<IngredientValue>> expanded = new HashMap<>();
    private static final java.util.Set<String> failed = new java.util.HashSet<>();
    private record TooltipKey(IngredientValue value, nexi.core.ingredient.FluidUnits units, boolean mods) {}
    private static final Map<TooltipKey, List<Component>> tooltips = new java.util.LinkedHashMap<>();
    private Ingredients() {}
    public static void invalidate() { items.clear(); fluids.clear(); expanded.clear(); failed.clear(); tooltips.clear(); }

    public static IngredientValue item(ItemStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Empty ingredient");
        var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        return new IngredientValue(IngredientValue.ITEM, ItemStack.CODEC.encodeStart(ops, stack.copyWithCount(1)).getOrThrow(),
                CostFraction.of(stack.getCount(), 1));
    }

    public static IngredientValue fluid(FluidStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Empty fluid ingredient");
        if (stack.getFluid() instanceof FlowingFluid flowing) stack = stack.transmuteCopy(flowing.getSource());
        var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        return new IngredientValue(IngredientValue.FLUID, FluidStack.CODEC.encodeStart(ops, stack.copyWithAmount(1)).getOrThrow(),
                CostFraction.of(stack.getAmount(), 1));
    }

    public static IngredientValue tag(boolean fluid, String id, CostFraction amount) {
        JsonObject data = new JsonObject();
        data.addProperty("registry", fluid ? "fluid" : "item");
        data.addProperty("tag", id);
        return new IngredientValue(IngredientValue.TAG, data, amount);
    }

    public static IngredientValue list(List<IngredientValue> alternatives) {
        if (alternatives.isEmpty()) throw new IllegalArgumentException("Empty ingredient alternatives");
        JsonArray data = new JsonArray();
        alternatives.forEach(value -> data.add(value.write()));
        return new IngredientValue(IngredientValue.LIST, data, CostFraction.ONE);
    }

    public static ItemStack asItem(@Nullable IngredientValue value) {
        if (value == null || !value.type().equals(IngredientValue.ITEM)) return ItemStack.EMPTY;
        try {
            ItemStack base = items.computeIfAbsent(value, key -> ItemStack.CODEC.parse(
                    Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE), key.data()).getOrThrow());
            return base.copyWithCount((int) Math.min(Integer.MAX_VALUE, value.amount().ceil()));
        } catch (RuntimeException exception) { return ItemStack.EMPTY; }
    }

    public static FluidStack asFluid(@Nullable IngredientValue value) {
        if (value == null || !value.type().equals(IngredientValue.FLUID)) return FluidStack.EMPTY;
        try {
            FluidStack base = fluids.computeIfAbsent(value, key -> FluidStack.CODEC.parse(
                    Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE), key.data()).getOrThrow());
            return base.copyWithAmount((int) Math.min(Integer.MAX_VALUE, value.amount().ceil()));
        } catch (RuntimeException exception) { return FluidStack.EMPTY; }
    }

    public static List<IngredientValue> alternatives(IngredientValue value) {
        return expanded.computeIfAbsent(value, key -> expand(key, 0, new int[]{256}));
    }

    private static List<IngredientValue> expand(IngredientValue value, int depth, int[] budget) {
        if (depth > 16 || --budget[0] < 0) throw new IllegalArgumentException("Ingredient alternatives limit");
        if (value.type().equals(IngredientValue.LIST)) {
            List<IngredientValue> result = new ArrayList<>();
            for (var child : value.data().getAsJsonArray()) {
                var option = IngredientValue.read(child);
                result.addAll(expand(option.withAmount(option.amount().multiply(value.amount())), depth + 1, budget));
            }
            return List.copyOf(result);
        }
        if (value.type().equals(IngredientValue.TAG)) {
            var data = value.data().getAsJsonObject();
            String id = data.get("tag").getAsString();
            if (data.get("registry").getAsString().equals("fluid")) {
                return BuiltInRegistries.FLUID.getTags().filter(tag -> tag.key().location().toString().equals(id))
                        .flatMap(tag -> tag.stream()).map(holder -> fluid(new FluidStack(holder, 1)).withAmount(value.amount())).distinct().toList();
            }
            return BuiltInRegistries.ITEM.getTags().filter(tag -> tag.key().location().toString().equals(id))
                    .flatMap(tag -> tag.stream()).map(holder -> item(holder.value().getDefaultInstance()).withAmount(value.amount())).distinct().toList();
        }
        return List.of(value);
    }

    public static boolean available(@Nullable IngredientValue value) {
        if (value == null) return false;
        try {
            return switch (value.type()) {
                case IngredientValue.ITEM -> !asItem(value).isEmpty();
                case IngredientValue.FLUID -> !asFluid(value).isEmpty();
                case IngredientValue.TAG, IngredientValue.LIST -> alternatives(value).stream().anyMatch(Ingredients::available);
                default -> {
                    var adapter = NexiPlugins.ingredientAdapter(value.type());
                    yield adapter != null && adapter.available(value);
                }
            };
        } catch (RuntimeException | LinkageError exception) { failure(value, exception); return false; }
    }

    public static boolean matches(IngredientValue expected, IngredientValue candidate) {
        if (candidate.type().equals(IngredientValue.TAG) || candidate.type().equals(IngredientValue.LIST)) {
            return alternatives(candidate).stream().anyMatch(value -> matches(expected, value));
        }
        if (expected.type().equals(IngredientValue.TAG) || expected.type().equals(IngredientValue.LIST)) {
            return alternatives(expected).stream().anyMatch(value -> matches(value, candidate));
        }
        if (!expected.type().equals(candidate.type())) return false;
        var comparison = NexiPlugins.compare(expected, candidate);
        if (comparison != null) return comparison;
        if (expected.type().equals(IngredientValue.ITEM) && LibraryConfig.ITEM_COMPARISON.get() != nexi.core.ingredient.IngredientComparison.EXACT) {
            return LibraryConfig.ITEM_COMPARISON.get().matches(expected, candidate);
        }
        return switch (expected.type()) {
            case IngredientValue.ITEM -> !asItem(expected).isEmpty() && !asItem(candidate).isEmpty()
                    && ItemStack.isSameItemSameComponents(asItem(expected), asItem(candidate));
            case IngredientValue.FLUID -> !asFluid(expected).isEmpty() && !asFluid(candidate).isEmpty()
                    && FluidStack.isSameFluidSameComponents(asFluid(expected), asFluid(candidate));
            default -> {
                var adapter = NexiPlugins.ingredientAdapter(expected.type());
                yield adapter != null ? adapter.matches(expected, candidate) : expected.sameIdentity(candidate);
            }
        };
    }

    private static IngredientValue shown(IngredientValue value, long cycle) {
        if (!value.type().equals(IngredientValue.TAG) && !value.type().equals(IngredientValue.LIST)) return value;
        var options = alternatives(value);
        return options.isEmpty() ? value : options.get(Math.floorMod(cycle, options.size()));
    }

    public static Component name(IngredientValue value) {
        if (value.type().equals(IngredientValue.TAG)) {
            var data = value.data().getAsJsonObject();
            return Component.literal(nexi.client.data.ViewerResources.tagName(data.get("tag").getAsString(), data.get("registry").getAsString().equals("fluid")));
        }
        if (value.type().equals(IngredientValue.LIST)) return Component.translatable("screen.nexi.alternative_list", alternatives(value).size());
        return switch (value.type()) {
            case IngredientValue.ITEM -> asItem(value).getHoverName();
            case IngredientValue.FLUID -> asFluid(value).getHoverName();
            default -> {
                var adapter = NexiPlugins.ingredientAdapter(value.type());
                yield adapter == null ? Component.literal(value.type()) : adapter.name(value);
            }
        };
    }

    public static List<Component> tooltip(IngredientValue value) {
        var key = new TooltipKey(value, LibraryConfig.FLUID_UNITS.get(), LibraryConfig.SHOW_MOD_NAMES.get());
        var cached = tooltips.get(key);
        if (cached != null) return cached;
        var lines = readTooltip(value);
        if (tooltips.size() >= 4096) tooltips.remove(tooltips.keySet().iterator().next());
        tooltips.put(key, lines);
        return lines;
    }
    public static List<Component> appendMod(List<Component> lines, ItemStack stack) {
        if (!LibraryConfig.SHOW_MOD_NAMES.get() || stack.isEmpty()) return lines;
        var result = new ArrayList<>(lines);
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        result.add(Component.literal(ModList.get().getModContainerById(id.getNamespace()).map(container -> container.getModInfo().getDisplayName())
                .orElse(id.getNamespace())).withStyle(net.minecraft.ChatFormatting.BLUE, net.minecraft.ChatFormatting.ITALIC));
        return List.copyOf(result);
    }
    private static List<Component> readTooltip(IngredientValue value) {
        var client = Minecraft.getInstance();
        List<Component> lines = new ArrayList<>();
        try {
            switch (value.type()) {
                case IngredientValue.ITEM -> lines.addAll(asItem(value).getTooltipLines(Item.TooltipContext.of(client.level, client.player), client.player, TooltipFlag.NORMAL));
                case IngredientValue.FLUID -> {
                    lines.addAll(asFluid(value).getTooltipLines(Item.TooltipContext.of(client.level, client.player), client.player, TooltipFlag.NORMAL));
                    lines.add(Component.literal(LibraryConfig.FLUID_UNITS.get().format(value.amount())));
                }
                case IngredientValue.TAG, IngredientValue.LIST -> {
                    lines.add(name(value));
                    var options = alternatives(value);
                    options.stream().limit(12).forEach(option -> lines.add(name(option)));
                    if (options.size() > 12) lines.add(Component.translatable("screen.nexi.more_alternatives", options.size() - 12));
                }
                default -> {
                    var adapter = NexiPlugins.ingredientAdapter(value.type());
                    if (adapter != null) lines.addAll(adapter.tooltip(value));
                    else lines.add(name(value));
                }
            }
        } catch (RuntimeException | LinkageError exception) { failure(value, exception); lines.add(Component.literal(value.type())); }
        if (LibraryConfig.SHOW_MOD_NAMES.get()) {
            var raw = value.data();
            String id = raw.isJsonObject() && raw.getAsJsonObject().has("id") ? raw.getAsJsonObject().get("id").getAsString() : value.type();
            String namespace = id.substring(0, Math.max(0, id.indexOf(':')));
            lines.add(Component.literal(ModList.get().getModContainerById(namespace).map(container -> container.getModInfo().getDisplayName()).orElse(namespace))
                    .withStyle(net.minecraft.ChatFormatting.BLUE, net.minecraft.ChatFormatting.ITALIC));
        }
        return List.copyOf(lines);
    }

    public static void render(GuiGraphicsExtractor graphics, IngredientValue value, int x, int y, int width, int height, long cycle) {
        try {
            IngredientValue shown = shown(value, cycle);
            if (value.type().equals(IngredientValue.TAG)) {
                var icon = nexi.client.data.ViewerResources.tagIcon(value.data().getAsJsonObject().get("tag").getAsString());
                if (!icon.isEmpty()) shown = item(icon).withAmount(value.amount());
            }
            if (shown.type().equals(IngredientValue.ITEM)) {
                graphics.pose().pushMatrix();
                try {
                graphics.pose().translate(x, y);
                graphics.pose().scale(width / 16f, height / 16f);
                var stack = asItem(shown);
                graphics.item(stack, 0, 0);
                graphics.itemDecorations(Minecraft.getInstance().font, stack, 0, 0);
                } finally { graphics.pose().popMatrix(); }
            } else if (shown.type().equals(IngredientValue.FLUID)) {
                var stack = asFluid(shown);
                if (stack.isEmpty()) return;
                var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(stack.getFluid().defaultFluidState());
                int tint = model.fluidTintSource() == null ? 0xFFFFFFFF : model.fluidTintSource().colorAsStack(stack);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, model.stillMaterial().sprite(), x, y, width, height, tint);
                if (width >= 14 && height >= 14) nexi.client.recipe.MicroAmounts.draw(graphics,
                        LibraryConfig.FLUID_UNITS.get().format(value.amount()).replace(" ", ""), x + width, y + height, width);
            } else {
                var adapter = NexiPlugins.ingredientAdapter(shown.type());
                if (adapter != null && !failed.contains(shown.type())) {
                    graphics.pose().pushMatrix();
                    try { adapter.render(graphics, shown, x, y, width, height); }
                    finally { graphics.pose().popMatrix(); }
                }
                else graphics.text(Minecraft.getInstance().font, "?", x + width / 2 - 2, y + height / 2 - 4, 0xFFFF55FF);
            }
            if (value.type().equals(IngredientValue.TAG)) graphics.text(Minecraft.getInstance().font, "#", x, y, 0xFFFFFF55);
            else if (value.type().equals(IngredientValue.LIST)) graphics.text(Minecraft.getInstance().font, "+", x, y, 0xFFFFFF55);
        } catch (RuntimeException | LinkageError exception) { failure(value, exception); }
    }

    public static SearchDocument describe(IngredientValue value) {
        if (value.type().equals(IngredientValue.ITEM)) return nexi.client.catalog.ItemCatalog.describe(Minecraft.getInstance(), asItem(value));
        String id = value.data().isJsonObject() && value.data().getAsJsonObject().has("id")
                ? value.data().getAsJsonObject().get("id").getAsString() : value.type();
        String namespace = id.contains(":") ? id.substring(0, id.indexOf(':')) : id;
        String mod = ModList.get().getModContainerById(namespace).map(container -> container.getModInfo().getDisplayName()).orElse(namespace);
        List<String> tags = value.type().equals(IngredientValue.FLUID) ? asFluid(value).typeHolder().tags().map(tag -> tag.location().toString()).toList()
                : value.type().equals(IngredientValue.TAG) ? List.of(value.data().getAsJsonObject().get("tag").getAsString()) : List.of();
        return new SearchDocument(id, name(value).getString(), mod, tags, tooltip(value).stream().map(Component::getString).toList());
    }

    private static void failure(IngredientValue value, Throwable exception) {
        if (failed.add(value.type())) Nexi.LOGGER.warn("NEXI ingredient adapter failed until reload: {}", value.type(), exception);
    }
}
