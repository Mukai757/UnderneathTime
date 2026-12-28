package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.Market;
import cn.mukai.underneathtime.Relics;
import cn.mukai.underneathtime.industry.Frames;
import cn.mukai.underneathtime.industry.Kind;
import cn.mukai.underneathtime.industry.Plans;
import cn.mukai.underneathtime.magic.Eclipses;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

import static cn.mukai.underneathtime.UnderneathTime.id;
import static cn.mukai.underneathtime.UnderneathTime.item;

/** Additional, non-workbench pages. All entries are constructed after Forge registration. */
final class Atlas {
    private Atlas() {}

    static ItemStack stack(String path) { return new ItemStack(item(path)); }
    static List<Kind> processors() {
        return Arrays.stream(Kind.values()).filter(k -> !Plans.of(k).isEmpty()).toList();
    }
    static List<Kind> producers() {
        return Arrays.stream(Kind.values()).filter(Kind::producer).toList();
    }

    /** Per-layer plans preserve the exact offsets checked by the corresponding controller. */
    record Point(int x, int y, int z, int palette) {}
    record Frame(String key, List<ItemStack> materials, List<Point> cells, int radius, int low, int high) {
        static Frame from(String key, List<Frames.Cell> pattern) {
            var items = new ArrayList<ItemStack>();
            var points = new ArrayList<Point>();
            var byItem = new LinkedHashMap<ItemLike, Integer>();
            items.add(stack(key));
            points.add(new Point(0, 0, 0, 0));
            int radius = 1, low = 0, high = 0;
            for (var cell : pattern) {
                var material = cell.block().get().asItem();
                int index = byItem.computeIfAbsent(material, block -> {
                    items.add(new ItemStack(block, 0));
                    return items.size() - 1;
                });
                // ItemStack treats count 0 as empty. Build an explicit counted copy.
                items.set(index, new ItemStack(material, items.get(index).getCount() + 1));
                points.add(new Point(cell.x(), cell.y(), cell.z(), index));
                radius = Math.max(radius, Math.max(Math.abs(cell.x()), Math.abs(cell.z())));
                low = Math.min(low, cell.y());
                high = Math.max(high, cell.y());
            }
            return new Frame(key, List.copyOf(items), List.copyOf(points), radius, low, high);
        }
    }

    static List<Frame> frames() {
        var list = new ArrayList<Frame>();
        list.add(Frame.from("time_altar", List.of(
                new Frames.Cell(0, 0, -2, cn.mukai.underneathtime.magic.Celestial.PEDESTAL),
                new Frames.Cell(2, 0, 0, cn.mukai.underneathtime.magic.Celestial.PEDESTAL),
                new Frames.Cell(0, 0, 2, cn.mukai.underneathtime.magic.Celestial.PEDESTAL),
                new Frames.Cell(-2, 0, 0, cn.mukai.underneathtime.magic.Celestial.PEDESTAL))));
        for (Kind kind : Kind.values()) {
            if (kind.large()) list.add(Frame.from(kind.id, Frames.pattern(kind)));
        }
        return List.copyOf(list);
    }

    enum Source { DIAMOND, PETALS, FALL, CHEST, RARE_CHEST, TRADE, LIQUID, BUCKET, ORE }
    record Find(Source source, String result, int count, int number, String sample) {
        ResourceLocation key() {
            return id("find/" + source.name().toLowerCase(Locale.ROOT) + "/" + result.replace(':', '/')
                    + "/" + sample.replace(':', '/'));
        }
    }
    static List<Find> finds() {
        var results = new ArrayList<Find>();
        results.add(new Find(Source.ORE, "time_sand", 1, 0, "timesand_ore"));
        results.add(new Find(Source.ORE, "time_diamond", 1, 0, "deep_time_ore"));
        results.add(new Find(Source.ORE, "void_crystal", 1, 0, "void_ore"));
        results.add(new Find(Source.DIAMOND, "time_diamond", 1, 8, "minecraft:diamond_ore"));
        results.add(new Find(Source.PETALS, "chronostice_petals", 1, 2, "chronostice"));
        results.add(new Find(Source.FALL, "time_fragment", 1, 180, "minecraft:clock"));
        results.add(new Find(Source.LIQUID, "minecraft:diamond_ore", 1, 1000, "minecraft:diamond_block"));
        results.add(new Find(Source.BUCKET, "chronoplasm_bucket", 1, 1000, "minecraft:bucket"));
        results.add(new Find(Source.CHEST, "time_fragment", 1, 40, "minecraft:chest"));
        results.add(new Find(Source.CHEST, "hourglass_2", 1, 15, "minecraft:chest"));
        var prizes = List.of("spectacles", "backtrack_compass", "fate_pocket_watch", "wristwatch", "time_diamond");
        int[] rates = {4,7,7,7,5};
        for (int i = 0; i < rates.length; i++)
            results.add(new Find(Source.RARE_CHEST, prizes.get(i), 1, rates[i], "minecraft:chest"));
        var trades = List.of("hourglass_1","time_crystal","wristwatch","grand_watch","fate_pocket_watch");
        int[] costs = {4,6,16,24,32};
        for (int i = 0; i < costs.length; i++)
            results.add(new Find(Source.TRADE, trades.get(i), 1, costs[i], Integer.toString(i + 1)));
        return List.copyOf(results);
    }

    record Trial(int stage, String seal, String drop, String first, int firstCount, int seconds) {}
    static List<Trial> trials() {
        return List.of(
                new Trial(0, Eclipses.SEALS[0], "time_diamond", "chrono_ingot", 2, 25200),
                new Trial(1, Eclipses.SEALS[1], "void_pearl", "star_core", 1, 48600),
                new Trial(2, Eclipses.SEALS[2], "star_core", "midnight", 1, 86400));
    }

    record Binding(int mode, ItemStack left, ItemStack right, ItemStack output, ItemStack returned) {}
    static List<Binding> bindings() {
        var pages = new ArrayList<Binding>();
        for (String name : List.of("hourglass_1","hourglass_2","hourglass_3","wristwatch","grand_watch")) {
            ItemStack raw = new ItemStack(Items.DIAMOND_PICKAXE);
            ItemStack capacity = stack(name);
            ItemStack linked = raw.copy();
            var tag = linked.getOrCreateTag();
            tag.putString("UTCrystal", Objects.requireNonNull(ForgeRegistries.ITEMS.getKey(capacity.getItem())).toString());
            tag.putInt("UTLimit", Relics.capacity(capacity));
            tag.putInt("UTCharge", 0);
            pages.add(new Binding(0, raw, capacity, linked, ItemStack.EMPTY));
            pages.add(new Binding(1, linked, ItemStack.EMPTY, raw, capacity));
        }
        for (ItemStack full : List.of(new ItemStack(Items.DIAMOND_PICKAXE), stack("gear_sword"))) {
            ItemStack worn = full.copy();
            worn.setDamageValue(Math.min(worn.getMaxDamage() - 1, 256));
            pages.add(new Binding(2, worn, stack("time_sand"), full, ItemStack.EMPTY));
        }
        return List.copyOf(pages);
    }

    static List<Market.Lot> trades() {
        return List.of(Market.LOTS);
    }
}
