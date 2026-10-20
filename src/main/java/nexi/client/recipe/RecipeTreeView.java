package nexi.client.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.recipe.MaterialPlan;
import nexi.core.recipe.MaterialPlan.Node;
import nexi.core.recipe.MaterialPlan.Reason;
import nexi.core.recipe.InventoryMaterialPlan;
import nexi.core.recipe.TreeViewport;
import nexi.core.recipe.TreeBranches;
import org.jspecify.annotations.Nullable;
import nexi.client.library.SavedRecipeDefaults;

/** Read-only EMI-style tree on the original container. This view never sends inventory actions. */
final class RecipeTreeView {
    private record Drawn(Node<ItemResource> node, int x, int y) {}
    private record Line(@Nullable ItemResource resource, long amount, String label, int color) {}

    private final Screen owner;
    private final RecipeTreeModel model;
    private final TreeViewport camera = new TreeViewport();
    private final Map<ItemResource, Drawn> nodes = new LinkedHashMap<>();
    private final List<Line> lines = new ArrayList<>();
    private final Set<ItemResource> folded = new HashSet<>();
    private boolean materials;
    private boolean dragging;
    private int offset;
    private MaterialPlan.@Nullable Plan<ItemResource> displayed;
    private InventoryMaterialPlan.@Nullable Result<ItemResource> displayedProgress;
    private boolean displayedCrafting;
    private @Nullable TreeChoices chooser;
    private int summaryBasis;

    RecipeTreeView(Screen owner, RecipeView recipe, ItemStack output, RecipeCatalog.Snapshot catalog, boolean useDefaultRoot) {
        this.owner = owner;
        this.model = new RecipeTreeModel(recipe, output, catalog, useDefaultRoot);
        this.reset();
    }

    Bounds bounds() {
        int width = Math.min(Math.clamp(this.owner.width - 160, 176, 760), Math.max(1, this.owner.width - 8));
        int height = Math.min(Math.clamp(this.owner.height - 48, 140, 520), Math.max(1, this.owner.height - 8));
        return new Bounds((this.owner.width - width) / 2, (this.owner.height - height) / 2, width, height);
    }

    Bounds back() { var b = this.bounds(); return new Bounds(b.x() + 6, b.y() + 6, 12, 12); }
    private Bounds graph() { var b = this.bounds(); return new Bounds(b.x() + 5, b.y() + 38, b.width() - 10, Math.max(1, b.height() - 74)); }
    private Bounds minus() { var b = this.bounds(); return new Bounds(b.x() + 6, b.y() + 22, 12, 12); }
    private Bounds plus() { var b = this.bounds(); return new Bounds(b.x() + b.width() - 18, b.y() + 22, 12, 12); }
    private Bounds control(int index) {
        var b = this.bounds();
        int width = (b.width() - 19) / 4;
        return new Bounds(b.x() + 5 + index * (width + 3), b.y() + b.height() - 19, width, 14);
    }

    void refresh(RecipeCatalog.Snapshot catalog) {
        if (this.model.revision() != RecipeCatalog.revision() || this.model.defaultsChanged()) {
            this.model.refresh(catalog);
            if (this.chooser != null) this.chooser.refresh();
        }
        this.layout();
    }

    private void layout() {
        var plan = this.model.plan();
        var progress = this.model.progress();
        boolean crafting = CraftingPlan.active(this.model);
        if (this.displayed == plan && this.displayedProgress == progress && this.displayedCrafting == crafting) return;
        this.displayed = plan;
        this.displayedProgress = progress;
        this.displayedCrafting = crafting;
        this.nodes.clear();
        Map<Integer, List<Node<ItemResource>>> rows = new LinkedHashMap<>();
        var visible = TreeBranches.visible(plan, this.folded);
        plan.nodes().stream().filter(node -> visible.contains(node.resource()))
                .forEach(node -> rows.computeIfAbsent(node.depth(), ignored -> new ArrayList<>()).add(node));
        for (var row : rows.entrySet()) {
            int width = row.getValue().size();
            for (int index = 0; index < width; index++) {
                var node = row.getValue().get(index);
                this.nodes.put(node.resource(), new Drawn(node, index * 64 - (width - 1) * 32, row.getKey() * 64));
            }
        }
        this.lines.clear();
        this.lines.add(new Line(null, 0, crafting ? "screen.nexi.tree.missing_materials" : "screen.nexi.tree.materials", 0xFFFFFFFF));
        (crafting ? progress.materials() : plan.materials()).forEach(part ->
                this.lines.add(new Line(part.resource(), part.count(), "", 0xFFFFFFFF)));
        this.lines.add(new Line(null, 0, "screen.nexi.tree.surplus", 0xFF88FF88));
        (crafting ? progress.surplus() : plan.surplus()).forEach(part ->
                this.lines.add(new Line(part.resource(), part.count(), "", 0xFF88FF88)));
        this.lines.add(new Line(null, 0, "screen.nexi.tree.returned", 0xFF99DDFF));
        (crafting ? progress.returned() : plan.returned()).forEach(part ->
                this.lines.add(new Line(part.resource(), part.count(), "returned", 0xFF99DDFF)));
        var reusable = new LinkedHashMap<ItemResource, Long>();
        var wear = new LinkedHashMap<ItemResource, Long>();
        for (var node : plan.nodes()) {
            if (node.choice().formula().isEmpty()) continue;
            var formula = node.choice().formula().get();
            var current = progress.nodes().get(node.resource());
            long batches = crafting ? current == null ? 0 : current.batches() : node.batches();
            if (batches == 0) continue;
            formula.effects().catalysts().forEach(part -> reusable.merge(part.resource(), part.count(), Math::max));
            formula.effects().consumption().forEach((resource, chance) -> {
                if (chance.equals(nexi.core.recipe.CostFraction.ZERO)) formula.inputs().stream()
                        .filter(part -> part.resource().equals(resource)).findFirst().ifPresent(part -> reusable.merge(resource, part.count(), Math::max));
            });
            formula.effects().tools().forEach(tool -> wear.merge(tool.resource(),
                    Math.multiplyExact(Math.multiplyExact(batches, tool.count()), tool.damage()), Math::addExact));
        }
        if (!reusable.isEmpty()) {
            this.lines.add(new Line(null, 0, "screen.nexi.tree.reusable", 0xFFFFCC55));
            reusable.forEach((resource, count) -> this.lines.add(new Line(resource, count, "reserved", 0xFFFFCC55)));
        }
        if (!wear.isEmpty()) {
            this.lines.add(new Line(null, 0, "screen.nexi.tree.tool_wear", 0xFFFFCC55));
            wear.forEach((resource, count) -> this.lines.add(new Line(resource, count, "wear", 0xFFFFCC55)));
        }
        var problems = crafting ? progress.problems() : plan.problems();
        if (!problems.isEmpty()) {
            this.lines.add(new Line(null, 0, "screen.nexi.tree.unresolved", 0xFFFF7777));
            problems.forEach(problem -> this.lines.add(new Line(problem.resource(), problem.required(), "", 0xFFFF7777)));
        }
        this.clampOffset();
    }

    private void clampOffset() { this.offset = Math.clamp(this.offset, 0, Math.max(0, this.lines.size() * 22 - this.graph().height())); }

    private void reset() {
        this.layout();
        if (this.nodes.isEmpty()) this.camera.reset(this.graph().width() / 2.0 - 12, 12);
        else this.camera.fit(this.nodes.values().stream().mapToInt(node -> node.x() - 14).min().orElse(0), 0,
                this.nodes.values().stream().mapToInt(node -> node.x() + 40).max().orElse(24),
                this.nodes.values().stream().mapToInt(node -> node.y() + 34).max().orElse(34),
                this.graph().width(), this.graph().height());
    }

    void adjust(long delta) { this.model.target(this.model.target() + delta); this.layout(); }

    boolean click(MouseButtonEvent mouse, RecipeCatalog.Snapshot catalog) {
        this.layout();
        if (!this.bounds().contains(mouse.x(), mouse.y())) return false;
        if (this.chooser != null && this.graph().contains(mouse.x(), mouse.y())) {
            if (mouse.button() == 0 && this.chooser.done(this.graph(), mouse.x(), mouse.y())) this.chooser = null;
            else this.chooser.click(this.graph(), mouse);
            this.layout();
            return true;
        }
        if (mouse.button() == 1 && this.control(0).contains(mouse.x(), mouse.y())) {
            this.materials = true;
            this.summaryBasis = (this.summaryBasis + 1) % 3;
            return true;
        }
        if (mouse.button() == 0) {
            long step = mouse.hasShiftDown() ? 64 : 1;
            if (this.minus().contains(mouse.x(), mouse.y())) this.adjust(-step);
            else if (this.plus().contains(mouse.x(), mouse.y())) this.adjust(step);
            else if (this.control(0).contains(mouse.x(), mouse.y())) this.materials = !this.materials;
            else if (this.control(1).contains(mouse.x(), mouse.y())) { CraftingPlan.toggle(this.model); this.layout(); }
            else if (this.control(2).contains(mouse.x(), mouse.y())) this.reset();
            else if (this.control(3).contains(mouse.x(), mouse.y())) { this.model.refresh(catalog); this.layout(); }
            else if (!this.materials && this.graph().contains(mouse.x(), mouse.y())) {
                var node = this.controlNodeAt(mouse.x(), mouse.y(), false);
                if (node != null) {
                    this.chooser = new TreeChoices(this.model, node.node().resource());
                    return true;
                }
                node = this.nodeAt(mouse.x(), mouse.y());
                if (node != null) {
                    if (mouse.hasControlDown()) this.chooser = new TreeChoices(this.model, node.node().resource());
                    else if (!this.folded.add(node.node().resource())) this.folded.remove(node.node().resource());
                    this.displayed = null;
                    this.layout();
                } else this.dragging = true;
            }
        } else if (!this.materials && this.graph().contains(mouse.x(), mouse.y())) {
            var node = this.nodeAt(mouse.x(), mouse.y());
            if (node != null && mouse.hasShiftDown() && (mouse.button() == 1 || mouse.button() == 2)) {
                this.model.toggleDefault(node.node().resource(), mouse.button() == 1);
            } else if (node != null && mouse.button() == 2) this.model.cycle(node.node().resource());
            else if (node != null && mouse.button() == 1) this.model.toggleRaw(node.node().resource());
            else if (mouse.button() == 2) this.dragging = true;
            this.layout();
        }
        return true;
    }

    void release() { this.dragging = false; }
    void drag(double x, double y) { if (this.dragging && !this.materials && this.chooser == null) this.camera.pan(x, y); }

    void scroll(double steps, double x, double y) {
        if (!this.graph().contains(x, y)) return;
        if (this.chooser != null) this.chooser.scroll(this.graph(), steps);
        else if (this.materials) {
            this.offset -= (int) Math.signum(steps) * 44;
            this.clampOffset();
        } else {
            this.camera.zoom(steps, x - this.graph().x(), y - this.graph().y());
        }
    }

    private @Nullable Drawn nodeAt(double x, double y) {
        if (this.chooser != null || this.materials || !this.graph().contains(x, y)) return null;
        double localX = this.camera.worldX(x - this.graph().x());
        double localY = this.camera.worldY(y - this.graph().y());
        return this.nodes.values().stream().filter(node -> new Bounds(node.x(), node.y(), 24, 34).contains(localX, localY))
                .findFirst().orElse(null);
    }

    private @Nullable Drawn controlNodeAt(double x, double y, boolean recipe) {
        if (this.chooser != null || this.materials || !this.graph().contains(x, y)) return null;
        double localX = this.camera.worldX(x - this.graph().x());
        double localY = this.camera.worldY(y - this.graph().y());
        return this.nodes.values().stream().filter(node -> new Bounds(node.x() + (recipe ? 26 : -14), node.y() + 5, 12, 12)
                .contains(localX, localY)).findFirst().orElse(null);
    }

    @Nullable RecipeView recipePreviewAt(double x, double y) {
        if (this.chooser != null) return this.chooser.recipeAt(this.graph(), x, y);
        var node = this.controlNodeAt(x, y, true);
        return node == null ? null : this.model.recipe(node.node().resource());
    }

    @Nullable RecipeView openRecipeAt(double x, double y) {
        return this.chooser == null ? this.recipePreviewAt(x, y) : null;
    }

    MaterialPlan.@Nullable Plan<ItemResource> previewCostsAt(double x, double y) {
        if (this.chooser != null) return null;
        var node = this.controlNodeAt(x, y, true);
        return node == null ? null : this.model.costs(node.node().resource());
    }

    boolean closeChoices() {
        if (this.chooser == null) return false;
        this.chooser = null;
        return true;
    }

    private @Nullable Line lineAt(double x, double y) {
        if (!this.materials || !this.graph().contains(x, y)) return null;
        int index = (int) (y - this.graph().y() + this.offset) / 22;
        return index >= 0 && index < this.lines.size() ? this.lines.get(index) : null;
    }

    ItemStack itemAt(double x, double y) {
        if (this.chooser != null) return this.chooser.itemAt(this.graph(), x, y);
        var control = this.controlNodeAt(x, y, true);
        if (control != null) return control.node().resource().toStack();
        var node = this.nodeAt(x, y);
        if (node != null) return node.node().resource().toStack();
        var line = this.lineAt(x, y);
        return line == null || line.resource() == null ? ItemStack.EMPTY : line.resource().toStack();
    }

    boolean toggleDefaultAt(double x, double y, boolean clear) {
        var node = this.nodeAt(x, y);
        if (node == null) return false;
        this.model.toggleDefault(node.node().resource(), clear);
        this.layout();
        return true;
    }

    List<Component> tooltip(List<Component> original, double x, double y) {
        var result = new ArrayList<>(original);
        if (this.chooser != null) return result;
        if (this.model.plan().estimated()) result.add(Component.translatable("screen.nexi.tree.chance_cost").withStyle(ChatFormatting.GOLD));
        var drawn = this.nodeAt(x, y);
        if (drawn != null) {
            var node = drawn.node();
            result.add(Component.translatable("screen.nexi.tree.required", node.required()).withStyle(ChatFormatting.GRAY));
            this.appendProgress(result, node.resource());
            if (node.choice().formula().isPresent()) {
                var formula = node.choice().formula().get();
                result.add(Component.translatable("screen.nexi.tree.batches", node.batches(), formula.count()).withStyle(ChatFormatting.GRAY));
                result.add(Component.translatable("screen.nexi.tree.extra", node.surplus()).withStyle(ChatFormatting.GREEN));
                result.add(Component.literal(formula.id()).withStyle(ChatFormatting.DARK_GRAY));
            } else result.add(Component.translatable(reasonKey(node.choice().reason())).withStyle(
                    node.choice().reason() == Reason.RAW ? ChatFormatting.GRAY : ChatFormatting.RED));
            result.add(Component.translatable("screen.nexi.tree.node_help", this.model.choices(node.resource())).withStyle(ChatFormatting.GRAY));
            String saved = SavedRecipeDefaults.recipe(node.resource().toStack());
            if (saved != null) result.add(Component.translatable("screen.nexi.default_current", saved).withStyle(ChatFormatting.GOLD));
            result.add(Component.translatable("screen.nexi.tree.default_help").withStyle(ChatFormatting.GRAY));
        } else {
            var line = this.lineAt(x, y);
            if (line != null && line.resource() != null) {
                String amountKey = switch (line.label()) {
                    case "returned" -> "screen.nexi.tree.returned_amount";
                    case "reserved" -> "screen.nexi.tree.reserved_amount";
                    case "wear" -> "screen.nexi.tree.wear_amount";
                    default -> "screen.nexi.tree.required";
                };
                result.add(Component.translatable(amountKey, line.amount()).withStyle(ChatFormatting.GRAY));
                this.appendProgress(result, line.resource());
                this.model.plan().problems().stream().filter(problem -> problem.resource().equals(line.resource())).findFirst()
                        .ifPresent(problem -> result.add(Component.translatable(reasonKey(problem.reason())).withStyle(ChatFormatting.RED)));
            }
        }
        return result;
    }

    private long divisor() {
        if (this.summaryBasis == 0) return 1;
        if (this.summaryBasis == 2) return Math.max(1, this.model.target());
        if (this.displayedCrafting) {
            var root = this.displayedProgress.nodes().get(this.model.plan().root());
            return root == null ? 1 : Math.max(1, root.batches());
        }
        return this.model.plan().nodes().isEmpty() ? 1 : Math.max(1, this.model.plan().nodes().getFirst().batches());
    }

    private void appendProgress(List<Component> result, ItemResource resource) {
        var progress = this.model.progress().nodes().get(resource);
        if (!this.model.stockKnown()) result.add(Component.translatable("screen.nexi.tree.stock_unknown").withStyle(ChatFormatting.RED));
        else if (progress != null) {
            result.add(Component.translatable("screen.nexi.tree.owned", progress.available(), progress.used(), progress.required())
                    .withStyle(ChatFormatting.GOLD));
            result.add(Component.translatable("screen.nexi.tree.remaining", progress.remaining(), progress.batches())
                    .withStyle(progress.remaining() == 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            if (progress.batches() > 0) result.add(Component.translatable("screen.nexi.plan.ready_batches", progress.craftableBatches())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    @Nullable Component hint(double x, double y) {
        if (this.back().contains(x, y)) return Component.translatable("screen.nexi.back");
        if (this.minus().contains(x, y) || this.plus().contains(x, y)) return Component.translatable("screen.nexi.tree.target_help");
        if (this.control(0).contains(x, y)) return Component.translatable("screen.nexi.tree.cost_help").append("\n")
                .append(Component.translatable("screen.nexi.tree.basis_help"));
        if (this.control(1).contains(x, y)) return Component.translatable("screen.nexi.tree.crafting_help");
        if (this.control(2).contains(x, y)) return Component.translatable("screen.nexi.tree.reset_help");
        if (this.control(3).contains(x, y)) return Component.translatable("screen.nexi.tree.refresh_help");
        if (this.chooser != null) return this.chooser.done(this.graph(), x, y) ? Component.translatable("gui.done") : null;
        if (this.controlNodeAt(x, y, false) != null) return Component.translatable("screen.nexi.tree.choose_help");
        if (this.controlNodeAt(x, y, true) != null) return Component.translatable("screen.nexi.tree.recipe_help");
        if (this.graph().contains(x, y) && this.itemAt(x, y).isEmpty()) return Component.translatable("screen.nexi.tree.help");
        return null;
    }

    void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.layout();
        this.clampOffset();
        var panel = this.bounds();
        var graph = this.graph();
        var font = Minecraft.getInstance().font;
        graphics.nextStratum();
        EmiGui.patch(graphics, panel, 0, 0, 4, 1);
        graphics.centeredText(font, Component.translatable("screen.nexi.tree.title"), panel.x() + panel.width() / 2, panel.y() + 7, -1);
        EmiGui.arrow(graphics, this.back(), true, true, mouseX, mouseY);
        EmiGui.arrow(graphics, this.minus(), true, this.model.target() > 1, mouseX, mouseY);
        EmiGui.arrow(graphics, this.plus(), false, this.model.target() < 1_000_000, mouseX, mouseY);
        graphics.centeredText(font, Component.translatable("screen.nexi.tree.target", this.model.target()),
                panel.x() + panel.width() / 2, panel.y() + 24, -1);
        String[] controls = {this.materials ? "screen.nexi.tree.graph" : "screen.nexi.tree.materials",
                this.displayedCrafting ? "screen.nexi.tree.stop_plan" : "screen.nexi.tree.crafting",
                "screen.nexi.tree.reset", "screen.nexi.tree.refresh"};
        for (int index = 0; index < controls.length; index++) {
            var button = this.control(index);
            EmiGui.patch(graphics, button, 0, 16, 3, 6);
            graphics.centeredText(font, font.plainSubstrByWidth(Component.translatable(controls[index]).getString(), button.width() - 4),
                    button.x() + button.width() / 2, button.y() + 3, button.contains(mouseX, mouseY) ? 0xFF22FFFF : -1);
        }
        boolean complete = this.displayedCrafting ? this.displayedProgress.complete() : this.model.plan().complete();
        String status = !this.model.stockKnown() && this.displayedCrafting ? "screen.nexi.tree.stock_unknown"
                : !complete ? "screen.nexi.tree.partial" : this.model.plan().estimated() ? "screen.nexi.tree.chance_cost"
                : this.materials && this.summaryBasis != 0 ? this.summaryBasis == 1 ? "screen.nexi.tree.per_batch" : "screen.nexi.tree.per_item"
                : this.displayedCrafting ? "screen.nexi.tree.remaining_cost" : "screen.nexi.tree.complete";
        graphics.centeredText(font, font.plainSubstrByWidth(Component.translatable(status).getString(), panel.width() - 10),
                panel.x() + panel.width() / 2, panel.y() + panel.height() - 31,
                complete ? 0xFFCCCCCC : 0xFFFF7777);
        if (this.chooser != null) { this.chooser.render(graphics, graph, mouseX, mouseY); return; }
        graphics.enableScissor(graph.x(), graph.y(), graph.x() + graph.width(), graph.y() + graph.height());
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(graph.x(), graph.y());
            if (this.materials) this.drawMaterials(graphics);
            else {
                graphics.pose().translate((float) this.camera.x(), (float) this.camera.y());
                graphics.pose().scale((float) this.camera.zoom(), (float) this.camera.zoom());
                this.drawGraph(graphics, this.nodeAt(mouseX, mouseY));
            }
        } finally {
            graphics.pose().popMatrix();
            graphics.disableScissor();
        }
    }

    private void drawGraph(GuiGraphicsExtractor graphics, @Nullable Drawn hovered) {
        var font = Minecraft.getInstance().font;
        for (var parent : this.nodes.values()) {
            if (this.folded.contains(parent.node().resource())) continue;
            parent.node().choice().formula().ifPresent(recipe -> recipe.inputs().forEach(input -> {
                var child = this.nodes.get(input.resource());
                if (child == null) return;
                int x1 = parent.x() + 12, x2 = child.x() + 12;
                int y1 = parent.y() + 34, y2 = child.y(), middle = (y1 + y2) / 2;
                graphics.fill(x1, y1, x1 + 1, middle + 1, 0xFF999999);
                graphics.fill(Math.min(x1, x2), middle, Math.max(x1, x2) + 1, middle + 1, 0xFF999999);
                graphics.fill(x2, middle, x2 + 1, y2, 0xFF999999);
            }));
        }
        graphics.nextStratum();
        for (var drawn : this.nodes.values()) {
            var node = drawn.node();
            EmiGui.patch(graphics, new Bounds(drawn.x(), drawn.y(), 24, 24), 0, 16, 3, 6);
            graphics.item(node.resource().toStack(), drawn.x() + 4, drawn.y() + 4);
            graphics.text(font, "≡", drawn.x() - 12, drawn.y() + 6, 0xFF88BBFF, false);
            if (this.model.recipe(node.resource()) != null) graphics.text(font, ">", drawn.x() + 28, drawn.y() + 6, 0xFFFFCC55, false);
            if (SavedRecipeDefaults.recipe(node.resource().toStack()) != null) {
                graphics.text(font, "★", drawn.x() - 3, drawn.y() - 5, 0xFFFFCC55, false);
            }
            var progress = this.displayedProgress.nodes().get(node.resource());
            long amount = this.displayedCrafting && progress != null ? progress.remaining() : node.required();
            graphics.centeredText(font, font.plainSubstrByWidth((this.model.plan().estimated() ? "≈" : "") + amount, 58),
                    drawn.x() + 12, drawn.y() + 25, node.choice().reason() == Reason.RAW ? 0xFFCCCCCC : -1);
            if (this.folded.contains(node.resource()) && node.choice().formula().isPresent()) {
                graphics.text(font, "+", drawn.x() + 20, drawn.y() - 4, 0xFF88FF88, false);
            }
        }
        graphics.nextStratum();
        for (var drawn : this.nodes.values()) {
            var progress = this.displayedProgress.nodes().get(drawn.node().resource());
            if (this.model.stockKnown() && progress != null && progress.remaining() == 0) {
                graphics.fill(drawn.x() + 1, drawn.y() + 1, drawn.x() + 23, drawn.y() + 3, 0xFF44CC88);
            } else if (this.model.stockKnown() && progress != null && progress.used() > 0) {
                graphics.fill(drawn.x() + 1, drawn.y() + 1, drawn.x() + 23, drawn.y() + 3, 0xFFFFCC55);
            }
            if (drawn.node().choice().formula().isEmpty() && drawn.node().choice().reason() != Reason.RAW
                    && (progress == null || progress.remaining() > 0)) {
                graphics.fill(drawn.x() + 1, drawn.y() + 1, drawn.x() + 23, drawn.y() + 23, 0x70FF3333);
            }
        }
        if (hovered != null) graphics.fill(hovered.x() + 1, hovered.y() + 1, hovered.x() + 23, hovered.y() + 23, 0x40FFFFFF);
        if (this.nodes.isEmpty()) graphics.text(font, Component.translatable("screen.nexi.tree.amount_limit"), -60, 0, 0xFFFF7777, false);
    }

    private void drawMaterials(GuiGraphicsExtractor graphics) {
        var font = Minecraft.getInstance().font;
        int width = this.graph().width();
        for (int index = 0; index < this.lines.size(); index++) {
            int y = index * 22 - this.offset;
            if (y + 22 <= 0 || y >= this.graph().height()) continue;
            var line = this.lines.get(index);
            if (line.resource() == null) graphics.text(font, Component.translatable(line.label()), 4, y + 6, line.color(), false);
            else {
                ItemStack stack = line.resource().toStack();
                graphics.item(stack, 4, y + 2);
                String text = (this.model.plan().estimated() ? "≈" : "")
                        + nexi.core.recipe.CostFraction.of(line.amount(), this.divisor()).display() + " × " + stack.getHoverName().getString();
                graphics.text(font, font.plainSubstrByWidth(text, width - 30), 26, y + 6, line.color(), false);
            }
        }
    }

    private static String reasonKey(Reason reason) {
        return "screen.nexi.tree." + reason.name().toLowerCase(java.util.Locale.ROOT);
    }
}
