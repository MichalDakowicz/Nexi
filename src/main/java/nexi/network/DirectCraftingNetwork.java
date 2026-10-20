package nexi.network;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import nexi.Nexi;
import nexi.core.recipe.CraftingTakePlan.Destination;
import nexi.recipe.CraftingTransfer.Prepared;
import nexi.recipe.CraftingTransfer.Status;
import nexi.recipe.DirectCrafting;

/** Bounded, server-owned fill/take loop; no client inventory data and no native repeating quick-move click. */
final class DirectCraftingNetwork {
    private DirectCraftingNetwork() {}

    static void craft(CraftRecipePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        var request = payload.request();
        var rawMenu = player.containerMenu;
        if (!player.isAlive() || player.isSpectator() || rawMenu.containerId != request.containerId()
                || rawMenu.getStateId() != request.stateId() || !rawMenu.stillValid(player)) {
            report(player, Status.STALE_MENU, 0);
            return;
        }
        if (request.requestedSets() != 0 || request.output().isEmpty() || request.outputCount() < 1
                || request.outputCount() > request.output().getMaxStackSize()) {
            report(player, Status.OUTPUT_MISMATCH, 0);
            return;
        }
        var manager = player.level().getServer().getRecipeManager();
        var holder = manager.byKey(ResourceKey.create(Registries.RECIPE, request.recipe())).orElse(null);
        if (holder == null || !(holder.value() instanceof CraftingRecipe)) {
            report(player, Status.UNSUPPORTED_RECIPE, 0);
            return;
        }
        if (player.level().getGameRules().get(GameRules.LIMITED_CRAFTING) && !player.getRecipeBook().contains(holder.id())) {
            report(player, Status.RECIPE_LOCKED, 0);
            return;
        }
        ItemStack expected = request.output().toStack(request.outputCount());
        int crafted = 0;
        Status status = Status.READY;
        try {
            for (int step = 0; step < (payload.all() ? DirectCrafting.MAX_CRAFTS : 1); step++) {
                if (player.containerMenu != rawMenu || !player.isAlive() || player.isSpectator() || !rawMenu.stillValid(player)) {
                    status = Status.STALE_MENU;
                    break;
                }
                var checked = DirectCrafting.prepare(player, holder.value(), expected,
                        payload.cursor() ? Destination.CURSOR : Destination.INVENTORY);
                status = checked.status();
                if (status != Status.READY) break;
                var menu = (AbstractCraftingMenu) rawMenu;
                Prepared fill = checked.fill();
                var actual = manager.getRecipeFor(RecipeType.CRAFTING,
                        fill.input(menu.getGridWidth(), menu.getGridHeight()), player.level()).orElse(null);
                if (actual == null || !actual.id().equals(holder.id())) {
                    status = Status.OUTPUT_MISMATCH;
                    break;
                }
                if (!unchanged(fill)) {
                    status = Status.STALE_MENU;
                    break;
                }
                apply(player, menu, holder, fill, false);
                if (!ItemStack.matches(menu.getResultSlot().getItem(), expected) || !menu.getResultSlot().mayPickup(player)) {
                    // No result has been taken. Restore only this step's fill if native recomputation disagrees.
                    apply(player, menu, holder, fill, true);
                    status = Status.OUTPUT_MISMATCH;
                    break;
                }
                if (payload.cursor()) {
                    int before = menu.getCarried().getCount();
                    menu.clicked(menu.getResultSlot().index, 0, ContainerInput.PICKUP, player);
                    if (!ItemStack.isSameItemSameComponents(menu.getCarried(), expected)
                            || menu.getCarried().getCount() != before + expected.getCount()) {
                        status = Status.BLOCKED_SLOT;
                        break;
                    }
                } else if (menu.quickMoveStack(player, menu.getResultSlot().index).isEmpty()) {
                    status = Status.BLOCKED_SLOT;
                    break;
                }
                crafted++;
            }
        } catch (RuntimeException exception) {
            // Never restore a pre-craft snapshot after native hooks may have consumed ingredients or
            // granted outputs. Such a rollback could duplicate items. Stop and let native synchronization win.
            Nexi.LOGGER.warn("NEXI stopped direct crafting for recipe {} after {} crafts", request.recipe(), crafted, exception);
            status = Status.UNSUPPORTED_RECIPE;
        } finally {
            player.getInventory().setChanged();
            rawMenu.broadcastChanges();
        }
        player.resetLastActionTime();
        report(player, status, crafted);
    }

    private static boolean unchanged(Prepared fill) {
        for (int index = 0; index < fill.slots().size(); index++) {
            if (!ItemStack.matches(fill.slots().get(index).getItem(), fill.before().get(index))) return false;
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void apply(ServerPlayer player, AbstractCraftingMenu menu, RecipeHolder<?> holder, Prepared fill, boolean restore) {
        if (menu instanceof CraftingMenu table) table.beginPlacingRecipe();
        try {
            var snapshot = restore ? fill.before() : fill.after();
            for (int index = 0; index < fill.slots().size(); index++) {
                if (!ItemStack.matches(fill.slots().get(index).getItem(), snapshot.get(index))) {
                    fill.slots().get(index).set(snapshot.get(index).copy());
                }
            }
        } finally {
            if (menu instanceof CraftingMenu table) table.finishPlacingRecipe(player.level(), (RecipeHolder<CraftingRecipe>) holder);
        }
    }

    private static void report(ServerPlayer player, Status status, int crafts) {
        Component message = crafts == 0 ? Component.translatable(DirectCrafting.messageKey(status))
                : Component.translatable("transfer.nexi.crafted", crafts);
        if (crafts > 0 && status != Status.READY) {
            message = message.copy().append(" ").append(Component.translatable(DirectCrafting.messageKey(status)));
        }
        player.sendSystemMessage(message, true);
    }
}
