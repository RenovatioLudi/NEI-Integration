package gtnhqol.neiintegration.jei;

import gtnhqol.neiintegration.FluidContainers;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * One fluid's page. {@code block} is the fluid block's item, empty when the block has none; {@code hasBlock} says
 * whether the fluid can be placed at all.
 */
public record FluidPage(Fluid fluid, ItemStack block, boolean hasBlock, List<FluidContainers.Pair> containers) {
}
