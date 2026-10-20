package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import nexi.Nexi;
import nexi.client.recipe.RecipeView.Kind;

/** Vanilla mechanics illustrations. Never instantiate menus or fire gameplay hooks while browsing. */
final class WorkstationExamples {
    private static final String SOURCE = "Vanilla 26.2 example; server/mod events, prior work, names and components may change costs/results.";
    private WorkstationExamples() {}

    static List<RecipeView> build() {
        var client = Minecraft.getInstance();
        if (client.level == null) return List.of();
        var enchantments = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .sorted(java.util.Comparator.comparing(holder -> holder.key().identifier().toString())).toList();
        List<ItemStack> defaults = new ArrayList<>();
        for (var item : BuiltInRegistries.ITEM) {
            try {
                ItemStack stack = item.getDefaultInstance();
                if (!stack.isEmpty() && item.isEnabled(client.getConnection().enabledFeatures())) defaults.add(stack);
            } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not read workstation default {}", BuiltInRegistries.ITEM.getKey(item), exception); }
        }
        List<RecipeView> views = new ArrayList<>();
        for (ItemStack item : defaults) {
            try {
                if (item.isDamageableItem()) {
                    ItemStack damaged = item.copyWithCount(1);
                    damaged.setDamageValue(Math.max(1, damaged.getMaxDamage() * 3 / 4));
                    for (ItemStack material : defaults) {
                        if (!damaged.isValidRepairItem(material)) continue;
                        ItemStack output = damaged.copy();
                        int repaired = Math.min(output.getDamageValue(), output.getMaxDamage() / 4);
                        if (repaired <= 0) continue;
                        output.setDamageValue(output.getDamageValue() - repaired);
                        anvil(views, "anvil/material", damaged, material.copyWithCount(1), output, 1,
                                "One material repairs up to 25% of maximum durability.");
                    }
                    ItemStack output = damaged.copy();
                    int remaining = (damaged.getMaxDamage() - damaged.getDamageValue()) * 2
                            + damaged.getMaxDamage() * 12 / 100;
                    output.setDamageValue(Math.max(0, damaged.getMaxDamage() - remaining));
                    anvil(views, "anvil/combine", damaged, damaged.copy(), output, 2,
                            "Combines remaining durability with a 12% bonus; compatible enchantments may merge.");
                    if (damaged.isCombineRepairable()) {
                        ItemStack repaired = damaged.copy();
                        repaired.setDamageValue(Math.max(0, damaged.getMaxDamage()
                                - (damaged.getMaxDamage() - damaged.getDamageValue()) * 2 - damaged.getMaxDamage() * 5 / 100));
                        repaired.set(DataComponents.REPAIR_COST, 0);
                        add(views, "grindstone/repair", Kind.GRINDSTONE, List.of(damaged, damaged.copy()), repaired,
                                "Combines remaining durability with a 5% bonus. Non-curse enchantments are removed; curses remain.");
                    }
                }
                if (!EnchantmentHelper.canStoreEnchantments(item)) continue;
                Holder<Enchantment> regular = enchantments.stream().filter(enchantment -> !enchantment.is(EnchantmentTags.CURSE)
                        && item.supportsEnchantment(enchantment)).findFirst().orElse(null);
                Holder<Enchantment> curse = enchantments.stream().filter(enchantment -> enchantment.is(EnchantmentTags.CURSE)
                        && item.supportsEnchantment(enchantment)).findFirst().orElse(null);
                if (regular == null) continue;
                ItemStack book = Items.ENCHANTED_BOOK.getDefaultInstance();
                EnchantmentHelper.updateEnchantments(book, mutable -> mutable.set(regular, 1));
                ItemStack enchanted = item.copy();
                EnchantmentHelper.updateEnchantments(enchanted, mutable -> mutable.set(regular, 1));
                anvil(views, "anvil/enchant", item.copyWithCount(1), book, enchanted.copy(),
                        Math.max(1, regular.value().getAnvilCost() / 2),
                        "Applies a supported enchantment from a book. Incompatible enchantments are rejected; survival cost must stay below 40 levels.");
                if (regular.value().getMaxLevel() > 1) {
                    ItemStack upgraded = enchanted.copy();
                    EnchantmentHelper.updateEnchantments(upgraded, mutable -> mutable.set(regular, 2));
                    anvil(views, "anvil/upgrade", enchanted.copy(), book.copy(), upgraded,
                            Math.max(1, regular.value().getAnvilCost() / 2) * 2,
                            "Equal enchantment levels merge into the next level, up to the native maximum.");
                }
                if (curse != null && Enchantment.areCompatible(regular, curse)) {
                    EnchantmentHelper.updateEnchantments(enchanted, mutable -> mutable.set(curse, 1));
                }
                ItemStack disenchanted = enchanted.copy();
                var kept = EnchantmentHelper.updateEnchantments(disenchanted,
                        mutable -> mutable.removeIf(enchantment -> !enchantment.is(EnchantmentTags.CURSE)));
                if (disenchanted.is(Items.ENCHANTED_BOOK) && kept.isEmpty()) disenchanted = disenchanted.transmuteCopy(Items.BOOK);
                int repairCost = 0;
                for (int count = 0; count < kept.size(); count++) repairCost = AnvilMenu.calculateIncreasedRepairCost(repairCost);
                disenchanted.set(DataComponents.REPAIR_COST, repairCost);
                add(views, "grindstone/disenchant", Kind.GRINDSTONE, List.of(enchanted), disenchanted,
                        "Removes non-curse enchantments and returns some XP. Curses remain; an empty enchanted book becomes a normal book.");
            } catch (RuntimeException exception) {
                Nexi.LOGGER.warn("NEXI could not illustrate workstation item {}", BuiltInRegistries.ITEM.getKey(item.getItem()), exception);
            }
        }
        return List.copyOf(views);
    }

    private static void anvil(List<RecipeView> views, String family, ItemStack input, ItemStack addition,
            ItemStack output, int basePrice, String explanation) {
        long price = (long) basePrice + input.getOrDefault(DataComponents.REPAIR_COST, 0)
                + addition.getOrDefault(DataComponents.REPAIR_COST, 0);
        if (price >= 40) return;
        output.set(DataComponents.REPAIR_COST, AnvilMenu.calculateIncreasedRepairCost(Math.max(
                input.getOrDefault(DataComponents.REPAIR_COST, 0), addition.getOrDefault(DataComponents.REPAIR_COST, 0))));
        add(views, family, Kind.ANVIL, List.of(input, addition), output, explanation + " Example cost: " + price + " levels.");
    }

    private static void add(List<RecipeView> views, String family, Kind kind, List<ItemStack> input,
            ItemStack output, String description) {
        GeneratedRecipes.add(views, family, kind, input, output,
                (kind == Kind.ANVIL ? Items.ANVIL : Items.GRINDSTONE).getDefaultInstance(), description, false, SOURCE);
    }
}
