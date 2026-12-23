package gtnhqol.neiintegration.client;

import gtnhqol.neiintegration.Config;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * GTNH's "NEI Integration Configuration": three categories, and Done, Undo Changes and Reset to Default. Changes are
 * kept until Done; Escape drops them, as Forge's GuiConfig does. The extra Data Dumps button stands in for the rows
 * GTNH added to NEI's options.
 */
public final class SettingsScreen extends ListScreen {

    private static final String[] CATEGORIES = {Config.INTEGRATIONS, Config.HANDLERS, Config.TOOLTIPS};

    /** Values not saved yet, keyed section/key. */
    private final Map<String, Boolean> pending = new LinkedHashMap<>();

    public SettingsScreen(Screen parent) {
        super(Component.translatable("neiintegration.config.title"), parent);
    }

    @Override
    int rows() {
        return CATEGORIES.length + 1;
    }

    @Override
    void row(int index, int y) {
        if (index == CATEGORIES.length) {
            button(Component.translatable("neiintegration.dumps"), width / 2 - 100, y, 200,
                    b -> Screens.open(new DumpScreen(this)));
            return;
        }
        String category = CATEGORIES[index];
        button(Component.translatable("neiintegration.config." + category), width / 2 - 100, y, 200,
                b -> Screens.open(new CategoryScreen(this, category, pending)))
                .setTooltip(Tooltip.create(Component.translatable("neiintegration.config." + category + ".tooltip")));
    }

    @Override
    void bar(int y) {
        button(Component.translatable("gui.done"), width / 2 - 155, y, 100, b -> {
            pending.forEach((name, value) -> {
                int slash = name.indexOf('/');
                Config.set(name.substring(0, slash), name.substring(slash + 1), value);
            });
            Config.save();
            onClose();
        });
        button(Component.translatable("neiintegration.config.undo"), width / 2 - 50, y, 100, b -> pending.clear());
        button(Component.translatable("neiintegration.config.reset"), width / 2 + 55, y, 100, b -> {
            for (String category : CATEGORIES) {
                for (Config.Option option : Config.section(category)) pending.put(category + "/" + option.key(), option.def());
            }
        });
    }
}
