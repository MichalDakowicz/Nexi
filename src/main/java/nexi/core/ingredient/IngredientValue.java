package nexi.core.ingredient;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.math.BigInteger;
import java.util.Objects;
import nexi.core.recipe.CostFraction;

/** Detached ingredient identity and exact quantity; unknown types remain round-trippable without registries. */
public record IngredientValue(String type, JsonElement data, CostFraction amount) {
    public static final String ITEM = "minecraft:item";
    public static final String FLUID = "minecraft:fluid";
    public static final String TAG = "nexi:tag";
    public static final String LIST = "nexi:list";

    public IngredientValue {
        if (type == null || !type.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")) throw new IllegalArgumentException("Invalid ingredient type");
        Objects.requireNonNull(data);
        Objects.requireNonNull(amount);
        if (amount.numerator().signum() <= 0) throw new IllegalArgumentException("Ingredient amount must be positive");
        data = data.deepCopy();
    }

    @Override public JsonElement data() { return this.data.deepCopy(); }
    @Override public int hashCode() {
        return Objects.hash(this.type, nexi.core.recipe.GeneratedRecipeId.of("ingredient", this.data), this.amount);
    }
    public IngredientValue withAmount(CostFraction amount) { return new IngredientValue(this.type, this.data, amount); }
    public boolean sameIdentity(IngredientValue other) { return this.type.equals(other.type) && this.data.equals(other.data); }

    public JsonObject write() {
        JsonObject root = new JsonObject();
        root.addProperty("_nexi", 1);
        root.addProperty("type", this.type);
        root.add("data", this.data.deepCopy());
        root.addProperty("numerator", this.amount.numerator().toString());
        root.addProperty("denominator", this.amount.denominator().toString());
        return root;
    }

    public static IngredientValue read(JsonElement input) {
        JsonObject root = input.getAsJsonObject();
        if (!root.has("_nexi")) return new IngredientValue(ITEM, root, CostFraction.ONE);
        if (!root.get("_nexi").getAsString().equals("1")) throw new IllegalArgumentException("Unsupported ingredient format");
        String numerator = root.get("numerator").getAsString();
        String denominator = root.get("denominator").getAsString();
        if (numerator.length() > 80 || denominator.length() > 80) throw new IllegalArgumentException("Ingredient quantity limit");
        return new IngredientValue(root.get("type").getAsString(), root.get("data"),
                new CostFraction(new BigInteger(numerator), new BigInteger(denominator)));
    }
}
