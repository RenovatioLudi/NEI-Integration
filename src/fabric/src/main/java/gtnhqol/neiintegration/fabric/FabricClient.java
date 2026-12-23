package gtnhqol.neiintegration.fabric;

import gtnhqol.neiintegration.NEIIntegration;
//#if 1.20.1
import gtnhqol.neiintegration.Items;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
//#endif
import gtnhqol.neiintegration.Tooltips;
import gtnhqol.neiintegration.client.Commands;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.Event;

/** The Fabric entry point (fabric.mod.json, "client"). */
public final class FabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NEIIntegration.init(new FabricPlatform());
        // A late phase: the lines go after what other mods add, as NEI appends them in GTNH.
        var late = NEIIntegration.id("late");
        ItemTooltipCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, late);
        //#if 1.20.1
        ItemTooltipCallback.EVENT.register(late, (stack, flag, lines) -> Tooltips.append(stack, flag.isAdvanced(), lines));
        //#else
        ItemTooltipCallback.EVENT.register(late, (stack, context, flag, lines) ->
                Tooltips.append(stack, flag.isAdvanced(), lines));
        //#endif
        ClientTickEvents.END_CLIENT_TICK.register(mc -> NEIIntegration.onClientTick());
        //#if 1.20.1
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            if (client) Items.onTags.run();
        });
        //#endif
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) ->
                dispatcher.register(Commands.<FabricClientCommandSource>build()));
    }
}
