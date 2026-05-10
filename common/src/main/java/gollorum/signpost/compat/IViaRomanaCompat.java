package gollorum.signpost.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Optional integration hook for the <a href="https://github.com/RasaNovum/Via_Romana">Via Romana</a>
 * mod. Implementations live in loader-specific subprojects and are wired in via
 * {@link gollorum.signpost.Signpost#viaRomanaCompat} when Via Romana is detected
 * at mod-construction time. Common code calls through this interface so it does not
 * need a hard reference to any Via Romana class.
 */
public interface IViaRomanaCompat {

    /**
     * Open Via Romana's link / edit screen for the given post position, or display
     * appropriate feedback to the player if no nearby path node exists.
     *
     * <p>Should only be called from a block-interaction code path where the player
     * has triggered the action with a bare hand on a post.
     *
     * @param player the player triggering the interaction
     * @param level  the level the post is in (may be client- or server-side)
     * @param pos    the post block's position
     * @return {@code true} if the integration handled the interaction (screen
     *         opened, feedback shown, or server-side acknowledged); {@code false}
     *         to fall through to the post's default behavior.
     */
    boolean tryOpenLinkScreen(Player player, Level level, BlockPos pos);
}
