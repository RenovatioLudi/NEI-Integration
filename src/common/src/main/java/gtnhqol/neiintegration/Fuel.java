package gtnhqol.neiintegration;

//#if >=26.3
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * Furnace burn time from 26.3 on, where fuels are a data component whose value is computed on the server. In
 * singleplayer a throwaway furnace answers as the game would; on a server the value is read from the game's own data
 * files, so a datapack's change to a burn time does not show there.
 */
public final class Fuel {

    private static final Map<String, Integer> FROM_FILES = new ConcurrentHashMap<>();

    private Fuel() {
    }

    private static final class Probe extends FurnaceBlockEntity {
        Probe() {
            super(BlockPos.ZERO, Blocks.FURNACE.defaultBlockState());
        }

        int burn(ServerLevel level, ItemStack stack) {
            return getBurnDuration(level, stack);
        }
    }

    public static int burnTime(ItemStack stack) {
        CookingFuel fuel = stack.get(DataComponents.COOKING_FUEL);
        if (fuel == null) return 0;
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            try {
                return new Probe().burn(server.overworld(), stack);
            } catch (Exception e) {
                NEIIntegration.LOGGER.debug("Burn time of {} not computed", stack, e);
            }
        }
        ResolvableInt time = fuel.burnTime();
        if (time instanceof ResolvableInt.Constant constant) return constant.value();
        if (time instanceof ResolvableInt.Reference reference) {
            var key = reference.key().identifier();
            return FROM_FILES.computeIfAbsent(key.toString(),
                    k -> read("/data/" + key.getNamespace() + "/context_int_provider/" + key.getPath() + ".json"));
        }
        return 0;
    }

    /** A number, a constant, or vanilla's "so many ticks divided by the furnace's speed factor" (1 for a furnace). */
    private static int read(String path) {
        try (InputStream in = Minecraft.class.getResourceAsStream(path)) {
            if (in == null) return 0;
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                JsonElement json = JsonParser.parseReader(reader);
                if (json.isJsonPrimitive()) return json.getAsInt();
                JsonObject o = json.getAsJsonObject();
                JsonElement value = o.has("value") ? o.get("value") : o.get("left");
                return value != null && value.isJsonPrimitive() ? value.getAsInt() : 0;
            }
        } catch (Exception e) {
            NEIIntegration.LOGGER.debug("Unreadable {}", path, e);
            return 0;
        }
    }
}
//#else
/** Only 26.3 and later need this: earlier versions have the loader answer. */
public final class Fuel {

    private Fuel() {
    }
}
//#endif
