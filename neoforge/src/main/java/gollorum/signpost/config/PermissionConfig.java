package gollorum.signpost.config;

import gollorum.signpost.minecraft.commands.BlockRestrictions;
import gollorum.signpost.minecraft.config.IPermissionConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public class PermissionConfig implements IPermissionConfig {

    private final ModConfigSpec.ConfigValue<Integer> editLockedSignCommandPermissionLevel;
    private final ModConfigSpec.ConfigValue<Integer> setBlockRestrictionPermissionLevel;
    private final ModConfigSpec.ConfigValue<Integer> listPermissionLevel;

    private final ModConfigSpec.ConfigValue<Integer> defaultMaxSignpostsPerPlayer;

    @Override
    public int editLockedSignCommandPermissionLevel() { return editLockedSignCommandPermissionLevel.get(); }

    @Override
    public int setBlockRestrictionPermissionLevel() { return setBlockRestrictionPermissionLevel.get(); }

    @Override
    public int listPermissionLevel() { return listPermissionLevel.get(); }

    @Override
    public int defaultMaxSignpostsPerPlayer() { return defaultMaxSignpostsPerPlayer.get(); }

    public PermissionConfig(ModConfigSpec.Builder builder) {
        setBlockRestrictionPermissionLevel = builder.define("block_restrictions_set_command_permission_level", 3);
        listPermissionLevel = builder.define("list_command_permission_level", 3);

        editLockedSignCommandPermissionLevel = builder.define("edit_locked_signs_permission_level", 3);
        defaultMaxSignpostsPerPlayer = builder
            .comment("-1 = infinite", "Change via /signpost " + BlockRestrictions.commandName + " signposts set <Amount>")
            .define("max_signposts_per_player", -1);
    }
}
