package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.content.block.cable.CableNetworks;
import com.aislen.createindustrialdetails.content.block.cable.CableNetworkManager;
import com.aislen.createindustrialdetails.content.block.cable.ConsoleIsolation;
import com.aislen.createindustrialdetails.content.block.cable.ControlChannel;
import com.aislen.createindustrialdetails.registry.ModBlockEntities;
import com.simibubi.create.Create;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SwitchContainerBlockEntity extends BlockEntity implements IHaveGoggleInformation {
    public record Visual(int slot, SwitchType type, int variant, int turn, DyeColor color) {}

    public static final ModelProperty<List<Visual>> VISUALS = new ModelProperty<>();
    private final SwitchInstance[] switches = new SwitchInstance[SwitchMount.SLOT_COUNT];
    private final Transmitter[] transmitters = new Transmitter[SwitchMount.SLOT_COUNT];
    private VoxelShape outline = Shapes.empty();
    private ModelData modelData = ModelData.EMPTY;
    private int vanillaSignal;
    private int cableSignals;
    private int resolvedSignals;
    private int isolatedDirections;
    private CableNetworkManager.Observation networkObservation;
    private List<Component> goggleLines;
    private long scheduledAt;
    private boolean loaded;

    public SwitchContainerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SWITCH_CONTAINER.get(), pos, state);
        outline = host().bodyShape(state);
    }

    private SwitchContainerBlock host() {
        return (SwitchContainerBlock) getBlockState().getBlock();
    }

    boolean isConsoleMounted() {
        return host().isConsoleMounted();
    }

    SwitchMount mount() {
        return host().mount(getBlockState());
    }

    @Override
    public void setBlockState(BlockState state) {
        var previous = getBlockState();
        super.setBlockState(state);
        if (state != previous) refreshGeometry();
    }

    @Nullable SwitchInstance instance(int slot) {
        return slot >= 0 && slot < switches.length ? switches[slot] : null;
    }

    boolean add(int slot, SwitchType type, int turn, DyeColor color) {
        if (slot < 0 || slot >= switches.length || switches[slot] != null) return false;
        switches[slot] = new SwitchInstance(type, turn);
        if (type == SwitchType.PUSH_BUTTON) switches[slot].color = color;
        refreshGeometry();
        sync();
        return true;
    }

    boolean dyeButton(int slot, DyeColor color) {
        SwitchInstance instance = instance(slot);
        if (!(level instanceof ServerLevel) || instance == null || instance.type != SwitchType.PUSH_BUTTON
                || instance.color == color) return false;
        instance.color = color;
        sync();
        return true;
    }

    int vanillaSignal() {
        return vanillaSignal;
    }

    VoxelShape outline() {
        return outline;
    }

    public VoxelShape selection(BlockHitResult hit) {
        return isConsoleMounted() ? Shapes.empty() : shape(target(hit, null));
    }

    int target(BlockHitResult hit, @Nullable Player player) {
        Vec3 origin = Vec3.atLowerCornerOf(worldPosition);
        Vec3 point = hit.getLocation().subtract(origin);
        if (isConsoleMounted()) {
            return player == null ? -1 : host().placementSlot(getBlockState(), point,
                    player.getEyePosition().subtract(origin));
        }
        int slot = mount().slot(point);
        var geometry = geometry(slot);
        if (geometry == null) return -1;
        for (var box : geometry.hitBoxes()) {
            if (box.contains(point)) return slot;
        }
        return -1;
    }

    private VoxelShape shape(int slot) {
        var geometry = geometry(slot);
        return geometry == null ? Shapes.empty() : geometry.outline();
    }

    private @Nullable SwitchMount.SlotGeometry geometry(int slot) {
        SwitchInstance instance = instance(slot);
        if (instance == null) return null;
        SwitchMount mount = mount();
        return mount.geometry(slot, instance.type, instance.type.visualVariant(instance),
                Math.min(instance.turn, mount.rotationCount(instance.type) - 1));
    }

    boolean operate(int slot, Player player) {
        SwitchInstance instance = instance(slot);
        if (!(level instanceof ServerLevel server) || instance == null
                || !instance.type.operate(instance, server.getGameTime())) return false;

        updateVanillaSignal();
        updateCableSignals();
        updateWireless(slot, server);
        refreshGeometry();
        sync();
        if (instance.nextTick > 0) scheduleNextTick(server);
        playSwitchSound(instance, player);
        return true;
    }

    void tickSwitches(ServerLevel server) {
        scheduledAt = 0;
        if (tickDueSlots(server.getGameTime(), true)) {
            updateVanillaSignal();
            updateCableSignals();
            refreshGeometry();
            sync();
        }
        scheduleNextTick(server);
    }

    private boolean tickDueSlots(long time, boolean publish) {
        boolean changed = false;
        for (int slot = 0; slot < switches.length; slot++) {
            SwitchInstance instance = switches[slot];
            if (instance == null || instance.nextTick == 0 || instance.nextTick > time) continue;
            instance.nextTick = 0;
            instance.type.scheduledTick(instance, time);
            if (publish && level instanceof ServerLevel server) {
                updateWireless(slot, server);
                playSwitchSound(instance, null);
            }
            changed = true;
        }
        return changed;
    }

    private void scheduleNextTick(ServerLevel server) {
        long next = Long.MAX_VALUE;
        for (var instance : switches) {
            if (instance != null && instance.nextTick > 0) next = Math.min(next, instance.nextTick);
        }
        if (next == Long.MAX_VALUE || (scheduledAt != 0 && scheduledAt <= next)) return;

        // Minecraft keeps only one pending tick of this block type at the position.
        clearScheduledTick(server);
        int delay = (int) Math.clamp(next - server.getGameTime(), 1, Integer.MAX_VALUE);
        server.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
        scheduledAt = server.getGameTime() + delay;
    }

    private void playSwitchSound(SwitchInstance instance, @Nullable Player source) {
        if (level == null) return;
        boolean active = instance.signal > 0;
        level.playSound(null, worldPosition, instance.type.sound(active), SoundSource.BLOCKS,
                .3f, active ? .6f : .5f);
        level.gameEvent(source, active ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, worldPosition);
    }

    void setFrequency(int slot, int index, ItemStack stack) {
        SwitchInstance instance = instance(slot);
        if (instance == null || index < 0 || index > 1) return;
        var old = instance.configuration;
        ItemStack ghost = stack.copyWithCount(1);
        applyConfiguration(slot, index == 0
                ? new SwitchInstance.Configuration(ghost, old.second(), old.channel(), old.settings())
                : new SwitchInstance.Configuration(old.first(), ghost, old.channel(), old.settings()));
    }

    void setChannel(int slot, @Nullable ControlChannel channel) {
        SwitchInstance instance = instance(slot);
        if (!isConsoleMounted() || instance == null) return;
        var old = instance.configuration;
        applyConfiguration(slot, new SwitchInstance.Configuration(old.first(), old.second(), channel, old.settings()));
    }

    void applyConfiguration(int slot, SwitchInstance.Configuration configuration) {
        SwitchInstance instance = instance(slot);
        if (!(level instanceof ServerLevel server) || instance == null || isRemoved()
                || configuration.channel() != null && !isConsoleMounted()) return;
        var old = instance.configuration;
        boolean frequenciesChanged = !old.sameFrequency(configuration);
        if (!frequenciesChanged && old.channel() == configuration.channel()
                && old.settings().equals(configuration.settings())) return;
        if (frequenciesChanged) unlink(slot, server);
        instance.configuration = configuration;
        updateVanillaSignal();
        updateCableSignals();
        if (frequenciesChanged) link(slot, server);
        sync();
    }

    public int cableSignal(ControlChannel channel) {
        return channel.read(cableSignals);
    }

    int resolvedSignal(ControlChannel channel) {
        return channel.read(resolvedSignals);
    }

    int installedControls() {
        int occupied = 0;
        for (var instance : switches) if (instance != null) occupied++;
        return occupied;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        if (!isConsoleMounted()) return false;
        if (goggleLines == null) {
            List<Component> lines = new ArrayList<>();
            CreateLang.builder().add(host().getName()).style(ChatFormatting.WHITE).forGoggles(lines);
            CreateLang.builder().add(Component.translatable("create_industrial_details.control_console.network"))
                    .style(ChatFormatting.GRAY).forGoggles(lines);
            for (ControlChannel channel : ControlChannel.values()) {
                ChatFormatting color = switch (channel) {
                    case RED -> ChatFormatting.RED;
                    case YELLOW -> ChatFormatting.YELLOW;
                    case GREEN -> ChatFormatting.GREEN;
                    case BLUE -> ChatFormatting.AQUA;
                };
                CreateLang.builder().add(Component.translatable("create_industrial_details.control_console.strength",
                        Component.translatable(channel.translationKey()).withStyle(color), resolvedSignal(channel)))
                        .style(ChatFormatting.GRAY).forGoggles(lines, 1);
            }
            CreateLang.builder().add(Component.translatable("create_industrial_details.control_console.installed",
                    installedControls(), switches.length)).style(ChatFormatting.GRAY).forGoggles(lines);
            if (isolatedDirections != 0) {
                CreateLang.builder().add(Component.translatable("create_industrial_details.control_console.isolated_edges"))
                        .style(ChatFormatting.GOLD).forGoggles(lines);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if ((isolatedDirections & ConsoleIsolation.bit(side)) == 0) continue;
                    CreateLang.builder().add(Component.translatable("create_industrial_details.control_console.direction."
                            + side.getSerializedName())).style(ChatFormatting.GRAY).forGoggles(lines, 1);
                }
            }
            goggleLines = List.copyOf(lines);
        }
        tooltip.addAll(goggleLines);
        return true;
    }

    private void updateCableSignals() {
        if (!isConsoleMounted()) return;
        int signals = 0;
        for (var instance : switches) {
            if (instance == null) continue;
            var channel = instance.configuration.channel();
            if (channel != null) signals = channel.write(signals, Math.max(channel.read(signals), instance.signal));
        }
        if (signals == cableSignals) return;
        cableSignals = signals;
        if (level instanceof ServerLevel server) CableNetworks.get(server).sourceChanged(worldPosition);
    }

    ItemStack remove(int slot) {
        SwitchInstance instance = instance(slot);
        if (!(level instanceof ServerLevel server) || instance == null) return ItemStack.EMPTY;
        switches[slot] = null;
        unlink(slot, server);
        refreshGeometry();
        if (outline.isEmpty()) {
            server.removeBlock(worldPosition, false);
        } else {
            updateVanillaSignal();
            updateCableSignals();
            sync();
        }
        return instance.asItemStack();
    }

    List<ItemStack> drops() {
        List<ItemStack> items = new ArrayList<>(SwitchMount.SLOT_COUNT);
        for (var instance : switches) {
            if (instance != null) items.add(instance.asItemStack());
        }
        return items;
    }

    private int calculateVanillaSignal() {
        int power = 0;
        for (var instance : switches) {
            if (instance != null && instance.configuration.vanilla(isConsoleMounted())) {
                power = Math.max(power, instance.signal);
            }
        }
        return power;
    }

    private void updateVanillaSignal() {
        int power = calculateVanillaSignal();
        if (power == vanillaSignal) return;
        vanillaSignal = power;
        if (level instanceof ServerLevel server) {
            SwitchContainerBlock.notifySignal(server, worldPosition, getBlockState());
        }
    }

    private void link(int slot, ServerLevel server) {
        SwitchInstance instance = switches[slot];
        if (instance == null || !instance.configuration.wireless() || transmitters[slot] != null) return;
        var transmitter = new Transmitter(slot, instance.configuration);
        transmitters[slot] = transmitter;
        Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(server, transmitter);
    }

    private void unlink(int slot, ServerLevel server) {
        Transmitter transmitter = transmitters[slot];
        if (transmitter == null) return;
        transmitters[slot] = null;
        Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(server, transmitter);
    }

    private void updateWireless(int slot, ServerLevel server) {
        if (transmitters[slot] != null) {
            Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(server, transmitters[slot]);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        loaded = true;
        if (level instanceof ServerLevel server) {
            if (host() instanceof ControlConsoleBlock) ControlConsoleBlock.refreshJoins(server, worldPosition, getBlockState());
            restoreOutputs(server);
            if (isConsoleMounted() && networkObservation == null) {
                networkObservation = CableNetworks.get(server).observeConsole(worldPosition, snapshot -> {
                    if (snapshot.signals() == resolvedSignals) return;
                    resolvedSignals = snapshot.signals();
                    goggleLines = null;
                    server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                });
            }
        }
    }

    private void restoreOutputs(ServerLevel server) {
        // The engine restores saved block ticks relative to chunk load time. Replace that
        // tick with the earliest absolute deadline of the slots that are still pressed.
        clearScheduledTick(server);
        if (tickDueSlots(server.getGameTime(), false)) {
            refreshGeometry();
            sync();
        }
        scheduleNextTick(server);
        updateCableSignals();
        for (int slot = 0; slot < switches.length; slot++) link(slot, server);
        int previous = vanillaSignal;
        vanillaSignal = calculateVanillaSignal();
        if (previous != 0 || vanillaSignal != 0) {
            SwitchContainerBlock.notifySignal(server, worldPosition, getBlockState());
        }
    }

    private void clearScheduledTick(ServerLevel server) {
        if (server.getBlockTicks().hasScheduledTick(worldPosition, getBlockState().getBlock())) {
            server.getBlockTicks().clearArea(BoundingBox.fromCorners(worldPosition, worldPosition));
        }
        scheduledAt = 0;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (networkObservation != null) {
            networkObservation.close();
            networkObservation = null;
        }
        loaded = false;
        if (level instanceof ServerLevel server) {
            for (int slot = 0; slot < switches.length; slot++) unlink(slot, server);
            if (cableSignals != 0) {
                cableSignals = 0;
                CableNetworks.get(server).sourceChanged(worldPosition);
            }
        }
    }

    private void refreshGeometry() {
        outline = host().bodyShape(getBlockState());
        if (!isConsoleMounted()) {
            for (int slot = 0; slot < switches.length; slot++) outline = Shapes.or(outline, shape(slot));
        }
        if (level != null && level.isClientSide) {
            List<Visual> visuals = new ArrayList<>(switches.length);
            for (int slot = 0; slot < switches.length; slot++) {
                SwitchInstance instance = switches[slot];
                if (instance != null) visuals.add(new Visual(slot, instance.type, instance.type.visualVariant(instance),
                        Math.min(instance.turn, mount().rotationCount(instance.type) - 1), instance.color));
            }
            if (!visuals.equals(modelData.get(VISUALS))) {
                modelData = ModelData.of(VISUALS, List.copyOf(visuals));
                requestModelDataUpdate();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private void sync() {
        goggleLines = null;
        if (level instanceof ServerLevel server) {
            setChanged();
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public ModelData getModelData() {
        return modelData;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        if (isConsoleMounted() && level instanceof ServerLevel server) {
            tag.putInt("NetworkSignals", resolvedSignals);
            tag.putByte("IsolatedDirections", (byte) CableNetworks.get(server).isolatedConsoleDirections(worldPosition));
        }
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int slot = 0; slot < switches.length; slot++) {
            if (switches[slot] != null) tag.put("Slot" + slot, switches[slot].save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (level == null || level.isClientSide) {
            resolvedSignals = tag.getInt("NetworkSignals") & 0xffff;
            isolatedDirections = tag.getByte("IsolatedDirections") & 15;
            goggleLines = null;
        }
        for (int slot = 0; slot < switches.length; slot++) {
            if (loaded && level instanceof ServerLevel server) unlink(slot, server);
            String key = "Slot" + slot;
            switches[slot] = tag.contains(key, Tag.TAG_COMPOUND)
                    ? SwitchInstance.load(tag.getCompound(key), registries, mount(), isConsoleMounted()) : null;
        }
        refreshGeometry();
        if (loaded && level instanceof ServerLevel server) restoreOutputs(server);
        else vanillaSignal = calculateVanillaSignal();
    }

    // Each slot is a distinct Create network actor even when frequency and position match.
    private final class Transmitter implements IRedstoneLinkable {
        private final int slot;
        private final Couple<Frequency> key;

        Transmitter(int slot, SwitchInstance.Configuration configuration) {
            this.slot = slot;
            key = Couple.create(Frequency.of(configuration.first()), Frequency.of(configuration.second()));
        }

        @Override public Couple<Frequency> getNetworkKey() { return key; }
        @Override public BlockPos getLocation() { return worldPosition; }
        @Override public boolean isAlive() { return !isRemoved() && transmitters[slot] == this; }
        @Override public boolean isListening() { return false; }
        @Override public void setReceivedStrength(int strength) {}
        @Override public int getTransmittedStrength() {
            SwitchInstance instance = switches[slot];
            return instance == null ? 0 : instance.signal;
        }
    }
}
