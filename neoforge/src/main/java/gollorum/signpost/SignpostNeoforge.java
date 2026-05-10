package gollorum.signpost;


import gollorum.signpost.config.Config;
import gollorum.signpost.minecraft.block.tiles.PostTile;
import gollorum.signpost.minecraft.rendering.PostItemRenderer;
import gollorum.signpost.minecraft.rendering.PostRenderer;
import gollorum.signpost.networking.NeoForgePacketHandler;
import gollorum.signpost.networking.PacketHandler;
import gollorum.signpost.registry.*;
import gollorum.signpost.utils.Delay;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.function.Consumer;

@Mod(Signpost.MOD_ID)
public class SignpostNeoforge {

    private final Consumer<MinecraftServer> serverSetter;

    public SignpostNeoforge(IEventBus modBus, ModContainer modContainer) {
        serverSetter = Signpost.init(Config.INSTANCE, Delay.INSTANCE);

        IEventBus forgeBus = NeoForge.EVENT_BUS;
        forgeBus.register(new ForgeEvents());
        modBus.register(new ModBusEvents());

        BlockRegistry.register(modBus);
        ItemRegistry.register(modBus);
        TileEntityRegistry.register(modBus);
        BlockEventListener.register(forgeBus);
        CreativeModeTabRegistry.register(modBus);

        NeoForgePacketHandler.initialize(modBus);

        forgeBus.register(Delay.INSTANCE);

        Config.INSTANCE.register(modContainer);

        // Via Romana integration: only instantiate ViaRomanaCompat when Via Romana is
        // present, so its imports of net.rasanovum.viaromana.* don't trigger
        // NoClassDefFoundError when the mod is absent.
        if (ModList.get().isLoaded("via_romana")) {
            Signpost.viaRomanaCompat = java.util.Optional.of(new gollorum.signpost.compat.ViaRomanaCompat());
            Signpost.LOGGER.info("Via Romana detected - link integration enabled.");
        }
    }

    private static class ModBusEvents {

        @SubscribeEvent
        public void setup(final FMLCommonSetupEvent event) {
        }

        @SubscribeEvent
        public void doClientStuff(final FMLClientSetupEvent event) {
            BlockEntityRenderers.register(PostTile.getBlockEntityType(), PostRenderer::new);
        }

        @SubscribeEvent
        public void onRegisterClientExtensions(final RegisterClientExtensionsEvent event) {
            // NeoForge 21.1 replaced Item.initializeClient(...) with this event for registering
            // IClientItemExtensions per item. Wires PostItemRenderer (a BlockEntityWithoutLevelRenderer)
            // as the inventory icon renderer for every post variant.
            IClientItemExtensions postExtensions = new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return PostItemRenderer.getInstance();
                }
            };
            for (var deferredItem : ItemRegistry.POSTS_ITEMS) {
                event.registerItem(postExtensions, deferredItem.get());
            }
        }

    }

    private class ForgeEvents {

        @SubscribeEvent
        public void serverAboutToStart(ServerAboutToStartEvent e) {
            serverSetter.accept(e.getServer());
            BlockRestrictions.initialize();
        }

        @SubscribeEvent
        public void onServerStopped(ServerStoppedEvent event) {
            serverSetter.accept(null);
        }

        @SubscribeEvent
        public void onWorldLoad(LevelEvent.Load event) {
            if (event.getLevel() instanceof ServerLevel world &&
                ((ServerLevel) event.getLevel()).dimension().equals(Level.OVERWORLD)) {
                if(!BlockRestrictions.getInstance().hasStorageBeenSetup())
                    BlockRestrictions.getInstance().setupStorage(world);
            }
        }

    }

}
