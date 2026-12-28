package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.industry.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import static cn.mukai.underneathtime.client.Ink.*;

public final class EngineScreen extends AbstractContainerScreen<EngineMenu> {
    private static final String[] STATES={"空闲","运转中","缺时间流体","缺空间能","输出已满","结构缺件","等待条件","已停机","核对材料","绑定者离线"};
    private int page;
    private final Kind kind;
    private int mx,my;
    private String help;
    public EngineScreen(EngineMenu menu,Inventory inv,Component title) {
        super(menu,inv,title);
        imageWidth=206;
        imageHeight=202;
        kind=menu.engine.kind;
    }
    private boolean over(int x,int y,int w,int h){return mx>=x && my>=y && mx<x+w && my<y+h;}
    private void btn(GuiGraphics g,int x,int y,int w,String text,boolean state) {
        button(g,x,y,w,15,text,state,over(x,y,w,15));
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y){}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY) {
        mx=mouseX-leftPos;my=mouseY-topPos;
        help=null;
        g.pose().pushPose();
        g.pose().translate(leftPos,topPos,0);
        panel(g,0,0,imageWidth,imageHeight);
        seal(g,10,6,14,kind.emitsTime()?1:kind.power()?22:kind.large()?6:4);
        text(g,kind.name,27,9,GOLD);
        light(g,103,111,24,MINT,.48f,false);
        picture(g,DIVIDER,39,105,128,20);
        int status=menu.val(6);
        right(g,STATES[status],195,9,status==1?MINT:status==0?MUTED:RED);
        int energy=menu.val(0),mb=menu.val(1);
        int mode=Math.floorMod(menu.val(7),kind.modeCount());
        text(g,compact(mb)+" mB",12,22,MINT);
        right(g,compact(energy)+" FE",195,22,GOLD);
        bar(g,12,32,87,6,mb,kind.timeMax(),MINT);
        bar(g,107,32,87,6,energy,kind.energyMax(),GOLD);
        if (over(11,21,90,18)) help="时间流体  "+mb+" / "+kind.timeMax()+" mB";
        if (over(105,21,90,18)) help="空间能  "+energy+" / "+kind.energyMax()+" FE";
        g.fillGradient(11,41,195,65,0xca273e67,0xbd121f43);
        g.renderOutline(11,41,184,24,LINE);
        if (status==1) light(g,151,53,26,kind.power()?GOLD:MINT,.5f+.21f*(float)Math.cos(now()*Math.PI),false);
        for(int x:new int[]{49,77,142}) box(g,x-1,44,18,18,x==142?COPPER:LINE,DARK);
        if (kind.emitsTime() || kind==Kind.METRONOME || kind==Kind.CLOCK_TOWER) {
            String line=kind.time()?"基础产率   "+compact(kind.rate)+" mB / s":kind==Kind.SUNDIAL?"露天晴昼   12 mB / s":kind==Kind.METRONOME?"空手右击，间隔一秒":"半径 8 格 · 720 mB + 2400 FE / s";
            g.fill(12,42,194,64,NAVY);center(g,line,103,49,MINT);
        } else {
            text(g,kind.power()?"燃料":"输入",18,49,MUTED);
            int current=kind.power()?menu.val(4):menu.val(2),total=kind.power()?menu.val(5):menu.val(3);
            bar(g,99,50,33,6,current,total,kind.power()?GOLD:MINT);
            text(g,"›",134,49,GOLD);
            text(g,"产物",166,49,MUTED);
            if (over(98,44,41,17)) help=(kind.power()?"燃料剩余 ":"加工进度 ")+current+" / "+total+" tick";
            if (kind.power()) {g.fill(75,43,95,63,NAVY);center(g,"火",85,49,GOLD);}
        }
        var plans=Plans.of(kind);
        int missing=menu.val(8);
        if (kind.large() && status==Engine.MISSING && missing>=0 && missing<Frames.pattern(kind).size()) {
            var cell=Frames.pattern(kind).get(missing);
            text(g,trim("缺 "+cell.name()+"  Δ("+cell.x()+","+cell.y()+","+cell.z()+")",182),12,69,RED);
            text(g,"控制器为原点，北为 -Z。点检查高亮。",12,81,MUTED);
        } else if (!plans.isEmpty()) {
            var plan=plans.get(page%plans.size());
            btn(g,12,70,14,"‹",false);btn(g,180,70,14,"›",false);
            String result=plan.result().getHoverName().getString();
            center(g,trim((page+1)+"/"+plans.size()+"   "+result+" ×"+plan.count(),146),103,68,WHITE);
            center(g,compact(plan.mb())+" mB   "+compact(plan.fe())+" FE   "+(plan.ticks()/20)+" 秒",103,80,MUTED);
            if (over(28,67,150,23)) help=Journal.planDescription(plan);
        } else {
            String h=switch(kind) {
                case SUNDIAL->"阳光直射且没有降雨时收集。";
                case METRONOME->"节拍连击提升产能。潜行使用开面板。";
                case TIME_BINDER->"工具在左，容器在右。修复用时之砂。";
                case RELAY_STATION->"同人同频，一发一收，各耗 360 mB。";
                case TIME_SHOP->"主人在线时按回收价出售，按笔限额。";
                case CLOCK_TOWER->"切换领域，加速机器、困敌或保护玩家。";
                default->kind.power()?kind.flux()+" FE/t · 增压每 mB 压缩一秒燃料":"按秒收集。月光增强分级以上产量。";
            };
            para(g,h,12,69,182,MUTED,2);
        }
        btn(g,12,94,43,menu.val(9)==1?"启动":"暂停",menu.val(9)==0);
        btn(g,59,94,79,kind.modeCount()>1?kind.modeName(mode):"查看图录",kind.modeCount()>1);
        btn(g,142,94,52,kind.large()?"检查":"图录",false);
        for(int i=0;i<36;i++) {
            int x=22+i%9*18,y=i<27?120+i/9*18:178;
            box(g,x,y,18,18,i>=27?COPPER:LINE,i>=27?0xff1d2443:0xff0a132d);
        }
        for(int x:new int[]{13,193}){
            for(int y:new int[]{126,147,168,187}){
                light(g,x,y,8,MINT,.38f,false);
                star(g,x,y,y==187?GOLD:MINT);
            }
        }
        g.pose().popPose();
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if (button==0 && minecraft!=null && minecraft.gameMode!=null) {
            mx=(int)x-leftPos;my=(int)y-topPos;
            int count=Plans.of(kind).size();
            if (count>0 && (over(12,70,14,15) || over(180,70,14,15))) {
                page=Math.floorMod(page+(mx<100?-1:1),count);return true;
            }
            int b=over(12,94,43,15)?0:over(59,94,79,15)?1:over(142,94,52,15)?2:-1;
            if (b>=0) {
                if ((b==1 && kind.modeCount()==1) || (b==2 && !kind.large())) {
                    minecraft.player.closeContainer();
                    minecraft.setScreen(new Journal(kind));
                } else minecraft.gameMode.handleInventoryButtonClick(menu.containerId,b);
                return true;
            }
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt) {
        renderBackground(g);
        super.render(g,mx,my,pt);
        renderTooltip(g,mx,my);
        if (help!=null) g.renderTooltip(font,font.split(Component.literal(help),180),mx,my);
    }
}
