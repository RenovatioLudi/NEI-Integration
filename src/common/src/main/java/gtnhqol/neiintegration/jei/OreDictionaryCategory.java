package gtnhqol.neiintegration.jei;

import gtnhqol.neiintegration.NEIIntegration;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//#if >=26.1.2
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** GTNH's RecipeHandlerOreDictionary, over item tags. */
public final class OreDictionaryCategory implements IRecipeCategory<OrePage> {

    //#if >=26.1.2
    public static final IRecipeType<OrePage> TYPE = IRecipeType.create(NEIIntegration.id("ore_dictionary"), OrePage.class);
    //#else
    public static final RecipeType<OrePage> TYPE = RecipeType.create(NEIIntegration.MODID, "ore_dictionary", OrePage.class);
    //#endif

    /** RecipeHandlerOreDictionary: the arrow. */
    private static final ScreenRectangle RECIPES = new ScreenRectangle(68, 21, 24, 17);

    private final IDrawable background;
    private final IDrawable icon;

    OreDictionaryCategory(IGuiHelper helper) {
        this.background = helper.createDrawable(NEIIntegration.id("textures/basic_processing.png"), 0, 0, JeiPage.WIDTH,
                JeiPage.HEIGHT);
        this.icon = helper.createDrawableItemStack(new ItemStack(Items.IRON_ORE));
    }

    //#if >=26.1.2
    @Override
    public IRecipeType<OrePage> getRecipeType() {
        return TYPE;
    }
    //#else
    @Override
    public RecipeType<OrePage> getRecipeType() {
        return TYPE;
    }
    //#endif

    @Override
    public Component getTitle() {
        return Component.translatable("neiintegration.handler.oreDictionary");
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
    public void draw(OrePage page, IRecipeSlotsView view, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        background.draw(g, 0, 0);
        var font = Minecraft.getInstance().font;
        g.text(font, page.name(), 83 - font.width(page.name()) / 2, 5, 0xFF808080, false);
    }
    //#else
    @Override
    public void draw(OrePage page, IRecipeSlotsView view, GuiGraphics g, double mouseX, double mouseY) {
        background.draw(g, 0, 0);
        var font = Minecraft.getInstance().font;
        g.drawString(font, page.name(), 83 - font.width(page.name()) / 2, 5, 0xFF808080, false);
    }
    //#endif

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, OrePage page, IFocusGroup focuses) {
        // RecipeHandlerOreDictionary put the looked-up stack, damage and data with it, in the input slot
        ItemStack looked = focuses.getItemStackFocuses(RecipeIngredientRole.INPUT)
                .map(focus -> focus.getTypedValue().getIngredient())
                .filter(stack -> stack.getItem() == page.item().getItem())
                .findFirst().orElse(page.item());
        builder.addSlot(RecipeIngredientRole.INPUT, 44, 22).addItemStack(looked.copyWithCount(1));
        // Out of sight, so that any kind of the item finds the page: GTNH matched the item and not its data.
        if (!page.kinds().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.INPUT, JeiPage.UNSEEN, JeiPage.UNSEEN).addItemStacks(page.kinds());
        }
        // Only uses (U) find these pages, so the list takes no part in lookups.
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 105, 22).addItemStacks(page.all());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, OrePage page, IFocusGroup focuses) {
        JeiPage.transferArea(builder, RECIPES, TYPE);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, OrePage page, IRecipeSlotsView view, double mouseX, double mouseY) {
        if (!JeiPage.inside(RECIPES, mouseX, mouseY)) return;
        tooltip.add(Component.translatable("neiintegration.recipes"));
        tooltip.add(Component.translatable("neiintegration.handler.oreDictionary.warning").withStyle(ChatFormatting.GRAY));
    }
}
