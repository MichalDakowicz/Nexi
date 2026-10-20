package nexi.network;

import java.util.ArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import nexi.core.recipe.CheatAction;

/** Optional server capability; no common class references client config, screens or rendering. */
public final class CheatNetwork {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<CheatAction.Mode> MODE;
    static {
        var builder = new ModConfigSpec.Builder();
        MODE = builder.comment("DISABLED refuses NEXI create/delete. CREATIVE_ONLY permits creative players.",
                "ENABLED also permits players with the native COMMANDS_GAMEMASTER permission.",
                "Client cheat mode must also be enabled; it never grants server permissions.")
                .defineEnum("cheatActions", CheatAction.Mode.ENABLED);
        SPEC = builder.build();
    }
    private CheatNetwork() {}
    public static void register(IEventBus bus) { bus.addListener(CheatNetwork::payloads); }
    private static void payloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(CheatPayload.TYPE, CheatPayload.STREAM_CODEC, CheatNetwork::act);
    }
    private static void report(ServerPlayer player, String key) { player.sendSystemMessage(Component.translatable("cheat.nexi." + key), true); }
    private static void act(CheatPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        if (!CheatAction.allowed(MODE.get(), player.isCreative(), player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))) {
            report(player, "denied"); return;
        }
        var menu = player.containerMenu;
        if (!player.isAlive() || player.isSpectator() || menu.containerId != payload.containerId() || menu.getStateId() != payload.stateId()
                || !menu.stillValid(player) || !ItemStack.matches(menu.getCarried(), payload.cursor())) { report(player, "stale"); return; }
        if (payload.destination() < 0 || payload.destination() >= CheatAction.Destination.values().length) { report(player, "denied"); return; }
        var destination = CheatAction.Destination.values()[payload.destination()];
        if (destination == CheatAction.Destination.DELETE_CURSOR) {
            if (!payload.stack().isEmpty() || menu.getCarried().isEmpty()) { report(player, "stale"); return; }
            menu.setCarried(ItemStack.EMPTY); menu.broadcastChanges(); report(player, "deleted"); return;
        }
        var stack = payload.stack().copy();
        if (stack.isEmpty() || !stack.getItem().isEnabled(player.level().enabledFeatures())
                || !CheatAction.validAmount(stack.getCount(), stack.getMaxStackSize())) { report(player, "invalid"); return; }
        if (destination == CheatAction.Destination.CURSOR) {
            var carried = menu.getCarried();
            if (!carried.isEmpty() && (!ItemStack.isSameItemSameComponents(carried, stack)
                    || (long) carried.getCount() + stack.getCount() > carried.getMaxStackSize())) { report(player, "full"); return; }
            menu.setCarried(stack.copyWithCount(carried.getCount() + stack.getCount()));
        } else {
            // Work only on detached main-inventory copies, then commit once all output fits. Equipment,
            // custom menu slots, output slots and the cursor cannot become accidental insertion targets.
            var inventory = player.getInventory();
            var before = new ArrayList<ItemStack>();
            for (int slot = 0; slot < 36; slot++) before.add(inventory.getItem(slot).copy());
            var after = before.stream().map(ItemStack::copy).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            int remaining = stack.getCount();
            for (int pass = 0; pass < 2 && remaining > 0; pass++) for (int slot = 0; slot < after.size() && remaining > 0; slot++) {
                var target = after.get(slot);
                if (pass == 0 ? target.isEmpty() || !ItemStack.isSameItemSameComponents(target, stack) : !target.isEmpty()) continue;
                int moved = Math.min(remaining, Math.min(stack.getMaxStackSize(), inventory.getMaxStackSize()) - target.getCount());
                if (moved <= 0) continue;
                after.set(slot, stack.copyWithCount(target.getCount() + moved)); remaining -= moved;
            }
            if (remaining > 0) { report(player, "full"); return; }
            for (int slot = 0; slot < 36; slot++) if (!ItemStack.matches(before.get(slot), inventory.getItem(slot))) { report(player, "stale"); return; }
            for (int slot = 0; slot < 36; slot++) if (!ItemStack.matches(before.get(slot), after.get(slot))) inventory.setItem(slot, after.get(slot));
            inventory.setChanged(); player.inventoryMenu.broadcastChanges();
        }
        menu.broadcastChanges(); player.resetLastActionTime(); report(player, "created");
    }
}
