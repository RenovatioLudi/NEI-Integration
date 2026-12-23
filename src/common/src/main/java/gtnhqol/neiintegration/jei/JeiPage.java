package gtnhqol.neiintegration.jei;

import java.util.List;
import mezz.jei.api.gui.inputs.IJeiInputHandler;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.runtime.IJeiRuntime;
//#if >=26.1.2
import mezz.jei.api.recipe.types.IRecipeType;
//#else
import mezz.jei.api.recipe.RecipeType;
//#endif
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/** What both pages share: NEI's "show every recipe of this handler" area, a click on the arrow. */
final class JeiPage {

    static final int WIDTH = 160;
    static final int HEIGHT = 65;

    static IJeiRuntime runtime;

    private JeiPage() {
    }

    //#if >=26.1.2
    static void transferArea(IRecipeExtrasBuilder builder, ScreenRectangle area, IRecipeType<?> type) {
        builder.addInputHandler(handler(area, () -> {
            runtime.getRecipesGui().showTypes(List.of(type));
        }));
    }
    //#else
    static void transferArea(IRecipeExtrasBuilder builder, ScreenRectangle area, RecipeType<?> type) {
        builder.addInputHandler(handler(area, () -> {
            runtime.getRecipesGui().showTypes(List.of(type));
        }));
    }
    //#endif

    private static IJeiInputHandler handler(ScreenRectangle area, Runnable open) {
        return new IJeiInputHandler() {
            @Override
            public ScreenRectangle getArea() {
                return area;
            }

            @Override
            public boolean handleInput(double mouseX, double mouseY, IJeiUserInput input) {
                // GTNH opens the page list on a left click or the recipe key; a right click or the usage key finds nothing
                boolean click = input.getKey().getType() == InputConstants.Type.MOUSE && input.getKey().getValue() == InputConstants.MOUSE_BUTTON_LEFT;
                if (runtime == null || !click && !input.is(runtime.getKeyMappings().getShowRecipe())) return false;
                if (!input.isSimulate()) open.run();
                return true;
            }
        };
    }

    static boolean inside(ScreenRectangle area, double x, double y) {
        return x >= area.left() && x < area.right() && y >= area.top() && y < area.bottom();
    }
}
