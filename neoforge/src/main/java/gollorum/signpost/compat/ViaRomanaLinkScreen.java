package gollorum.signpost.compat;

import gollorum.signpost.Signpost;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.rasanovum.viaromana.client.data.ClientPathData;
import net.rasanovum.viaromana.client.gui.LinkSignScreen;
import net.rasanovum.viaromana.core.LinkHandler;
import net.rasanovum.viaromana.path.Node;

import java.util.Optional;

/**
 * The client's half of the Via Romana integration. Replicates the state-determination logic from
 * {@code net.rasanovum.viaromana.util.SignEditHelper.createLinkButton} but bypasses
 * Via Romana's hardcoded screen-class {@code instanceof} checks: instead of attaching
 * a button to a recognized sign-edit screen, this opens the appropriate Via Romana
 * screen directly when the player bare-hand right-clicks one of our posts.
 *
 * <p>This class references client classes and Via Romana classes directly. It is only loaded
 * when {@link ViaRomanaCompat} calls it, which happens on the client alone and only if
 * Via Romana is installed. So neither a dedicated server nor the absence of Via Romana can
 * cause a class-loading failure.
 *
 * <p>Maintenance burden: if Via Romana refactors any of the referenced classes /
 * methods / constructors (notably {@code LinkSignScreen} ctor, {@code LinkHandler.LinkData}
 * ctor, {@code ClientPathData.getNearestNode} signature, or the {@code Node.LinkType} /
 * {@code Node.Icon} enum constants), this file needs updating.
 */
final class ViaRomanaLinkScreen {

    /**
     * Search radius for "nearest unlinked path node". Mirrors Via Romana's default
     * {@code CommonConfig.node_utility_distance * 2} (default config value 3).
     */
    private static final double NODE_SEARCH_RADIUS = 6.0;

    private ViaRomanaLinkScreen() {}

    /** See {@link IViaRomanaCompat#tryOpenLinkScreen}. */
    static boolean tryOpen(Player player, Level level, BlockPos pos) {
        // Defensive: the data/via_romana/tags/block/warp_block.json data file should
        // already have our 16 post block IDs. Confirm before opening any UI to avoid
        // surprising behavior if a player applies a datapack that overrides the tag.
        if (!LinkHandler.isSignBlock(level, pos)) {
            return false;
        }

        ClientPathData clientData = ClientPathData.getInstance();
        boolean serverLinked = LinkHandler.isSignLinked(level, pos);
        boolean clientTempLinked = clientData.isNodeSignLinked(null, pos);

        LinkHandler.LinkData linkData;
        boolean isTemporary;

        if (serverLinked) {
            // Server has confirmed this post is linked to a node — open the edit/remove screen.
            linkData = LinkHandler.getLinkData(level, pos).orElse(null);
            isTemporary = false;
        } else if (clientTempLinked) {
            // Client has a pending link not yet confirmed by the server.
            linkData = clientData.getTemporarySignLink(pos).orElse(null);
            isTemporary = true;
        } else {
            // Not linked at all — find the nearest unlinked path node within range.
            Optional<Node> nearestOpt = clientData.getNearestNode(
                pos,
                NODE_SEARCH_RADIUS,
                true,
                node -> true,
                node -> true
            );

            if (nearestOpt.isEmpty()) {
                // No nearby node — surface Via Romana's own message in the action bar.
                player.displayClientMessage(
                    Component.translatable("gui.viaromana.place_near_node_tooltip"),
                    true
                );
                return true;
            }

            Node nearest = nearestOpt.get();
            linkData = new LinkHandler.LinkData(
                pos,
                nearest.getBlockPos(),
                Node.LinkType.DESTINATION,
                Node.Icon.SIGNPOST,
                Component.translatable("gui.viaromana.default_destination_name").getString(),
                null
            );
            isTemporary = true;
        }

        if (linkData == null) {
            // Edge case: server / client said linked but couldn't retrieve LinkData.
            Signpost.LOGGER.warn("Via Romana integration: link state inconsistent for post at {}", pos);
            return false;
        }

        // canEdit=true: server-side will reject if the player lacks permission for the linked node.
        Minecraft.getInstance().setScreen(new LinkSignScreen(player, linkData, true, isTemporary));
        return true;
    }
}
