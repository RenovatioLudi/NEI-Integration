package gtnhqol.neiintegration;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/**
 * GTNH's dumps were rows under NEI's Data Dumps. NEI Rewrite 1.5.0 lets a mod add rows there
 * ({@code API.addDataDump}); it writes {@code dumps/<id>.csv} and says so in chat itself. Called by name, so that the
 * mod needs no NEI to build or to run: with JEI alone the dumps stay on the settings screen only.
 */
public final class NeiDumps {

    private static boolean added;

    private NeiDumps() {
    }

    public static void add() {
        if (added || !Config.integrationEnabled()) return;
        added = true;
        try {
            Method add = Class.forName("codechicken.nei.api.API")
                    .getMethod("addDataDump", String.class, String.class, Supplier.class);
            for (String id : Dumps.IDS) {
                Supplier<List<String[]>> table = () -> table(id);
                add.invoke(null, id, "", table);
            }
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            // no NEI Rewrite, or one older than 1.5.0
        } catch (ReflectiveOperationException | LinkageError e) {
            NEIIntegration.LOGGER.error("Could not add the dumps to NEI's options", e);
        }
    }

    /** The header and the rows of one dump. */
    private static List<String[]> table(String id) {
        if (Dumps.lootOutOfReach(id)) {
            // NEI prints the exception after "Could not dump Chest Loot:", and writes nothing
            throw new IllegalStateException() {
                @Override
                public String toString() {
                    return Component.translatable("neiintegration.dump.server").getString();
                }
            };
        }
        List<String[]> table = new ArrayList<>();
        table.add(Dumps.header(id));
        table.addAll(Dumps.rows(id));
        return table;
    }
}
