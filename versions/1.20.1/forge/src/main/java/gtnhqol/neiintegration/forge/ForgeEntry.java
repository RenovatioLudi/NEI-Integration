package gtnhqol.neiintegration.forge;

import gtnhqol.neiintegration.Items;
import gtnhqol.neiintegration.NEIIntegration;
import gtnhqol.neiintegration.Tooltips;
import gtnhqol.neiintegration.client.Commands;
import gtnhqol.neiintegration.client.SettingsScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** The Forge 1.20.1 entry point. Client-only: on a dedicated server it does nothing. */
@Mod(NEIIntegration.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        // A server without the mod must not show up as incompatible.
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> IExtensionPoint.DisplayTest.IGNORESERVERONLY, (a, b) -> true));
        if (FMLEnvironment.dist == Dist.CLIENT) Client.init();
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {
        static void init() {
            NEIIntegration.init(new ForgePlatform());
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
            // Low priority: the lines go after what other mods add, as NEI appends them in GTNH.
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, (ItemTooltipEvent e) ->
                    Tooltips.append(e.getItemStack(), e.getFlags().isAdvanced(), e.getToolTip()));
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.END) NEIIntegration.onClientTick();
            });
            MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> {
                if (e.getUpdateCause() == TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED) Items.onTags.run();
            });
            MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) ->
                    e.getDispatcher().register(Commands.build()));
        }
    }
}
