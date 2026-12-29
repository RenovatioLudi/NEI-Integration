package gtnhqol.neiintegration.client;

import gtnhqol.neiintegration.Config;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The options of one category, each with a true/false button coloured as Forge 1.7.10 coloured it. */
final class CategoryScreen extends ListScreen {

    private final String category;
    private final List<Config.Option> options;
    private final Map<String, Boolean> root;
    private final Map<String, Boolean> values = new LinkedHashMap<>();

    CategoryScreen(ListScreen parent, String category, Map<String, Boolean> root) {
        super(Component.translatable("neiintegration.config." + category), parent);
        this.category = category;
        this.options = Config.section(category);
        this.root = root;
        for (Config.Option option : options) {
            values.put(name(option), root.getOrDefault(name(option), Config.get(category, option.key())));
        }
    }

    private String name(Config.Option option) {
        return category + "/" + option.key();
    }

    private void undo() {
        for (Config.Option option : options) values.put(name(option), Config.get(category, option.key()));
    }

    private static MutableComponent shown(boolean value) {
        return Component.literal(Boolean.toString(value))
                .withStyle(value ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED);
    }

    @Override
    int rows() {
        return options.size();
    }

    @Override
    void row(int index, int y) {
        Config.Option option = options.get(index);
        Component text = Component.literal(option.key());
        MutableComponent help = Component.literal(option.comment());
        if (option.needsRestart()) {
            help.append(" ").append(Component.translatable("neiintegration.config.restart"));
        }
        label(text, width / 2 - 155, y + 6).setTooltip(Tooltip.create(help));
        Button toggle = button(shown(values.get(name(option))), width / 2 + 11, y, 100, b -> {
            values.put(name(option), !values.get(name(option)));
            rebuildWidgets();
        });
        toggle.setTooltip(Tooltip.create(help));
        boolean saved = Config.get(category, option.key());
        undoAndReset(width / 2 + 113, y, values.get(name(option)) != saved, values.get(name(option)) != option.def(),
                () -> values.put(name(option), saved), () -> values.put(name(option), option.def()));
    }

    @Override
    void bar(int y) {
        button(Component.translatable("gui.done"), width / 2 - 155, y, 100, b -> {
            root.putAll(values);
            onClose();
        });
        button(Component.translatable("neiintegration.config.undo"), width / 2 - 50, y, 100, b -> {
            undo();
            rebuildWidgets();
        });
        button(Component.translatable("neiintegration.config.reset"), width / 2 + 55, y, 100, b -> {
            for (Config.Option option : options) values.put(name(option), option.def());
            rebuildWidgets();
        });
    }
}
