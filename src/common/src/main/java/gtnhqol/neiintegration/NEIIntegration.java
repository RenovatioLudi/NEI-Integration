package gtnhqol.neiintegration;

import com.mojang.logging.LogUtils;
import gtnhqol.neiintegration.client.Screens;
import gtnhqol.neiintegration.client.SettingsScreen;
import org.slf4j.Logger;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif

/**
 * The shared part of the port of GTNH's NEI Integration: tooltip lines, two recipe pages, ten data dumps and the
 * settings screen. The loader modules (fabric/, neoforge/, and forge/ for 1.20.1) supply a {@link Platform} and
 * call the hooks here.
 */
public final class NEIIntegration {

    public static final String MODID = "neiintegration";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static Platform platform;
    private static volatile boolean openSettings;
    private static volatile String pendingDump;

    private NEIIntegration() {
    }

    /** Called once by the loader module while the client starts. */
    public static void init(Platform loader) {
        platform = loader;
        Config.load(loader.configDir().resolve(MODID + ".cfg"));
        LOGGER.info("Starting NEI Integration");
    }

    public static Platform platform() {
        return platform;
    }

    //#if >=26.1.2
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
    //#elif 1.21.1
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
    //#else
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
    //#endif

    /** The client command: the screen opens on the next tick, after the chat screen has closed. */
    public static void requestSettings() {
        openSettings = true;
    }

    public static void requestDump(String name) {
        pendingDump = name;
    }

    /** Called at the end of every client tick. */
    public static void onClientTick() {
        if (openSettings) {
            openSettings = false;
            Screens.open(new SettingsScreen(null));
        }
        String dump = pendingDump;
        if (dump != null) {
            pendingDump = null;
            if (Config.integrationEnabled() && java.util.Arrays.asList(Dumps.IDS).contains(dump)) {
                Dumps.run(dump);
            } else {
                var player = net.minecraft.client.Minecraft.getInstance().player;
                if (player != null) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("neiintegration.command.usage"));
                }
            }
        }
    }
}
