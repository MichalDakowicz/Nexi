package nexi.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.screen.ItemBrowserScreen;

/** Client commands inspect viewer data. They never grant items, change recipes, or bypass server permissions. */
public final class NexiCommands {
    private record Request(boolean tree, String value) {}
    private static Request pending;
    private NexiCommands() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(NexiCommands::commands);
        NeoForge.EVENT_BUS.addListener(NexiCommands::tick);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> pending = null);
    }

    private static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nexi")
                .then(Commands.literal("reload").executes(context -> {
                    RecipeCatalog.invalidate();
                    context.getSource().sendSuccess(() -> Component.literal("NEXI snapshots invalidated. Use F3+T to reload resource-pack files."), false);
                    return 1;
                }))
                .then(Commands.literal("diagnostics").executes(context -> {
                    var catalog = RecipeCatalog.build();
                    context.getSource().sendSuccess(() -> Component.literal("NEXI API 1; revision " + RecipeCatalog.revision()
                            + "; " + catalog.recipes().size() + " pages; synced catalog complete=" + catalog.complete()), false);
                    for (String line : nexi.client.integration.NexiPlugins.diagnostics()) {
                        context.getSource().sendSuccess(() -> Component.literal(line), false);
                    }
                    for (String problem : nexi.client.data.ViewerResources.problems()) {
                        context.getSource().sendFailure(Component.literal(problem));
                    }
                    for (String line : ViewerDiagnostics.lines()) context.getSource().sendSuccess(() -> Component.literal(line), false);
                    var screen = Minecraft.getInstance().gui.screen();
                    if (screen != null && nexi.client.library.LibraryConfig.DEVELOPER.get()) {
                        for (var bounds : nexi.client.overlay.InventorySidebar.obstructions(screen)) context.getSource().sendSuccess(
                                () -> Component.literal("Exclusion: " + bounds), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("recipe").then(Commands.argument("id", StringArgumentType.greedyString()).executes(context -> {
                    pending = new Request(false, StringArgumentType.getString(context, "id"));
                    return 1;
                })))
                .then(Commands.literal("tree").then(Commands.argument("item", StringArgumentType.word()).executes(context -> {
                    pending = new Request(true, StringArgumentType.getString(context, "item"));
                    return 1;
                }))));
    }

    private static void tick(ClientTickEvent.Post event) {
        Request request = pending;
        if (request == null) return;
        pending = null;
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || !client.player.containerMenu.getCarried().isEmpty()) return;
        var screen = client.gui.screen();
        if (screen != null) return;
        var catalog = RecipeCatalog.build();
        if (request.tree()) {
            Identifier itemId = Identifier.tryParse(request.value());
            if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) { error("Unknown item: " + request.value()); return; }
            var output = BuiltInRegistries.ITEM.getValue(itemId).getDefaultInstance();
            if (catalog.find(output, false).stream().noneMatch(recipe -> !recipe.informational())) { error("No supported tree for " + itemId); return; }
            var browser = new ItemBrowserScreen();
            client.gui.setScreen(browser);
            RecipeOverlay.showTree(browser, output, null);
        } else {
            var recipe = catalog.recipes().stream().filter(view -> view.id().equals(request.value())
                    || view.id().equals(request.value() + "/0")).findFirst().orElse(null);
            if (recipe == null) { error("Unknown NEXI recipe id: " + request.value()); return; }
            var browser = new ItemBrowserScreen();
            client.gui.setScreen(browser);
            RecipeOverlay.open(browser, recipe.favoriteValue(0), false, recipe.id());
        }
    }

    private static void error(String message) { Minecraft.getInstance().player.sendOverlayMessage(Component.literal(message)); }
}
