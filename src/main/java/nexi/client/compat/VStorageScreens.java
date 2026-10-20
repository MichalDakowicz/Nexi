package nexi.client.compat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeView;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.recipe.IngredientAllocation;
import nexi.core.recipe.NetworkFillPlan;
import nexi.compat.vstorage.StationTransfer;
import nexi.network.FillRecipePayload;
import nexi.network.FillStationRecipePayload;
import nexi.recipe.WorkstationTransfers;
import nexi.recipe.CraftingTransfer.Status;
import vstorage.client.screen.AutocraftTarget;
import vstorage.client.screen.TerminalScreen;
import vstorage.menu.TerminalMenu;
import vstorage.network.payload.RecipeTransferPayload;
import vstorage.network.sync.NetworkItemEntry;
import org.jspecify.annotations.Nullable;

/** Native VStorage contracts, independent of JEI. Network extraction uses VStorage's router. */
final class VStorageScreens {
    private VStorageScreens() {}

    record Context(AutocraftTarget target, List<Slot> grid, List<Slot> sources, List<NetworkItemEntry> network) {}

    static List<Bounds> exclusions(Screen screen) {
        List<Bounds> regions = new ArrayList<>();
        if (screen instanceof TerminalScreen terminal) {
            terminal.sideTabOverflowAreas().forEach(area -> regions.add(
                    new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight())));
        }
        if (ModList.get().isLoaded("sophisticatedcore")) {
            regions.addAll(VStorageBackpacks.exclusions(screen));
        }
        return List.copyOf(regions);
    }

    static ItemStack hovered(Screen screen, double x, double y) {
        ItemStack workstation = VStorageWorkstations.hovered(screen, x, y);
        if (!workstation.isEmpty()) return workstation;
        if (screen instanceof TerminalScreen terminal) {
            var cell = terminal.hoveredCell(x, y);
            if (cell != null) {
                return cell.resource().toStack();
            }
        }
        return ModList.get().isLoaded("sophisticatedcore") ? VStorageBackpacks.hovered(screen, x, y) : ItemStack.EMPTY;
    }

    static boolean textFocused(Screen screen) {
        return screen.children().stream().anyMatch(VStorageWorkstations::textFocused)
                || ModList.get().isLoaded("sophisticatedcore") && VStorageBackpacks.searchFocused(screen)
                || VStorageWorkstations.textFocused(screen);
    }

    static WorkspaceScreens.@Nullable Transfer transfer(Screen screen, RecipeView recipe, long cycle, int requestedSets) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !(screen instanceof AbstractContainerScreen<?> container)
                || container.getMenu() != client.player.containerMenu) {
            return null;
        }
        Context context = context(screen);
        if (context == null) {
            return null;
        }
        if (!container.getMenu().getCarried().isEmpty()) {
            return disabled("transfer.nexi.cursor_occupied");
        }
        var holder = RecipeCatalog.transferRecipe(recipe.id());
        if (holder != null && (holder.value() instanceof net.minecraft.world.item.crafting.AbstractCookingRecipe
                || holder.value() instanceof net.minecraft.world.item.crafting.StonecutterRecipe
                || holder.value() instanceof net.minecraft.world.item.crafting.SmithingRecipe)) {
            var page = StationTransfer.delegate(client.player);
            if (page == null || !page.hasWorkArea()) return disabled("transfer.nexi.wrong_workstation");
            if (client.getConnection() == null || !client.getConnection().hasChannel(FillStationRecipePayload.TYPE)) {
                return disabled("transfer.nexi.unavailable_capability");
            }
            var required = VStorageAutoFill.required(recipe);
            if (required == null) return disabled("transfer.nexi.unsupported_recipe");
            if (!VStorageAutoFill.matches(page.inlineStation(), required)) {
                if (!client.getConnection().hasChannel(vstorage.network.payload.StationActionPayload.TYPE)) {
                    return disabled("transfer.nexi.vstorage_unavailable");
                }
                return VStorageAutoFill.route(screen, recipe, recipe.result().at(cycle), requestedSets, required);
            }
            var handler = WorkstationTransfers.handler(page.inlineStation());
            if (handler == null) return disabled("transfer.nexi.unsupported_menu");
            var ingredients = holder.value().placementInfo().ingredients();
            var network = context.network().stream().filter(entry -> entry.count() > entry.offline()
                            && ingredients.stream().anyMatch(input -> input.test(entry.resource().toStack())))
                    .map(entry -> new IngredientAllocation.Supply<>(entry.resource(),
                            (int) Math.min(Integer.MAX_VALUE, entry.count() - entry.offline()))).toList();
            var output = recipe.result().at(cycle);
            var prepared = handler.prepare(client.player, page.inlineStation(), StationTransfer.sources(client.player),
                    network, holder.value(), output, requestedSets).prepared();
            if (prepared.status() != Status.READY) return disabled(prepared.status().translationKey());
            long stationPos = page.inlineStationPos();
            var request = new FillRecipePayload(container.getMenu().containerId, container.getMenu().getStateId(),
                    holder.id().identifier(), ItemResource.of(output), output.getCount(), requestedSets);
            return new WorkspaceScreens.Transfer(true, Component.translatable("transfer.nexi.ready"),
                    () -> ClientPacketDistributor.sendToServer(new FillStationRecipePayload(request, stationPos)));
        }
        if (recipe.kind() != RecipeView.Kind.CRAFTING || holder == null) {
            return disabled("transfer.nexi.unsupported_recipe");
        }
        if (client.getConnection() == null || !client.getConnection().hasChannel(RecipeTransferPayload.TYPE)) {
            return disabled("transfer.nexi.vstorage_unavailable");
        }
        if (requestedSets == 0 && context.target().autocraftActive()) {
            var page = StationTransfer.delegate(client.player);
            if (page != null && page.inlineStation() != null) {
                return VStorageAutoFill.route(screen, recipe, recipe.result().at(cycle), requestedSets, null);
            }
            ItemResource output = ItemResource.of(recipe.result().at(cycle));
            return new WorkspaceScreens.Transfer(true, Component.translatable("transfer.nexi.vstorage_plan"),
                    () -> context.target().requestAutocraft(output, holder.id().identifier()));
        }
        if (context.grid().size() != 9) {
            return disabled("transfer.nexi.vstorage_grid");
        }
        var nativeRecipe = holder.value();
        if (nativeRecipe.getClass() != ShapedRecipe.class && nativeRecipe.getClass() != ShapelessRecipe.class
                || nativeRecipe.placementInfo().isImpossibleToPlace()) {
            return disabled("transfer.nexi.unsupported_recipe");
        }
        int width = nativeRecipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        if (width > 3 || nativeRecipe.placementInfo().slotsToIngredientIndex().size() > width * 3
                || nativeRecipe instanceof ShapedRecipe shaped && shaped.getHeight() > 3) {
            return disabled("transfer.nexi.grid_too_small");
        }
        var page = StationTransfer.delegate(client.player);
        if (page != null && page.inlineStation() != null) {
            return VStorageAutoFill.route(screen, recipe, recipe.result().at(cycle), requestedSets, null);
        }
        var placement = nativeRecipe.placementInfo();
        var predicates = placement.ingredients().stream().<java.util.function.Predicate<ItemResource>>map(
                ingredient -> resource -> ingredient.test(resource.toStack())).toList();
        // Filter unrelated network rows before allocating. A large network must not become a quadratic
        // matrix for every recipe button; only native ingredient candidates participate in matching.
        var stock = stock(context, false, null).stream()
                .filter(supply -> predicates.stream().anyMatch(predicate -> predicate.test(supply.resource()))).toList();
        var plan = requestedSets == 64 ? NetworkFillPlan.maximum(ItemResource.EMPTY, width,
                placement.slotsToIngredientIndex(), predicates, stock, ItemResource::getMaxStackSize)
                : NetworkFillPlan.choose(ItemResource.EMPTY, width, placement.slotsToIngredientIndex(), predicates, stock);
        if (!plan.complete()) {
            return disabled("transfer.nexi.missing_inputs");
        }
        for (int index = 0; index < 9; index++) {
            var target = context.grid().get(index);
            var resource = plan.grid().get(index);
            if (!target.isActive() || !target.getItem().isEmpty() && !target.mayPickup(client.player)
                    || !resource.isEmpty() && !target.mayPlace(resource.toStack())) {
                return disabled("transfer.nexi.blocked_slot");
            }
        }
        // This is the same native protocol used by VStorage's JEI integration. It validates the real
        // open host and material sources server-side; NEXI never writes or predicts its virtual slots.
        return new WorkspaceScreens.Transfer(true, Component.translatable(requestedSets == 64
                ? "transfer.nexi.vstorage_fill_many" : "transfer.nexi.vstorage_fill"),
                () -> ClientPacketDistributor.sendToServer(new RecipeTransferPayload(container.getMenu().containerId,
                        plan.grid(), requestedSets == 64, holder.id().identifier().toString())));
    }

    private static @Nullable Context context(Screen screen) {
        if (screen instanceof TerminalScreen terminal) {
            TerminalMenu menu = terminal.getMenu();
            return new Context(terminal, menu.slots.stream().filter(slot -> menu.isCraftInputSlot(slot.index)).toList(),
                    menu.slots.stream().filter(slot -> slot.container instanceof Inventory).toList(), menu.entries());
        }
        return ModList.get().isLoaded("sophisticatedcore") ? VStorageBackpacks.context(screen) : null;
    }

    static @Nullable List<IngredientAllocation.Supply<ItemResource>> stock(Screen screen, RecipeView recipe) {
        Context context = context(screen);
        var client = Minecraft.getInstance();
        if (context == null || client.player == null) {
            return null;
        }
        return stock(context, recipe.kind() != RecipeView.Kind.CRAFTING, VStorageAutoFill.required(recipe));
    }

    private static List<IngredientAllocation.Supply<ItemResource>> stock(Context context, boolean selectedStation,
            net.minecraft.world.item.@Nullable Item required) {
        var client = Minecraft.getInstance();
        Map<ItemResource, Integer> counts = new LinkedHashMap<>();
        // A host can expose multiple views of one physical slot. Count the underlying container/index
        // once, otherwise a detached equipment view can hide a real shortage in the red overlays.
        var seen = new java.util.IdentityHashMap<net.minecraft.world.Container, java.util.Set<Integer>>();
        var page = StationTransfer.delegate(client.player);
        var station = page == null || !selectedStation || !VStorageAutoFill.matches(page.inlineStation(), required)
                ? null : page.inlineStation();
        var handler = station == null ? null : WorkstationTransfers.handler(station);
        var slots = new ArrayList<Slot>();
        if (selectedStation) {
            // A different furnace's physical input stays in that block when its page closes. It cannot
            // fund this fill, nor can the hidden host crafting grid, which station sources never borrow.
            if (handler != null) slots.addAll(handler.inputs(station));
            slots.addAll(StationTransfer.sources(client.player));
        } else {
            slots.addAll(context.grid());
            slots.addAll(context.sources());
        }
        for (Slot slot : slots) {
            if (slot.isActive() && slot.mayPickup(client.player) && seen.computeIfAbsent(slot.container,
                    ignored -> new java.util.HashSet<>()).add(slot.getSlotIndex())) {
                add(counts, ItemResource.of(slot.getItem()), slot.getItem().getCount());
            }
        }
        context.network().forEach(entry -> add(counts, entry.resource(), Math.max(0, entry.count() - entry.offline())));
        return counts.entrySet().stream().map(entry -> new IngredientAllocation.Supply<>(entry.getKey(), entry.getValue())).toList();
    }

    private static void add(Map<ItemResource, Integer> counts, ItemResource resource, long count) {
        if (!resource.isEmpty() && count > 0) {
            counts.compute(resource, (ignored, previous) -> (int) Math.min(Integer.MAX_VALUE,
                    Math.min(Integer.MAX_VALUE, count) + (previous == null ? 0L : previous.longValue())));
        }
    }

    private static WorkspaceScreens.Transfer disabled(String key) {
        return new WorkspaceScreens.Transfer(false, Component.translatable(key), () -> {});
    }
}
