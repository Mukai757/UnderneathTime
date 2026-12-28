package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.client.Ink;
import cn.mukai.underneathtime.magic.Rites;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import static cn.mukai.underneathtime.UnderneathTime.item;
import static mezz.jei.api.recipe.RecipeIngredientRole.*;

final class RiteCard extends Card<Rites.Rite> {
    private static final int[][] OFFERINGS = {{39,23}, {65,48}, {39,73}, {13,48}};
    private static final ResourceLocation CONSTELLATION = Ink.page("rite");

    RiteCard(IGuiHelper gui) {
        super(gui, AbyssJei.RITES, Atlas.stack("time_altar"), text("rites"), 122);
    }

    @Override
    public ResourceLocation getRegistryName(Rites.Rite rite) {
        return key(rite.aspect() + "/" + rite.product());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Rites.Rite rite, IFocusGroup group) {
        for (int i = 0; i < OFFERINGS.length; i++) {
            int[] at = OFFERINGS[i];
            hint(slot(builder, INPUT, at[0], at[1], Atlas.stack(rite.ring()[i])), "ritual.pedestal");
        }
        hint(slot(builder, INPUT, 39, 48, Atlas.stack(rite.focus())), "ritual.focus");
        hint(slot(builder, OUTPUT, 126, 48, new ItemStack(item(rite.product()), rite.count())),
                "ritual.charge", rite.cost(), rite.cost() * 3 / 4);
    }

    @Override
    public void draw(Rites.Rite rite, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
        panel(g, text("rite." + rite.product().replace(':','_')), text("sign." + rite.aspect()),12+rite.aspect());
        int tint=switch(rite.aspect()) { case 0 -> GOLD; case 1 -> MINT; default -> LILAC; };
        Ink.light(g,47,56,36,tint,.38f,false);
        Ink.picture(g,CONSTELLATION,11,20,72,72);
        float t=Ink.now();
        for (int i=0;i<4;i++) {
            double a=Math.PI*(i*.5+t/6);
            int x=47+(int)Math.round(Math.sin(a)*30),y=56+(int)Math.round(Math.cos(a)*30);
            Ink.light(g,x,y,6,tint,.94f,true);
        }
        for (int[] at : OFFERINGS) well(g,at[0],at[1],LILAC);
        well(g,39,48,GOLD);
        center(g,text("ritual.center"),132,24,63,GOLD);
        center(g,text("ritual.arms"),132,35,63,LILAC);
        arrow(g,90,56,25);
        well(g,126,48,MINT);
        fit(g,text("ritual.full",rite.cost()),93,74,72,WHITE);
        fit(g,text("ritual.tuned",rite.cost()*3/4),93,85,72,MINT);
        divider(g,97);
        center(g,text("ritual.sky", text("weather." + rite.aspect())),85,101,156,MUTED);
        center(g,text("ritual.note"),85,111,150,WHITE);
    }

    @Override
    public void getTooltip(ITooltipBuilder tip, Rites.Rite rite, IRecipeSlotsView view, double mx, double my) {
        if (my > 68 && mx > 87 || my > 96) {
            tip.add(text("ritual.observe",text("sign." + rite.aspect()),text("weather." + rite.aspect())));
            tip.add(text("ritual.permanent"));
            tip.add(text("ritual.charge",rite.cost(),rite.cost()*3/4));
        }
    }
}
