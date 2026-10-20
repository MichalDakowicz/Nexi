package nexi.recipe;

import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

/** Requests native recipe sync on both integrated and dedicated servers, including undiscovered recipes. */
public final class RecipeSync {
    private RecipeSync() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RecipeSync::sync);
    }

    private static void sync(OnDatapackSyncEvent event) {
        // Vanilla's client recipe book contains only unlocked entries. Native NeoForge sync supplies the
        // server's actual datapack recipes without reconstructing them from potentially different client packs.
        event.sendRecipes(RecipeType.CRAFTING, RecipeType.SMELTING, RecipeType.BLASTING, RecipeType.SMOKING,
                RecipeType.CAMPFIRE_COOKING, RecipeType.STONECUTTING, RecipeType.SMITHING);
    }
}
