package cn.mukai.underneathtime.compat;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import static cn.mukai.underneathtime.UnderneathTime.item;
import static mezz.jei.api.recipe.RecipeIngredientRole.*;

final class TrialCard extends Card<Atlas.Trial> {
    TrialCard(IGuiHelper gui) {
        super(gui,AbyssJei.TRIALS,Atlas.stack("rift_key"),text("trials"),115);
    }
    @Override public ResourceLocation getRegistryName(Atlas.Trial trial) { return key(trial.seal()); }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder,Atlas.Trial trial,IFocusGroup group) {
        hint(slot(builder,CATALYST,11,24,Atlas.stack("rift_key")), "trial.key");
        hint(slot(builder,INPUT,39,24,Atlas.stack(trial.seal())), "trial.seal");
        hint(slot(builder,OUTPUT,83,24,Atlas.stack(trial.drop())), "trial.drop");
        hint(slot(builder,OUTPUT,112,24,new ItemStack(item(trial.first()),trial.firstCount())), "trial.first",time(trial.seconds()));
        hint(slot(builder,OUTPUT,141,24,new ItemStack(item("time_fragment"),4*(trial.stage()+1))), "trial.repeat");
    }

    @Override
    public void draw(Atlas.Trial trial, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
        panel(g,text("boss."+trial.stage()),text("world." + trial.stage()));
        well(g,11,24,GOLD);
        well(g,39,24,LINE);
        center(g,literal("+"),33,28,8,MUTED);
        arrow(g,60,32,17);
        well(g,83,24,MINT);
        well(g,112,24,GOLD);
        well(g,141,24,LILAC);
        String[] labels={"hand","off","loot","new","again"};
        int[] xx={19,47,91,120,149};
        for (int i=0;i<labels.length;i++) center(g,text("trial."+labels[i]),xx[i],46,27,i==3?GOLD:WHITE);
        divider(g,58);
        center(g,text("trial.gift",time(trial.seconds())),85,63,155,GOLD);
        center(g,text("trial.ground"),85,75,156,WHITE);
        center(g,text("trial.eligible"),85,87,156,MUTED);
        center(g,text("trial.tactic."+trial.stage()),85,99,156,MINT);
    }
}
