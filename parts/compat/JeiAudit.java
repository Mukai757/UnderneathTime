package cn.mukai.underneathtime.preview;

import cn.mukai.underneathtime.UnderneathTime;
import cn.mukai.underneathtime.industry.Kind;
import cn.mukai.underneathtime.industry.Plans;
import cn.mukai.underneathtime.magic.Rites;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Optional developer-only preview. Do not package this file in the release. */
@JeiPlugin
public final class JeiAudit implements IModPlugin {
    private static volatile IJeiRuntime runtime;

    @Override public ResourceLocation getPluginUid() { return UnderneathTime.id("preview_audit"); }

    @Override public void onRuntimeAvailable(IJeiRuntime rt) {
        runtime = rt;
        Minecraft.getInstance().execute(() -> {
            try {
                var expected = new LinkedHashMap<String,Integer>();
                for (Kind machine : Kind.values()) if (!Plans.of(machine).isEmpty()) expected.put(machine.id,Plans.of(machine).size());
                expected.put("stellar_ritual", Rites.ALL.size());
                expected.put("structures",5);
                expected.put("discoveries",20);
                expected.put("bind_tool",12);
                expected.put("rift_trials",3);
                expected.put("production",14);
                expected.put("market_orders",16);
                int pages=0;
                for (var pair : expected.entrySet()) {
                    var recipe = lookup(rt,pair.getKey());
                    int count = verify(rt,recipe);
                    if (count != pair.getValue()) throw new IllegalStateException(pair.getKey()+" has "+count+" pages, expected "+pair.getValue());
                    pages+=count;
                }
                focus(rt,"stellar_ritual","moon_lens",RecipeIngredientRole.OUTPUT);
                focus(rt,"stellar_ritual","time_sand",RecipeIngredientRole.INPUT);
                focus(rt,"structures","clock_tower",RecipeIngredientRole.OUTPUT);
                focus(rt,"alloy_press","brass_plate",RecipeIngredientRole.OUTPUT);
                focus(rt,"discoveries","spectacles",RecipeIngredientRole.OUTPUT);
                UnderneathTime.LOG.info("JEI PREVIEW PASS: {} categories, {} real layouts, 5 focus lookups",expected.size(),pages);
            } catch (Throwable issue) {
                UnderneathTime.LOG.error("JEI PREVIEW FAILED",issue);
            }
        });
    }

    @Override public void onRuntimeUnavailable() { runtime = null; }

    private static RecipeType<?> lookup(IJeiRuntime rt,String key) {
        return rt.getRecipeManager().getRecipeType(UnderneathTime.id(key))
                .orElseThrow(() -> new IllegalStateException("Missing JEI type " + key));
    }

    private static <T> int verify(IJeiRuntime rt,RecipeType<T> type) {
        var manager=rt.getRecipeManager();
        var category=manager.getRecipeCategory(type);
        var focus=rt.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        var all=manager.createRecipeLookup(type).includeHidden().get().toList();
        var keys=new HashSet<ResourceLocation>();
        for (var row : all) {
            var uid = category.getRegistryName(row);
            if (uid==null || !keys.add(uid)) throw new IllegalStateException("Missing or duplicate JEI page " + uid);
            var layout=manager.createRecipeLayoutDrawable(category,row,focus)
                    .orElseThrow(() -> new IllegalStateException("JEI could not lay out " + uid));
            var slots=layout.getRecipeSlotsView().getSlotViews();
            if (slots.isEmpty() || slots.stream().anyMatch(s->s.getAllIngredientsList().isEmpty())) {
                throw new IllegalStateException("Empty JEI ingredient in " + uid);
            }
        }
        return all.size();
    }

    private static void focus(IJeiRuntime rt,String category,String item,RecipeIngredientRole role) {
        var focus=rt.getJeiHelpers().getFocusFactory().createFocus(role,VanillaTypes.ITEM_STACK,
                new ItemStack(UnderneathTime.item(item)));
        if (rt.getRecipeManager().createRecipeLookup(lookup(rt,category)).limitFocus(List.of(focus)).get().findAny().isEmpty()) {
            throw new IllegalStateException("Could not focus " + item + " in " + category);
        }
    }

    public static boolean show(String name) {
        var rt=runtime;
        if (rt==null) return false;
        rt.getRecipesGui().showTypes(List.of(lookup(rt,name)));
        return true;
    }
}
