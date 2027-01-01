package gollorum.signpost.compat;

import gollorum.signpost.Signpost;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Via Romana integration. Decides which side handles a bare-hand right-click on one of our
 * posts; what the client then shows is in {@link ViaRomanaLinkScreen}.
 *
 * <p>{@link gollorum.signpost.SignpostNeoforge} instantiates this on dedicated servers too.
 * So this class must not use any client class (such as {@code Minecraft} or a {@code Screen}),
 * not even in code that never runs there: the JVM loads some of them as soon as it loads
 * this class, and the server stops with "invalid dist DEDICATED_SERVER".
 */
public class ViaRomanaCompat implements IViaRomanaCompat {

    @Override
    public boolean tryOpenLinkScreen(Player player, Level level, BlockPos pos) {
        // The link screen is a client-only Screen. On the server side we acknowledge
        // the interaction so it doesn't fall through to PostBlock's sign-trace path,
        // but do nothing else.
        if (!level.isClientSide()) return true;

        try {
            return ViaRomanaLinkScreen.tryOpen(player, level, pos);
        } catch (LinkageError | RuntimeException e) {
            // If Via Romana's API has shifted under us, log and fall through to the post's
            // default behavior rather than crashing the game.
            Signpost.LOGGER.warn(
                "Via Romana integration failed (API may have changed); falling back to default post interaction. Error: {}",
                e.getMessage()
            );
            return false;
        }
    }
}
