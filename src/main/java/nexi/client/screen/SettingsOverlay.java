package nexi.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.library.LibraryConfig;
import nexi.client.library.SavedHidden;
import nexi.client.library.SavedItems;
import org.lwjgl.glfw.GLFW;

/** Modal controls stay on the live owner screen: no removed(), menu disposal or native slot input. */
public final class SettingsOverlay {
    private record Setting(String name, String group, ModConfigSpec.ConfigValue<?> value, String help) {}
    private static Screen owner;
    private static EditBox search;
    private static List<AbstractWidget> widgets = List.of();
    private static int page;
    private static int width;
    private static int height;
    private static String preset;
    private static int selectedPreset = -1;
    private static final java.util.Set<Integer> keys = new java.util.HashSet<>();
    private static final java.util.Set<Integer> buttons = new java.util.HashSet<>();
    private SettingsOverlay() {}
    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::render);
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::key);
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::character);
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::click);
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::release);
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::keyRelease);
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::drag);
        bus.addListener(EventPriority.HIGHEST, SettingsOverlay::scroll);
        bus.addListener((ScreenEvent.Closing event) -> { if (owner == event.getScreen()) clear(); });
        bus.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) -> clear());
    }
    public static boolean active(Screen screen) { return owner == screen; }
    public static void open(Screen screen) {
        owner = screen; screen.setFocused(null); page = 0; preset = null; selectedPreset = -1; keys.clear(); buttons.clear();
        SavedItems.enterScreen(); rebuild("");
    }
    public static void clear() { owner = null; search = null; widgets = List.of(); keys.clear(); buttons.clear(); }
    private static String group(String name) {
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("search")) return "Search";
        if (lower.contains("cheat") || lower.contains("edit") || lower.contains("developer")) return "Developer";
        if (lower.contains("sidebar") || lower.contains("overlay")) return "Sidebars";
        if (lower.contains("recipe") || lower.contains("craft") || lower.contains("tree")) return "Recipes";
        return "General";
    }
    private static List<Setting> settings() {
        var result = new ArrayList<Setting>();
        for (var field : LibraryConfig.class.getFields()) {
            try {
                if (!(field.get(null) instanceof ModConfigSpec.ConfigValue<?> value)) continue;
                String name = String.join(".", value.getPath());
                var spec = LibraryConfig.SPEC.getSpec().get(value.getPath());
                String help = spec instanceof ModConfigSpec.ValueSpec facts ? facts.getComment() : name;
                result.add(new Setting(name, group(name), value, help == null ? name : help));
            } catch (ReflectiveOperationException exception) { throw new IllegalStateException(exception); }
        }
        String query = search == null ? "" : search.getValue().toLowerCase(java.util.Locale.ROOT);
        return result.stream().filter(setting -> (setting.group() + " " + setting.name() + " " + setting.help()).toLowerCase(java.util.Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(Setting::group).thenComparing(Setting::name)).toList();
    }
    private static Button button(String label, int x, int y, int w, Runnable action) {
        return Button.builder(Component.literal(label), ignored -> action.run()).bounds(x, y, w, 20).build();
    }
    private static String text(String key) { return Component.translatable("screen.nexi.settings." + key).getString(); }
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void set(ModConfigSpec.ConfigValue value, Object replacement) {
        value.set(replacement); nexi.client.library.ConfigProfiles.changed(value); LibraryConfig.SPEC.save();
        // Native configuration has range/type validation. Catalog-sensitive options compare their own
        // cache keys; other layout/render settings are read live. Favorite scope keeps its screen boundary.
    }
    private static void rebuild(String query) {
        if (owner == null) return;
        width = owner.width; height = owner.height;
        int x = Math.max(4, (width - 440) / 2); int panelWidth = Math.min(440, width - 8);
        search = new EditBox(Minecraft.getInstance().font, x + 8, 26, panelWidth - 16, 20, Component.translatable("screen.nexi.settings_search"));
        search.setValue(query);
        search.setResponder(text -> { page = 0; rows(); });
        rows();
    }
    private static void rows() {
        int x = Math.max(4, (width - 440) / 2); int panelWidth = Math.min(440, width - 8);
        var settings = settings(); int perPage = Math.max(1, (height - 133) / 24);
        int pages = Math.max(1, (settings.size() + perPage - 1) / perPage); page = Math.clamp(page, 0, pages - 1);
        var controls = new ArrayList<AbstractWidget>(); controls.add(search);
        int y = 52;
        for (var setting : settings.stream().skip((long) page * perPage).limit(perPage).toList()) {
            var value = setting.value().get();
            int controlX = x + panelWidth - 144;
            if (value instanceof Number) {
                var input = new EditBox(Minecraft.getInstance().font, controlX, y, 104, 20, Component.literal(setting.name()));
                input.setValue(value.toString());
                input.setTooltip(Tooltip.create(Component.literal(setting.help())));
                input.setResponder(text -> {
                    try {
                        Object replacement;
                        if (value instanceof Integer) replacement = Integer.valueOf(text);
                        else if (value instanceof Long) replacement = Long.valueOf(text);
                        else replacement = Double.valueOf(text);
                        var spec = (ModConfigSpec.ValueSpec) LibraryConfig.SPEC.getSpec().get(setting.value().getPath());
                        if (spec.test(replacement)) { set(setting.value(), replacement); input.setTextColor(0xFFFFFFFF); }
                        else input.setTextColor(0xFFFF5555);
                    } catch (NumberFormatException exception) { input.setTextColor(0xFFFF5555); }
                });
                controls.add(input);
            } else {
                var control = button(value.toString(), controlX, y, 104, () -> {
                    if (value instanceof Boolean bool) set(setting.value(), !bool);
                    else if (value instanceof Enum<?> enumeration) {
                        var values = enumeration.getDeclaringClass().getEnumConstants();
                        set(setting.value(), values[(enumeration.ordinal() + 1) % values.length]);
                    }
                    rows();
                });
                control.setTooltip(Tooltip.create(Component.literal(setting.help()))); controls.add(control);
            }
            controls.add(button("↺", x + panelWidth - 34, y, 26, () -> { set(setting.value(), setting.value().getDefault()); rows(); }));
            y += 24;
        }
        int footer = height - 72;
        controls.add(button("<", x + 8, footer, 22, () -> { page--; rows(); }));
        controls.add(button((page + 1) + "/" + pages, x + 34, footer, 48, () -> {}));
        controls.add(button(">", x + 86, footer, 22, () -> { page++; rows(); }));
        controls.add(button(Component.translatable("screen.nexi.settings.recover", SavedHidden.count()).getString(), x + 112, footer, Math.max(80, panelWidth - 198), () -> { SavedHidden.clear(); rows(); }));
        controls.add(button(Component.translatable("gui.done").getString(), x + panelWidth - 78, footer, 70, SettingsOverlay::clearVisible));
        int third = (panelWidth - 24) / 3;
        controls.add(button(text("defaults"), x + 8, height - 46, third, () -> { selectedPreset = 0; preset = text("defaults_preview"); }));
        controls.add(button(text("compact"), x + 12 + third, height - 46, third, () -> { selectedPreset = 1; preset = text("compact_preview"); }));
        controls.add(button(text("apply"), x + 16 + third * 2, height - 46, third, () -> {
            if (selectedPreset < 0) return;
            if (selectedPreset == 0) for (var setting : allSettings()) set(setting.value(), setting.value().getDefault());
            else { set(LibraryConfig.RECIPE_WIDTH, 160); set(LibraryConfig.RECIPE_HEIGHT, 180); set(LibraryConfig.SHOW_MOD_NAMES, false); set(LibraryConfig.TREE_BUTTONS, false); }
            preset = null; selectedPreset = -1; rows();
        }));
        controls.add(button(text("export"), x + 8, height - 22, (panelWidth - 20) / 2, () -> {
            boolean saved = nexi.client.library.ConfigProfiles.exportGlobal();
            preset = saved ? "Global defaults saved. Enable useGlobalDefaults to inherit them; instance overrides win." : "Global defaults could not be saved; inspect latest.log.";
        }));
        controls.add(button(text("inherit"), x + 12 + (panelWidth - 20) / 2, height - 22, (panelWidth - 20) / 2, () -> {
            if (!LibraryConfig.GLOBAL_DEFAULTS.get()) { preset = "Enable useGlobalDefaults before clearing instance overrides."; return; }
            nexi.client.library.ConfigProfiles.inheritAll(); rows();
        }));
        widgets = List.copyOf(controls);
    }
    private static List<Setting> allSettings() {
        var previous = search; search = null;
        try { return settings(); } finally { search = previous; }
    }
    private static void render(ScreenEvent.Render.Pre event) {
        if (!active(event.getScreen())) return;
        if (width != owner.width || height != owner.height) rebuild(search.getValue());
        GuiGraphicsExtractor graphics = event.getGuiGraphics(); var font = Minecraft.getInstance().font;
        graphics.nextStratum(); graphics.fill(0, 0, width, height, 0xF0181818);
        graphics.centeredText(font, Component.translatable("screen.nexi.settings"), width / 2, 10, 0xFFFFFFFF);
        int x = Math.max(4, (width - 440) / 2); int perPage = Math.max(1, (height - 133) / 24); int y = 58;
        for (var setting : settings().stream().skip((long) page * perPage).limit(perPage).toList()) {
            String group = Component.translatable("screen.nexi.settings.group." + setting.group().toLowerCase(java.util.Locale.ROOT)).getString();
            String label = Component.translatableWithFallback("nexi.configuration." + setting.name(), setting.name()).getString();
            graphics.text(font, font.plainSubstrByWidth(group + ": " + label, Math.min(440, width - 8) - 160), x + 8, y, 0xFFDDDDDD);
            y += 24;
        }
        for (var widget : widgets) widget.extractRenderState(graphics, event.getMouseX(), event.getMouseY(), event.getPartialTick());
        if (preset != null) graphics.setTooltipForNextFrame(font, font.split(Component.literal(preset), Math.max(60, Math.min(360, width - 24))), event.getMouseX(), event.getMouseY());
        graphics.extractDeferredElements(event.getMouseX(), event.getMouseY(), event.getPartialTick());
        event.setCanceled(true);
    }
    private static void key(ScreenEvent.KeyPressed.Pre event) {
        if (!active(event.getScreen())) return;
        if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) { keys.add(event.getKeyCode()); owner.setFocused(null); clearVisible(); }
        else for (var widget : widgets) if (widget.isFocused()) { widget.keyPressed(event.getKeyEvent()); break; }
        event.setCanceled(true);
    }
    private static void clearVisible() { owner = null; search = null; widgets = List.of(); }
    private static void keyRelease(ScreenEvent.KeyReleased.Pre event) {
        if (keys.remove(event.getKeyCode()) || active(event.getScreen())) event.setCanceled(true);
    }
    private static void character(ScreenEvent.CharacterTyped.Pre event) {
        if (!active(event.getScreen())) return;
        for (var widget : widgets) if (widget.isFocused()) { widget.charTyped(event.getCharacterEvent()); break; }
        event.setCanceled(true);
    }
    private static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!active(event.getScreen())) return;
        var mouse = event.getMouseButtonEvent(); buttons.add(mouse.button());
        var old = widgets;
        for (var widget : old) widget.setFocused(false);
        for (var widget : old) if (widget.isMouseOver(mouse.x(), mouse.y())) { widget.setFocused(true); widget.mouseClicked(mouse, event.isDoubleClick()); break; }
        event.setCanceled(true);
    }
    private static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!buttons.remove(event.getButton()) && !active(event.getScreen())) return;
        for (var widget : widgets) widget.mouseReleased(event.getMouseButtonEvent()); event.setCanceled(true);
    }
    private static void drag(ScreenEvent.MouseDragged.Pre event) {
        if (!active(event.getScreen())) return;
        for (var widget : widgets) if (widget.isFocused()) widget.mouseDragged(event.getMouseButtonEvent(), event.getDragX(), event.getDragY());
        event.setCanceled(true);
    }
    private static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!active(event.getScreen())) return;
        page += event.getScrollDeltaY() > 0 ? -1 : 1; rows(); event.setCanceled(true);
    }
}
