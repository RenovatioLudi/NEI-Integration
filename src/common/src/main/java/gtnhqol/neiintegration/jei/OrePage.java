package gtnhqol.neiintegration.jei;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** One Ore Dictionary (tag) name, seen from one of its items. */
public record OrePage(String name, ItemStack item, List<ItemStack> all) {
}
