package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.client.Ink;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

import static cn.mukai.underneathtime.UnderneathTime.id;

/** JEI draws its interactive ingredients over this native-resolution panel. */
abstract class Card<T> implements IRecipeCategory<T> {
    static final int WIDTH = 170;
    static final int NAVY=0xff101a39, SLATE=0xff1d2c51, LINE=0xff627fae, MINT=0xff94e4ff,
            GOLD=0xfff5d798, WHITE=0xffeef4ff, MUTED=0xffb8cae9, RED=0xffffab9e, DARK=0xff080e24,
            LILAC=0xffd6bdff, BRASS=0xffd8b77c;
    static final String KEY = "jei.underneathtime.";
    private final RecipeType<T> type;
    private final Component title;
    private final IDrawable icon;
    private final int height;

    Card(IGuiHelper gui, RecipeType<T> type, ItemStack icon, Component title, int height) {
        this.type = type;
        this.icon = gui.createDrawableItemStack(icon);
        this.title = title;
        this.height = height;
    }

    @Override public RecipeType<T> getRecipeType() { return type; }
    @Override public Component getTitle() { return title; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return height; }
    ResourceLocation key(String name) { return id("jei/" + type.getUid().getPath() + "/" + name.replace(':','/')); }

    static MutableComponent text(String name, Object... args) { return Component.translatable(KEY + name, args); }
    static Component literal(String value) { return Component.literal(value); }
    static String time(int seconds) {
        int hours=seconds/3600, minutes=seconds/60%60, rest=seconds%60;
        return (hours > 0 ? hours + "h " : "") + (minutes > 0 ? minutes + "m " : "")
                + (rest > 0 || seconds == 0 ? rest + "s" : "");
    }
    static String units(int value) { return String.format(Locale.ROOT, "%,d", value); }
    static IRecipeSlotBuilder slot(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x, int y, ItemStack stack) {
        return builder.addSlot(role, x, y).addItemStack(stack);
    }
    static void hint(IRecipeSlotBuilder slot, String key, Object... args) {
        slot.addRichTooltipCallback((view, tip) -> tip.add(text(key, args).withStyle(ChatFormatting.AQUA)));
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h, int edge, int fill) {
        g.fill(x,y,x+w,y+h,edge);
        if (w>2 && h>2) g.fillGradient(x+1,y+1,x+w-1,y+h-1,fill,SLATE);
    }

    // Limit the number of draw calls for the tiny enamel strokes. Each run contains
    // only native GUI primitives and is flushed before JEI renders any items.
    @SuppressWarnings("deprecation")
    static void strokes(GuiGraphics g, Runnable run) { g.drawManaged(run); }

    static void well(GuiGraphics g, int x, int y, int colour) {
        strokes(g, () -> {
            g.fillGradient(x-1,y-1,x+17,y+17,DARK,colour==MINT?0xff1d4266:SLATE);
            g.fill(x,y-2,x+16,y-1,colour);
            g.fill(x,y+17,x+16,y+18,colour);
            g.fill(x-2,y,x-1,y+16,colour);
            g.fill(x+17,y,x+18,y+16,colour);
            for(int k=0;k<4;k++){
                int a=x-1+k%2*17, b=y-1+k/2*17;
                g.fill(a,b,a+1,b+1,k==0?WHITE:colour);
            }
            g.fill(x+5,y-1,x+11,y,0x735e79a9);
            g.fill(x+6,y+16,x+10,y+17,colour==LINE?MUTED:colour);
        });
    }

    void panel(GuiGraphics g, Component heading, Component aside) {
        int mark=switch(type.getUid().getPath()){
            case "structures" -> 6;
            case "discoveries" -> 2;
            case "bind_tool" -> 5;
            case "rift_trials" -> 10;
            case "production" -> 18;
            case "market_orders" -> 3;
            default -> 8;
        };
        panel(g,heading,aside,mark);
    }

    void panel(GuiGraphics g, Component heading, Component aside,int mark) {
        // Keep every stroke inside JEI's rectangle, including the bottom corners.
        Ink.starfield(g,0,0,WIDTH,height);
        g.fillGradient(0,0,WIDTH,height,0xB7121D42,0xEA080E23);
        strokes(g, () -> {
            g.renderOutline(0,0,WIDTH,height,0xFFB7A580);
            g.fillGradient(2,1,WIDTH-2,16,0xAA31446D,0x5A151D3D);
            for (int k=0;k<4;k++){
                int x=k%2==0?2:WIDTH-3, y=k<2?2:height-3;
                g.fill(x-1,y,x+2,y+1,BRASS);
                g.fill(x,y-1,x+1,y+2,BRASS);
                g.fill(x,y,x+1,y+1,WHITE);
            }
        });
        divider(g,16);
        Ink.seal(g,6,2,13,mark);
        int width = Math.min(72,font().width(aside));
        fit(g,heading,21,5,WIDTH-width-32,GOLD);
        right(g,aside,WIDTH-7,5,width+1,MINT);
    }

    static void divider(GuiGraphics g,int y) {
        strokes(g, () -> {
            g.fill(6,y,WIDTH-6,y+1,0xff435780);
            g.fill(9,y,23,y+1,0xff9b94a0);
            g.fill(WIDTH-23,y,WIDTH-9,y+1,0xff9b94a0);
            g.fill(82,y,88,y+1,GOLD);
            g.fill(84,y-1,86,y+2,WHITE);
        });
    }

    static void arrow(GuiGraphics g, int x, int y, int span) {
        int tip=x+span-5, ray=x+Math.round((span-6)*((Util.getMillis()%2100)/2100f));
        strokes(g, () -> {
            g.fill(x,y-1,tip,y+2,0xff23375b);
            g.fill(x,y,tip,y+1,LINE);
            g.fill(x,y,ray+1,y+1,MINT);
            for(int i=0;i<4;i++){
                g.fill(tip+i,y-4+i,tip+i+2,y-3+i,GOLD);
                g.fill(tip+i,y+4-i,tip+i+2,y+5-i,GOLD);
            }
            g.fill(tip+1,y,tip+5,y+1,WHITE);
            g.fill(ray,y-2,ray+1,y+3,MINT);
            g.fill(ray-1,y,ray+2,y+1,WHITE);
        });
        Ink.light(g,ray,y,6,MINT,.92f,true);
    }

    static Font font() { return Minecraft.getInstance().font; }

    static void fit(GuiGraphics g, Component label, int x, int y, int width, int colour) {
        String value = label.getString();
        int size = font().width(value);
        if (size <= 0 || width <= 0) return;
        float scale = Math.min(1, (float) width / size);
        if (scale >= 1) g.drawString(font(),value,x,y,colour,false);
        else {
            g.pose().pushPose();
            g.pose().translate(x,y + (1 - scale) * 4,0);
            g.pose().scale(scale,scale,1);
            g.drawString(font(),value,0,0,colour,false);
            g.pose().popPose();
        }
    }
    static void right(GuiGraphics g, Component text, int right, int y, int width, int colour) {
        fit(g,text,right-Math.min(width,font().width(text)),y,width,colour);
    }
    static void center(GuiGraphics g, Component text, int x, int y, int width,int colour) {
        fit(g,text,x-Math.min(width,font().width(text))/2,y,width,colour);
    }
}
