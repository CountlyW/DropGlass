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
import java.util.Map;

/** Chance of getting each item at least once, from the game's own loot tables (no Looting, Fortune or Silk Touch). */
final class LootOdds {
    /** Set when a table needs something we can't know from here (mob size, crop age...). */
    boolean unsure;

    private static JsonObject read(String folder, String id) {
        String[] parts = id.contains(":") ? id.split(":", 2) : new String[]{"minecraft", id};
        String path = "/data/" + parts[0] + "/" + folder + "/" + parts[1] + ".json";
        try (InputStream in = MinecraftServer.class.getResourceAsStream(path)) {
            if (in == null) return null;
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }

    Map<String, Double> of(String id) {
        JsonObject table = read("loot_table", id);
        return table == null ? Map.of() : table(table);
    }

    private Map<String, Double> table(JsonObject table) {
        Map<String, Double> miss = new HashMap<>();
        if (table.has("pools")) for (JsonElement element : table.getAsJsonArray("pools")) {
            JsonObject pool = element.getAsJsonObject();
            double poolChance = conditions(pool);
            if (poolChance <= 0) continue;
            double total = 0;
            for (JsonElement e : pool.getAsJsonArray("entries")) total += weight(e.getAsJsonObject());
            Map<String, Double> perRoll = new HashMap<>();
            for (JsonElement e : pool.getAsJsonArray("entries")) {
                JsonObject entry = e.getAsJsonObject();
                double share = weight(entry) / total;
                entry(entry).forEach((item, p) -> perRoll.merge(item, share * p, Double::sum));
            }
            int min = 1, max = 1;
            JsonElement rolls = pool.get("rolls");
            if (rolls != null && rolls.isJsonPrimitive()) {
                min = max = rolls.getAsInt();
            } else if (rolls != null && rolls.getAsJsonObject().has("max")) {
                min = rolls.getAsJsonObject().get("min").getAsInt();
                max = rolls.getAsJsonObject().get("max").getAsInt();
            }
            for (var item : perRoll.entrySet()) {
                double hit = 0;
                for (int n = min; n <= max; n++) hit += 1 - Math.pow(1 - item.getValue(), n);
                hit = poolChance * hit / (max - min + 1);
                miss.merge(item.getKey(), 1 - hit, (a, b) -> a * b);
            }
        }
        Map<String, Double> result = new HashMap<>();
        miss.forEach((item, m) -> { if (1 - m > 0.0001) result.put(item, 1 - m); });
        return result;
    }

    private static double weight(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight").getAsDouble() : 1;
    }

    private static String type(JsonObject o) {
        return o.has("type") ? o.get("type").getAsString().replace("minecraft:", "") : "";
    }

    /** Items from one entry, already including that entry's own conditions. */
    private Map<String, Double> entry(JsonObject entry) {
        double chance = conditions(entry);
        Map<String, Double> out = new HashMap<>();
        if (chance <= 0) return out;
        switch (type(entry)) {
            case "item" -> {
                String name = entry.get(entry.has("name") ? "name" : "item").getAsString();
                out.put(name, chance * count(entry.has("modifier") ? entry.get("modifier") : entry.get("functions")));
            }
            case "loot_table" -> {
                JsonElement value = entry.get("value");
                Map<String, Double> inner = value.isJsonObject() ? table(value.getAsJsonObject())
                        : value.isJsonPrimitive() ? of(value.getAsString()) : unknownItems();
                inner.forEach((item, p) -> out.put(item, chance * p));
            }
            case "alternatives" -> {
                double left = chance;   // chance that no earlier child was picked
                for (JsonElement c : entry.getAsJsonArray("children")) {
                    JsonObject child = c.getAsJsonObject();
                    double remaining = left;
                    entry(child).forEach((item, p) -> out.merge(item, remaining * p, Double::sum));
                    left *= 1 - conditions(child);
                }
            }
            case "group", "sequence" -> {
                for (JsonElement c : entry.getAsJsonArray("children")) {
                    entry(c.getAsJsonObject()).forEach((item, p) -> out.merge(item, chance * p, Double::sum));
                }
            }
            case "empty" -> { }
            default -> unsure = true;
        }
        return out;
    }

    private Map<String, Double> unknownItems() {
        unsure = true;
        return Map.of();
    }

    /** Chance that a stack is not empty, for counts such as 0 to 2. */
    private double count(JsonElement modifier) {
        if (modifier == null) return 1;
        if (modifier.isJsonArray()) {
            double all = 1;
            for (JsonElement m : modifier.getAsJsonArray()) all *= count(m);
            return all;
        }
        if (!modifier.isJsonObject()) return 1;
        JsonObject o = modifier.getAsJsonObject();
        String kind = o.has("function") ? o.get("function").getAsString().replace("minecraft:", "") : type(o);
        if (kind.equals("sequence")) return count(o.has("modifiers") ? o.get("modifiers") : o.get("functions"));
        if (!kind.equals("set_count") || (o.has("add") && o.get("add").getAsBoolean())) return 1;
        if (!o.get("count").isJsonObject()) return o.get("count").getAsDouble() > 0 ? 1 : 0;
        JsonObject c = o.getAsJsonObject("count");
        if (c.has("n")) return 1 - Math.pow(1 - c.get("p").getAsDouble(), c.get("n").getAsInt());
        if (!c.has("min")) return 1;
        double min = c.get("min").getAsDouble(), max = c.get("max").getAsDouble();
        return min > 0 ? 1 : Math.max(0, max) / (max - min + 1);
    }

    private double conditions(JsonObject holder) {
        return condition(holder.has("condition") ? holder.get("condition") : holder.get("conditions"));
    }

    private double condition(JsonElement element) {
        if (element == null) return 1;
        if (element.isJsonArray()) {
            double all = 1;
            for (JsonElement c : element.getAsJsonArray()) all *= condition(c);
            return all;
        }
        if (element.isJsonPrimitive()) {
            JsonObject named = read("predicate", element.getAsString());
            if (named != null) return condition(named);
            unsure = true;
            return 0;
        }
        JsonObject o = element.getAsJsonObject();
        String kind = o.has("condition") && o.get("condition").isJsonPrimitive()
                ? o.get("condition").getAsString().replace("minecraft:", "") : type(o);
        switch (kind) {
            case "killed_by_player", "survives_explosion" -> { return 1; }
            case "match_tool" -> { return 0; }
            case "random_chance" -> {
                if (o.get("chance").isJsonPrimitive()) return o.get("chance").getAsDouble();
            }
            case "random_chance_with_enchanted_bonus" -> { return o.get("unenchanted_chance").getAsDouble(); }
            case "table_bonus" -> { return o.getAsJsonArray("chances").get(0).getAsDouble(); }
            case "all_of" -> { return condition(o.get("terms")); }
            case "any_of" -> {
                double none = 1;
                for (JsonElement c : o.getAsJsonArray("terms")) none *= 1 - condition(c);
                return 1 - none;
            }
            case "inverted" -> {
                JsonElement term = o.get("term");
                boolean before = unsure;
                unsure = false;
                double inner = condition(term);
                boolean unknown = unsure;
                unsure = before || unknown;
                return unknown ? 0 : 1 - inner;
            }
            default -> { }
        }
        unsure = true;
        return 0;
    }
}
