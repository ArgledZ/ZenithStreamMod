package pe.net.zenith.streammod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZenithStreamMod implements ModInitializer {
    public static final String MOD_ID = "zenithstream";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private ServerTapHttpServer httpServer;

    @Override
    public void onInitialize() {
        ZenithStreamConfig.load();
        CustomActionsConfig.load();
        AutoTotemHandler.register();
        StreamCommands.register();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            httpServer = new ServerTapHttpServer(server);
            httpServer.start();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (httpServer != null) {
                httpServer.stop();
                httpServer = null;
            }
        });

        LOGGER.info("ZenithStreamMod initialized (port {}, autoTotem={})",
                ZenithStreamConfig.get().port,
                ZenithStreamConfig.get().autoTotemEnabled);
    }
}
