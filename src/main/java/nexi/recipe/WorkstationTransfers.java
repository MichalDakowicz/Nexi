package nexi.recipe;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.recipe.CraftingTransfer.Prepared;
import nexi.recipe.CraftingTransfer.Status;
import nexi.Nexi;
import org.jspecify.annotations.Nullable;

/** One dispatch point for native workstation previews, server validation and embedded network fills. */
public final class WorkstationTransfers {
    private WorkstationTransfers() {}

    public record Plan(Prepared prepared, List<Supply<ItemResource>> withdrawals) {
        public Plan { withdrawals = List.copyOf(withdrawals); }
    }

    private static final List<WorkstationHandler> HANDLERS = List.of(new FurnaceHandler(), new StonecutterHandler(), new SmithingHandler());

    public static @Nullable WorkstationHandler handler(AbstractContainerMenu menu) {
        return HANDLERS.stream().filter(handler -> handler.supports(menu)).findFirst().orElse(null);
    }

    public static Prepared prepare(Player player, Recipe<?> recipe, ItemStack expected, int sets) {
        var handler = handler(player.containerMenu);
        if (handler == null) return CraftingTransfer.failed(Status.UNSUPPORTED_MENU);
        var sources = player.containerMenu.slots.stream().filter(slot -> slot.container == player.getInventory()
                        && slot.getSlotIndex() >= 0 && slot.getSlotIndex() < 36)
                .sorted(Comparator.comparingInt(Slot::getSlotIndex)).toList();
        if (sources.size() != 36) return CraftingTransfer.failed(Status.UNSUPPORTED_MENU);
        for (int index = 0; index < sources.size(); index++) {
            if (sources.get(index).getSlotIndex() != index) return CraftingTransfer.failed(Status.UNSUPPORTED_MENU);
        }
        return handler.prepare(player, player.containerMenu, sources, List.of(), recipe, expected, sets).prepared();
    }

    static Plan failed(Status status) { return new Plan(CraftingTransfer.failed(status), List.of()); }

    static Plan output(Plan plan, ItemStack output) {
        var old = plan.prepared();
        return new Plan(new Prepared(old.status(), old.slots(), old.before(), old.after(), output), plan.withdrawals());
    }

    /** Caller owns menu/session/snapshot checks and any network loan; this commits physical slots only. */
    public static boolean apply(Player player, AbstractContainerMenu menu, RecipeHolder<?> recipe, Prepared plan) {
        var handler = handler(menu);
        if (handler == null || plan.status() != Status.READY) return false;
        Runnable selection = handler.rollbackSelection(player, menu);
        var written = new java.util.ArrayList<Integer>();
        try {
            for (int index = 0; index < plan.slots().size(); index++) {
                if (!ItemStack.matches(plan.before().get(index), plan.after().get(index))) {
                    written.add(index);
                    plan.slots().get(index).set(plan.after().get(index).copy());
                }
            }
            handler.finish(player, menu, recipe, plan);
            return true;
        } catch (RuntimeException exception) {
            // A failed selection must not leave borrowed network stock in input and also return the loan.
            // Restore physical snapshots first, then native derived UI state, before the caller rolls back.
            for (int index : written) plan.slots().get(index).set(plan.before().get(index).copy());
            selection.run();
            Nexi.LOGGER.warn("NEXI rolled back failed workstation selection {}", recipe.id(), exception);
            return false;
        }
    }

    private static final class FurnaceHandler implements WorkstationHandler {
        @Override public boolean supports(AbstractContainerMenu menu) { return menu instanceof AbstractFurnaceMenu; }
        @Override public List<Slot> inputs(AbstractContainerMenu menu) { return List.of(menu.getSlot(0)); }
        @Override public Plan prepare(Player player, AbstractContainerMenu menu, List<Slot> sources,
                List<Supply<ItemResource>> network, Recipe<?> recipe, ItemStack expected, int sets) {
            return FurnaceTransfer.prepare(player, menu, sources, network, recipe, expected, sets);
        }
        @Override public boolean matches(Player player, AbstractContainerMenu menu, RecipeHolder<?> holder, Prepared plan) {
            if (!(holder.value() instanceof AbstractCookingRecipe cooking)) return false;
            var actual = player.level().getServer().getRecipeManager().getRecipeFor(cooking.getType(),
                    new SingleRecipeInput(plan.after().getLast()), player.level()).orElse(null);
            return actual != null && actual.id().equals(holder.id());
        }
        @Override public boolean validStation(ServerLevel level, BlockPos pos, AbstractContainerMenu menu) {
            return level.isLoaded(pos) && menu.getSlot(0).container == level.getBlockEntity(pos);
        }
    }

    private static final class StonecutterHandler implements WorkstationHandler {
        @Override public boolean supports(AbstractContainerMenu menu) { return menu instanceof StonecutterMenu; }
        @Override public List<Slot> inputs(AbstractContainerMenu menu) { return List.of(menu.getSlot(0)); }
        @Override public Plan prepare(Player player, AbstractContainerMenu menu, List<Slot> sources,
                List<Supply<ItemResource>> network, Recipe<?> recipe, ItemStack expected, int sets) {
            return StonecutterTransfer.prepare(player, (StonecutterMenu) menu, sources, network, recipe, expected, sets);
        }
        @Override public boolean matches(Player player, AbstractContainerMenu menu, RecipeHolder<?> holder, Prepared plan) {
            return StonecutterTransfer.selection(player, (StonecutterMenu) menu, holder, plan.after().getLast()) >= 0;
        }
        @Override public boolean validStation(ServerLevel level, BlockPos pos, AbstractContainerMenu menu) {
            return level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.STONECUTTER);
        }
        @Override public void finish(Player player, AbstractContainerMenu menu, RecipeHolder<?> holder, Prepared plan) {
            StonecutterTransfer.select(player, (StonecutterMenu) menu, holder, plan.output());
        }
        @Override public Runnable rollbackSelection(Player player, AbstractContainerMenu menu) {
            int selected = ((StonecutterMenu) menu).getSelectedRecipeIndex();
            return () -> StonecutterTransfer.restoreSelection(player, (StonecutterMenu) menu, selected);
        }
    }

    private static final class SmithingHandler implements WorkstationHandler {
        @Override public boolean supports(AbstractContainerMenu menu) { return menu instanceof SmithingMenu; }
        @Override public List<Slot> inputs(AbstractContainerMenu menu) { return menu.slots.subList(0, 3); }
        @Override public Plan prepare(Player player, AbstractContainerMenu menu, List<Slot> sources,
                List<Supply<ItemResource>> network, Recipe<?> recipe, ItemStack expected, int sets) {
            return SmithingTransfer.prepare(player, (SmithingMenu) menu, sources, network, recipe, expected, sets);
        }
        @Override public boolean matches(Player player, AbstractContainerMenu menu, RecipeHolder<?> holder, Prepared plan) {
            return SmithingTransfer.matches(player, holder, plan);
        }
        @Override public boolean validStation(ServerLevel level, BlockPos pos, AbstractContainerMenu menu) {
            return level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.SMITHING_TABLE);
        }
        @Override public void finish(Player player, AbstractContainerMenu menu, RecipeHolder<?> holder, Prepared plan) {
            SmithingTransfer.finish((SmithingMenu) menu, plan);
        }
        @Override public Runnable rollbackSelection(Player player, AbstractContainerMenu menu) {
            return ((SmithingMenu) menu)::createResult;
        }
    }
}
