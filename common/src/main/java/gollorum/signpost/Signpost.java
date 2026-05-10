package gollorum.signpost;

import gollorum.signpost.compat.IViaRomanaCompat;
import gollorum.signpost.minecraft.config.IConfig;
import gollorum.signpost.utils.IDelay;
import gollorum.signpost.utils.ServerType;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.function.Consumer;

public class Signpost {

    public static final String MOD_ID = "signpost";
    public static final String MOD_NAME = "signpost";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    /**
     * Optional Via Romana integration. Set during loader init when Via Romana is detected.
     * Common code reads through this Optional and never imports any Via Romana class.
     */
    public static Optional<IViaRomanaCompat> viaRomanaCompat = Optional.empty();

    private static MinecraftServer serverInstance;
    public static MinecraftServer getServerInstance() { return serverInstance; }

    private static IConfig config;
    public static IConfig getConfig() { return config; }

    private static IDelay delay;
    public static IDelay getDelay() { return delay; }

    public static ServerType getServerType() {
        return serverInstance == null
            ? ServerType.ConnectedClient
            : serverInstance.isDedicatedServer()
            ? ServerType.Dedicated
            : ServerType.HostingClient;
    }

    public static Consumer<MinecraftServer> init(IConfig config, IDelay delay) {
        Signpost.config = config;
        Signpost.delay = delay;
        return server -> serverInstance = server;
    }

}