package gollorum.signpost.registry;

import gollorum.signpost.minecraft.worldgen.JigsawDeserializers;
import gollorum.signpost.minecraft.worldgen.SignpostJigsawPiece;
import gollorum.signpost.minecraft.worldgen.WaystoneJigsawPiece;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static gollorum.signpost.Signpost.MOD_ID;

public class JigsawDeserializerRegistry {

    private static final DeferredRegister<StructurePoolElementType<?>> REGISTER = DeferredRegister.create(BuiltInRegistries.STRUCTURE_POOL_ELEMENT, MOD_ID);

    // Register the SAME instance that JigsawDeserializers exposes, so that piece.getType()
    // returns the registered type (instance equality matters when MC looks up the type from
    // the registry). Avoids calling DeferredHolder.get() at register-time before the holder
    // is bound — that throws "Trying to access unbound value" on NeoForge 21.1.x.
    private static final DeferredHolder<StructurePoolElementType<?>, StructurePoolElementType<SignpostJigsawPiece>> POST =
        REGISTER.register("signpost_pool_element", () -> JigsawDeserializers.signpost);

    private static final DeferredHolder<StructurePoolElementType<?>, StructurePoolElementType<WaystoneJigsawPiece>> WAYSTONE =
        REGISTER.register("waystone_pool_element", () -> JigsawDeserializers.waystone);

    public static void register(IEventBus bus){
        REGISTER.register(bus);
    }
}
