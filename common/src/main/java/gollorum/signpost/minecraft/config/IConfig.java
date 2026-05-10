package gollorum.signpost.minecraft.config;

import gollorum.signpost.Signpost;

public interface IConfig {

    static IConfig getInstance() { return Signpost.getConfig(); }

	IServer getServer();
	IClient getClient();


	interface IServer {

        static IServer getInstance() { return Signpost.getConfig().getServer(); }

        boolean isLoaded();

		IPermissionConfig permissions();
	}

    interface IClient {

        static IClient getInstance() { return Signpost.getConfig().getClient(); }

		boolean enableSignpostLimitNotifications();
	}

}
