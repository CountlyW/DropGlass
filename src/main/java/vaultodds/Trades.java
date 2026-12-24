package vaultodds;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Chances of a new (novice) villager offering each trade, from the game's own trade files. */
final class Trades {
    record Offer(String item, boolean buys, double chance) {}

    private static JsonObject read(String path) {
        try (InputStream in = MinecraftServer.class.getResourceAsStream("/data/minecraft/" + path + ".json")) {
            if (in == null) return null;
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }

    private static String strip(String id) {
        return id.replace("#", "").replace("minecraft:", "");
    }

    private static void collect(String tag, List<String> out) {
        JsonObject json = read("tags/villager_trade/" + tag);
        if (json == null) return;
        for (JsonElement value : json.getAsJsonArray("values")) {
            String id = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
            if (id.startsWith("#")) collect(strip(id), out);
            else out.add(strip(id));
        }
    }

    static List<Offer> of(String profession, String villagerType) {
        JsonObject set = read("trade_set/" + profession + "/level_1");
        if (set == null) return List.of();
        List<String> ids = new ArrayList<>();
        JsonElement trades = set.get("trades");
        if (trades.isJsonArray()) {
            for (JsonElement t : trades.getAsJsonArray()) ids.add(strip(t.getAsString()));
        } else {
            collect(strip(trades.getAsString()), ids);
        }

        int eligible = 0;
        Map<String, Integer> matching = new LinkedHashMap<>();   // "buys|item" -> number of trades
        for (String id : ids) {
            JsonObject trade = read("villager_trade/" + id);
            if (trade == null) continue;
            if (Boolean.FALSE.equals(fits(trade.get("merchant_predicate"), villagerType))) continue;
            String gives = trade.getAsJsonObject("gives").get("id").getAsString();
            boolean buys = strip(gives).equals("emerald");
            String item = buys ? trade.getAsJsonObject("wants").get("id").getAsString() : gives;
            matching.merge(buys + "|" + item, 1, Integer::sum);
            eligible++;
        }

        int min = 2, max = 2;
        JsonElement amount = set.get("amount");
        if (amount != null && amount.isJsonPrimitive()) {
            min = max = (int) amount.getAsDouble();
        } else if (amount != null && amount.getAsJsonObject().has("max")) {
            min = amount.getAsJsonObject().get("min").getAsInt();
            max = amount.getAsJsonObject().get("max").getAsInt();
        }
        boolean repeats = set.has("allow_duplicates") && set.get("allow_duplicates").getAsBoolean();

        List<Offer> offers = new ArrayList<>();
        for (var entry : matching.entrySet()) {
            double total = 0;
            for (int n = min; n <= max; n++) {
                double miss = 1;
                for (int i = 0; i < n && i < eligible; i++) {
                    miss *= repeats ? (double) (eligible - entry.getValue()) / eligible
                            : Math.max(0, eligible - entry.getValue() - i) / (double) (eligible - i);
                }
                total += 1 - miss;
            }
            String[] key = entry.getKey().split("\\|");
            offers.add(new Offer(key[1], Boolean.parseBoolean(key[0]), total / (max - min + 1)));
        }
        return offers;
    }

    /** Null when the predicate says nothing about the villager's biome type. */
    private static Boolean fits(JsonElement element, String type) {
        if (element == null || element.isJsonPrimitive() || element.isJsonNull()) return null;
        Boolean result = null;
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) result = both(result, fits(child, type));
            return result;
        }
        JsonObject o = element.getAsJsonObject();
        String kind = "";
        for (String key : new String[]{"type", "condition"}) {
            if (o.has(key) && o.get(key).isJsonPrimitive()) kind = strip(o.get(key).getAsString());
        }
        if (kind.equals("any_of")) {
            for (JsonElement child : o.getAsJsonArray("terms")) {
                if (!Boolean.FALSE.equals(fits(child, type))) return true;
            }
            return false;
        }
        for (var entry : o.entrySet()) {
            if (entry.getKey().contains("villager") && entry.getKey().contains("variant")) {
                JsonArray list = new JsonArray();
                if (entry.getValue().isJsonArray()) list = entry.getValue().getAsJsonArray();
                else list.add(entry.getValue());
                boolean found = false;
                for (JsonElement v : list) found |= v.isJsonPrimitive() && strip(v.getAsString()).equals(type);
                result = both(result, found);
            } else {
                result = both(result, fits(entry.getValue(), type));
            }
        }
        return kind.equals("inverted") && result != null ? !result : result;
    }

    private static Boolean both(Boolean a, Boolean b) {
        if (a == null) return b;
        return b == null ? a : a && b;
    }
}
