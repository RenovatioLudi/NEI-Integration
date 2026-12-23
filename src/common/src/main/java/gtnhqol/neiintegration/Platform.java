package gtnhqol.neiintegration;

import java.nio.file.Path;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** What the loader has to answer. GTNH asked Forge 1.7.10 the same questions. */
public interface Platform {

    /** A fluid and its amount in millibuckets. */
    record Contents(Fluid fluid, long mb) {
    }

    /** {@code density} and {@code viscosity} are null where the loader has no such property. */
    record FluidProps(int temperature, int luminosity, Integer density, Integer viscosity, boolean gaseous) {
    }

    Path configDir();

    /** Furnace burn time in ticks, 0 when the stack is no fuel. */
    int burnTime(ItemStack stack);

    /** What the loader's fluid API finds in one item of this stack, or null. */
    Contents contents(ItemStack stack);

    /** Whether the loader's fluid API sees this stack as an empty container. */
    boolean isEmptyContainer(ItemStack stack);

    /** The container left over after taking all the fluid out of one item, or an empty stack. */
    ItemStack drained(ItemStack stack);

    Component fluidName(Fluid fluid);

    FluidProps fluidProps(Fluid fluid);

    /** Rows of the Loaded Mods dump: ID, Name, Version, Custom Container, Disableable, Dependencies. */
    List<String[]> loadedMods();

    /** The Disableable column: GTNH writes FML 1.7.10's value, which no mod here can set to YES. */
    static String disableable(boolean game, boolean required) {
        return game ? "NEVER" : required ? "DEPENDENCIES" : "RESTART";
    }
}
