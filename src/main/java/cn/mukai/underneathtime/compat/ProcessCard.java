package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.client.Ink;
import cn.mukai.underneathtime.industry.Kind;
import cn.mukai.underneathtime.industry.Plans;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static mezz.jei.api.recipe.RecipeIngredientRole.*;

final class ProcessCard extends Card<Plans.Plan> {
    ProcessCard(IGuiHelper gui, RecipeType<Plans.Plan> type, Kind kind) {
        super(gui, type, Atlas.stack(kind.id), Atlas.stack(kind.id).getHoverName(), 89);
    }

    @Override
    public ResourceLocation getRegistryName(Plans.Plan plan) {
        return key(plan.mode() + "/" + Plans.of(plan.kind()).indexOf(plan) + "/" + plan.output());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Plans.Plan plan, IFocusGroup focuses) {
        hint(slot(builder, INPUT, 11, 25, plan.first()), "process.first");
        if (plan.bc() > 0) hint(slot(builder, INPUT, 36, 25, plan.second()), "process.second");
        boolean risky = plan.kind() == Kind.PARADOX_FURNACE;
        var product = slot(builder, OUTPUT, 141, 25, plan.result());
        if (risky) {
            hint(product, "process.success");
            hint(slot(builder, OUTPUT, 110, 25, new ItemStack(Items.IRON_NUGGET, 3)), "process.loss");
        }
        if (plan.mb() > 0) {
            var tank = builder.addSlot(INPUT, 9, 52)
                    .addFluidStack(Registry.PLASMA.get(), plan.mb())
                    .setFluidRenderer(plan.mb(), false, 10, 16);
            hint(tank, "process.mb", units(plan.mb()));
        }
    }

    @Override
    public void draw(Plans.Plan plan, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
        String seconds = plan.ticks() % 20 == 0 ? Integer.toString(plan.ticks()/20)
                : Double.toString(plan.ticks()/20.0);
        boolean risky = plan.kind() == Kind.PARADOX_FURNACE;
        panel(g, plan.kind() == Kind.REVERSE_FURNACE ? text("reverse." + plan.mode())
                : text(plan.kind().large() ? "process.frame" : "process.batch"),
                literal(seconds + "s · " + plan.ticks() + "t"));
        well(g, 11, 25, LINE);
        if (plan.bc() > 0) {
            center(g,literal("+"),31,29,6,MUTED);
            well(g,36,25,LINE);
        }
        int start = plan.bc() > 0 ? 61 : 42;
        arrow(g,start,33,(risky ? 101 : 132) - start);
        well(g,141,25,MINT);
        if (risky) well(g,110,25,RED);
        g.fillGradient(5,48,165,72,0xBF18294D,0x76223758);
        frame(g,7,50,14,20,LINE,DARK);
        if (plan.mb() == 0) center(g,literal("–"),14,56,8,MUTED);
        fit(g,literal(units(plan.mb()) + " mB"),25,56,65,MINT);
        Ink.seal(g,92,53,14,22);
        right(g,literal(units(plan.fe()) + " FE"),162,56,55,GOLD);
        String key = risky ? "process.risk" : plan.kind().large() ? "process.blueprint"
                : plan.kind() == Kind.REVERSE_FURNACE ? "process.mode" : "process.stock";
        center(g,text(key),85,75,156,risky ? RED : MUTED);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Plans.Plan plan, IRecipeSlotsView view, double x, double y) {
        if (y >= 47) {
            tooltip.add(text("process.cost", units(plan.mb()), units(plan.fe())));
            tooltip.add(text("process.cycle", plan.ticks()));
            if (plan.kind() == Kind.PARADOX_FURNACE) tooltip.add(text("process.loss"));
            if (plan.kind().large()) tooltip.add(text("process.frame_hint"));
        }
    }
}
