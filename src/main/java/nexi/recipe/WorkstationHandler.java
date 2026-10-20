package nexi.recipe;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;

/** Internal handler contract, not a stable plugin API. Both normal and embedded hosts use these guards. */
public interface WorkstationHandler {
    boolean supports(AbstractContainerMenu menu);

    List<Slot> inputs(AbstractContainerMenu menu);

    WorkstationTransfers.Plan prepare(Player player, AbstractContainerMenu menu, List<Slot> sources,
            List<Supply<ItemResource>> network, Recipe<?> recipe, ItemStack expected, int requestedSets);

    boolean matches(Player player, AbstractContainerMenu menu, RecipeHolder<?> recipe, CraftingTransfer.Prepared plan);

    boolean validStation(ServerLevel level, BlockPos pos, AbstractContainerMenu menu);

    /** Native selection/recomputation only; never take a result or start consuming inputs. */
    default void finish(Player player, AbstractContainerMenu menu, RecipeHolder<?> recipe, CraftingTransfer.Prepared plan) {}

    /** Capture native UI selection before writes, so a failed native recomputation can restore it. */
    default Runnable rollbackSelection(Player player, AbstractContainerMenu menu) { return () -> {}; }
}
