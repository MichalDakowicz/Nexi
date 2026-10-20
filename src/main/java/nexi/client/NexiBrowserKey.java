package nexi.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import nexi.Nexi;
import nexi.client.screen.ItemBrowserScreen;

public final class NexiBrowserKey {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Nexi.id("main"));
    private static final KeyMapping OPEN = new KeyMapping("key.nexi.open_browser", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_O, CATEGORY);

    private NexiBrowserKey() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(NexiBrowserKey::registerKeys);
        NeoForge.EVENT_BUS.addListener(NexiBrowserKey::tick);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN);
    }

    private static void tick(ClientTickEvent.Post event) {
        // Drain presses even while a screen is open, so a stale shortcut cannot open the browser after
        // typing in another screen. Opening from the tick also keeps its character callback out of search.
        while (OPEN.consumeClick()) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null && client.player != null && client.gui.screen() == null) {
                client.gui.setScreen(new ItemBrowserScreen());
            }
        }
    }
}
