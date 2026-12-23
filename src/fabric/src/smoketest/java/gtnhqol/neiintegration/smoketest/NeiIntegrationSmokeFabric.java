package gtnhqol.neiintegration.smoketest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Fabric entry of the test driver ({@link NeiIntegrationSmoke}). */
public final class NeiIntegrationSmokeFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        NeiIntegrationSmoke core = new NeiIntegrationSmoke();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> core.tick());
    }
}
