package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import com.aislen.createindustrialdetails.registry.ModBlockEntities;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.logistics.FlapStuffs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import com.simibubi.create.content.kinetics.fan.AirCurrent;

import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StripCurtainBlockEntity extends BlockEntity
        implements com.simibubi.create.content.equipment.clipboard.ClipboardCloneable {
    private long nextContact = Long.MIN_VALUE;
    private long nextSound = Long.MIN_VALUE;
    private Motion motion;
    private volatile int strips = IndustrialStripCurtainBlock.ALL_STRIPS;
    // Four three-bit lengths. Zero inherits the current height.
    private volatile int lengths;
    private volatile int materials;
    private volatile boolean weighted;
    private volatile CurtainArrangement arrangement = CurtainArrangement.STANDARD;
    private volatile Sliding sliding;
    private volatile SlidingRailAssembly.Membership membership;
    private BundleOutlines bundleOutlines;
    private SensorPulse sensor;
    private volatile int warningEdges = -1;
    private volatile Wind wind;

    public StripCurtainBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STRIP_CURTAIN.get(), pos, state);
    }

    @Override
    public String getClipboardKey() { return CurtainClipboard.KEY; }

    @Override
    public boolean writeToClipboard(HolderLookup.Provider registries, CompoundTag tag, Direction side) {
        CurtainClipboard.Configuration.of(this).write(tag);
        return true;
    }

    @Override
    public boolean readFromClipboard(HolderLookup.Provider registries, CompoundTag tag,
                                     net.minecraft.world.entity.player.Player player, Direction side, boolean simulate) {
        var config = CurtainClipboard.Configuration.read(tag);
        return config != null && level != null && getBlockState().getBlock() instanceof IndustrialStripCurtainBlock curtain
                && curtain.pasteConfiguration(level, player, this, config, simulate);
    }

    void resetRailRuntime() {
        membership = null;
        sliding = null;
        sensor = null;
        setChanged();
    }

    @Override
    public boolean isValidBlockState(BlockState state) {
        return super.isValidBlockState(state) && IndustrialStripCurtainBlock.isUpper(state);
    }

    boolean queueContact() {
        long now = level.getGameTime();
        if (now < nextContact) return false;
        nextContact = now + 3; // Also merges contacts reported by both halves of the same curtain.
        return true;
    }

    void flap(int impulse, boolean item) {
        long now = level.getGameTime();
        if (!level.isClientSide) {
            int strength = impulse >>> 5;
            if (strength >= 3 && now >= nextSound) {
                nextSound = now + 9;
                AllSoundEvents.FUNNEL_FLAP.playOnServer(level, worldPosition, .12f + strength * .014f, 1.25f);
            }
            return;
        }
        int active = impulse & strips & IndustrialStripCurtainBlock.ALL_STRIPS;
        if (active == 0) return;
        if (motion == null) motion = new Motion();
        for (int strip = 0; strip < IndustrialStripCurtainBlock.STRIPS; strip++) {
            if ((active & 1 << strip) != 0) motion.push(strip, now, impulse, flapStyle(strip).profile(), item, weighted);
        }
    }

    public int strips() {
        return strips;
    }

    public boolean hasStrip(int strip) {
        return (strips & 1 << strip) != 0;
    }

    void setStrips(int mask) {
        if (mask == strips) return;
        strips = mask & IndustrialStripCurtainBlock.ALL_STRIPS;
        configurationChanged();
    }

    private void configurationChanged() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public CurtainArrangement arrangement() { return arrangement; }

    public boolean weighted() { return weighted; }

    public CurtainFlapStyle flapStyle(int strip) {
        var explicit = CurtainFlapStyle.byPackedId(materials >>> (strip * 4) & 15);
        return explicit == null ? getBlockState().getValue(IndustrialStripCurtainBlock.FLAP_STYLE) : explicit;
    }

    public boolean warningStrip(int strip) {
        return (materials >>> (strip * 4) & 15) != 0 || (warningEdges() & 1 << strip) != 0;
    }

    boolean selectMaterial(int strip, CurtainFlapStyle material) {
        int shift = 4 * strip;
        int value = flapStyle(strip) == material ? 0 : material.ordinal() + 1;
        int updated = (materials & ~(15 << shift)) | value << shift;
        if (updated == materials) return false;
        materials = updated;
        configurationChanged();
        return true;
    }

    public int stripLength(int strip) {
        int height = IndustrialStripCurtainBlock.height(getBlockState());
        int length = customLength(lengths, strip);
        return length == 0 ? height : Math.min(height, length);
    }

    int cycleStripLength(int strip) {
        if (strip < 0 || strip >= IndustrialStripCurtainBlock.STRIPS) return -1;
        int height = IndustrialStripCurtainBlock.height(getBlockState());
        int next = customLength(lengths, strip) + 1;
        if (next >= height) next = 0;
        int packed = packLength(lengths, strip, next);
        if (packed != lengths) {
            lengths = packed;
            configurationChanged();
        }
        return stripLength(strip);
    }

    private static int customLength(int packed, int strip) { return packed >>> (3 * strip) & 7; }

    private static int packLength(int packed, int strip, int length) {
        int shift = 3 * strip;
        return (packed & ~(7 << shift)) | length << shift;
    }

    private static int clampLengths(int packed, int height) {
        for (int strip = 0; strip < IndustrialStripCurtainBlock.STRIPS; strip++)
            packed = packLength(packed, strip, Math.min(height, customLength(packed, strip)));
        return packed;
    }

    record Settings(int strips, int lengths, CurtainArrangement arrangement, SlideState slide, int materials, boolean weighted) {
        static Settings standard(CurtainArrangement arrangement) {
            return new Settings(IndustrialStripCurtainBlock.ALL_STRIPS, 0, arrangement, null, 0, false);
        }
    }

    Settings settings() { return new Settings(strips, lengths, arrangement, sliding == null ? null : sliding.state, materials, weighted); }

    void applySettings(Settings settings, int mask) {
        int packed = clampLengths(settings.lengths(), IndustrialStripCurtainBlock.height(getBlockState()));
        var slide = settings.slide();
        boolean slideChanged = slide != null && (sliding == null || !sliding.state.equals(slide));
        boolean arrangementChanged = arrangement != settings.arrangement();
        if (strips == mask && lengths == packed && !arrangementChanged && !slideChanged
                && materials == settings.materials() && weighted == settings.weighted()) return;
        strips = mask;
        lengths = packed;
        arrangement = settings.arrangement();
        materials = settings.materials();
        weighted = settings.weighted();
        if (slideChanged || arrangementChanged && sliding != null)
            sliding = new Sliding(slide == null ? slideState() : slide);
        configurationChanged();
    }

    int stripsAt(BlockPos pos) {
        int mask = strips;
        int depth = worldPosition.getY() - pos.getY();
        if (depth < 0 || depth >= IndustrialStripCurtainBlock.height(getBlockState())) return 0;
        if (depth > 0 && lengths != 0) {
            for (int strip = 0; strip < IndustrialStripCurtainBlock.STRIPS; strip++)
                if (depth >= stripLength(strip)) mask &= ~(1 << strip);
        }
        return mask;
    }

    VoxelShape bundleOutline(BlockGetter world, BlockPos pos) {
        int depth = worldPosition.getY() - pos.getY();
        var cache = bundleOutlines(world);
        long key = 0;
        for (int column = 0; column < assemblyWidth(); column++) {
            var source = cache.members[column];
            if (source != null) key |= (long) (source.stripsAt(pos) | (source.arrangement.ordinal() << 4)) << (6 * column);
        }
        long time = slidingNow() ? level.getGameTime() : Long.MIN_VALUE;
        if (cache.shapes[depth] == null || cache.keys[depth] != key || cache.shapeTicks[depth] != time) {
            cache.shapes[depth] = IndustrialStripCurtainBlock.bundleOutline(this, cache.members, depth);
            cache.keys[depth] = key;
            cache.shapeTicks[depth] = time;
        }
        return cache.shapes[depth];
    }

    AABB collectedFlapBounds(BlockGetter world) {
        if (slideProgress() != 15 || slidingNow() || !atCollectionEnd()) return null;
        var cache = bundleOutlines(world);
        boolean changed = false;
        for (int column = 0; column < cache.members.length; column++) {
            var source = cache.members[column];
            int key = source == null || source.strips == 0 ? 0 : source.strips | (source.lengths << 4)
                    | (source.arrangement.ordinal() << 16) | (IndustrialStripCurtainBlock.height(source.getBlockState()) << 18);
            changed |= cache.flapKeys[column] != key;
            cache.flapKeys[column] = key;
        }
        if (changed) cache.flapBounds = computeFlapBounds(cache.members);
        return cache.flapBounds;
    }

    private AABB computeFlapBounds(StripCurtainBlockEntity[] members) {
        var state = getBlockState();
        double plane = IndustrialStripCurtainBlock.plane(state);
        double minAcross = 1, maxAcross = 0, minDepth = 1, maxDepth = 0;
        int length = 0;
        for (int column = 0; column < members.length; column++) {
            var source = members[column];
            if (source == null) continue;
            int shift = column - assemblyIndex();
            for (int strip = 0; strip < IndustrialStripCurtainBlock.STRIPS; strip++) {
                if (!source.hasStrip(strip)) continue;
                var span = source.logicalSpan(strip);
                if (span.max() + shift <= 0 || span.min() + shift >= 1) continue;
                double depth = CurtainStripGeometry.stripPlane(plane, span);
                minAcross = Math.min(minAcross, span.min() + shift);
                maxAcross = Math.max(maxAcross, span.max() + shift);
                minDepth = Math.min(minDepth, depth - span.halfThickness());
                maxDepth = Math.max(maxDepth, depth + span.halfThickness());
                length = Math.max(length, source.stripLength(strip));
            }
        }
        if (length == 0) return null;
        var bounds = IndustrialStripCurtainBlock.axis(state) == Direction.Axis.Z
                ? new AABB(minAcross, 1 - length, minDepth, maxAcross, 15 / 16.0, maxDepth)
                : new AABB(minDepth, 1 - length, 1 - maxAcross, maxDepth, 15 / 16.0, 1 - minAcross);
        return bounds.move(worldPosition);
    }

    private BundleOutlines bundleOutlines(BlockGetter world) {
        var slide = sliding;
        if (bundleOutlines == null || bundleOutlines.slide != slide || bundleOutlines.state != getBlockState())
            bundleOutlines = new BundleOutlines(slide, getBlockState(), assemblyWidth());
        var cache = bundleOutlines;
        for (int column = 0; column < cache.members.length; column++) {
            var source = cache.members[column];
            if (source == null || source.isRemoved())
                cache.members[column] = column == assemblyIndex() ? this : SlidingRailAssembly.member(world, this, column);
        }
        return cache;
    }

    private static final class BundleOutlines {
        private final Sliding slide;
        private final BlockState state;
        private final StripCurtainBlockEntity[] members;
        private final long[] keys = new long[IndustrialStripCurtainBlock.MAX_HEIGHT];
        private final long[] shapeTicks = new long[IndustrialStripCurtainBlock.MAX_HEIGHT];
        private final VoxelShape[] shapes = new VoxelShape[IndustrialStripCurtainBlock.MAX_HEIGHT];
        private final int[] flapKeys;
        private AABB flapBounds;

        BundleOutlines(Sliding slide, BlockState state, int width) {
            this.slide = slide;
            this.state = state;
            members = new StripCurtainBlockEntity[width];
            flapKeys = new int[width];
        }
    }

    public boolean isOpen() { return slideState().open(); }

    int slideProgress() { return slideState().progress(); }

    public boolean collectRight() { return sliding != null && sliding.state.right(); }

    public CurtainStripGeometry.Span logicalSpan(int strip) {
        var slide = sliding;
        return slide == null ? CurtainStripGeometry.closed(arrangement, strip) : slide.target[strip];
    }

    public CurtainStripGeometry.Span visualSpan(int strip, float partialTick) {
        var motion = sliding;
        return motion == null || level == null ? CurtainStripGeometry.closed(arrangement, strip)
                : motion.span(strip, level.getGameTime(), partialTick);
    }

    boolean hasMembership() { return membership != null; }

    SlidingRailAssembly.Membership membership() {
        return membership == null ? SlidingRailAssembly.Membership.SINGLE : membership;
    }

    void resetMembership() {
        membership = null;
        var previous = slideState();
        sliding = new Sliding(new SlideState(0, previous.direction(), previous.analogue(), 0));
        setChanged();
    }

    public int assemblyWidth() { return membership().width(); }

    public int assemblyIndex() { return membership().index(); }

    private boolean atCollectionEnd() {
        var direction = slideState().direction();
        return (direction != CurtainCollection.RIGHT && assemblyIndex() == 0)
                || (direction != CurtainCollection.LEFT && assemblyIndex() == assemblyWidth() - 1);
    }

    boolean slidingNow() {
        return sliding != null && level != null && sliding.moving(level.getGameTime());
    }

    SlideState slideState() {
        return sliding == null ? SlideState.DEFAULT : sliding.state;
    }

    public boolean sensorActive() { return sensor != null && sensor.expires != 0; }

    void observePassage(net.minecraft.world.entity.LivingEntity entity, boolean crossing, boolean clear) {
        if (sensor == null) {
            if (!crossing) return;
            sensor = new SensorPulse();
        }
        long now = level.getGameTime();
        if (!sensor.observe(entity.getId(), entity.tickCount, now, crossing, clear)) return;
        boolean wasActive = sensorActive();
        sensor.expires = now + SensorPulse.DURATION;
        if (!wasActive) {
            schedulePulse();
            sensorOutputChanged();
        } else setChanged();
    }

    void updateSensor() {
        if (!sensorActive()) return;
        if (sensor.expires > level.getGameTime()) {
            schedulePulse();
            return;
        }
        sensor.expires = 0;
        sensorOutputChanged();
    }

    private void schedulePulse() {
        int delay = (int) Mth.clamp(sensor.expires - level.getGameTime(), 1, SensorPulse.DURATION);
        level.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
    }

    private void sensorOutputChanged() {
        configurationChanged();
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    }

    private static final class SensorPulse {
        private static final int DURATION = 8;
        private final int[] entities = new int[16];
        private final int[] crossingTicks = new int[16];
        private final long[] lastSeen = new long[16];
        private final boolean[] armed = new boolean[16];
        private int next;
        private int count;
        private long expires;

        boolean observe(int entity, int tick, long now, boolean crossing, boolean clear) {
            for (int i = 0; i < count; i++) {
                if (entities[i] != entity) continue;
                armed[i] |= clear || now - lastSeen[i] > 2;
                lastSeen[i] = now;
                if (!crossing || !armed[i] || crossingTicks[i] == tick) return false;
                crossingTicks[i] = tick;
                armed[i] = false;
                return true;
            }
            if (!crossing) return false;
            entities[next] = entity;
            crossingTicks[next] = tick;
            lastSeen[next] = now;
            armed[next] = false;
            next = (next + 1) % entities.length;
            count = Math.min(count + 1, entities.length);
            return true;
        }
    }

    void updateAssembly(SlidingRailAssembly.Membership next, SlideState state, boolean animate) {
        boolean layoutChanged = !next.equals(membership);
        if (!layoutChanged && state.equals(slideState())) return;
        var previous = slideState();
        boolean movement = animate && !layoutChanged && !previous.sameTarget(state);
        long now = level.getGameTime();
        var from = movement ? sampleSpans(now) : null;
        float progress = sliding == null ? previous.progress() : sliding.progress(now, 0);
        int baseDuration = SlidingRailAssembly.SINGLE_DURATION + (next.width() - 1) * SlidingRailAssembly.TICKS_PER_EXTRA_COLUMN;
        int duration = Math.max(1, Mth.ceil(baseDuration * (state.direction() == previous.direction()
                ? Math.abs(state.progress() - progress) / 15 : 1)));
        membership = next;
        if (movement || layoutChanged || sliding == null || !sliding.moving(now)) {
            sliding = new Sliding(state, from, now, duration, progress);
        } else {
            sliding = new Sliding(state, sliding.from, sliding.start, sliding.duration, sliding.fromProgress);
        }
        configurationChanged();
    }

    private CurtainStripGeometry.Span[] sampleSpans(long tick) {
        var spans = new CurtainStripGeometry.Span[IndustrialStripCurtainBlock.STRIPS];
        for (int i = 0; i < spans.length; i++)
            spans[i] = sliding == null ? CurtainStripGeometry.closed(arrangement, i) : sliding.span(i, tick, 0);
        return spans;
    }

    record SlideState(int progress, CurtainCollection direction, boolean analogue, int input) {
        static final SlideState DEFAULT = new SlideState(0, CurtainCollection.LEFT, false, 0);
        SlideState(boolean open, boolean right, boolean powered) {
            this(open ? 15 : 0, right ? CurtainCollection.RIGHT : CurtainCollection.LEFT, false, powered ? 15 : 0);
        }

        boolean open() { return progress != 0; }
        boolean right() { return direction == CurtainCollection.RIGHT; }
        boolean powered() { return input != 0; }

        boolean sameTarget(SlideState other) {
            return progress == other.progress && (progress == 0 || direction == other.direction);
        }

        SlideState receiving(int strength) {
            return new SlideState(strength == 0 ? 0 : analogue ? strength : 15, direction, analogue, strength);
        }
    }

    private final class Sliding {
        private final SlideState state;
        private final CurtainStripGeometry.Span[] from;
        private final CurtainStripGeometry.Span[] target = new CurtainStripGeometry.Span[IndustrialStripCurtainBlock.STRIPS];
        private final long start;
        private final int duration;
        private final float fromProgress;

        Sliding(SlideState state) { this(state, null, 0, 1, state.progress()); }

        Sliding(SlideState state, CurtainStripGeometry.Span[] from, long start, int duration, float fromProgress) {
            this.state = state;
            this.from = from;
            this.start = start;
            this.duration = duration;
            this.fromProgress = fromProgress;
            for (int i = 0; i < target.length; i++) {
                var closed = CurtainStripGeometry.closed(arrangement, i);
                target[i] = state.open() ? closed.lerp(CurtainStripGeometry.collected(arrangement, state.direction(), assemblyIndex(),
                        assemblyWidth(), i, IndustrialStripCurtainBlock.plane(getBlockState())), state.progress() / 15f) : closed;
            }
        }

        float progress(long now, float partialTick) {
            return moving(now) ? Mth.lerp(eased(now, partialTick), fromProgress, state.progress()) : state.progress();
        }

        private float eased(long now, float partialTick) {
            float t = Mth.clamp((now - start + partialTick) / duration, 0, 1);
            return t * t * (3 - 2 * t);
        }

        boolean moving(long now) { return from != null && now - start < duration; }

        CurtainStripGeometry.Span span(int strip, long now, float partialTick) {
            if (!moving(now)) return target[strip];
            return from[strip].lerp(target[strip], eased(now, partialTick));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (strips != IndustrialStripCurtainBlock.ALL_STRIPS) tag.putByte("Strips", (byte) strips);
        if (lengths != 0) tag.putShort("StripLengths", (short) lengths);
        if (materials != 0) tag.putShort("StripMaterials", (short) materials);
        if (weighted) tag.putBoolean("Weighted", true);
        if (arrangement != CurtainArrangement.STANDARD) tag.putString("Arrangement", arrangement.id());
        if (sliding != null) {
            var state = sliding.state;
            tag.putByte("SlideProgress", (byte) state.progress());
            tag.putString("Collection", state.direction().id());
            tag.putBoolean("Analogue", state.analogue());
            tag.putByte("SlideInput", (byte) state.input());
        }
        if (membership != null) {
            tag.putByte("RailIndex", (byte) membership.index());
            tag.putByte("RailWidth", (byte) membership.width());
            tag.putLong("RailAssembly", membership.id());
        }
        if (sensorActive()) tag.putLong("PulseUntil", sensor.expires);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        strips = tag.contains("Strips") ? tag.getByte("Strips") & IndustrialStripCurtainBlock.ALL_STRIPS
                : IndustrialStripCurtainBlock.ALL_STRIPS;
        lengths = clampLengths(tag.getShort("StripLengths"), IndustrialStripCurtainBlock.height(getBlockState()));
        materials = Short.toUnsignedInt(tag.getShort("StripMaterials"));
        weighted = tag.getBoolean("Weighted");
        arrangement = CurtainArrangement.fromId(tag.getString("Arrangement"));
        if (getBlockState().getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SLIDING) {
            membership = readMembership(tag);
            var state = readSlide(tag);
            var packed = tag.getIntArray("SlideSpans");
            if (packed.length == IndustrialStripCurtainBlock.STRIPS * 4) {
                var from = new CurtainStripGeometry.Span[IndustrialStripCurtainBlock.STRIPS];
                for (int i = 0; i < from.length; i++) from[i] = new CurtainStripGeometry.Span(
                        Float.intBitsToFloat(packed[i * 4]), Float.intBitsToFloat(packed[i * 4 + 1]),
                        Float.intBitsToFloat(packed[i * 4 + 2]), Float.intBitsToFloat(packed[i * 4 + 3]));
                sliding = new Sliding(state, from, tag.getLong("SlideStarted"),
                        Mth.clamp(tag.getInt("SlideDuration"), 1, 40), Mth.clamp(tag.getFloat("SlideFrom"), 0, 15));
            } else sliding = new Sliding(state);
        } else {
            membership = null;
            sliding = null;
        }
        if (getBlockState().getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SENSOR) {
            long expires = tag.getLong("PulseUntil");
            if (expires != 0 && sensor == null) sensor = new SensorPulse();
            if (sensor != null) sensor.expires = expires;
        } else sensor = null;
        if (motion != null) motion.retain(strips);
        warningEdges = -1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = saveWithoutMetadata(registries);
        // The default mask is omitted from disk saves, but must be explicit in a live update.
        tag.putByte("Strips", (byte) strips);
        if (getBlockState().getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SENSOR)
            tag.putLong("PulseUntil", sensorActive() ? sensor.expires : 0);
        if (sliding != null && level != null && sliding.moving(level.getGameTime())) {
            tag.putLong("SlideStarted", sliding.start);
            tag.putInt("SlideDuration", sliding.duration);
            tag.putFloat("SlideFrom", sliding.fromProgress);
            var packed = new int[IndustrialStripCurtainBlock.STRIPS * 4];
            for (int i = 0; i < sliding.from.length; i++) {
                var span = sliding.from[i];
                packed[i * 4] = Float.floatToIntBits((float) span.min());
                packed[i * 4 + 1] = Float.floatToIntBits((float) span.max());
                packed[i * 4 + 2] = Float.floatToIntBits((float) span.depth());
                packed[i * 4 + 3] = Float.floatToIntBits((float) span.halfThickness());
            }
            tag.putIntArray("SlideSpans", packed);
        }
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private static SlideState readSlide(CompoundTag tag) {
        var legacy = new SlideState(tag.getBoolean("Open"), tag.getBoolean("CollectRight"), tag.getBoolean("Powered"));
        var direction = CurtainCollection.parse(tag.getString("Collection"));
        return new SlideState(tag.contains("SlideProgress") ? Mth.clamp(tag.getByte("SlideProgress"), 0, 15) : legacy.progress(),
                direction == null ? legacy.direction() : direction, tag.getBoolean("Analogue"),
                tag.contains("SlideInput") ? Mth.clamp(tag.getByte("SlideInput"), 0, 15) : legacy.input());
    }

    private static SlidingRailAssembly.Membership readMembership(CompoundTag tag) {
        int width = tag.getByte("RailWidth");
        int index = tag.getByte("RailIndex");
        return width > 0 && width <= SlidingRailAssembly.MAX_WIDTH && index >= 0 && index < width
                ? new SlidingRailAssembly.Membership(index, width, tag.getLong("RailAssembly")) : null;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level == null || level.isClientSide) return;
        if (getBlockState().getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SLIDING)
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        if (sensorActive()) schedulePulse();
    }

    public void invalidateWarningEdges() {
        warningEdges = -1;
    }

    @Override
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        invalidateWarningEdges();
    }

    public int warningEdges() {
        var state = getBlockState();
        if (state.getValue(IndustrialStripCurtainBlock.FLAP_STYLE) != CurtainFlapStyle.WARNING || level == null) return 0;
        int cached = warningEdges;
        if (cached >= 0) return cached;
        var first = IndustrialStripCurtainBlock.axis(state) == Direction.Axis.Z ? Direction.WEST : Direction.SOUTH;
        cached = (warningExposed(state, first) ? 1 : 0)
                | (warningExposed(state, first.getOpposite()) ? 1 << (IndustrialStripCurtainBlock.STRIPS - 1) : 0);
        warningEdges = cached;
        return cached;
    }

    private boolean warningExposed(BlockState own, Direction direction) {
        var peer = worldPosition.relative(direction);
        var chunk = level.getChunkSource().getChunkNow(peer.getX() >> 4, peer.getZ() >> 4);
        if (chunk == null) return true;
        var other = chunk.getBlockState(peer);
        return !IndustrialStripCurtainBlock.aligns(own, other)
                || other.getValue(IndustrialStripCurtainBlock.FLAP_STYLE) != CurtainFlapStyle.WARNING
                || IndustrialStripCurtainBlock.height(own) != IndustrialStripCurtainBlock.height(other);
    }

    public void airflowChanged(AirCurrent source, float strength, int minimumLength, int column) {
        if (wind == null) {
            if (strength == 0) return;
            wind = new Wind();
        }
        wind.update(source, strength, minimumLength, column);
    }

    public float stripAngle(int strip, float partialTick) {
        if (!hasStrip(strip) || level == null) return 0;
        long time = level.getGameTime();
        var profile = flapStyle(strip).profile();
        float contact = motion == null ? 0 : motion.angle(strip, time, partialTick, profile, weighted);
        var current = wind;
        int length = stripLength(strip);
        int column = assemblyWidth() > 1 ? assemblyIndex() + Mth.floor(visualSpan(strip, partialTick).center()) : 0;
        float breeze = current == null ? 0 : current.at(time, partialTick, length, column);
        float flutter = breeze == 0 ? 0 : breeze * profile.airflow * (weighted ? .73f : 1) * (9 + 2.5f * profile.rebound
                * Mth.sin((float) (((time % 100_000 + partialTick) * .45 * profile.rate * (weighted ? .86 : 1)) % (2 * Math.PI)) + strip * 1.6f));
        float heightScale = Math.min(1, 2.75f / length);
        return Mth.clamp(contact + flutter, -profile.limit, profile.limit) * heightScale;
    }

    private static final class Wind {
        private record Influence(float strength, int minimumLength, int column) {}

        private final WeakHashMap<AirCurrent, Influence> sources = new WeakHashMap<>();
        private static final int HEIGHT = IndustrialStripCurtainBlock.MAX_HEIGHT;
        private final float[] previous = new float[HEIGHT * SlidingRailAssembly.MAX_WIDTH];
        private final float[] strength = previous.clone();
        private final float[] target = previous.clone();
        private long sampled = Long.MIN_VALUE;
        private volatile boolean idle = true;

        synchronized void update(AirCurrent source, float value, int minimumLength, int column) {
            if (value == 0) sources.remove(source);
            else {
                sources.put(source, new Influence(value, Mth.clamp(minimumLength, 1, HEIGHT), column));
                idle = false;
            }
        }

        float at(long time, float partialTick, int length, int column) {
            return idle ? 0 : sample(time, partialTick, column * HEIGHT + length - 1);
        }

        private synchronized float sample(long time, float partialTick, int lengthIndex) {
            if (sampled != time) {
                sources.keySet().removeIf(current -> current.source.isSourceRemoved()
                        || current.source instanceof BlockEntity entity && entity.isRemoved());
                java.util.Arrays.fill(target, 0);
                for (var influence : sources.values())
                    target[influence.column * HEIGHT + influence.minimumLength - 1] += influence.strength;
                long elapsed = sampled == Long.MIN_VALUE ? 1 : Math.max(1, time - sampled);
                sampled = time;
                float retain = (float) Math.pow(.8, elapsed);
                float total = 0;
                boolean settled = true;
                for (int i = 0; i < strength.length; i++) {
                    if (i % HEIGHT == 0) total = 0;
                    total += target[i];
                    float bounded = Mth.clamp(total, -1, 1);
                    previous[i] = strength[i];
                    strength[i] = bounded + (strength[i] - bounded) * retain;
                    if (Math.abs(strength[i]) < .001f) strength[i] = 0;
                    settled &= strength[i] == 0 && previous[i] == 0;
                }
                if (settled && sources.isEmpty()) idle = true;
            }
            return Mth.lerp(partialTick, previous[lengthIndex], strength[lengthIndex]);
        }
    }

    private static final class Motion {
        private final long[] started = new long[IndustrialStripCurtainBlock.STRIPS];
        private final float[] strength = new float[IndustrialStripCurtainBlock.STRIPS];
        private final float[] previous = new float[IndustrialStripCurtainBlock.STRIPS];

        void retain(int mask) {
            for (int i = 0; i < strength.length; i++) if ((mask & 1 << i) == 0) strength[i] = 0;
        }

        void push(int strip, long now, int impulse, CurtainFlapStyle.Profile profile, boolean item, boolean weighted) {
            float push = (impulse >>> 5) / 7f * ((impulse & 16) == 0 ? 1 : -1) * (item ? profile.item : profile.entity);
            previous[strip] = angle(strip, now, 0, profile, weighted);
            started[strip] = now;
            strength[strip] = push;
        }

        float angle(int strip, long now, float partialTick, CurtainFlapStyle.Profile profile, boolean weighted) {
            if (strength[strip] == 0) return 0;
            float age = (now - started[strip] + partialTick) * profile.rate * (weighted ? .87f : 1);
            if (age < 0 || age >= profile.decay.length - 1) return 0;
            int tick = (int) age;
            float value = Mth.lerp(age - tick, profile.decay[tick], profile.decay[tick + 1]);
            float recovery = Math.max(0, 1 - age / 3);
            float swing = FlapStuffs.flapAngle(value, strip);
            float rebound = swing < 0 ? swing * profile.rebound * (weighted ? .65f : 1) : swing;
            return previous[strip] * recovery + (weighted ? .72f : .81f) * strength[strip] * rebound;
        }
    }
}
