package gtnhqol.neiintegration.jei;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * One Ore Dictionary (tag) name, seen from one of its items. {@code kinds} is every kind of an item that comes in several
 * (tipped arrows, enchanted books), else empty.
 */
public record OrePage(String name, ItemStack item, List<ItemStack> all, List<ItemStack> kinds) {
}
