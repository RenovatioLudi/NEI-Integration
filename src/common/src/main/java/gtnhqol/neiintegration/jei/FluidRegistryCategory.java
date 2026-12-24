package gtnhqol.neiintegration.jei;

import gtnhqol.neiintegration.FluidContainers;
import gtnhqol.neiintegration.NEIIntegration;
import gtnhqol.neiintegration.Platform;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
//#if 1.20.1
import net.minecraft.world.item.alchemy.PotionUtils;
//#else
import java.util.Objects;
import net.minecraft.core.component.DataComponents;
//#endif
//#if >=26.1.2
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** GTNH's RecipeHandlerFluidRegistry. */
public final class FluidRegistryCategory implements IRecipeCategory<FluidPage> {

    //#if >=26.1.2
    public static final IRecipeType<FluidPage> TYPE = IRecipeType.create(NEIIntegration.id("fluid_registry"), FluidPage.class);
    //#else
    public static final RecipeType<FluidPage> TYPE = RecipeType.create(NEIIntegration.MODID, "fluid_registry", FluidPage.class);
    //#endif

    /** RecipeHandlerFluidRegistry: the transfer rectangle. */
    private static final ScreenRectangle RECIPES = new ScreenRectangle(91, 42, 17, 17);

    /** NEI Rewrite draws no amount on a fluid slot whose name ends like this, as GTNH's tank had none. */
    private static final String NO_AMOUNT = "nei:no_amount";

    private final IDrawable background;
    private final IDrawable icon;
    private final long bucket;

    FluidRegistryCategory(IGuiHelper helper, IDrawable icon, long bucket) {
        this.background = helper.createDrawable(NEIIntegration.id("textures/fluid_registry.png"), 0, 0, JeiPage.WIDTH,
                JeiPage.HEIGHT);
        this.icon = icon;
        this.bucket = bucket;
    }

    //#if >=26.1.2
    @Override
    public IRecipeType<FluidPage> getRecipeType() {
        return TYPE;
    }
    //#else
    @Override
    public RecipeType<FluidPage> getRecipeType() {
        return TYPE;
    }
    //#endif

    @Override
    public Component getTitle() {
        return Component.translatable("neiintegration.handler.fluidRegistry");
    }

    @Override
    public int getWidth() {
        return JeiPage.WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiPage.HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    //#if >=26.1.2
    @Override
    public void draw(FluidPage page, IRecipeSlotsView view, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        background.draw(g, 0, 0);
    }
    //#else
    @Override
    public void draw(FluidPage page, IRecipeSlotsView view, GuiGraphics g, double mouseX, double mouseY) {
        background.draw(g, 0, 0);
    }
    //#endif

    /**
     * R on a filled container and U on an empty one leave only their own pair, as RecipeHandlerFluidRegistry's lookups
     * did. Every other lookup keeps all of them, U on a filled container too (loadUsageRecipes restricts empties only).
     */
    private static List<FluidContainers.Pair> shown(FluidPage page, IFocusGroup focuses) {
        List<ItemStack> crafted = looked(focuses, RecipeIngredientRole.OUTPUT);
        List<ItemStack> used = looked(focuses, RecipeIngredientRole.INPUT);
        List<FluidContainers.Pair> match = page.containers().stream()
                .filter(pair -> crafted.stream().anyMatch(s -> sameItem(s, pair.filled()))
                        || used.stream().anyMatch(s -> sameItem(s, pair.empty())))
                .toList();
        return match.isEmpty() ? page.containers() : match;
    }

    private static List<ItemStack> looked(IFocusGroup focuses, RecipeIngredientRole role) {
        return focuses.getItemStackFocuses(role).map(f -> f.getTypedValue().getIngredient()).toList();
    }

    /**
     * GTNH matched containers by item and damage and ignored NBT (NEIServerUtils.areStacksSameTypeCrafting), so a renamed
     * bucket finds its own pair. A potion's contents were its damage value, so they still count.
     */
    private static boolean sameItem(ItemStack a, ItemStack b) {
        //#if 1.20.1
        return a.getItem() == b.getItem() && PotionUtils.getPotion(a) == PotionUtils.getPotion(b);
        //#else
        return a.getItem() == b.getItem()
                && Objects.equals(a.get(DataComponents.POTION_CONTENTS), b.get(DataComponents.POTION_CONTENTS));
        //#endif
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FluidPage page, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.OUTPUT, 32, 5)
                .setFluidRenderer(bucket, false, 96, 32)
                .setSlotName("tank/" + NO_AMOUNT)
                .addFluidStack(page.fluid(), bucket)
                .addRichTooltipCallback((view, tooltip) -> tankTooltip(page, tooltip));

        if (page.hasBlock()) {
            IRecipeSlotBuilder block = builder.addSlot(RecipeIngredientRole.INPUT, 32, 43);
            if (page.block().isEmpty()) {
                block.addFluidStack(page.fluid(), bucket);
                block.setSlotName("block/" + NO_AMOUNT);
            } else {
                block.addItemStack(page.block());
                builder.addSlot(RecipeIngredientRole.OUTPUT, JeiPage.UNSEEN, JeiPage.UNSEEN).addItemStack(page.block());
            }
        }

        List<FluidContainers.Pair> containers = shown(page, focuses);
        List<ItemStack> filled = containers.stream().map(FluidContainers.Pair::filled).toList();
        if (!containers.isEmpty()) {
            IRecipeSlotBuilder empty = builder.addSlot(RecipeIngredientRole.INPUT, 71, 43)
                    .addItemStacks(containers.stream().map(FluidContainers.Pair::empty).toList());
            IRecipeSlotBuilder full = builder.addSlot(RecipeIngredientRole.OUTPUT, 112, 43).addItemStacks(filled);
            builder.createFocusLink(empty, full);
        }

        // For U only, and only what no slot on the page takes in already: NEI's crafting tree counts every slot.
        boolean fluidBelow = page.hasBlock() && page.block().isEmpty();
        if (!fluidBelow || !filled.isEmpty()) {
            IRecipeSlotBuilder unseen = builder.addSlot(RecipeIngredientRole.INPUT, JeiPage.UNSEEN, JeiPage.UNSEEN).addItemStacks(filled);
            if (!fluidBelow) unseen.addFluidStack(page.fluid(), bucket);
        }
    }

    private static MutableComponent line(String key, String value) {
        return Component.translatable("neiintegration.handler.fluidRegistry." + key).withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" " + value).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent line(String key, Component value) {
        return Component.translatable("neiintegration.handler.fluidRegistry." + key).withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" ").append(value).withStyle(ChatFormatting.GRAY));
    }

    private static void tankTooltip(FluidPage page, ITooltipBuilder tooltip) {
        Platform.FluidProps props = NEIIntegration.platform().fluidProps(page.fluid());
        String id = BuiltInRegistries.FLUID.getKey(page.fluid()) + " (" + BuiltInRegistries.FLUID.getId(page.fluid()) + ")";
        tooltip.clear();
        tooltip.add(NEIIntegration.platform().fluidName(page.fluid()));
        tooltip.add(line("id", id));
        tooltip.add(line("state", Component.translatable(
                "neiintegration.handler.fluidRegistry.state." + (props.gaseous() ? "gaseous" : "liquid"))));
        tooltip.add(line("placeable", Component.translatable("neiintegration." + (page.hasBlock() ? "yes" : "no"))));
        tooltip.add(Component.empty());
        tooltip.add(line("temperature", Integer.toString(props.temperature())));
        tooltip.add(line("luminosity", Integer.toString(props.luminosity())));
        tooltip.add(line("density", props.density() == null ? "-" : props.density().toString()));
        tooltip.add(line("viscosity", props.viscosity() == null ? "-" : props.viscosity().toString()));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, FluidPage page, IFocusGroup focuses) {
        JeiPage.transferArea(builder, RECIPES, TYPE);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, FluidPage page, IRecipeSlotsView view, double mouseX, double mouseY) {
        if (JeiPage.inside(RECIPES, mouseX, mouseY)) tooltip.add(Component.translatable("neiintegration.recipes"));
    }
}
