package gtnhqol.neiintegration.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 26.2 moved opening a screen from Minecraft to its Gui. */
public final class Screens {

    private Screens() {
    }

    public static void open(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        //#if <=26.1.2
        mc.setScreen(screen);
        //#else
        mc.gui.setScreen(screen);
        //#endif
    }

    public static Screen current() {
        Minecraft mc = Minecraft.getInstance();
        //#if <=26.1.2
        return mc.screen;
        //#else
        return mc.gui.screen();
        //#endif
    }
}
