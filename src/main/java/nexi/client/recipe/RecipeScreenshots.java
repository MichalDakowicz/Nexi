package nexi.client.recipe;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import nexi.client.library.LibraryConfig;
import nexi.core.grid.SidebarLayout.Bounds;

/** Captures the rendered recipe rectangle through 26.2's asynchronous GPU readback API. */
final class RecipeScreenshots {
    private static final nexi.core.recipe.AsyncTaskGate tasks = new nexi.core.recipe.AsyncTaskGate();
    private static long requestedTicket;
    private static net.minecraft.client.gui.screens.Screen owner;
    private static Bounds requested;
    private static boolean cleanFrame;
    private RecipeScreenshots() {}
    static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(RecipeScreenshots::endFrame);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.Closing event) -> {
            if (owner == event.getScreen()) clear();
        });
    }
    static void clear() { tasks.cancel(); requestedTicket = 0; owner = null; requested = null; cleanFrame = false; }
    static boolean cleanFrame() { return cleanFrame; }
    static void beginFrame(net.minecraft.client.gui.screens.Screen screen) {
        cleanFrame = requested != null && owner == screen;
    }
    static boolean capture(Bounds bounds) {
        if (tasks.busy()) return true;
        var client = Minecraft.getInstance();
        var screen = client.gui.screen();
        if (screen == null) return false;
        owner = screen;
        requested = bounds;
        requestedTicket = tasks.begin();
        return true;
    }
    private static void endFrame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) {
        if (requested == null) return;
        if (owner != Minecraft.getInstance().gui.screen() || !RecipeOverlay.isOpen(owner)) {
            clear();
            return;
        }
        if (!cleanFrame) return;
        var bounds = requested;
        long ticket = requestedTicket;
        requested = null; owner = null; cleanFrame = false;
        requestedTicket = 0;
        readback(bounds, ticket);
    }
    private static void readback(Bounds bounds, long ticket) {
        var client = Minecraft.getInstance();
        var screen = client.gui.screen();
        if (screen == null) { tasks.complete(ticket); return; }
        int guiWidth = screen.width, guiHeight = screen.height, scale = LibraryConfig.SCREENSHOT_SCALE.get();
        var target = client.gameRenderer.mainRenderTarget();
        int left = Math.clamp((int) ((long) bounds.x() * target.width / guiWidth), 0, target.width - 1);
        int top = Math.clamp((int) ((long) bounds.y() * target.height / guiHeight), 0, target.height - 1);
        int right = Math.clamp((int) ((long) (bounds.x() + bounds.width()) * target.width / guiWidth), left + 1, target.width);
        int bottom = Math.clamp((int) ((long) (bounds.y() + bounds.height()) * target.height / guiHeight), top + 1, target.height);
        int outputWidth = bounds.width() * scale, outputHeight = bounds.height() * scale;
        if ((long) outputWidth * outputHeight > 16_777_216L) { fail(new IllegalArgumentException("Recipe screenshot too large"), ticket); return; }
        try {
            Screenshot.takeScreenshot(target, image -> {
                NativeImage cropped;
                try (image) {
                    if (!tasks.current(ticket)) return;
                    cropped = crop(image, outputWidth, outputHeight, left, top, right, bottom);
                } catch (RuntimeException exception) { fail(exception, ticket); return; }
                try { net.minecraft.util.Util.ioPool().execute(() -> {
                    try (cropped) {
                        if (!tasks.current(ticket)) return;
                        var directory = client.gameDirectory.toPath().resolve("screenshots/nexi");
                        Files.createDirectories(directory);
                        var file = directory.resolve("recipe-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss"))
                                + "-" + java.util.UUID.randomUUID().toString().substring(0, 8) + ".png");
                        cropped.writeToFile(file);
                        client.execute(() -> {
                            if (!tasks.complete(ticket)) return;
                            var link = Component.literal(file.getFileName().toString()).withStyle(style -> style.withUnderlined(true)
                                    .withClickEvent(new ClickEvent.OpenFile(file.toFile())));
                            client.showDebugChat(Component.translatable("screenshot.success", link));
                        });
                    } catch (Exception exception) { fail(exception, ticket); }
                }); } catch (RuntimeException exception) { cropped.close(); fail(exception, ticket); }
            });
        } catch (RuntimeException exception) { fail(exception, ticket); }
    }
    private static NativeImage crop(NativeImage image, int width, int height, int left, int top, int right, int bottom) {
        var cropped = new NativeImage(width, height, false);
        try {
            // The GPU frame is already tooltip-free. Close native memory if conversion fails before
            // ownership can pass to the asynchronous file writer.
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                cropped.setPixel(x, y, image.getPixel(left + x * (right - left) / width, top + y * (bottom - top) / height));
            }
            return cropped;
        } catch (RuntimeException | Error exception) { cropped.close(); throw exception; }
    }
    private static void fail(Exception exception, long ticket) {
        Minecraft.getInstance().execute(() -> {
            if (!tasks.complete(ticket)) return;
            Minecraft.getInstance().showDebugChat(Component.translatable("screenshot.failure", exception.getMessage()));
        });
    }
}
