package vaultodds;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Reads the game's own loot tables and works out the chance of getting each item at least once. */
final class LootOdds {
    static Map<String, Double> of(String tableId) {
        return table(load(tableId));
    }

    private static JsonObject load(String id) {
        String[] parts = id.contains(":") ? id.split(":", 2) : new String[]{"minecraft", id};
        String path = "/data/" + parts[0] + "/loot_table/" + parts[1] + ".json";
        try (InputStream in = MinecraftServer.class.getResourceAsStream(path);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }

    private static Map<String, Double> table(JsonObject table) {
        Map<String, Double> miss = new HashMap<>();
        for (JsonElement element : table.getAsJsonArray("pools")) {
            JsonObject pool = element.getAsJsonObject();
            JsonArray entries = pool.getAsJsonArray("entries");
            double totalWeight = 0;
            for (JsonElement e : entries) totalWeight += weight(e.getAsJsonObject());

            Map<String, Double> perRoll = new HashMap<>();
            Set<String> items = new HashSet<>();
            for (JsonElement e : entries) {
                JsonObject entry = e.getAsJsonObject();
                double share = weight(entry) / totalWeight;
                entry(entry).forEach((item, p) -> perRoll.merge(item, share * p, Double::sum));
            }
            items.addAll(perRoll.keySet());

            int min = 1, max = 1;
            JsonElement rolls = pool.get("rolls");
            if (rolls != null && rolls.isJsonPrimitive()) {
                min = max = rolls.getAsInt();
            } else if (rolls != null) {
                min = rolls.getAsJsonObject().get("min").getAsInt();
                max = rolls.getAsJsonObject().get("max").getAsInt();
            }
            double poolChance = chance(pool.has("condition") ? pool.get("condition") : pool.get("conditions"));

            for (String item : items) {
                double hit = 0;
                for (int n = min; n <= max; n++) hit += 1 - Math.pow(1 - perRoll.get(item), n);
                hit = poolChance * hit / (max - min + 1);
                miss.merge(item, 1 - hit, (a, b) -> a * b);
            }
        }
        Map<String, Double> result = new HashMap<>();
        miss.forEach((item, m) -> result.put(item, 1 - m));
        return result;
    }

    private static double weight(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight").getAsDouble() : 1;
    }

    private static Map<String, Double> entry(JsonObject entry) {
        String type = entry.get("type").getAsString().replace("minecraft:", "");
        if (type.equals("item")) {
            return Map.of(entry.get(entry.has("name") ? "name" : "item").getAsString(), 1.0);
        }
        if (type.equals("loot_table")) {
            JsonElement value = entry.get("value");
            if (value.isJsonObject()) return table(value.getAsJsonObject());
            if (value.isJsonPrimitive()) return table(load(value.getAsString()));
        }
        if (type.equals("empty")) return Map.of();
        throw new IllegalStateException("Unsupported loot entry: " + type);
    }

    private static double chance(JsonElement condition) {
        if (condition == null) return 1;
        if (condition.isJsonArray()) {
            double all = 1;
            for (JsonElement c : condition.getAsJsonArray()) all *= chance(c);
            return all;
        }
        JsonObject o = condition.getAsJsonObject();
        if (o.has("chance")) return o.get("chance").getAsDouble();
        if (o.has("terms")) return chance(o.get("terms"));
        throw new IllegalStateException("Unsupported loot condition: " + o);
    }
}
