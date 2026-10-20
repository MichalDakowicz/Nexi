package nexi.core.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Codec object member order is not an identity. Arrays keep order because recipe slots have meaning. */
public final class GeneratedRecipeId {
    private GeneratedRecipeId() {}
    public static String of(String family, JsonElement identity) {
        if (!family.matches("[a-z0-9_/-]+")) throw new IllegalArgumentException("Invalid generated family");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical(identity).toString().getBytes(StandardCharsets.UTF_8));
            return "nexi-generated/" + family + "/" + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }

    private static JsonElement canonical(JsonElement value) {
        if (value.isJsonObject()) {
            JsonObject result = new JsonObject();
            value.getAsJsonObject().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                    .forEach(entry -> result.add(entry.getKey(), canonical(entry.getValue())));
            return result;
        }
        if (value.isJsonArray()) {
            JsonArray result = new JsonArray();
            value.getAsJsonArray().forEach(element -> result.add(canonical(element)));
            return result;
        }
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            return new com.google.gson.JsonPrimitive(value.getAsBigDecimal().stripTrailingZeros());
        }
        return value.deepCopy();
    }
}
