package gtnhqol.neiintegration;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * GTNH read the Forge 1.7.10 fluid container registry. The loader's fluid API answers instead; the two things
 * the registry held and modern loaders may not (the water bottle and fluid blocks) are answered here.
 */
public final class FluidContainers {

    /** 1.7.10's FluidContainerRegistry.BUCKET_VOLUME, which it also gave the water bottle. */
    public static final long BUCKET_MB = 1000;

    /** One entry of the old registry: the container before and after filling. */
    public record Pair(Fluid fluid, long mb, ItemStack empty, ItemStack filled) {
    }

    private FluidContainers() {
    }

    /** What one item of the stack holds, or null. */
    public static Platform.Contents contents(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ItemStack one = Items.one(stack);
        Platform.Contents found = NEIIntegration.platform().contents(one);
        if (found != null) return found;
        if (Items.isWaterBottle(one)) return new Platform.Contents(Fluids.WATER, BUCKET_MB);
        if (isFluidBlock(one)) {
            Fluid fluid = ((BlockItem) one.getItem()).getBlock().defaultBlockState().getFluidState().getType();
            if (fluid != Fluids.EMPTY) return new Platform.Contents(fluid, BUCKET_MB);
        }
        return null;
    }

    public static boolean isFluidBlock(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof LiquidBlock;
    }

    public static boolean isEmptyContainer(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() == net.minecraft.world.item.Items.GLASS_BOTTLE) return true;
        return NEIIntegration.platform().isEmptyContainer(Items.one(stack));
    }

    private static ItemStack drained(ItemStack filled) {
        ItemStack out = NEIIntegration.platform().drained(Items.one(filled));
        if (out.isEmpty() && Items.isWaterBottle(filled)) return new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
        return out;
    }

    /** Every filled container among the stacks, with the container it came from. */
    public static List<Pair> pairs(Iterable<ItemStack> stacks) {
        List<Pair> out = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty() || isFluidBlock(stack)) continue;
            Platform.Contents held = contents(stack);
            if (held == null) continue;
            ItemStack filled = Items.one(stack);
            ItemStack empty = drained(filled);
            if (empty.isEmpty()) continue;
            boolean seen = out.stream().anyMatch(p -> p.fluid() == held.fluid() && ItemStack.matches(p.filled(), filled));
            if (!seen) out.add(new Pair(held.fluid(), held.mb(), empty, filled));
        }
        return out;
    }

    /** The fluids GTNH's registry would list: source fluids, in numeric id order. */
    public static List<Fluid> fluids() {
        List<Fluid> out = new ArrayList<>();
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid != Fluids.EMPTY && fluid.isSource(fluid.defaultFluidState())) out.add(fluid);
        }
        return out;
    }
}
