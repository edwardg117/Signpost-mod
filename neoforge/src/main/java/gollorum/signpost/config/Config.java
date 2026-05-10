package gollorum.signpost.config;

import gollorum.signpost.minecraft.config.IConfig;
import gollorum.signpost.minecraft.config.IPermissionConfig;
import gollorum.signpost.utils.Tuple;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public class Config implements IConfig {

    public static final Config INSTANCE = new Config();

    public final Server Server;
    public final ModConfigSpec ServerConfig;
    @Override
    public IServer getServer() { return Server; }

    public final Client Client;
    private final ModConfigSpec ClientConfig;
    @Override
    public IClient getClient() { return Client; }

    public Config() {
        var serverTuple = Tuple.from(new ModConfigSpec.Builder().configure(Server::new));
        Server = serverTuple._1;
        ServerConfig = serverTuple._2;
        var clientTuple = Tuple.from(new ModConfigSpec.Builder().configure(Client::new));
        Client = clientTuple._1;
        ClientConfig = clientTuple._2;
    }

    public void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig);
    }

    public static class Server implements IServer {

        private final PermissionConfig permissions;

        @Override
        public IPermissionConfig permissions() { return permissions; }

        @Override
        public boolean isLoaded() {
            return INSTANCE.ServerConfig.isLoaded();
        }

        public Server(ModConfigSpec.Builder builder) {
            builder.push("permissions");
            permissions = new PermissionConfig(builder);
            builder.pop();
        }

    }

    public static class Client implements IClient {

        private final ModConfigSpec.BooleanValue enableSignpostLimitNotifications;

        @Override
        public boolean enableSignpostLimitNotifications() { return enableSignpostLimitNotifications.get(); }

        public Client(ModConfigSpec.Builder builder) {
            enableSignpostLimitNotifications = builder
                .comment("Choose whether you want to receive a notification on how many signposts you have left to place (if it is limited by the server).")
                .define("enable_signpost_limit_notifications", true);
        }

    }

}
