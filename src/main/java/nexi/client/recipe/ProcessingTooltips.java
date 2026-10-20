package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import nexi.core.recipe.ProcessingFacts;

/** Human explanations never become probabilities or quantities in the crafting planner. */
public final class ProcessingTooltips {
    private ProcessingTooltips() {}

    static String number(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    static Component label(ProcessingFacts.Info info) {
        return switch (info) {
            case ProcessingFacts.Fuel fuel -> Component.translatable("screen.nexi.fuel_items", number(fuel.items()));
            case ProcessingFacts.Compost compost -> Component.literal(number(compost.percent()) + "%");
            case ProcessingFacts.Notice notice -> notice.translated()
                    ? Component.translatable(notice.description()) : Component.literal(notice.description());
            case ProcessingFacts.NativePlan plan -> plan.translated()
                    ? Component.translatable(plan.description()) : Component.literal(plan.description());
        };
    }

    public static List<Component> lines(ProcessingFacts.Info info) {
        List<Component> lines = new ArrayList<>();
        switch (info) {
            case ProcessingFacts.Fuel fuel -> {
                lines.add(Component.translatable("screen.nexi.fuel_station",
                        ProcessingRecipes.stationItem(fuel.station()).getDefaultInstance().getHoverName()));
                lines.add(Component.translatable("screen.nexi.fuel_duration", number(fuel.seconds()), fuel.burnTicks()));
                lines.add(Component.translatable("screen.nexi.fuel_equivalent", number(fuel.items())));
                lines.add(Component.translatable("screen.nexi.fuel_manual"));
            }
            case ProcessingFacts.Compost compost -> {
                lines.add(Component.translatable("screen.nexi.compost_chance", number(compost.percent())));
                lines.add(Component.translatable("screen.nexi.compost_layers"));
                if (compost.chance() > 0) {
                    lines.add(Component.translatable("screen.nexi.compost_first"));
                    lines.add(Component.translatable("screen.nexi.compost_average", number(compost.expectedItems())));
                } else lines.add(Component.translatable("screen.nexi.compost_zero"));
            }
            case ProcessingFacts.Notice notice -> {
                lines.add(label(notice));
                lines.add(Component.literal(notice.source()));
            }
            case ProcessingFacts.NativePlan plan -> {
                lines.add(label(plan));
                lines.add(Component.literal(plan.source()));
                lines.add(Component.translatable(plan.process() == ProcessingFacts.Process.BREWING
                        ? "screen.nexi.brewing_plan" : "screen.nexi.native_plan_readonly"));
            }
        }
        if (!(info instanceof ProcessingFacts.Notice || info instanceof ProcessingFacts.NativePlan)) lines.add(Component.translatable("screen.nexi.processing_source"));
        return List.copyOf(lines);
    }

    static Component hint(ProcessingFacts.Info info) {
        var result = Component.empty();
        for (var line : lines(info)) {
            if (!result.getSiblings().isEmpty()) result.append("\n");
            result.append(line);
        }
        return result;
    }
}
