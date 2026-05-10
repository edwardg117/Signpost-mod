package gollorum.signpost.networking;

import gollorum.signpost.Signpost;
import gollorum.signpost.utils.Tuple;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class NeoForgePacketHandler extends PacketHandler {

    private PayloadRegistrar registrar;
    private final Map<Class<?>, Tuple<Event<?>, ResourceLocation>> events = new HashMap<>();
    // PacketHandler.init() and the SignpostNeoforge onInitializeDo callback both run during
    // mod-class construction, which is BEFORE NeoForge fires RegisterPayloadHandlersEvent.
    // Buffer the actual playBidirectional calls until the registrar arrives.
    private final List<Runnable> pendingRegistrations = new ArrayList<>();

    public static void initialize(IEventBus bus) {
        bus.register(NeoForgePacketHandler.class);
        instance = new NeoForgePacketHandler();
        // Run init() now so PacketHandler's standard events get registered (buffered) and
        // SignpostNeoforge's onInitializeDo listener fires (also buffered).
        instance.init();
    }

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final NeoForgePacketHandler self = (NeoForgePacketHandler) instance;
        self.registrar = event.registrar(Signpost.MOD_ID);
        // Flush all buffered registrations now that the registrar is available.
        self.pendingRegistrations.forEach(Runnable::run);
        self.pendingRegistrations.clear();
    }

    @Override
    public <T> void register(Event<T> event, ResourceLocation id){
        events.put(event.getMessageClass(), new Tuple<>(event, id));
        if (registrar == null) {
            pendingRegistrations.add(() -> doRegister(event, id));
        } else {
            doRegister(event, id);
        }
    }

    private <T> void doRegister(Event<T> event, ResourceLocation id) {
        var type = new CustomPacketPayload.Type<Payload<T>>(id);
        registrar.playBidirectional(
            type,
            event.map(
                message -> new Payload<T>(type, event, message),
                payload -> payload.message
            ),
            NeoForgePacketHandler::handle
        );
    }

    private static <T> void handle(Payload<T> payload, IPayloadContext context) {
        context.enqueueWork(() ->
            payload.event.handle(payload.message, context.flow().isClientbound()
                ? (context.player() != null
                    ? new Context.ClientFromClient(context.player())
                    : new Context.ClientFromServer())
                : new Context.Server((ServerPlayer) context.player())));
    }

    private <T> Payload<T> toPayload(T message) {
        var tuple = events.get(message.getClass());
        @SuppressWarnings("unchecked")
        var event = (Event<T>) tuple._1;
        var type = new CustomPacketPayload.Type<Payload<T>>(tuple._2);
        return new Payload<>(type, event, message);
    }

    @Override
    public <T> void sendToServer(T message) {
        PacketDistributor.sendToServer(toPayload(message));
    }

    @Override
    public <T> void sendToPlayer(ServerPlayer target, T message) {
        PacketDistributor.sendToPlayer(target, toPayload(message));
    }

    @Override
    public <T> void sendToTracing(Level world, BlockPos pos, Supplier<T> t) {
        if(world == null) Signpost.LOGGER.warn("No world to notify mutation");
        else if(pos == null) Signpost.LOGGER.warn("No position to notify mutation");
        else if(world instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            LevelChunk chunk = world.getChunkAt(pos);
            PacketDistributor.sendToPlayersTrackingChunk(serverLevel, chunk.getPos(), toPayload(t.get()));
        }
    }

    @Override
    public <T> void sendToTracing(BlockEntity tile, Supplier<T> t) {
        sendToTracing(tile.getLevel(), tile.getBlockPos(), t);
    }

    @Override
    public <T> void sendToAll(T message) {
        PacketDistributor.sendToAllPlayers(toPayload(message));
    }

    private record Payload<T>(Type<Payload<T>> type, PacketHandler.Event<T> event, T message) implements CustomPacketPayload { }

}
