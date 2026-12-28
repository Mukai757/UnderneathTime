package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.industry.Kind;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static mezz.jei.api.recipe.RecipeIngredientRole.*;

final class SupplyCard extends Card<Kind> {
    SupplyCard(IGuiHelper gui) {
        super(gui,AbyssJei.SUPPLY,Atlas.stack("second_producer"),text("supply"),89);
    }

    @Override public ResourceLocation getRegistryName(Kind kind) { return key(kind.id); }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder,Kind kind,IFocusGroup group) {
        hint(slot(builder,CATALYST,12,24,Atlas.stack(kind.id)), "supply.machine");
        if (kind.emitsTime()) {
            int amount=kind.time()?kind.rate:12;
            builder.addSlot(OUTPUT,137,24).addFluidStack(Registry.PLASMA.get(),amount)
                    .setFluidRenderer(amount,false,16,16);
        } else if (kind.power()) {
            hint(slot(builder,RENDER_ONLY,49,24,new ItemStack(Items.COAL)), "supply.coal");
            hint(builder.addSlot(INPUT,78,24).addFluidStack(Registry.PLASMA.get(),1).setFluidRenderer(1,false,16,16), "supply.optional");
        }
    }

    @Override
    public void draw(Kind kind,IRecipeSlotsView view,GuiGraphics g,double mx,double my) {
        panel(g,Atlas.stack(kind.id).getHoverName(),text(kind.emitsTime() ? "supply.clock" : "supply.energy"));
        well(g,12,24,GOLD);
        if (kind.emitsTime()) {
            int rate=kind.time()?kind.rate:12;
            center(g,literal(units(rate) + " mB/s"),82,22,85,MINT);
            arrow(g,44,37,76);
            well(g,137,24,MINT);
        } else if (kind.power()) {
            center(g,literal("+"),39,28,9,MUTED);
            well(g,49,24,LINE);
            well(g,78,24,MINT);
            right(g,literal(kind.flux()+" FE/t"),162,29,62,GOLD);
        } else {
            center(g,text("supply.beat"),99,28,119,GOLD);
        }
        divider(g,48);
        String key=kind==Kind.METRONOME?"beat":kind==Kind.SUNDIAL?"sun":kind.power()?"fuel":kind.tier==0?"second":"moon";
        center(g,text("supply."+key+".one"),85,54,156,WHITE);
        center(g,text("supply."+key+".two"),85,65,156,MUTED);
        center(g,text(kind.emitsTime()?"supply.tank":"supply.buffer",
                units(kind.emitsTime()?kind.timeMax():kind.energyMax())),85,76,156,kind.emitsTime()?MINT:GOLD);
    }
}
