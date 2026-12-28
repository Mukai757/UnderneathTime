package cn.mukai.underneathtime.heritage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Immutable, local, dimension-scoped construction plans. All material names are vanilla.
 * Compiled by heritage/tools/blueprint.py. Chunk workers never read old clients or saves.
 */
final class TownPlan {
    private static final String FILE = "/data/underneathtime/structures/heritage/cities.utc";
    private static final int MAGIC = 0x55544333; // UTC3

    record Column(int x, int z, int bottom, int clearTo, BlockState[] states) {
        int top() { return bottom + states.length - 1; }
        boolean protects(int y) {
            // Leave the caves and high airspace outside the footprint available to players.
            return y >= bottom - 1 && y <= Math.max(top() + 5, bottom + 10);
        }
    }

    /** Sign text is decorative. Only the private atlas entry at its own position grants an action. */
    record Notice(BlockPos pos, String[] action, String label, CompoundTag tag) {}

    static final class Parcel {
        final Column[] columns = new Column[256];
        final Map<BlockPos, Notice> signs = new HashMap<>();
        private static int cell(int x, int z) { return x & 15 | (z & 15) << 4; }
        Column get(BlockPos p) { return columns[cell(p.getX(), p.getZ())]; }
        void add(Column c) {
            int index = cell(c.x(), c.z());
            if (columns[index] != null) throw new IllegalStateException("Duplicate blueprint column");
            columns[index] = c;
        }
    }

    final BlockPos arrival;
    final Map<Long, Parcel> chunks;
    final Map<BlockPos, String> plates;

    private TownPlan(BlockPos arrival, Map<Long, Parcel> chunks, Map<BlockPos, String> plates) {
        this.arrival = arrival;
        this.chunks = Map.copyOf(chunks);
        this.plates = Map.copyOf(plates);
    }

    Parcel parcel(BlockPos pos) {
        return chunks.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
    }

    boolean protects(BlockPos pos) {
        Parcel piece = parcel(pos);
        if (piece == null) return false;
        Column column = piece.get(pos);
        return column != null && column.protects(pos.getY());
    }

    Notice sign(BlockPos pos) {
        Parcel piece = parcel(pos);
        return piece == null ? null : piece.signs.get(pos);
    }

    private static String text(DataInputStream in) throws IOException {
        byte[] bytes = new byte[in.readUnsignedShort()];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static BlockPos point(DataInputStream in) throws IOException {
        return new BlockPos(in.readShort(), in.readShort(), in.readShort());
    }

    private static <T extends Comparable<T>> BlockState property(BlockState state, Property<T> property, String value) {
        return state.setValue(property, property.getValue(value).orElseThrow(
                () -> new IllegalArgumentException("Unknown " + property.getName() + "=" + value + " on " + state)));
    }

    private static BlockState parse(String name) throws IOException {
        int bracket = name.indexOf('[');
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath("minecraft", bracket < 0 ? name : name.substring(0, bracket));
        Block b = BuiltInRegistries.BLOCK.getOptional(key).orElseThrow(() -> new IOException("Missing block " + key));
        BlockState state = b.defaultBlockState();
        if (bracket < 0) return state;
        for (String pair : name.substring(bracket + 1, name.length() - 1).split(",")) {
            String[] parts = pair.split("=", 2);
            var prop = b.getStateDefinition().getProperty(parts[0]);
            if (prop == null || parts.length != 2) throw new IOException("Bad blueprint state " + name);
            state = property(state, prop, parts[1]);
        }
        return state;
    }

    private static Notice readSign(DataInputStream in) throws IOException {
        BlockPos p = point(in);
        boolean glow = in.readBoolean();
        SignText face = new SignText().setColor(DyeColor.byName(text(in), DyeColor.BLACK)).setHasGlowingText(glow);
        String[] action = text(in).split("\\|", -1);
        String label = "";
        for (int i = 0; i < 4; i++) {
            String line = text(in);
            if (i == 1) label = line;
            face = face.setMessage(i, Component.literal(line));
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:sign");
        tag.putInt("x", p.getX());
        tag.putInt("y", p.getY());
        tag.putInt("z", p.getZ());
        tag.putBoolean("is_waxed", true);
        tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, face).result()
                .orElseThrow(() -> new IOException("Invalid historic sign at " + p)));
        return new Notice(p, action, label, tag);
    }

    private static TownPlan readTown(DataInputStream in, BlockState[] palette) throws IOException {
        BlockPos arrival = point(in);
        Map<Long, Parcel> chunks = new HashMap<>();
        int count = in.readInt();
        if (count <= 0 || count > 100000) throw new IOException("Bad town footprint " + count);
        for (int i = 0; i < count; i++) {
            int x = in.readShort(), z = in.readShort();
            int low = in.readShort(), high = in.readShort(), clearTo = in.readShort();
            if (low < -64 || high > 319 || low > high || clearTo < high || clearTo > 320)
                throw new IOException("Bad column heights at " + x + "," + z);
            BlockState[] values = new BlockState[high - low + 1];
            for (int y = low; y <= high;) {
                int end = in.readShort(), id = in.readUnsignedShort();
                if (end < y || end > high || id >= palette.length) throw new IOException("Bad material run");
                Arrays.fill(values, y - low, end - low + 1, palette[id]);
                y = end + 1;
            }
            Parcel parcel = chunks.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), key -> new Parcel());
            parcel.add(new Column(x, z, low, clearTo, values));
        }
        for (int i = in.readUnsignedShort(); i > 0; --i) {
            Notice sign = readSign(in);
            BlockPos p = sign.pos();
            Parcel parcel = chunks.get(ChunkPos.asLong(p.getX() >> 4, p.getZ() >> 4));
            if (parcel == null || parcel.get(p) == null || parcel.signs.put(p, sign) != null)
                throw new IOException("Unexpected sign at " + p);
        }
        Map<BlockPos, String> plates = new HashMap<>();
        for (int i = in.readUnsignedShort(); i > 0; --i) plates.put(point(in), text(in));
        return new TownPlan(arrival, chunks, plates);
    }

    private static TownPlan[] readAll() {
        InputStream raw = TownPlan.class.getResourceAsStream(FILE);
        if (raw == null) throw new IllegalStateException("Missing " + FILE);
        try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw)))) {
            if (in.readInt() != MAGIC) throw new IOException("Unexpected blueprint version");
            BlockState[] palette = new BlockState[in.readUnsignedShort()];
            for (int i = 0; i < palette.length; i++) palette[i] = parse(text(in));
            if (palette.length == 0 || !palette[0].is(Blocks.AIR)) throw new IOException("No blueprint air block");
            TownPlan[] towns = new TownPlan[4];
            for (int i = 1; i <= 3; i++) towns[i] = readTown(in, palette);
            if (in.read() != -1) throw new IOException("Trailing blueprint data");
            return towns;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the three city plans", e);
        }
    }

    /** Lazy initialization runs after the vanilla registry has been bound. */
    private static final class Atlas { private static final TownPlan[] DATA = readAll(); }
    static TownPlan get(int id) {
        if (id < 1 || id > 3) throw new IllegalArgumentException("Unknown city " + id);
        return Atlas.DATA[id];
    }
}
