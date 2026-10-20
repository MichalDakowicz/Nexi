package nexi.verification;

import com.mojang.serialization.JsonOps;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.CheatAction;
import nexi.core.recipe.MobLootSummary;
import nexi.network.CheatNetwork;
import nexi.network.CheatPayload;
import nexi.network.CraftRecipePayload;
import nexi.network.FillRecipePayload;

/** Tests use real registries, recipes, player inventories, menus and native server handlers. */
@Mod("nexi_verification")
public final class NativeVerification {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, "nexi_verification");
    public NativeVerification(IEventBus bus) {
        TESTS.register("native_recipe_families", () -> NativeVerification::recipeFamilies);
        TESTS.register("native_brewing_fireworks", () -> NativeVerification::brewingFireworks);
        TESTS.register("fill_and_craft_conservation", () -> NativeVerification::fillAndCraft);
        TESTS.register("stale_and_wrong_output_refusal", () -> NativeVerification::staleRefusal);
        TESTS.register("cursor_and_capacity_refusal", () -> NativeVerification::cursorRefusal);
        TESTS.register("cheat_permission_and_cursor", () -> NativeVerification::cheatPolicy);
        TESTS.register("native_entity_loot", () -> NativeVerification::entityLoot);
        TESTS.register(bus);
    }
    private static void check(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static ServerPlayer player(GameTestHelper helper, GameType mode) {
        var player = (ServerPlayer) helper.makeMockServerPlayer(mode);
        player.connection = new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
            @Override public void send(Packet<?> packet) {}
        };
        player.containerMenu = player.inventoryMenu;
        return player;
    }
    private static void invoke(String owner, String method, Object payload, ServerPlayer player) {
        try {
            var context = (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(), new Class<?>[]{IPayloadContext.class},
                    (proxy, called, args) -> switch (called.getName()) {
                        case "player" -> player;
                        case "connection" -> player.connection.getConnection();
                        case "toString" -> "Native verification context";
                        default -> throw new UnsupportedOperationException(called.getName());
                    });
            var handler = Class.forName(owner).getDeclaredMethod(method, payload.getClass(), IPayloadContext.class);
            handler.setAccessible(true); handler.invoke(null, payload, context);
        } catch (ReflectiveOperationException exception) { throw new AssertionError("Native handler failed", exception); }
    }
    private static FillRecipePayload request(ServerPlayer player, int sets) {
        return new FillRecipePayload(player.containerMenu.containerId, player.containerMenu.getStateId(), Identifier.parse("minecraft:oak_planks"),
                ItemResource.of(Items.OAK_PLANKS), 4, sets);
    }
    private static long count(ServerPlayer player, net.minecraft.world.item.Item item) {
        long count = 0;
        for (int slot = 0; slot < 36; slot++) if (player.getInventory().getItem(slot).is(item)) count += player.getInventory().getItem(slot).getCount();
        for (var slot : ((AbstractCraftingMenu) player.containerMenu).getInputGridSlots()) if (slot.getItem().is(item)) count += slot.getItem().getCount();
        if (player.containerMenu.getCarried().is(item)) count += player.containerMenu.getCarried().getCount();
        return count;
    }
    private static void recipeFamilies(GameTestHelper helper) {
        var all = helper.getLevel().getServer().getRecipeManager().getRecipes();
        for (var type : List.of(RecipeType.CRAFTING, RecipeType.SMELTING, RecipeType.BLASTING, RecipeType.SMOKING,
                RecipeType.CAMPFIRE_COOKING, RecipeType.STONECUTTING, RecipeType.SMITHING)) {
            check(all.stream().anyMatch(holder -> holder.value().getType() == type), "Missing actual native recipe family " + type);
        }
        check(all.stream().anyMatch(holder -> holder.value() instanceof FireworkStarRecipe), "Native star recipe absent");
        check(all.stream().anyMatch(holder -> holder.value() instanceof FireworkStarFadeRecipe), "Native fade recipe absent");
        check(all.stream().anyMatch(holder -> holder.value() instanceof FireworkRocketRecipe), "Native rocket recipe absent");
        helper.succeed();
    }
    private static CraftingInput grid(List<ItemStack> items) {
        var cells = new ArrayList<ItemStack>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        for (int i = 0; i < items.size(); i++) cells.set(i, items.get(i));
        return CraftingInput.of(3, 3, cells);
    }
    private static void brewingFireworks(GameTestHelper helper) {
        var brewing = helper.getLevel().potionBrewing();
        var water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        check(brewing.hasMix(water, Items.NETHER_WART.getDefaultInstance()), "Water to awkward mix missing");
        check(ItemStack.isSameItemSameComponents(brewing.mix(Items.NETHER_WART.getDefaultInstance(), water),
                PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)), "Native awkward components differ");
        var recipes = helper.getLevel().getServer().getRecipeManager().getRecipes();
        var starRecipe = (CraftingRecipe) recipes.stream().filter(holder -> holder.value() instanceof FireworkStarRecipe).findFirst().orElseThrow().value();
        var fadeRecipe = (CraftingRecipe) recipes.stream().filter(holder -> holder.value() instanceof FireworkStarFadeRecipe).findFirst().orElseThrow().value();
        var rocketRecipe = (CraftingRecipe) recipes.stream().filter(holder -> holder.value() instanceof FireworkRocketRecipe).findFirst().orElseThrow().value();
        var dye = BuiltInRegistries.ITEM.getOptional(Identifier.parse("minecraft:red_dye")).orElseThrow().getDefaultInstance();
        var input = grid(List.of(Items.GUNPOWDER.getDefaultInstance(), dye, Items.FEATHER.getDefaultInstance(), Items.DIAMOND.getDefaultInstance()));
        check(starRecipe.matches(input, helper.getLevel()), "Native star sample rejected");
        var star = starRecipe.assemble(input);
        check(!star.isEmpty(), "Native star result empty");
        var fadeInput = grid(List.of(star, dye));
        check(fadeRecipe.matches(fadeInput, helper.getLevel()), "Native fade sample rejected");
        var faded = fadeRecipe.assemble(fadeInput);
        for (int flight = 1; flight <= 3; flight++) {
            var items = new ArrayList<ItemStack>(List.of(Items.PAPER.getDefaultInstance(), faded));
            for (int i = 0; i < flight; i++) items.add(Items.GUNPOWDER.getDefaultInstance());
            var rocketInput = grid(items);
            check(rocketRecipe.matches(rocketInput, helper.getLevel()), "Native rocket rejected flight " + flight);
            check(rocketRecipe.assemble(rocketInput).getCount() == 3, "Rocket batch count differs");
        }
        helper.succeed();
    }
    private static void fillAndCraft(GameTestHelper helper) {
        var player = player(helper, GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 3));
        invoke("nexi.network.RecipeTransferNetwork", "fill", request(player, 1), player);
        check(count(player, Items.OAK_LOG) == 3, "Fill lost or duplicated logs");
        check(((AbstractCraftingMenu) player.containerMenu).getInputGridSlots().stream().anyMatch(slot -> slot.getItem().is(Items.OAK_LOG)), "Fill did not reach native grid");
        invoke("nexi.network.DirectCraftingNetwork", "craft", new CraftRecipePayload(request(player, 0), false, false), player);
        check(count(player, Items.OAK_LOG) == 2 && count(player, Items.OAK_PLANKS) == 4, "Craft violated log/plank conservation");
        helper.succeed();
    }
    private static void staleRefusal(GameTestHelper helper) {
        var player = player(helper, GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 3));
        var valid = request(player, 1);
        var stale = new FillRecipePayload(valid.containerId(), valid.stateId() + 1, valid.recipe(), valid.output(), 4, 1);
        invoke("nexi.network.RecipeTransferNetwork", "fill", stale, player);
        var wrong = new FillRecipePayload(valid.containerId(), valid.stateId(), valid.recipe(), ItemResource.of(Items.DIAMOND), 4, 1);
        invoke("nexi.network.RecipeTransferNetwork", "fill", wrong, player);
        check(count(player, Items.OAK_LOG) == 3 && count(player, Items.DIAMOND) == 0, "Refusal mutated physical stock");
        check(((AbstractCraftingMenu) player.containerMenu).getInputGridSlots().stream().allMatch(slot -> slot.getItem().isEmpty()), "Rejected request changed grid");
        helper.succeed();
    }
    private static void cursorRefusal(GameTestHelper helper) {
        var player = player(helper, GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 3));
        player.containerMenu.setCarried(new ItemStack(Items.DIAMOND, 2));
        invoke("nexi.network.RecipeTransferNetwork", "fill", request(player, 1), player);
        invoke("nexi.network.DirectCraftingNetwork", "craft", new CraftRecipePayload(request(player, 0), false, false), player);
        check(count(player, Items.OAK_LOG) == 3 && count(player, Items.OAK_PLANKS) == 0 && player.containerMenu.getCarried().getCount() == 2,
                "Occupied cursor refusal mutated stock");
        helper.succeed();
    }
    private static void cheatPolicy(GameTestHelper helper) {
        var previous = CheatNetwork.MODE.get();
        try {
            CheatNetwork.MODE.set(CheatAction.Mode.CREATIVE_ONLY);
            var survival = player(helper, GameType.SURVIVAL);
            invoke("nexi.network.CheatNetwork", "act", new CheatPayload(0, survival.containerMenu.getStateId(), 0, new ItemStack(Items.DIAMOND, 3), ItemStack.EMPTY), survival);
            check(count(survival, Items.DIAMOND) == 0, "Survival create bypassed creative-only policy");
            var creative = player(helper, GameType.CREATIVE);
            invoke("nexi.network.CheatNetwork", "act", new CheatPayload(0, creative.containerMenu.getStateId(), 0, new ItemStack(Items.DIAMOND, 3), ItemStack.EMPTY), creative);
            check(creative.containerMenu.getCarried().getCount() == 3, "Authorized cursor create failed");
            var before = creative.containerMenu.getCarried().copy();
            invoke("nexi.network.CheatNetwork", "act", new CheatPayload(0, creative.containerMenu.getStateId(), 2, ItemStack.EMPTY, new ItemStack(Items.EMERALD, 3)), creative);
            check(ItemStack.matches(before, creative.containerMenu.getCarried()), "Stale cursor delete deleted a different item");
            invoke("nexi.network.CheatNetwork", "act", new CheatPayload(0, creative.containerMenu.getStateId(), 2, ItemStack.EMPTY, before), creative);
            check(creative.containerMenu.getCarried().isEmpty(), "Authorized exact cursor delete failed");
        } finally { CheatNetwork.MODE.set(previous); }
        helper.succeed();
    }
    private static void entityLoot(GameTestHelper helper) {
        var registries = helper.getLevel().getServer().reloadableRegistries();
        var table = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("minecraft:entities/pig")));
        var encoded = LootTable.DIRECT_CODEC.encodeStart(registries.lookup().createSerializationContext(JsonOps.INSTANCE), table).getOrThrow();
        var drops = MobLootSummary.read(encoded, id -> null);
        check(drops.stream().anyMatch(drop -> drop.id().equals("minecraft:porkchop") && drop.smelt()), "Actual pig loot lost porkchop/smelting metadata");
        helper.succeed();
    }
}
