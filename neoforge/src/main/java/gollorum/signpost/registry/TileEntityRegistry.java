package gollorum.signpost.registry;

import gollorum.signpost.minecraft.block.tiles.PostTile;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static gollorum.signpost.Signpost.MOD_ID;

public class TileEntityRegistry {

    private static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);

    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PostTile>> POST =
        REGISTER.register(PostTile.REGISTRY_NAME, PostTile::createType);

    public static void register(IEventBus bus){
        REGISTER.register(bus);
    }
}
