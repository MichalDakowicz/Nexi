package nexi.client.recipe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.network.FillRecipePayload;
import nexi.client.compat.WorkspaceScreens;
import nexi.recipe.CraftingTransfer;
import nexi.recipe.CraftingTransfer.Status;
import nexi.recipe.DirectCrafting;
import nexi.network.CraftRecipePayload;
import nexi.core.recipe.CraftingGesture;
import nexi.core.recipe.CraftingTakePlan.Destination;
import nexi.client.library.LibraryConfig;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

/** The client previews the same plan, but sends no predicted slot changes or container-click sequence. */
public final class RecipeFiller {
    private RecipeFiller() {}

    static Status status(Screen owner, RecipeView recipe, long cycle) {
        return status(owner, recipe, cycle, 0);
    }

    private static boolean altCraftHeld() {
        var window = Minecraft.getInstance().getWindow();
        return LibraryConfig.CRAFT_MOUSE_GESTURES.get() && (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_ALT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_ALT));
    }

    static boolean buttonEnabled(Screen owner, RecipeView recipe, long cycle) {
        if (!altCraftHeld()) return status(owner, recipe, cycle) == Status.READY;
        return craftStatus(owner, recipe, cycle, new CraftingGesture(Destination.INVENTORY, false)) == Status.READY
                || craftStatus(owner, recipe, cycle, new CraftingGesture(Destination.CURSOR, false)) == Status.READY;
    }

    private static Status status(Screen owner, RecipeView recipe, long cycle, int requestedSets) {
        if (recipe.informational()) return Status.UNSUPPORTED_RECIPE;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !(owner instanceof AbstractContainerScreen<?> container)
                || container.getMenu() != client.player.containerMenu) {
            return Status.UNSUPPORTED_MENU;
        }
        var workspace = WorkspaceScreens.transfer(owner, recipe, cycle, requestedSets);
        if (workspace != null) {
            return workspace.enabled() ? Status.READY : Status.UNSUPPORTED_MENU;
        }
        if (recipe.kind() != RecipeView.Kind.CRAFTING && recipe.kind() != RecipeView.Kind.SMELTING
                && recipe.kind() != RecipeView.Kind.BLASTING && recipe.kind() != RecipeView.Kind.SMOKING
                && recipe.kind() != RecipeView.Kind.STONECUTTING && recipe.kind() != RecipeView.Kind.SMITHING) {
            return Status.UNSUPPORTED_RECIPE;
        }
        if (client.getConnection() == null || !client.getConnection().hasChannel(FillRecipePayload.TYPE)) {
            return Status.UNAVAILABLE_CAPABILITY;
        }
        var holder = RecipeCatalog.transferRecipe(recipe.id());
        if (holder == null) {
            return Status.UNSUPPORTED_RECIPE;
        }
        try {
            return CraftingTransfer.prepare(client.player, holder.value(), recipe.result().at(cycle), requestedSets).status();
        } catch (RuntimeException exception) {
            // Mod ingredient predicates are outside our control; a failing preview disables only its button.
            return Status.UNSUPPORTED_RECIPE;
        }
    }

    static boolean fill(Screen owner, RecipeView recipe, long cycle) {
        return fill(owner, recipe, cycle, 0);
    }

    static boolean fill(Screen owner, RecipeView recipe, long cycle, int requestedSets) {
        Minecraft client = Minecraft.getInstance();
        // Every newer explicit request supersedes any station navigation awaiting its native reply.
        WorkspaceScreens.cancelPendingFill();
        if (recipe.informational()) {
            if (client.player != null) client.player.sendOverlayMessage(Component.translatable("screen.nexi.processing_no_transfer"));
            return false;
        }
        var workspace = WorkspaceScreens.transfer(owner, recipe, cycle, requestedSets);
        if (workspace != null) {
            if (!workspace.enabled()) {
                client.player.sendOverlayMessage(workspace.hint());
                return false;
            }
            workspace.action().run();
            return true;
        }
        Status status = status(owner, recipe, cycle, requestedSets);
        if (status != Status.READY) {
            if (client.player != null) {
                client.player.sendOverlayMessage(Component.translatable(status.translationKey()));
            }
            return false;
        }
        var holder = RecipeCatalog.transferRecipe(recipe.id());
        var menu = client.player.containerMenu;
        var output = recipe.result().at(cycle);
        ClientPacketDistributor.sendToServer(new FillRecipePayload(menu.containerId, menu.getStateId(),
                holder.id().identifier(), ItemResource.of(output), output.getCount(), requestedSets));
        return true;
    }

    public static boolean fillSaved(Screen owner, String id, net.minecraft.world.item.ItemStack savedOutput, int sets) {
        WorkspaceScreens.cancelPendingFill();
        RecipeView recipe = RecipeCatalog.bookmark(id, savedOutput);
        if (recipe != null) {
            // A bookmark names one exact variant. Never let the wall-clock alternative cycle change the
            // requested result merely because the player clicked its saved icon a second later.
            for (int index = 0; index < recipe.result().stacks().size(); index++) {
                if (net.minecraft.world.item.ItemStack.isSameItemSameComponents(savedOutput, recipe.result().stacks().get(index))) {
                    return fill(owner, recipe, index, sets);
                }
            }
        }
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("screen.nexi.recipe_unavailable"));
        }
        return false;
    }

    static Status craftStatus(Screen owner, RecipeView recipe, long cycle, CraftingGesture action) {
        if (recipe.informational()) return Status.UNSUPPORTED_RECIPE;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !(owner instanceof AbstractContainerScreen<?> container)
                || container.getMenu() != client.player.containerMenu) return Status.UNSUPPORTED_MENU;
        if (client.getConnection() == null || !client.getConnection().hasChannel(CraftRecipePayload.TYPE)) {
            return Status.UNAVAILABLE_CAPABILITY;
        }
        var holder = RecipeCatalog.transferRecipe(recipe.id());
        if (holder == null) return Status.UNSUPPORTED_RECIPE;
        try {
            return DirectCrafting.prepare(client.player, holder.value(), recipe.result().at(cycle), action.destination()).status();
        } catch (RuntimeException exception) {
            return Status.UNSUPPORTED_RECIPE;
        }
    }

    public static boolean craft(Screen owner, RecipeView recipe, long cycle, CraftingGesture action) {
        WorkspaceScreens.cancelPendingFill();
        Minecraft client = Minecraft.getInstance();
        Status status = craftStatus(owner, recipe, cycle, action);
        if (status != Status.READY) {
            if (client.player != null) client.player.sendOverlayMessage(Component.translatable(DirectCrafting.messageKey(status)));
            return false;
        }
        var holder = RecipeCatalog.transferRecipe(recipe.id());
        var menu = client.player.containerMenu;
        var output = recipe.result().at(cycle);
        ClientPacketDistributor.sendToServer(new CraftRecipePayload(new FillRecipePayload(menu.containerId, menu.getStateId(),
                holder.id().identifier(), ItemResource.of(output), output.getCount(), 0), action.all(),
                action.destination() == Destination.CURSOR));
        return true;
    }

    public static boolean craftSaved(Screen owner, String id, net.minecraft.world.item.ItemStack savedOutput, CraftingGesture action) {
        RecipeView recipe = RecipeCatalog.bookmark(id, savedOutput);
        if (recipe != null) {
            for (int index = 0; index < recipe.result().stacks().size(); index++) {
                if (net.minecraft.world.item.ItemStack.isSameItemSameComponents(savedOutput, recipe.result().stacks().get(index))) {
                    return craft(owner, recipe, index, action);
                }
            }
        }
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.translatable("screen.nexi.recipe_unavailable"));
        return false;
    }

    static Component hint(Screen owner, RecipeView recipe, long cycle) {
        if (recipe.informational()) return Component.translatable("screen.nexi.processing_no_transfer");
        if (altCraftHeld()) {
            Status inventory = craftStatus(owner, recipe, cycle, new CraftingGesture(Destination.INVENTORY, false));
            Status cursor = craftStatus(owner, recipe, cycle, new CraftingGesture(Destination.CURSOR, false));
            return Component.translatable("transfer.nexi.craft_inventory_status", Component.translatable(DirectCrafting.messageKey(inventory)))
                    .append("\n").append(Component.translatable("transfer.nexi.craft_cursor_status",
                            Component.translatable(DirectCrafting.messageKey(cursor))))
                    .append("\n").append(Component.translatable("transfer.nexi.craft_help"));
        }
        var workspace = WorkspaceScreens.transfer(owner, recipe, cycle);
        Component hint = workspace == null ? Component.translatable(status(owner, recipe, cycle).translationKey()) : workspace.hint();
        if (LibraryConfig.HELP_LEVEL.get() != LibraryConfig.HelpLevel.FULL) return hint;
        var result = hint.copy().append("\n").append(Component.translatable("transfer.nexi.fill_button_help"));
        if (LibraryConfig.CRAFT_MOUSE_GESTURES.get()) {
            result.append("\n").append(Component.translatable("transfer.nexi.craft_help"));
        }
        return result;
    }
}
