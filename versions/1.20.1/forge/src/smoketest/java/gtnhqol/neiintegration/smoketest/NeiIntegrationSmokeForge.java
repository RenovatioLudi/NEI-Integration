package gtnhqol.neiintegration.smoketest;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry of the test driver ({@link NeiIntegrationSmoke}). */
@Mod("neiintegration_smoketest")
public final class NeiIntegrationSmokeForge {
    public NeiIntegrationSmokeForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        NeiIntegrationSmoke core = new NeiIntegrationSmoke();
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) core.tick();
        });
    }
}
