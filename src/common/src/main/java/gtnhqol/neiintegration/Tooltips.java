package gtnhqol.neiintegration;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;

/**
 * The six lines of GTNH's MCForgeTooltipHandler, appended to every item tooltip. 1.7.10 drew every line after the
 * first in gray unless it named a colour, so the uncoloured lines are gray here.
 */
public final class Tooltips {

    /** The test driver's stand-in for a held Shift key, which it cannot press. */
    public static boolean testShift;

    private Tooltips() {
    }

    public static boolean shiftDown() {
        //#if <=1.21.1
        return testShift || net.minecraft.client.gui.screens.Screen.hasShiftDown();
        //#else
        return testShift || Minecraft.getInstance().hasShiftDown();
        //#endif
    }

    private static boolean on(String line, boolean advanced) {
        return Config.get(Config.TOOLTIPS, line)
                && (!Config.get(Config.TOOLTIPS, line + " Shift") || shiftDown())
                && (!Config.get(Config.TOOLTIPS, line + " Advanced") || advanced);
    }

    private static MutableComponent label(String key, String value) {
        return Component.translatable("neiintegration.tooltip." + key).append(" " + value);
    }

    /** NEI Rewrite lists and draws a fluid as an item of its own, {@code notenoughitems:fluid/<mod>/<fluid>}. */
    private static final String FLUID_STAND_IN = "notenoughitems:fluid/";

    /**
     * GTNH showed the fluid's block in these places, so the lines name the fluid and its block, never NEI's stand-in.
     * A fluid has no stack size, burn time or tags of an item to add.
     */
    private static void appendFluid(String id, int mb, boolean advanced, List<Component> tooltip) {
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (!BuiltInRegistries.FLUID.getKey(fluid).toString().equals(id)) continue;
            Block block = fluid.defaultFluidState().createLegacyBlock().getBlock();
            if (on("Unlocalized Name", advanced) && block != Blocks.AIR) {
                tooltip.add(label("unlocalizedName", block.getDescriptionId()).withStyle(ChatFormatting.DARK_GRAY));
            }
            if (on("Internal Name", advanced)) {
                tooltip.add(label("internalName", id).withStyle(ChatFormatting.DARK_GRAY));
            }
            if (on("Fluid Registry Info", advanced)) {
                tooltip.add(Component.translatable("neiintegration.tooltip.fluidreg").withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.literal("  ").append(NEIIntegration.platform().fluidName(fluid))
                        .withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.literal("  " + mb + " mB").withStyle(ChatFormatting.GRAY));
            }
            return;
        }
    }

    public static void append(ItemStack stack, boolean advanced, List<Component> tooltip) {
        if (stack.isEmpty()) return;
        String item = Items.registryName(stack);
        if (item.startsWith(FLUID_STAND_IN)) {
            // in a recipe the stand-in's count is the amount; in the item list it is 1
            appendFluid(item.substring(FLUID_STAND_IN.length()).replaceFirst("/", ":"),
                    stack.getCount() > 1 ? stack.getCount() : 1000, advanced, tooltip);
            return;
        }
        if (on("Unlocalized Name", advanced)) {
            tooltip.add(label("unlocalizedName", Items.translationKey(stack)).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (on("Internal Name", advanced)) {
            tooltip.add(label("internalName", Items.registryName(stack)).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (on("Maximum Stack Size", advanced)) {
            tooltip.add(label("maxstack", Integer.toString(stack.getMaxStackSize())).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (on("Burn Time", advanced)) {
            int burn = NEIIntegration.platform().burnTime(stack);
            if (burn > 0) {
                tooltip.add(Component.translatable("neiintegration.tooltip.burntime").append(" ")
                        .append(Component.translatable("neiintegration.ticks", burn)).withStyle(ChatFormatting.GRAY));
            }
        }
        if (on("Ore Dictionary Names", advanced)) {
            List<String> names = Items.tags(stack);
            if (!names.isEmpty()) {
                tooltip.add(Component.translatable("neiintegration.tooltip.oredict").withStyle(ChatFormatting.GRAY));
                for (String name : names) tooltip.add(Component.literal("  " + name).withStyle(ChatFormatting.GRAY));
            }
        }
        if (on("Fluid Registry Info", advanced)) {
            List<Component> lines = new ArrayList<>();
            if (FluidContainers.isEmptyContainer(stack)) {
                lines.add(Component.literal("  ").append(Component.translatable("neiintegration.tooltip.fluidreg.empty"))
                        .withStyle(ChatFormatting.GRAY));
            } else {
                Platform.Contents held = FluidContainers.contents(stack);
                if (held != null) {
                    lines.add(Component.literal("  ").append(NEIIntegration.platform().fluidName(held.fluid()))
                            .withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("  " + held.mb() + " mB").withStyle(ChatFormatting.GRAY));
                }
            }
            if (!lines.isEmpty()) {
                tooltip.add(Component.translatable("neiintegration.tooltip.fluidreg").withStyle(ChatFormatting.GRAY));
                tooltip.addAll(lines);
            }
        }
    }
}
