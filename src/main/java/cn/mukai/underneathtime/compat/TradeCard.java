package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.Market;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Arrays;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;

final class TradeCard extends Card<Market.Lot> {
    TradeCard(IGuiHelper gui) {
        super(gui,AbyssJei.TRADES,Atlas.stack("time_shop"),text("trade"),87);
    }
    @Override public ResourceLocation getRegistryName(Market.Lot lot) { return key(ForgeRegistries.ITEMS.getKey(lot.icon()).toString()); }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Market.Lot lot, IFocusGroup group) {
        var input=builder.addSlot(INPUT,13,24);
        if (lot.icon()==Items.OAK_LOG) {
            input.addItemStacks(Arrays.stream(Ingredient.of(ItemTags.LOGS_THAT_BURN).getItems())
                    .map(s->new ItemStack(s.getItem(),lot.count())).toList());
        } else input.addItemStack(new ItemStack(lot.icon(),lot.count()));
        hint(input,"trade.clean");
    }

    @Override
    public void draw(Market.Lot lot,IRecipeSlotsView view,GuiGraphics g,double mx,double my) {
        panel(g,text("trade.tier."+lot.tier()),text("trade.batch"));
        well(g,13,24,LINE);
        arrow(g,44,32,48);
        right(g,literal("+ " + time(lot.worth())),157,28,66,GOLD);
        divider(g,48);
        center(g,text("trade.manual"),85,53,156,MINT);
        center(g,text("trade.machine"),85,64,156,WHITE);
        center(g,text("trade.quota"),85,75,156,MUTED);
    }
}
