package gtnhqol.neiintegration.client;

import gtnhqol.neiintegration.Config;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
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

    /** Whether saving changes a switch that only counts from the next start. */
    private boolean needsRestart(String name) {
        for (String category : CATEGORIES) {
            for (Config.Option option : Config.section(category)) {
                if (name.equals(category + "/" + option.key())) {
                    return option.needsRestart() && pending.get(name) != Config.get(category, option.key());
                }
            }
        }
        return false;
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
        List<Config.Option> options = Config.section(category);
        boolean changed = options.stream().anyMatch(o -> value(o) != Config.get(category, o.key()));
        boolean notDefault = options.stream().anyMatch(o -> value(o) != o.def());
        undoAndReset(width / 2 + 102, y, changed, notDefault,
                () -> options.forEach(o -> pending.remove(category + "/" + o.key())),
                () -> options.forEach(o -> pending.put(category + "/" + o.key(), o.def())));
    }

    /** What an option will be after Done. */
    private boolean value(Config.Option option) {
        return pending.getOrDefault(option.section() + "/" + option.key(), Config.get(option.section(), option.key()));
    }

    @Override
    void bar(int y) {
        button(Component.translatable("gui.done"), width / 2 - 155, y, 100, b -> {
            boolean restart = pending.keySet().stream().anyMatch(this::needsRestart);
            pending.forEach((name, value) -> {
                int slash = name.indexOf('/');
                Config.set(name.substring(0, slash), name.substring(slash + 1), value);
            });
            Config.save();
            if (restart) {
                // Forge's GuiConfig said so after Done
                Screens.open(new AlertScreen(this::onClose, title,
                        Component.translatable("neiintegration.config.restartMessage"), CommonComponents.GUI_DONE, false));
            } else {
                onClose();
            }
        });
        button(Component.translatable("neiintegration.config.undo"), width / 2 - 50, y, 100, b -> {
            pending.clear();
            rebuildWidgets();
        });
        button(Component.translatable("neiintegration.config.reset"), width / 2 + 55, y, 100, b -> {
            for (String category : CATEGORIES) {
                for (Config.Option option : Config.section(category)) pending.put(category + "/" + option.key(), option.def());
            }
            rebuildWidgets();
        });
    }
}
