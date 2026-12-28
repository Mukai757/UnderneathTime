package cn.mukai.underneathtime.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import cn.mukai.underneathtime.UnderneathTime;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.*;

/** Shared inks, enamel borders and moving celestial maps. The atlases are independent
 * of vanilla GUI textures and valid at every integral Minecraft GUI scale. */
public final class Ink {
    private Ink(){}
    static final int NAVY=0xff101935, SLATE=0xff202f54, LINE=0xff52668c, MINT=0xff95e9ff, GOLD=0xffffdc96,
            WHITE=0xfff4f5ff, MUTED=0xffbecde9, RED=0xffffac9c, DARK=0xff080e23, COPPER=0xffb89965;
    static final int INK=0xff273354, RUST=0xff814926;
    public static ResourceLocation page(String id) {
        return UnderneathTime.id("textures/gui/"+id+".png");
    }
    static final ResourceLocation STARS=page("firmament"), EDGES=page("edges"), PAPER=page("vellum"),
            ATLAS=page("seals"), DIAL=page("dial"), RITE=page("rite"), DIVIDER=page("divider"),
            ART=page("miniatures"), HALO=page("bloom"), LIGHT=page("lumen");
    public static void graphic(GuiGraphics g,ResourceLocation tex,int x,int y,int w,int h,
                        float u,float v,int areaW,int areaH,int atlasW,int atlasH) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(tex,x,y,w,h,u,v,areaW,areaH,atlasW,atlasH);
        RenderSystem.disableBlend();
    }
    public static void picture(GuiGraphics g,ResourceLocation tex,int x,int y,int w,int h) {
        graphic(g,tex,x,y,w,h,0,0,1,1,1,1);
    }
    public static void seal(GuiGraphics g,int x,int y,int size,int index) {
        int n=Math.floorMod(index,24);
        graphic(g,ATLAS,x,y,size,size,64*(n%6),64*(n/6),64,64,384,256);
    }
    public static void miniature(GuiGraphics g,int x,int y,int size,int index) {
        int n=Math.floorMod(index,8);
        graphic(g,ART,x,y,size,size,4+443.5f*(n%2),4+443.5f*(n/2),435,435,887,1774);
    }
    public static void rotate(GuiGraphics g,ResourceLocation tex,int cx,int cy,int size,float degrees) {
        g.pose().pushPose();
        g.pose().translate(cx,cy,0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        picture(g,tex,-size/2,-size/2,size,size);
        g.pose().popPose();
    }
    public static void light(GuiGraphics g,int x,int y,int radius,int color,float alpha,boolean ray) {
        g.setColor(((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,alpha);
        picture(g,ray?LIGHT:HALO,x-radius,y-radius,radius*2,radius*2);
        g.setColor(1,1,1,1);
    }
    public static float now() { return (net.minecraft.Util.getMillis()%360000)/1000f; }
    public static void starfield(GuiGraphics g,int x,int y,int w,int h) {
        int tw=Math.min(1536,864*w/Math.max(1,h)),th=Math.min(864,1536*h/Math.max(1,w));
        graphic(g,STARS,x,y,w,h,(1536-tw)*.5f,(864-th)*.5f,tw,th,1536,864);
        g.fillGradient(x,y,x+w,y+h,0x40141a38,0x97060c21);
    }
    public static void vault(GuiGraphics g,int w,int h) {
        starfield(g,0,0,w,h);
        float time=now();
        for(int i=1;i<=36;i++) {
            int x=(int)(w*(i*.61803399%1)), y=(int)(h*((i*51+5)%85/85.+.15*Math.sin(i*2.51)));
            // Each star has a slightly different beat. Their positions stay fixed.
            float a=.47f+.41f*(float)Math.cos(time*Math.PI*(48+i*2)/180.+i*5);
            light(g,x,Math.floorMod(y,h),5+i%7,i%5==2?GOLD:i%3==0?MINT:WHITE,a,true);
        }
    }
    public static void corners(GuiGraphics g,int x,int y,int w,int h) {
        int k=Math.min(31,Math.min(w,h)/2);
        for(int i=0;i<4;i++) {
            int a=i%2,b=i/2;
            graphic(g,EDGES,x+a*(w-k),y+b*(h-k),k,k,a*(128-2*k),b*(128-2*k),2*k,2*k,128,128);
        }
    }
    public static void vellum(GuiGraphics g,int x,int y,int w,int h) {
        picture(g,PAPER,x,y,w,h);
        g.renderOutline(x,y,w,h,0xff88623f);
        if (w>9 && h>9) g.renderOutline(x+3,y+3,w-6,h-6,0x80624830);
    }
    static Font font(){return Minecraft.getInstance().font;}
    static String compact(long amount) {
        if (amount>=1_000_000_000) return String.format(Locale.ROOT,"%.2fG",amount/1e9);
        if (amount>=1_000_000) return String.format(Locale.ROOT,"%.2fM",amount/1e6);
        if (amount>=10000) return String.format(Locale.ROOT,"%.1fk",amount/1000.);
        return Long.toString(amount);
    }
    static void box(GuiGraphics g,int x,int y,int w,int h,int edge,int fill) {
        if (w<1 || h<1) return;
        g.fill(x,y,x+w,y+h,edge);
        if (w>2 && h>2) g.fill(x+1,y+1,x+w-1,y+h-1,fill);
    }
    static void text(GuiGraphics g,String t,int x,int y,int col){g.drawString(font(),t,x,y,col,false);}
    static void center(GuiGraphics g,String t,int x,int y,int col){text(g,t,x-font().width(t)/2,y,col);}
    static void right(GuiGraphics g,String t,int x,int y,int col){text(g,t,x-font().width(t),y,col);}
    static String trim(String s,int width) {return font().width(s)<=width?s:font().plainSubstrByWidth(s,width-7)+"…";}
    static int para(GuiGraphics g,String s,int x,int y,int width,int col,int lines) {
        var broken=font().split(Component.literal(s),width);
        int n=0;
        for (var line:broken) {
            if (n==lines) break;
            g.drawString(font(),line,x,y+n*12,col,false);
            n++;
        }
        return y+n*12;
    }
    static void line(GuiGraphics g,int x,int y,int xe,int ye,int color) {
        int steps=Math.max(1,Math.max(Math.abs(xe-x),Math.abs(ye-y)));
        for (int i=0;i<=steps;i++) {
            int a=x+(xe-x)*i/steps,b=y+(ye-y)*i/steps;
            g.fill(a,b,a+1,b+1,color);
        }
    }
    static void star(GuiGraphics g,int x,int y,int color) {
        g.fill(x-2,y,x+3,y+1,color);g.fill(x,y-2,x+1,y+3,color);
    }
    public static void panel(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x-2,y+1,x+w+3,y+h+5,0x64020410);
        g.fill(x-1,y-1,x+w+1,y+h+2,DARK);
        picture(g,STARS,x,y,w,h);
        g.fillGradient(x,y,x+w,y+h,0xc90d1838,0xf0070d21);
        g.renderOutline(x,y,w,h,0xffc4b182);
        g.renderOutline(x+2,y+2,w-4,h-4,0xff34456a);
        g.fill(x+8,y+3,x+w-8,y+4,0x364577b8);
        corners(g,x,y,w,h);
    }
    static void gem(GuiGraphics g,int x,int y,int col) {
        g.fill(x-1,y-1,x+2,y+2,col);
        g.fill(x,y-2,x+1,y+3,col);
        g.fill(x-2,y,x+3,y+1,col);
        g.fill(x,y,x+1,y+1,WHITE);
    }
    public static void button(GuiGraphics g,int x,int y,int w,int h,String t,boolean active,boolean hover) {
        int edge=hover?0xfffee3aa:active?0xff8fcdef:0xff65789f;
        int top=hover?0xff664c3f:active?0xff2b577d:0xff283962;
        int bottom=hover?0xff372a32:active?0xff152b51:0xff111932;
        g.fillGradient(x+1,y+1,x+w-1,y+h-1,top,bottom);
        g.fill(x+2,y,x+w-2,y+1,edge);
        g.fill(x+2,y+h-1,x+w-2,y+h,edge);
        g.fill(x,y+2,x+1,y+h-2,edge);
        g.fill(x+w-1,y+2,x+w,y+h-2,edge);
        for(int i=0;i<4;i++) {
            int a=x+1+i%2*(w-3), b=y+1+i/2*(h-3);
            g.fill(a,b,a+1,b+1,edge);
        }
        if (w>=34 && (active || hover)) {
            gem(g,x+1,y+h/2,edge);gem(g,x+w-2,y+h/2,edge);
        }
        center(g,trim(t,w-4),x+w/2,y+(h-8)/2,hover?GOLD:active?MINT:WHITE);
    }
    static void bar(GuiGraphics g,int x,int y,int w,int h,long n,long total,int col) {
        box(g,x,y,w,h,LINE,DARK);
        int filled=(int)(net.minecraft.util.Mth.clamp((double)n/Math.max(1,total),0.,1.)*(w-2));
        if (filled>0) {
            g.fill(x+1,y+1,x+1+filled,y+h-1,col);
            g.fill(x+1,y+1,x+1+filled,y+2,0x77ffffff);
            if (h>=5) g.fill(x+1,y+h-2,x+1+filled,y+h-1,0x6024375e);
            for(int a=8;a<filled;a+=8) g.fill(x+a,y+1,x+a+1,y+h-1,0x4636445c);
        }
    }
    static void marks(GuiGraphics g,int x,int y,int radius,int color) {
        for (int i=0;i<60;i++) {
            double a=i*Math.PI/30;
            int xx=(int)Math.round(Math.sin(a)*radius)+x, yy=y-(int)Math.round(Math.cos(a)*radius);
            int len=i%5==0?2:1;
            g.fill(xx,yy,xx+len,yy+len,i%5==0?GOLD:color);
        }
    }
}
