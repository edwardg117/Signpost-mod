package gollorum.signpost.minecraft.config;

public interface IPermissionConfig {
	int editLockedSignCommandPermissionLevel();
	int setBlockRestrictionPermissionLevel();
	int listPermissionLevel();

	int defaultMaxSignpostsPerPlayer();
}
