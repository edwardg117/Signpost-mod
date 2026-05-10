package gollorum.signpost.block;

import gollorum.signpost.minecraft.block.PostBlock;
import gollorum.signpost.minecraft.items.PostItem;

public class PostItemImpl extends PostItem {
    public PostItemImpl(PostBlock block, Properties properties) {
        super(block, properties);
    }

    // The custom inventory-icon renderer (PostItemRenderer) is wired up via NeoForge 21.1's
    // RegisterClientExtensionsEvent in SignpostNeoforge.ModBusEvents.onRegisterClientExtensions.
    // The deprecated Item.initializeClient(Consumer<IClientItemExtensions>) override has been
    // removed because NF 21.1 doesn't reliably call it.
}
