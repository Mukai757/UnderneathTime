package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.Registry;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Locale;

import static cn.mukai.underneathtime.UnderneathTime.item;
import static mezz.jei.api.recipe.RecipeIngredientRole.*;

final class FieldCard extends Card<Atlas.Find> {
    FieldCard(IGuiHelper gui) {
        super(gui,AbyssJei.FINDS,Atlas.stack("time_fragment"),text("finds"),92);
    }
    @Override public ResourceLocation getRegistryName(Atlas.Find find) { return find.key(); }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Atlas.Find find, IFocusGroup group) {
        switch (find.source()) {
            case DIAMOND -> hint(builder.addSlot(INPUT,14,26).addIngredients(Ingredient.of(ItemTags.DIAMOND_ORES)), "find.diamond_hint");
            case TRADE -> {
                hint(slot(builder,INPUT,14,26,new ItemStack(Items.EMERALD,find.number())), "find.trade_hint");
                hint(slot(builder,CATALYST,48,26,new ItemStack(Items.CARTOGRAPHY_TABLE)), "find.cartographer",find.sample());
            }
            case LIQUID, BUCKET -> {
                boolean bucket = find.source()==Atlas.Source.BUCKET;
                var sample = slot(builder,bucket ? INPUT : CATALYST,14,26,Atlas.stack(find.sample()));
                hint(sample,bucket ? "find.fill" : "find.retained");
                builder.addSlot(INPUT,48,26).addFluidStack(Registry.PLASMA.get(),1000).setFluidRenderer(1000,false,16,16);
            }
            case ORE -> hint(slot(builder,INPUT,14,26,Atlas.stack(find.sample())),"find.fortune");
            case PETALS -> hint(slot(builder,CATALYST,14,26,Atlas.stack(find.sample())),"find.plant");
            default -> hint(slot(builder,RENDER_ONLY,14,26,Atlas.stack(find.sample())),"find.symbol");
        }
        var product=slot(builder,OUTPUT,138,26,new ItemStack(item(find.result()),find.count()));
        if (find.source()==Atlas.Source.CHEST && find.number()==40) hint(product,"find.range",3);
        if (find.source()==Atlas.Source.PETALS) hint(product,"find.range",2);
    }

    @Override
    public void draw(Atlas.Find find,IRecipeSlotsView slots,GuiGraphics g,double mx,double my) {
        String source=find.source().name().toLowerCase(Locale.ROOT);
        String detail=find.source()==Atlas.Source.ORE ? find.sample() : source;
        Component tag=switch(find.source()) {
            case DIAMOND -> literal("1 / " + find.number());
            case PETALS -> literal("1 – 2");
            case FALL -> literal("180s");
            case TRADE -> text("find.level",find.sample());
            case LIQUID,BUCKET -> literal("1,000 mB");
            case ORE -> text("find.y."+find.sample());
            default -> literal(find.number()+"%");
        };
        panel(g,text("find.source."+source),tag);
        well(g,14,26,LINE);
        boolean second=switch(find.source()){case TRADE, LIQUID, BUCKET -> true;default -> false;};
        if (second) {
            well(g,48,26,LINE);
            center(g,literal("+"),39,30,8,MUTED);
        }
        int start=second ? 73 : 46;
        arrow(g,start,34,127-start);
        well(g,138,26,MINT);
        divider(g,51);
        center(g,text("find."+detail+".one"),85,57,156,WHITE);
        center(g,text("find."+detail+".two"),85,69,156,MUTED);
        if (find.source()==Atlas.Source.CHEST && find.number()==40)
            center(g,text("find.range",3),85,80,156,MINT);
    }
}
