package gtnhqol.neiintegration;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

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

    public static void append(ItemStack stack, boolean advanced, List<Component> tooltip) {
        if (stack.isEmpty()) return;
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
