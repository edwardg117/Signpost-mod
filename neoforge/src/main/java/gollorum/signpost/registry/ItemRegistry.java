package gollorum.signpost.registry;

import gollorum.signpost.block.PostItemImpl;
import gollorum.signpost.minecraft.block.*;
import gollorum.signpost.minecraft.items.*;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

import static gollorum.signpost.Signpost.MOD_ID;

public class ItemRegistry {

    private static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(MOD_ID);

    public static final List<DeferredItem<Item>> POSTS_ITEMS =
        PostBlock.AllVariants.stream().map(ItemRegistry::registerPostItem).toList();

    public static final DeferredItem<Item> WRENCH = REGISTER.register(Wrench.registryName, Wrench::new);

    public static final DeferredItem<Item> BRUSH = REGISTER.register(Brush.registryName, Brush::new);

    private static DeferredItem<Item> registerPostItem(PostBlock.Variant postVariant){
        return REGISTER.register(
            postVariant.registryName,
            () -> new PostItemImpl(postVariant.getBlock(), new Item.Properties()));
    }

    public static void register(IEventBus bus){
        REGISTER.register(bus);
    }
}
