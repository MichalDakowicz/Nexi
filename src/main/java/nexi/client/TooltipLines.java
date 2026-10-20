package nexi.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Shared hint wrapping for native deferred tooltips and the modal's explicit tooltip pass. */
public final class TooltipLines {
    private TooltipLines() {}

    public static List<FormattedCharSequence> wrap(Component text, int screenWidth) {
        // The Component tooltip overload keeps one visual-order line, even when text contains newlines.
        // Split before either render path so long search help cannot span the entire viewport.
        return Minecraft.getInstance().font.split(text, Math.max(1, Math.min(280, screenWidth - 24)));
    }
}
