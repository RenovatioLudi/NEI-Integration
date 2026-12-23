package gtnhqol.neiintegration.neoforge;

import gtnhqol.neiintegration.NEIIntegration;
import gtnhqol.neiintegration.Tooltips;
import gtnhqol.neiintegration.client.Commands;
import gtnhqol.neiintegration.client.SettingsScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** The NeoForge entry point: a client-only mod (it does nothing on a dedicated server). */
@Mod(value = NEIIntegration.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    public NeoForgeClient(ModContainer container) {
        NEIIntegration.init(new NeoForgePlatform());
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new SettingsScreen(parent));
        // Low priority: the lines go after what other mods add, as NEI appends them in GTNH.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (ItemTooltipEvent e) ->
                Tooltips.append(e.getItemStack(), e.getFlags().isAdvanced(), e.getToolTip()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> NEIIntegration.onClientTick());
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(Commands.build()));
    }
}
