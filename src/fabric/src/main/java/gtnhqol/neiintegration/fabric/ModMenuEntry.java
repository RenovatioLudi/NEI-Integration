package gtnhqol.neiintegration.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import gtnhqol.neiintegration.client.SettingsScreen;

/** Mod Menu's Config button. Only loaded when Mod Menu is installed. */
public final class ModMenuEntry implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SettingsScreen::new;
    }
}
