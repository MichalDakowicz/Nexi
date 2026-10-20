package nexi.mixin;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import nexi.network.CraftHistoryNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerCraftHistoryMixin {
    @Inject(method = "triggerRecipeCrafted", at = @At("HEAD"))
    private void nexi$recordStation(RecipeHolder<?> recipe, List<ItemStack> inputs, CallbackInfo callback) {
        CraftHistoryNetwork.station((ServerPlayer) (Object) this, recipe, inputs);
    }
}
