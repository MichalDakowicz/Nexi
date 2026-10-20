package nexi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nexi.client.ingredient.Ingredients;
import nexi.client.library.LibraryConfig;
import nexi.core.ingredient.IngredientValue;
import nexi.core.recipe.CheatAction;
import nexi.network.CheatPayload;

/** Explicit shortcuts only; recipe/index clicks retain ordinary lookup behavior. */
public final class CheatControls {
    private CheatControls() {}
    public static boolean act(IngredientValue value, boolean inventory, boolean one) {
        var client = Minecraft.getInstance();
        if (!ready()) return true;
        var stack = Ingredients.asItem(value);
        if (stack.isEmpty()) { message("items_only"); return true; }
        stack.setCount(one ? 1 : stack.getMaxStackSize());
        send(inventory ? CheatAction.Destination.INVENTORY : CheatAction.Destination.CURSOR, stack);
        return true;
    }
    public static boolean delete() {
        if (!ready()) return true;
        if (Minecraft.getInstance().player.containerMenu.getCarried().isEmpty()) { message("empty_cursor"); return true; }
        send(CheatAction.Destination.DELETE_CURSOR, ItemStack.EMPTY);
        return true;
    }
    private static boolean ready() {
        var client = Minecraft.getInstance();
        if (client.player == null || client.getConnection() == null) return false;
        var mode = LibraryConfig.CHEAT_MODE.get();
        if (mode == CheatAction.Mode.DISABLED || mode == CheatAction.Mode.CREATIVE_ONLY && !client.player.isCreative()) {
            message("disabled"); return false;
        }
        if (!client.getConnection().hasChannel(CheatPayload.TYPE)) { message("unavailable"); return false; }
        return true;
    }
    private static void send(CheatAction.Destination destination, ItemStack stack) {
        var menu = Minecraft.getInstance().player.containerMenu;
        ClientPacketDistributor.sendToServer(new CheatPayload(menu.containerId, menu.getStateId(), destination.ordinal(),
                stack.copy(), menu.getCarried().copy()));
    }
    private static void message(String key) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.translatable("cheat.nexi." + key));
    }
}
