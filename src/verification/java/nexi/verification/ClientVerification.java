package nexi.verification;

import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.ViewerDiagnostics;
import nexi.client.library.LibraryConfig;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.recipe.RecipeView;
import nexi.core.recipe.MaterialPlan;

/** Drives only the isolated verification JVM; no native UI automation or normal-profile state is used. */
@Mod(value = "nexi_verification", dist = Dist.CLIENT)
public final class ClientVerification {
    private final long started = System.nanoTime();
    private final Map<String, Object> evidence = new LinkedHashMap<>();
    private final List<Long> frames = new ArrayList<>();
    private int stage, ticks;
    private long frameStart;
    private long lastProgress;
    private String capture;
    private boolean finished;
    public ClientVerification(IEventBus bus) {
        if (!Boolean.getBoolean("nexi.verification.client")) return;
        nexi.Nexi.LOGGER.info("NEXI isolated client verifier initialized");
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.GameShuttingDownEvent event) -> {
            if (!this.finished) nexi.Nexi.LOGGER.warn("Verification client stopped before results", new Throwable("Shutdown origin"));
        });
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> this.frameStart = System.nanoTime());
        NeoForge.EVENT_BUS.addListener(this::frame);
    }
    private static void check(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        Class<?> type = owner instanceof Class<?> value ? value : owner.getClass();
        var field = type.getDeclaredField(name); field.setAccessible(true);
        return field.get(owner instanceof Class<?> ? null : owner);
    }
    private void tick(ClientTickEvent.Post event) {
        if (this.finished) return;
        var client = Minecraft.getInstance();
        if (System.nanoTime() - this.lastProgress > 5_000_000_000L) {
            this.lastProgress = System.nanoTime();
            nexi.Nexi.LOGGER.info("NEXI verification stage={} world={} screen={}", this.stage, client.level != null, client.gui.screen());
        }
        try {
            if (System.nanoTime() - this.started > 240_000_000_000L) throw new IllegalStateException("Client verification timed out at stage " + this.stage + "; screen=" + client.gui.screen());
            if (client.level == null || client.player == null) return;
            this.ticks++;
            if (this.stage == 0 && this.ticks > 60) {
                LibraryConfig.JEI_BRIDGE.set(net.neoforged.fml.ModList.get().isLoaded("jei"));
                RecipeCatalog.invalidate();
                var catalog = RecipeCatalog.build();
                check(catalog.complete(), "Actual native recipe sync incomplete");
                this.evidence.put("native_recipe_views", catalog.recipes().size());
                this.evidence.put("recipe_kinds", catalog.recipes().stream().map(view -> view.kind().name()).distinct().sorted().toList());
                var potion = PotionContents.createItemStack(Items.POTION, Potions.STRONG_HEALING);
                var screen = new InventoryScreen(client.player); client.gui.setScreen(screen);
                check(RecipeOverlay.showTree(screen, potion, null), "Actual potion tree did not open");
                Object session = field(RecipeOverlay.class, "session");
                Object tree = field(session, "tree"); Object model = field(tree, "model");
                var planMethod = model.getClass().getDeclaredMethod("plan"); planMethod.setAccessible(true);
                var plan = (MaterialPlan.Plan<?>) planMethod.invoke(model);
                check(plan.complete(), "Actual potion tree incomplete: " + plan.problems());
                this.evidence.put("potion_materials", plan.materials().toString());
                this.evidence.put("potion_surplus", plan.surplus().toString());
                check(!catalog.find(Items.FIREWORK_STAR.getDefaultInstance(), false).isEmpty(), "Actual default star lookup empty");
                check(!catalog.find(Items.FIREWORK_ROCKET.getDefaultInstance(), false).isEmpty(), "Actual default rocket lookup empty");
                this.evidence.put("star_pages", catalog.find(Items.FIREWORK_STAR.getDefaultInstance(), false).size());
                this.evidence.put("rocket_pages", catalog.find(Items.FIREWORK_ROCKET.getDefaultInstance(), false).size());
                this.evidence.put("catalog_failures", ViewerDiagnostics.lines());
                check(!ViewerDiagnostics.failed(), "Native catalog reported extraction failures");
                this.capture = "potion-tree"; this.stage = 1; this.ticks = 0;
            } else if (this.stage == 1 && this.ticks > 60) {
                RecipeOverlay.clearWorld(); RecipeCatalog.invalidate();
                var screen = new InventoryScreen(client.player); client.gui.setScreen(screen);
                check(RecipeOverlay.open(screen, Items.FIREWORK_STAR.getDefaultInstance(), false), "Native star recipe screen did not open");
                this.capture = "firework-stars"; this.stage = 2; this.ticks = 0;
            } else if (this.stage == 2 && this.ticks > 60) {
                if (net.neoforged.fml.ModList.get().isLoaded("jei")) {
                    var views = RecipeCatalog.build().recipes().stream().filter(view -> view.id().contains("nexi_verification:bridge")).toList();
                    check(!views.isEmpty(), "JEI stable fixture recipe was not bridged");
                    check(views.stream().allMatch(view -> view.widgets() != null), "JEI fixture missing native drawable widgets");
                    this.evidence.put("jei_bridge_pages", views.stream().map(RecipeView::id).toList());
                }
                this.evidence.put("render_diagnostics", ViewerDiagnostics.lines());
                this.evidence.put("frame_count", this.frames.size());
                this.evidence.put("mean_frame_ms", this.frames.stream().mapToLong(Long::longValue).average().orElse(0) / 1_000_000.0);
                this.evidence.put("status", "passed"); this.finish();
            }
        } catch (Throwable exception) {
            this.evidence.put("status", "failed"); this.evidence.put("error", exception.toString());
            nexi.Nexi.LOGGER.error("NEXI isolated client verification failed", exception); this.finish();
        }
    }
    private void frame(RenderFrameEvent.Post event) {
        if (this.finished) return;
        if (this.stage > 0) this.frames.add(System.nanoTime() - this.frameStart);
        if (this.capture == null) return;
        var file = Minecraft.getInstance().gameDirectory.toPath().resolve(this.capture + ".png"); this.capture = null;
        Screenshot.takeScreenshot(Minecraft.getInstance().gameRenderer.mainRenderTarget(), image -> {
            try (image) { image.writeToFile(file); }
            catch (Exception exception) { nexi.Nexi.LOGGER.error("Verification screenshot failed", exception); }
        });
    }
    private void finish() {
        this.finished = true;
        try { Files.writeString(Minecraft.getInstance().gameDirectory.toPath().resolve("verification-results.json"),
                new GsonBuilder().setPrettyPrinting().create().toJson(this.evidence)); }
        catch (Exception exception) { nexi.Nexi.LOGGER.error("Could not save verification report", exception); }
        Minecraft.getInstance().stop();
    }
}
