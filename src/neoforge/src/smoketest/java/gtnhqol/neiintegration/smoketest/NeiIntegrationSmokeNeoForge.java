package gtnhqol.neiintegration.smoketest;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge entry of the test driver ({@link NeiIntegrationSmoke}). */
@Mod(value = "neiintegration_smoketest", dist = Dist.CLIENT)
public final class NeiIntegrationSmokeNeoForge {
    public NeiIntegrationSmokeNeoForge() {
        NeiIntegrationSmoke core = new NeiIntegrationSmoke();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> core.tick());
    }
}
