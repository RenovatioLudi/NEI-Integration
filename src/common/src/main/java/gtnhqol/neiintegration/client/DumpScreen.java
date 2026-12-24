package gtnhqol.neiintegration.client;

import gtnhqol.neiintegration.Config;
import gtnhqol.neiintegration.Dumps;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** The ten rows GTNH added under NEI's Data Dumps, each with its Dump button. */
final class DumpScreen extends ListScreen {

    DumpScreen(ListScreen parent) {
        super(Component.translatable("neiintegration.dump.page"), parent);
    }

    @Override
    int rows() {
        return Config.integrationEnabled() ? Dumps.IDS.length : 0;
    }

    @Override
    void row(int index, int y) {
        String id = Dumps.IDS[index];
        label(Component.translatable("neiintegration.dump." + id + "s"), width / 2 - 155, y + 6);
        Button dump = button(Component.translatable("neiintegration.dump.button"), width / 2 + 55, y, 100, b -> Dumps.run(id));
        // GTNH's dumps are rows in NEI's options, which open only in a world. Out of one, several would come out empty.
        if (minecraft.level == null) {
            dump.active = false;
            dump.setTooltip(Tooltip.create(Component.translatable("neiintegration.dump.noworld")));
        }
    }

    @Override
    void bar(int y) {
        button(Component.translatable("gui.done"), width / 2 - 50, y, 100, b -> onClose());
    }
}
