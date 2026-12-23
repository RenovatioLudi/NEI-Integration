package gtnhqol.neiintegration;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * GTNH walked Forge's ChestGenHooks. The chest loot tables of the integrated server replace them. They are read as
 * data files, which every version lays out the same way apart from the folder's name.
 */
final class ChestLoot {

    //#if 1.20.1
    private static final String FOLDER = "loot_tables";
    //#else
    private static final String FOLDER = "loot_table";
    //#endif

    private ChestLoot() {
    }

    static List<String[]> rows() {
        List<String[]> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return out;
        var server = mc.getSingleplayerServer();
        if (server == null) {
            if (mc.player != null) mc.player.sendSystemMessage(Component.translatable("neiintegration.dump.server"));
            return out;
        }
        Map<String, JsonObject> tables = new HashMap<>();
        server.getResourceManager().listResources(FOLDER, path -> path.getPath().endsWith(".json"))
                .forEach((location, resource) -> {
                    String path = location.getPath();
                    String name = location.getNamespace() + ":" + path.substring(FOLDER.length() + 1, path.length() - 5);
                    try (Reader reader = resource.openAsReader()) {
                        tables.put(name, JsonParser.parseReader(reader).getAsJsonObject());
                    } catch (Exception e) {
                        NEIIntegration.LOGGER.warn("Unreadable loot table {}", name, e);
                    }
                });
        Map<String, List<String[]>> chests = new TreeMap<>();
        Map<String, List<Item>> tags = Items.allTags();
        tables.forEach((name, table) -> {
            if (!"chest".equals(shortName(string(table, "type", "")))) return;
            List<String[]> rows = new ArrayList<>();
            pools(name, table, tables, tags, new HashSet<>(Set.of(name)), rows);
            chests.put(name, rows);
        });
        chests.values().forEach(out::addAll);
        return out;
    }

    private static void pools(String chest, JsonObject table, Map<String, JsonObject> tables, Map<String, List<Item>> tags,
            Set<String> open, List<String[]> out) {
        for (JsonElement pool : array(table, "pools")) entries(chest, array(pool.getAsJsonObject(), "entries"), tables, tags, open, out);
    }

    private static void entries(String chest, JsonArray entries, Map<String, JsonObject> tables,
            Map<String, List<Item>> tags, Set<String> open, List<String[]> out) {
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            String weight = string(entry, "weight", "1");
            switch (shortName(string(entry, "type", ""))) {
                case "item" -> {
                    String id = qualified(string(entry, "name", ""));
                    for (Item item : BuiltInRegistries.ITEM) {
                        if (BuiltInRegistries.ITEM.getKey(item).toString().equals(id)) row(chest, item, weight, out);
                    }
                }
                case "tag" -> {
                    for (Item item : tags.getOrDefault(qualified(string(entry, "name", "")), List.of())) {
                        row(chest, item, weight, out);
                    }
                }
                case "loot_table" -> {
                    JsonElement value = entry.has("value") ? entry.get("value") : entry.get("name");
                    if (value == null) break;
                    if (value.isJsonObject()) {
                        pools(chest, value.getAsJsonObject(), tables, tags, open, out);
                    } else {
                        String id = qualified(value.getAsString());
                        JsonObject nested = tables.get(id);
                        if (nested != null && open.add(id)) {
                            pools(chest, nested, tables, tags, open, out);
                            open.remove(id);
                        }
                    }
                }
                case "alternatives", "group", "sequence" ->
                        entries(chest, array(entry, "children"), tables, tags, open, out);
                default -> {
                }
            }
        }
    }

    private static void row(String chest, Item item, String weight, List<String[]> out) {
        ItemStack stack = new ItemStack(item);
        String name = "-";
        try {
            name = stack.getHoverName().getString();
        } catch (Exception e) {
            NEIIntegration.LOGGER.debug("No display name", e);
        }
        out.add(new String[] {chest, Items.describe(stack), name, Items.registryName(stack), weight});
    }

    private static JsonArray array(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonArray() ? o.getAsJsonArray(key) : new JsonArray();
    }

    private static String string(JsonObject o, String key, String fallback) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : fallback;
    }

    private static String qualified(String id) {
        return id.indexOf(':') < 0 ? "minecraft:" + id : id;
    }

    private static String shortName(String id) {
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }
}
