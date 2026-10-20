package nexi.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import nexi.Nexi;

/** Detached counters/timings only. No renderer batches or Minecraft objects survive a viewer revision. */
public final class ViewerDiagnostics {
    private static final Map<String, Long> nanos = new LinkedHashMap<>();
    private static final List<String> failures = new ArrayList<>();
    private static String phase = "idle";
    private static long frames, renderNanos, maxRenderNanos, renderedCells;
    private ViewerDiagnostics() {}
    public static void clear() { nanos.clear(); failures.clear(); phase = "invalidated"; frames = renderNanos = maxRenderNanos = renderedCells = 0; }
    public static <T> T task(String name, Supplier<T> action) {
        String parent = phase; phase = name; long started = System.nanoTime();
        try { return action.get(); }
        catch (RuntimeException | LinkageError exception) { failure(name, exception); throw exception; }
        finally { nanos.merge(name, System.nanoTime() - started, Long::sum); phase = parent.equals("invalidated") ? "idle" : parent; }
    }
    public static void failure(String name, Throwable exception) {
        if (failures.size() < 64) failures.add(name + ": " + exception.getClass().getSimpleName() + " " + exception.getMessage());
    }
    public static void render(long elapsed, int cells) { frames++; renderNanos += elapsed; maxRenderNanos = Math.max(maxRenderNanos, elapsed); renderedCells += cells; }
    public static boolean failed() { return !failures.isEmpty() || !nexi.client.data.ViewerResources.problems().isEmpty(); }
    public static List<String> lines() {
        var result = new ArrayList<String>(); result.add("Reload phase: " + phase + "; failures: " + failures.size());
        nanos.forEach((name, time) -> result.add(name + ": " + String.format(java.util.Locale.ROOT, "%.2f ms", time / 1_000_000.0)));
        result.add("GUI extraction frames=" + frames + "; cells=" + renderedCells + "; mean="
                + String.format(java.util.Locale.ROOT, "%.3f ms; max=%.3f ms", frames == 0 ? 0 : renderNanos / (frames * 1_000_000.0), maxRenderNanos / 1_000_000.0));
        result.addAll(failures); return List.copyOf(result);
    }
}
