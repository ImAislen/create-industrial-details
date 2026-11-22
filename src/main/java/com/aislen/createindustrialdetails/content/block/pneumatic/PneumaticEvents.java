package com.aislen.createindustrialdetails.content.block.pneumatic;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashSet;
import java.util.Set;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID)
public final class PneumaticEvents {
    private PneumaticEvents() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(View.TYPE, View.CODEC, (message, context) ->
                context.enqueueWork(() -> net.createmod.catnip.platform.CatnipServices.PLATFORM.executeOnClientOnly(
                        () -> () -> com.aislen.createindustrialdetails.client.model.PneumaticRendering.receive(message))))
                .playToServer(SelectionCancel.TYPE, SelectionCancel.CODEC,
                        (message, context) -> PneumaticTubingSelection.cancel(context.player(), message.id))
                .playToServer(DiagnosticRequest.TYPE, DiagnosticRequest.CODEC, (message, context) -> {
                    if (context.player() instanceof ServerPlayer player) inspect(player, message);
                })
                .playToServer(SpanRemoval.TYPE, SpanRemoval.CODEC, (message, context) -> {
                    if (context.player() instanceof ServerPlayer player) removeSpan(player, message);
                });
    }

    public record SpanRemoval(BlockPos from, Direction fromFace, BlockPos to, Direction toFace)
            implements CustomPacketPayload {
        static final Type<SpanRemoval> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                CreateIndustrialDetails.MOD_ID, "pneumatic_remove_span"));
        static final StreamCodec<RegistryFriendlyByteBuf, SpanRemoval> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, SpanRemoval::from, Direction.STREAM_CODEC, SpanRemoval::fromFace,
                BlockPos.STREAM_CODEC, SpanRemoval::to, Direction.STREAM_CODEC, SpanRemoval::toFace, SpanRemoval::new);

        public static SpanRemoval of(PneumaticNetwork.Span span) {
            return new SpanRemoval(span.from().pos(), span.from().face(), span.to().pos(), span.to().face());
        }

        @Override public Type<SpanRemoval> type() { return TYPE; }
    }

    static boolean removeSpan(ServerPlayer player, SpanRemoval request) {
        if (!player.isShiftKeyDown() || !PneumaticSpanTargeting.canTarget(player)) return false;
        var level = player.serverLevel();
        var network = PneumaticNetwork.get(level);
        var hit = PneumaticSpanTargeting.pick(player, null, network::spansIn);
        if (hit == null || !SpanRemoval.of(hit.span()).equals(request)) return false;
        var pos = BlockPos.containing(hit.point());
        if (!level.mayInteract(player, pos) || !level.mayInteract(player, request.from())
                || !level.mayInteract(player, request.to())) return false;
        if (!network.removeSpan(level, hit.span().from(), player)) return false;
        IWrenchable.playRemoveSound(level, pos);
        return true;
    }

    public static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, entity, side) -> {
            if (!(level instanceof ServerLevel server)) return null;
            return new FuelHandler(server, PneumaticStationBlock.base(state, pos));
        }, ModBlocks.PNEUMATIC_LAUNCHER.get(), ModBlocks.PNEUMATIC_BOOSTER.get());
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, entity, side) ->
                level instanceof ServerLevel server && !state.getValue(PneumaticStationBlock.UPPER)
                        && side != null && side != Direction.UP ? new ReceiverOutput(server, pos.immutable()) : null,
                ModBlocks.PNEUMATIC_RECEIVER.get());
    }

    private record ReceiverOutput(ServerLevel level, BlockPos pos) implements IItemHandler {
        @Override public int getSlots() { return PneumaticNetwork.PACKAGE_SLOTS; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return extractItem(slot, Integer.MAX_VALUE, true);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return PneumaticNetwork.get(level).receiverOutput(level, pos, slot, amount, simulate);
        }
    }

    private record FuelHandler(ServerLevel level, BlockPos pos) implements IItemHandler {
        @Override public int getSlots() { return 1; }
        @Override public int getSlotLimit(int slot) { return Items.WIND_CHARGE.getDefaultMaxStackSize(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == 0 && stack.is(Items.WIND_CHARGE); }

        private boolean available() {
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            return chunk != null && chunk.getBlockState(pos).getBlock() instanceof PneumaticStationBlock station
                    && (station.kind == PneumaticStationBlock.Kind.LAUNCHER || station.kind == PneumaticStationBlock.Kind.BOOSTER);
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 && available() ? fuelStack(PneumaticNetwork.get(level).fuel(pos)) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack) || !available()) return stack;
            return stack.copyWithCount(stack.getCount() - PneumaticNetwork.get(level).insertFuel(level, pos, stack.getCount(), simulate));
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 && available() && amount > 0
                    ? fuelStack(PneumaticNetwork.get(level).extractFuel(level, pos, amount, simulate)) : ItemStack.EMPTY;
        }

        private static ItemStack fuelStack(int count) {
            return count == 0 ? ItemStack.EMPTY : new ItemStack(Items.WIND_CHARGE, count);
        }
    }

    private record Inspection(int tick, CompoundTag last) {}
    private static final java.util.Map<ServerPlayer, Inspection> INSPECTIONS = new java.util.WeakHashMap<>();

    public record DiagnosticRequest(BlockPos pos, boolean cached) implements CustomPacketPayload {
        static final Type<DiagnosticRequest> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                CreateIndustrialDetails.MOD_ID, "pneumatic_inspect"));
        static final StreamCodec<RegistryFriendlyByteBuf, DiagnosticRequest> CODEC = new StreamCodec<>() {
            @Override public DiagnosticRequest decode(RegistryFriendlyByteBuf buffer) {
                return new DiagnosticRequest(buffer.readBlockPos(), buffer.readBoolean());
            }
            @Override public void encode(RegistryFriendlyByteBuf buffer, DiagnosticRequest message) {
                buffer.writeBlockPos(message.pos);
                buffer.writeBoolean(message.cached);
            }
        };
        @Override public Type<DiagnosticRequest> type() { return TYPE; }
    }

    private static void inspect(ServerPlayer player, DiagnosticRequest request) {
        var prior = INSPECTIONS.get(player);
        int tick = player.getServer().getTickCount();
        if (prior != null && tick - prior.tick < 8) return;
        INSPECTIONS.put(player, new Inspection(tick, prior == null ? null : prior.last));
        if (!com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(player)
                || player.isSpectator() || !player.canInteractWithBlock(request.pos.above(), 1) && !player.canInteractWithBlock(request.pos, 1)) return;
        ServerLevel level = player.serverLevel();
        var chunk = level.getChunkSource().getChunkNow(request.pos.getX() >> 4, request.pos.getZ() >> 4);
        if (chunk == null) return;
        var state = chunk.getBlockState(request.pos);
        if (!(state.getBlock() instanceof PneumaticStationBlock station) || state.getValue(PneumaticStationBlock.UPPER)) return;
        var tag = message(level, "Diagnostics");
        tag.putLong("Pos", request.pos.asLong());
        tag.merge(PneumaticNetwork.get(level).diagnostics(level, request.pos, station.kind));
        INSPECTIONS.put(player, new Inspection(tick, tag));
        if (!request.cached || prior == null || !tag.equals(prior.last)) PacketDistributor.sendToPlayer(player, new View(tag));
    }

    record SelectionCancel(UUID id) implements CustomPacketPayload {
        static final Type<SelectionCancel> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                CreateIndustrialDetails.MOD_ID, "pneumatic_selection_cancel"));
        static final StreamCodec<RegistryFriendlyByteBuf, SelectionCancel> CODEC = new StreamCodec<>() {
            @Override public SelectionCancel decode(RegistryFriendlyByteBuf buffer) {
                return new SelectionCancel(buffer.readUUID());
            }
            @Override public void encode(RegistryFriendlyByteBuf buffer, SelectionCancel message) {
                buffer.writeUUID(message.id);
            }
        };

        @Override public Type<SelectionCancel> type() { return TYPE; }
    }

    public record View(CompoundTag info) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, "pneumatic_view"));
        static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = new StreamCodec<>() {
            @Override public View decode(RegistryFriendlyByteBuf buffer) { return new View(buffer.readNbt()); }
            @Override public void encode(RegistryFriendlyByteBuf buffer, View message) { buffer.writeNbt(message.info); }
        };
        @Override public Type<View> type() { return TYPE; }
    }

    private static CompoundTag message(ServerLevel level, String type) {
        var tag = new CompoundTag();
        tag.putString("Dimension", level.dimension().location().toString());
        tag.putString("Type", type);
        return tag;
    }

    @SubscribeEvent
    public static void watch(ChunkWatchEvent.Sent event) {
        var level = (ServerLevel) event.getLevel();
        var network = PneumaticNetwork.get(level);
        if (!network.spansIn(event.getPos()).isEmpty() || !network.receiversIn(event.getPos()).isEmpty())
            PacketDistributor.sendToPlayer(event.getPlayer(), chunkView(level, event.getPos(), network));
        for (var flight : network.flightsIn(event.getPos(), level.getGameTime()))
            PacketDistributor.sendToPlayer(event.getPlayer(), flightView(level, flight));
    }

    static void sync(ServerLevel level, Set<ChunkPos> chunks) {
        var network = PneumaticNetwork.get(level);
        for (ChunkPos chunk : chunks)
            PacketDistributor.sendToPlayersTrackingChunk(level, chunk, chunkView(level, chunk, network));
    }

    private static View chunkView(ServerLevel level, ChunkPos chunk, PneumaticNetwork network) {
        var tag = message(level, "Chunk");
        tag.putLong("Chunk", chunk.toLong());
        var list = new ListTag();
        for (var span : network.spansIn(chunk)) list.add(span.save());
        tag.put("Spans", list);
        var receivers = new ListTag();
        for (var display : network.receiversIn(chunk)) receivers.add(display.save());
        tag.put("Receivers", receivers);
        return new View(tag);
    }

    static void receiver(ServerLevel level, PneumaticNetwork.ReceiverDisplay display) {
        var tag = message(level, "Receiver");
        tag.put("Receiver", display.save());
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(display.pos()), new View(tag));
    }

    static void selection(ServerPlayer player, UUID id, PneumaticSpline.Port port, InteractionHand hand, int slot) {
        var tag = message(player.serverLevel(), "Selection");
        tag.putUUID("Id", id);
        if (port != null) {
            tag.put("Port", port.save());
            tag.putBoolean("Offhand", hand == InteractionHand.OFF_HAND);
            tag.putInt("Slot", slot);
        }
        PacketDistributor.sendToPlayer(player, new View(tag));
    }

    private static View flightView(ServerLevel level, PneumaticNetwork.Flight flight) {
        var tag = message(level, "Flight");
        tag.put("Flight", flight.save());
        return new View(tag);
    }

    static void launch(ServerLevel level, PneumaticNetwork.Flight flight) {
        sendFlight(level, flight, flightView(level, flight));
    }

    static void cancel(ServerLevel level, PneumaticNetwork.Flight flight) {
        var tag = message(level, "Cancel");
        tag.putUUID("Flight", flight.id());
        sendFlight(level, flight, new View(tag));
    }

    private static void sendFlight(ServerLevel level, PneumaticNetwork.Flight flight, View view) {
        var players = new HashSet<ServerPlayer>();
        for (ChunkPos chunk : flight.route().chunks()) players.addAll(level.getChunkSource().chunkMap.getPlayers(chunk, false));
        for (ServerPlayer player : players) PacketDistributor.sendToPlayer(player, view);
    }

    @SubscribeEvent
    public static void chunkLoad(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk)) return;
        var network = PneumaticNetwork.get(level);
        ChunkPos pos = chunk.getPos();
        if (!network.hasFuelIn(pos)) return;
        var server = level.getServer();
        server.tell(new net.minecraft.server.TickTask(server.getTickCount(), () -> {
            if (level.getChunkSource().getChunkNow(pos.x, pos.z) == chunk) network.refreshFuelChunk(level, pos);
        }));
    }

    @SubscribeEvent
    public static void levelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) PneumaticNetwork.get(level);
    }

    @SubscribeEvent
    public static void levelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) PneumaticNetwork.unload(level);
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) PneumaticNetwork.tickActive(level);
    }

    static void receiverSound(ServerLevel level, BlockPos pos) {
        AllSoundEvents.STEAM.playOnServer(level, pos, .75f, .96f);
    }

    static void launcherSound(ServerLevel level, BlockPos pos) {
        AllSoundEvents.FWOOMP.playOnServer(level, pos, 1, 1);
    }

    static void impulse(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, .9f, .75f);
    }
}

