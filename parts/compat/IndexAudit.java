package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.UnderneathTime;
import cn.mukai.underneathtime.gear.Gear;
import cn.mukai.underneathtime.industry.Frames;
import cn.mukai.underneathtime.industry.Kind;
import cn.mukai.underneathtime.industry.Plans;
import cn.mukai.underneathtime.magic.Rites;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.*;

/**
 * Copy into an isolated project's gametest source root to test against a real Forge
 * server registry, recipe manager and datapack. This class is not part of the release.
 */
@GameTestHolder(UnderneathTime.ID)
@PrefixGameTestTemplate(false)
public final class IndexAudit {
    @GameTest(template = "empty")
    public static void jei_machine_and_rite_index(GameTestHelper h) {
        int plans = 0;
        for (Kind kind : Atlas.processors()) {
            h.assertFalse(Atlas.stack(kind.id).isEmpty(), "No registered machine " + kind.id);
            for (var plan : Plans.of(kind)) {
                h.assertTrue(!plan.first().isEmpty() && !plan.result().isEmpty(), "Empty plan input or output " + plan);
                h.assertTrue((plan.bc() == 0) == plan.second().isEmpty(), "Missing second stack " + plan);
                h.assertTrue(plan.result().getCount() <= plan.result().getMaxStackSize(), "Overflowing product " + plan);
                h.assertTrue(plan.ticks() > 0 && plan.mode() >= 0 && plan.mode() < kind.modeCount(), "Unavailable mode " + plan);
                h.assertTrue(plan.mb() >= 0 && plan.mb() <= kind.timeMax(), "Unavailable tank volume " + plan);
                h.assertTrue(plan.fe() >= 0 && plan.fe() <= kind.energyMax(), "Unavailable FE capacity " + plan);
                h.assertTrue(Plans.find(kind,plan.first(),plan.second(),plan.mode()) == plan, "JEI page is shadowed by another recipe " + plan);
                plans++;
            }
        }
        h.assertTrue(plans == Plans.all().size(), "Machine recipe omitted from the index");
        var names = new HashSet<String>();
        for (var rite : Rites.ALL) {
            var input = Arrays.stream(rite.ring()).map(Atlas::stack).toList();
            var held = Atlas.stack(rite.focus());
            h.assertTrue(input.size()==4 && input.stream().noneMatch(ItemStack::isEmpty), "Bad offerings");
            h.assertTrue(!held.isEmpty() && rite.cost() > 0 && rite.aspect() >= 0 && rite.aspect() < 3, "Missing focus or sign");
            h.assertTrue(names.add(rite.aspect() + "/" + rite.product()), "Duplicate JEI rite key " + rite.product());
            h.assertTrue(Atlas.stack(rite.product()).getMaxStackSize() >= rite.count(), "Invalid rite output");
            h.assertTrue(Rites.ALL.stream().filter(r -> r.matches(held,input)).count() == 1, "Ambiguous altar " + rite.name());
            var reversed = new ArrayList<>(input);
            Collections.reverse(reversed);
            h.assertTrue(rite.matches(held,reversed), "Offerings depended on order");
        }
        UnderneathTime.LOG.info("JEI audit: {} processing recipes, {} rites, {} processors", plans, names.size(), Atlas.processors().size());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void jei_structure_map_and_sources(GameTestHelper h) {
        for (var frame : Atlas.frames()) {
            h.assertTrue(frame.materials().size() <= 7, "Need extra plan colours " + frame.key());
            int total = frame.materials().stream().mapToInt(ItemStack::getCount).sum();
            h.assertTrue(total == frame.cells().size(), "Material count mismatch " + frame.key());
            h.assertTrue(frame.materials().stream().noneMatch(ItemStack::isEmpty), "Unknown structure material");
            var coords = new HashSet<String>();
            for (var point : frame.cells()) {
                h.assertTrue(coords.add(point.x()+"/"+point.y()+"/"+point.z()), "Overlapping blocks in " + frame.key());
                h.assertTrue(point.palette() < frame.materials().size(), "Palette outside materials array");
            }
            if (frame.key().equals("time_altar")) h.assertTrue(total == 5, "Altar needs four plinths");
            else {
                Kind kind = Kind.valueOf(frame.key().toUpperCase(Locale.ROOT));
                for (var actual : Frames.pattern(kind)) {
                    var point = frame.cells().stream().filter(p -> actual.x()==p.x() && actual.y()==p.y() && actual.z()==p.z()).findFirst();
                    h.assertTrue(point.isPresent() && frame.materials().get(point.get().palette()).is(actual.block().get().asItem()), "Blueprint diverged from controller");
                }
            }
        }
        var keys = new HashSet<String>();
        for (var page : Atlas.finds()) {
            h.assertTrue(keys.add(page.key().toString()), "Duplicate field key");
            h.assertFalse(Atlas.stack(page.result()).isEmpty(), "Invalid field drop");
            if (page.source() != Atlas.Source.TRADE) h.assertFalse(Atlas.stack(page.sample()).isEmpty(),"Invalid example");
        }
        for (var trial : Atlas.trials()) {
            h.assertFalse(Atlas.stack(trial.seal()).isEmpty() || Atlas.stack(trial.drop()).isEmpty()
                    || Atlas.stack(trial.first()).isEmpty(), "Invalid guardian reward");
        }
        for (var entry : Atlas.bindings()) {
            h.assertFalse(entry.left().isEmpty() || entry.output().isEmpty(), "Invalid binding example");
            h.assertTrue(entry.mode() != 1 || (entry.right().isEmpty() && !entry.returned().isEmpty()), "Unbinding does not return vessel");
            h.assertTrue(entry.mode() != 2 || (entry.left().isDamaged() && !entry.output().isDamaged()), "Repair example incorrect");
        }
        h.assertTrue(Atlas.trades().stream().allMatch(l -> l.count() > 0 && l.worth() > 0 && l.accepts(new ItemStack(l.icon(),l.count()))), "Unaccepted buyback lot");
        for (var machine : Atlas.producers()) h.assertFalse(Atlas.stack(machine.id).isEmpty(), "Missing producer registration");
        for (var gear : Gear.ITEMS.getEntries()) {
            var key = UnderneathTime.id("gear/" + gear.getId().getPath());
            var recipe = h.getLevel().getRecipeManager().byKey(key);
            h.assertTrue(recipe.isPresent(), "Missing recipe " + key);
            h.assertTrue(recipe.get().getResultItem(h.getLevel().registryAccess()).is(gear.get()), "Wrong item for " + key);
        }
        UnderneathTime.LOG.info("JEI audit: {} frames, {} sources, {} trials, {} binders, {} trades, {} producers, {} gear recipes",
                Atlas.frames().size(), Atlas.finds().size(), Atlas.trials().size(), Atlas.bindings().size(),
                Atlas.trades().size(), Atlas.producers().size(), Gear.ITEMS.getEntries().size());
        h.succeed();
    }
}
