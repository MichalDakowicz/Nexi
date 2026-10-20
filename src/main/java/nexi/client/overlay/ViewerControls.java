package nexi.client.overlay;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.library.LibraryConfig;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.screen.SettingsOverlay;
import nexi.core.grid.SidebarLayout.Bounds;

/** Always-reachable controls; native menu remains open while settings or recipes are displayed. */
public final class ViewerControls {
    private static Screen effectOwner;
    private static List<Bounds> effects = List.of();
    private static final java.util.Set<Integer> pressed = new java.util.HashSet<>();
    private static Screen pressOwner;
    private ViewerControls() {}
    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, ViewerControls::click);
        bus.addListener(EventPriority.HIGHEST, ViewerControls::release);
        bus.addListener(EventPriority.LOWEST, ViewerControls::onEffects);
        bus.addListener((ScreenEvent.Closing event) -> { if (pressOwner == event.getScreen()) { pressOwner = null; pressed.clear(); } if (effectOwner == event.getScreen()) { effectOwner = null; effects = List.of(); } });
    }
    public static List<Bounds> controls(Screen screen) {
        return List.of(new Bounds(screen.width - 18, screen.height - 20, 16, 16), new Bounds(screen.width - 36, screen.height - 20, 16, 16));
    }
    public static List<Bounds> effects(Screen screen) { return effectOwner == screen && !RecipeOverlay.isOpen(screen) ? effects : List.of(); }
    public static boolean contains(Screen screen, double x, double y) { return controls(screen).stream().anyMatch(bounds -> bounds.contains(x, y)); }
    public static void render(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (SettingsOverlay.active(screen)) return;
        var bounds = controls(screen); var font = Minecraft.getInstance().font;
        for (int index = 0; index < bounds.size(); index++) {
            var button = bounds.get(index); boolean hovered = button.contains(mouseX, mouseY);
            graphics.fill(button.x(), button.y(), button.x() + 16, button.y() + 16, hovered ? 0xC0808080 : 0x90606060);
            if (index == 0) nexi.client.recipe.EmiGui.configButton(graphics, button, hovered);
            else graphics.centeredText(font, LibraryConfig.OVERLAY_VISIBLE.get() ? "◉" : "○", button.x() + 8, button.y() + 4, 0xFFFFFFFF);
            if (hovered) graphics.setTooltipForNextFrame(Component.translatable(index == 0 ? "screen.nexi.settings" : "key.nexi.toggle_overlay"), mouseX, mouseY);
        }
    }
    private static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        var screen = event.getScreen(); var mouse = event.getMouseButtonEvent();
        if (SettingsOverlay.active(screen) || !(screen instanceof AbstractContainerScreen<?> || screen instanceof nexi.client.screen.ItemBrowserScreen)) return;
        var buttons = controls(screen);
        if (mouse.button() == 0 && contains(screen, mouse.x(), mouse.y())) {
            pressOwner = screen; pressed.add(mouse.button()); screen.setFocused(null);
            if (buttons.getFirst().contains(mouse.x(), mouse.y())) SettingsOverlay.open(screen);
            else { LibraryConfig.OVERLAY_VISIBLE.set(!LibraryConfig.OVERLAY_VISIBLE.get()); LibraryConfig.SPEC.save(); }
            event.setCanceled(true); return;
        }
        if (screen instanceof RecipeBookAccess access && LibraryConfig.RECIPE_BOOK_ACTION.get() != LibraryConfig.BookAction.VANILLA) {
            var position = access.nexi$recipeBookButtonPosition();
            if (mouse.button() == 0 && new Bounds(position.x(), position.y(), 20, 18).contains(mouse.x(), mouse.y())) {
                pressOwner = screen; pressed.add(mouse.button());
                if (LibraryConfig.RECIPE_BOOK_ACTION.get() == LibraryConfig.BookAction.ALL_RECIPES) RecipeOverlay.openAll(screen);
                else if (LibraryConfig.RECIPE_BOOK_ACTION.get() == LibraryConfig.BookAction.TOGGLE_OVERLAY) {
                    LibraryConfig.OVERLAY_VISIBLE.set(!LibraryConfig.OVERLAY_VISIBLE.get()); LibraryConfig.SPEC.save();
                }
                event.setCanceled(true);
            }
        }
    }
    private static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (pressOwner == event.getScreen() && pressed.remove(event.getButton())) { event.setCanceled(true); if (pressed.isEmpty()) pressOwner = null; }
    }
    private static void onEffects(ScreenEvent.RenderInventoryMobEffects event) {
        effectOwner = event.getScreen(); effects = List.of();
        var mode = LibraryConfig.EFFECT_LAYOUT.get();
        if (mode == LibraryConfig.EffectLayout.HIDDEN) { event.setCanceled(true); return; }
        if (mode == LibraryConfig.EffectLayout.COMPACT || mode == LibraryConfig.EffectLayout.LEFT) event.setCompact(true);
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        if (mode == LibraryConfig.EffectLayout.LEFT) event.setHorizontalOffset(Math.max(0, screen.getLeftPos() - 34));
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var visible = player.getActiveEffects().stream().filter(net.neoforged.neoforge.client.ClientHooks::shouldRenderEffect).sorted().toList();
        int count = visible.size();
        if (count == 0) return;
        var textWidths = new java.util.ArrayList<Integer>();
        var font = screen.getFont();
        for (int index = 0; index < count; index++) {
            var effect = visible.get(index);
            var name = effect.getEffect().value().getDisplayName().copy();
            if (effect.getAmplifier() >= 1 && effect.getAmplifier() <= 9) name.append(" ").append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
            var duration = net.minecraft.world.effect.MobEffectUtil.formatDuration(effect, 1.0F, player.level().tickRateManager().tickrate());
            // Vanilla sizes each background to its text, not all available space beside the menu.
            // Reserving the latter erased entire sidebar rows and produced a large empty band.
            textWidths.add(Math.max(font.width(name), font.width(duration)));
        }
        effects = nexi.core.grid.InventoryEffectLayout.bounds(event.getHorizontalOffset(), screen.getTopPos(), event.getAvailableSpace(), event.isCompact(), textWidths);
    }
    public static void clear() { effectOwner = null; effects = List.of(); pressOwner = null; pressed.clear(); }
}
