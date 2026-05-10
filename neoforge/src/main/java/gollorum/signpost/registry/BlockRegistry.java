package gollorum.signpost.registry;

import gollorum.signpost.block.PostBlockImpl;
import gollorum.signpost.minecraft.block.PostBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

import static gollorum.signpost.Signpost.MOD_ID;

public class BlockRegistry {

    private static final DeferredRegister.Blocks Register = DeferredRegister.createBlocks(MOD_ID);

    public static final List<DeferredBlock<PostBlock>> PostBlocks =
        PostBlock.AllVariants.stream().map(BlockRegistry::registerPostBlock).toList();

    private static DeferredBlock<PostBlock> registerPostBlock(PostBlock.Variant variant) {
        return Register.register(variant.registryName, () -> variant.createBlock(PostBlockImpl::new));
    }

    public static void register(IEventBus bus){
        Register.register(bus);
    }
}
