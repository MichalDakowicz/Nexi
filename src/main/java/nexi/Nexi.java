package nexi;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import nexi.network.RecipeTransferNetwork;
import nexi.recipe.RecipeSync;
import org.slf4j.Logger;

@Mod(Nexi.MOD_ID)
public final class Nexi {
    public static final String MOD_ID = "nexi";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Nexi(IEventBus modBus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, nexi.network.CheatNetwork.SPEC);
        nexi.network.CheatNetwork.register(modBus);
        RecipeSync.register();
        RecipeTransferNetwork.register(modBus);
        nexi.network.CraftHistoryNetwork.register(modBus);
        nexi.network.MobLootNetwork.register(modBus);
        LOGGER.info("NEXI (Not Exactly Excessive Items) loading");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
