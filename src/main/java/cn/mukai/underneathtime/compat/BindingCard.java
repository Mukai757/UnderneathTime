package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.client.Ink;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import static mezz.jei.api.recipe.RecipeIngredientRole.*;

final class BindingCard extends Card<Atlas.Binding> {
    BindingCard(IGuiHelper gui) {
        super(gui,AbyssJei.BINDING,Atlas.stack("time_binder"),text("binding"),96);
    }
    @Override
    public ResourceLocation getRegistryName(Atlas.Binding page) {
        var key=ForgeRegistries.ITEMS.getKey((page.mode()==2?page.left():page.mode()==1?page.returned():page.right()).getItem());
        return key(page.mode()+"/"+key);
    }
    @Override
    public void setRecipe(IRecipeLayoutBuilder builder,Atlas.Binding page,IFocusGroup group) {
        hint(slot(builder,INPUT,10,25,page.left()), "bind.tool");
        if (!page.right().isEmpty()) hint(slot(builder,INPUT,36,25,page.right()), "bind.medium");
        if (!page.returned().isEmpty()) hint(slot(builder,OUTPUT,109,25,page.returned()),"bind.return");
        hint(slot(builder,OUTPUT,139,25,page.output()), "bind.sample");
        builder.addSlot(INPUT,9,53).addFluidStack(Registry.PLASMA.get(),60).setFluidRenderer(60,false,10,13);
    }

    @Override
    public void draw(Atlas.Binding page,IRecipeSlotsView view,GuiGraphics g,double mx,double my) {
        panel(g,text("bind.mode."+page.mode()),text("bind.example"));
        well(g,10,25,LINE);
        if (!page.right().isEmpty()) {
            center(g,literal("+"),31,29,6,MUTED);
            well(g,36,25,LINE);
        }
        int start=page.mode()==1?42:63;
        arrow(g,start,33,(page.mode()==1?99:129)-start);
        if (!page.returned().isEmpty()) well(g,109,25,LILAC);
        well(g,139,25,MINT);
        g.fillGradient(5,49,165,69,0xBF18294D,0x76223758);
        frame(g,7,51,14,17,LINE,DARK);
        fit(g,literal("60 mB"),25,55,53,MINT);
        Ink.seal(g,62,53,12,22);
        fit(g,literal("1,200 FE"),78,55,54,GOLD);
        Ink.seal(g,132,53,12,1);
        right(g,literal("1s"),159,55,30,MUTED);
        center(g,text("bind."+page.mode()+".one"),85,72,156,WHITE);
        center(g,text("bind."+page.mode()+".two"),85,84,156,MUTED);
    }
}
