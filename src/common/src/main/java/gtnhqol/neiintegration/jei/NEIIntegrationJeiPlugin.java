package gtnhqol.neiintegration.jei;

import gtnhqol.neiintegration.Config;
import gtnhqol.neiintegration.Dumps;
import gtnhqol.neiintegration.FluidContainers;
import gtnhqol.neiintegration.Items;
import gtnhqol.neiintegration.NEIIntegration;
import gtnhqol.neiintegration.NeiDumps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif

/**
 * Registers the two pages with JEI (NEI Rewrite runs the same plugin). GTNH reads each page's switch at every lookup, so
 * both categories are always there and one that is switched off is hidden. Its recipes are made the first time it is on.
 */
@JeiPlugin
public final class NEIIntegrationJeiPlugin implements IModPlugin {

    //#if >=26.1.2
    @Override
    public Identifier getPluginUid() {
        return NEIIntegration.id("pages");
    }
    //#else
    @Override
    public ResourceLocation getPluginUid() {
        return NEIIntegration.id("pages");
    }
    //#endif

    /** Whether the viewer has the two categories, and whether it has been given each one's recipes. */
    private boolean registered, fluidAdded, oreAdded, fluidHidden, oreHidden;
    /** The Ore Dictionary pages the viewer was last given, and the tags they were made from. */
    private List<OrePage> ore = List.of();
    private Map<String, List<Item>> oreTags = Map.of();

    private static boolean on(String handler) {
        return Config.integrationEnabled() && Config.get(Config.HANDLERS, handler);
    }

    /** The Fluid Registry tab icon: NEI's handlers.csv gives it the water block, which has no item here. */
    private static <T> IDrawable waterIcon(IGuiHelper gui, IPlatformFluidHelper<T> fluids) {
        //#if 1.20.1
        T water = fluids.create(Fluids.WATER, fluids.bucketVolume());
        //#else
        T water = fluids.create(BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER), fluids.bucketVolume());
        //#endif
        return gui.createDrawableIngredient(fluids.getFluidIngredientType(), water);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registered = Config.integrationEnabled();
        if (!registered) return;
        var helpers = registration.getJeiHelpers();
        var fluids = helpers.getPlatformFluidHelper();
        registration.addRecipeCategories(
                new FluidRegistryCategory(helpers.getGuiHelper(), waterIcon(helpers.getGuiHelper(), fluids),
                        fluids.bucketVolume()),
                new OreDictionaryCategory(helpers.getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        fluidAdded = on("Fluid Registry");
        oreAdded = on("Ore Dictionary");
        fluidHidden = false;
        oreHidden = false;
        if (fluidAdded) registration.addRecipes(FluidRegistryCategory.TYPE, fluidPages());
        if (oreAdded) registration.addRecipes(OreDictionaryCategory.TYPE, orePages());
    }

    /** Shows or hides each page to match its switch. A page that never had recipes is empty, so it needs no hiding. */
    private void showPages(IRecipeManager recipes) {
        if (!registered) return;
        if (on("Fluid Registry")) {
            if (!fluidAdded) recipes.addRecipes(FluidRegistryCategory.TYPE, fluidPages());
            fluidAdded = true;
            if (fluidHidden) recipes.unhideRecipeCategory(FluidRegistryCategory.TYPE);
            fluidHidden = false;
        } else if (fluidAdded && !fluidHidden) {
            recipes.hideRecipeCategory(FluidRegistryCategory.TYPE);
            fluidHidden = true;
        }
        if (on("Ore Dictionary")) {
            if (!oreAdded) recipes.addRecipes(OreDictionaryCategory.TYPE, orePages());
            oreAdded = true;
            if (oreHidden) recipes.unhideRecipeCategory(OreDictionaryCategory.TYPE);
            oreHidden = false;
        } else if (oreAdded && !oreHidden) {
            recipes.hideRecipeCategory(OreDictionaryCategory.TYPE);
            oreHidden = true;
        }
    }

    private static List<FluidPage> fluidPages() {
        List<FluidContainers.Pair> pairs = FluidContainers.pairs(Items.everyStack());
        List<FluidPage> pages = new ArrayList<>();
        for (Fluid fluid : FluidContainers.fluids()) {
            Block block = fluid.defaultFluidState().createLegacyBlock().getBlock();
            Item item = block.asItem();
            ItemStack stack = item instanceof BlockItem ? new ItemStack(item) : ItemStack.EMPTY;
            pages.add(new FluidPage(fluid, stack, block != Blocks.AIR,
                    pairs.stream().filter(p -> p.fluid() == fluid).toList()));
        }
        return pages;
    }

    private List<OrePage> orePages() {
        oreTags = Items.allTags();
        ore = new ArrayList<>();
        Map<Item, List<ItemStack>> kinds = Items.kinds();
        for (Map.Entry<String, List<Item>> tag : oreTags.entrySet()) {
            List<ItemStack> all = tag.getValue().stream().map(ItemStack::new).toList();
            for (ItemStack stack : all) {
                ore.add(new OrePage(tag.getKey(), stack, all, kinds.getOrDefault(stack.getItem(), List.of())));
            }
        }
        return ore;
    }

    /** Gives the viewer the Ore Dictionary pages again when the tags they were made from have changed. */
    private void retag(IRecipeManager recipes) {
        if (!registered || !oreAdded || Items.allTags().equals(oreTags)) return;
        if (!ore.isEmpty()) recipes.hideRecipes(OreDictionaryCategory.TYPE, ore);
        recipes.addRecipes(OreDictionaryCategory.TYPE, orePages());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jei) {
        JeiPage.runtime = jei;
        Config.onSave = () -> showPages(jei.getRecipeManager());
        Items.onTags = () -> retag(jei.getRecipeManager());
        showPages(jei.getRecipeManager());
        // NEI Rewrite loads JEI plugins in the background, so the tags can arrive before the runtime does.
        retag(jei.getRecipeManager());
        Dumps.recipeHandlers = () -> jei.getRecipeManager().createRecipeCategoryLookup().includeHidden().get()
                .map(category -> category.getClass().getName()).toList();
        NeiDumps.add();
    }

    @Override
    public void onRuntimeUnavailable() {
        JeiPage.runtime = null;
        Config.onSave = () -> {
        };
        Items.onTags = () -> {
        };
        Dumps.recipeHandlers = List::of;
    }
}
