package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.industry.*;
import cn.mukai.underneathtime.magic.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.*;
import static cn.mukai.underneathtime.client.Ink.*;
import static cn.mukai.underneathtime.UnderneathTime.item;
import static cn.mukai.underneathtime.TimeLedger.words;

public final class Journal extends Screen {
    private static final int W=314,H=220;
    private static final String[] TABS={"手记","银行","航线","回收","图录","仪式","星盘","旧事","设置"};
    private static final String[][] ROLES={
        {"生存者","8 小时生命  ·  铁甲铁具，食物","三小时保护，结束后有三分钟免费进入二世界。推荐初次体验。"},
        {"挑战者","1 小时生命  ·  一套石工具","无保护，从一世界随机野外起步，解锁寿命、挖矿和财富挑战。"},
        {"觉醒者","20 分钟生命  ·  白手起家","从零世界开始。挖石 32 次或消灭 3 只敌怪后，解锁主城航线。"}
    };
    private record Hit(int x,int y,int width,int height,Runnable action) {
        boolean inside(int px,int py){return px>=x && px<x+width && py>=y && py<y+height;}
    }
    private record Craft(CraftingRecipe recipe,ItemStack result) {}
    private static final List<Kind> LARGE=Arrays.stream(Kind.values()).filter(Kind::large).toList();
    private final List<Craft> recipes=new ArrayList<>();
    private final List<Hit> hits=new ArrayList<>();
    private int tab,page,sub,choice,hoverX,hoverY,offX,offY,total=1,layer,noticeTicks;
    private int lastStep,seenNotice;
    private String tooltip,notice="";
    private ItemStack hovered=ItemStack.EMPTY;
    private CompoundTag d;
    private GuiGraphics g;
    private Kind source;
    private long confirmedFare=-1;
    public Journal(int page) {
        super(Component.literal("时之书 · 战忽局访客册"));
        this.tab=Math.floorMod(page,TABS.length);
        this.lastStep=ClientBridge.state.getInt("step");
        this.seenNotice=ClientBridge.state.getInt("noticeId");
        this.page=tab==0?Math.min(lastStep,Story.STEPS.size()-1):0;
    }
    public Journal(Kind kind) { this(4);source=kind; }
    @Override protected void init() {
        spread=width>=450?Math.min(162,width-W-24):0;
        tall=height>=258;
        offX=(width-W+spread)/2;offY=(height-H)/2+(tall?9:0);
        if (minecraft.level!=null && recipes.isEmpty()) {
            for (var r:minecraft.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
                if (!r.getId().getNamespace().equals(UnderneathTime.ID)) continue;
                var result=r.getResultItem(minecraft.level.registryAccess());
                if (!result.isEmpty()) recipes.add(new Craft(r,result));
            }
            recipes.sort(Comparator.comparing(c->c.recipe.getId().toString()));
            if (source!=null) {jumpMachine(source);source=null;}
        }
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if (noticeTicks>0) noticeTicks--;
        var snap=ClientBridge.state;
        if (seenNotice!=snap.getInt("noticeId")) {
            seenNotice=snap.getInt("noticeId");
            notifyUser(snap.getString("notice"));
        }
    }
    private void notifyUser(String s){notice=s;noticeTicks=58;}
    private void go(int t) {
        tab=t;page=t==0?Math.min(d.getInt("step"),Story.STEPS.size()-1):0;
        choice=0;sub=0;layer=0;noticeTicks=0;
    }
    private void jumpMachine(Kind k) {
        tab=4;sub=1;page=0;
        for(int i=0;i<Plans.all().size();i++) if (Plans.all().get(i).kind()==k) {page=i;return;}
        if (k.large()) {sub=2;page=LARGE.indexOf(k);return;}
        jump(item(k.id));
    }
    private void jump(Item i) {
        for(int n=0;n<recipes.size();n++) if (recipes.get(n).result.is(i)) {tab=4;sub=0;page=n;return;}
        for(int n=0;n<Plans.all().size();n++) if (Plans.all().get(n).result().is(i)) {tab=4;sub=1;page=n;return;}
        for(int n=0;n<Rites.ALL.size();n++) if (item(Rites.ALL.get(n).product())==i) {tab=5;sub=0;page=n;return;}
        var key=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i);
        String id=key==null?"":key.toString();
        if (id.startsWith("kubejs:mm_")) notifyUser("见任务书的七座观测站，或在 JEI 查多方块。");
        else if (id.startsWith("kubejs:astral_")) notifyUser("见星圃、魔法与农田任务，或用 JEI 查来源。");
        else if (id.startsWith("kubejs:line_")) notifyUser("见任务书的工业篇与第八章，或查 JEI。");
        else if (id.startsWith("utline:")) notifyUser("查 /ring 的三城货单与第八章始发站。");
        else if (net.minecraftforge.fml.ModList.get().isLoaded("jei")) notifyUser("此页未收录来源。请查 JEI、速查页或任务。");
        else notifyUser("此页未收录来源。请查速查页或主线手册。");
    }
    private boolean over(int x,int y,int w,int h){return hoverX>=x && hoverX<x+w && hoverY>=y && hoverY<y+h;}
    private void hit(int x,int y,int w,int h,Runnable r) {hits.add(new Hit(x,y,w,h,r));}
    private void btn(int x,int y,int w,int h,String title,boolean on,Runnable r) {
        boolean hot=over(x,y,w,h);
        button(g,x,y,w,h,title,on,hot);
        hit(x,y,w,h,r);
    }
    private void icon(ItemStack s,int x,int y,boolean link) {
        if (s.isEmpty()) return;
        g.renderItem(s,x,y);
        g.renderItemDecorations(font,s,x,y);
        if (over(x-1,y-1,18,18)) {
            hovered=s;
            if (link) g.renderOutline(x-1,y-1,18,18,GOLD);
        }
        if (link) hit(x-1,y-1,18,18,()->jump(s.getItem()));
    }
    private void icon(String id,int x,int y) { icon(new ItemStack(item(id)),x,y,true); }
    private void head(String title,String side) {
        text(g,trim(title,190),13,51,GOLD);
        right(g,side,301,51,MUTED);
        g.fill(13,63,301,64,LINE);
        gem(g,157,63,COPPER);
    }
    private void move(int delta) {
        page=Math.floorMod(page+delta,Math.max(1,total));
        layer=0;choice=0;
    }
    private void pager(int n) {
        total=Math.max(1,n);
        btn(12,193,38,17,"‹ 上页",false,()->move(-1));
        btn(264,193,38,17,"下页 ›",false,()->move(1));
        center(g,(page+1)+" / "+total,157,198,MUTED);
    }
    private void request(int op,int index) {Relay.request(op,index);}
    private static final ResourceLocation TIES=Ink.page("tabs"),SPINE=Ink.page("binding"),GILT=Ink.page("frame");
    private static final List<String> CHAPTERS=Story.STEPS.stream().map(Story.Step::chapter).distinct().toList();
    private static final String[] LINES={"时之书","须臾之库","群星航道","等价之物","群星工坊","四方共鸣","观星者","钟声往事","契约之印"};
    private static final String[] CAPTIONS={"翻阅旧日的星图","将明日存于昨日","群星自有归处","万物皆有时价","万象凝结成形","静候引物归位","循星而行","沿旧地寻找回声","让时钟记住你"};
    private static final int[] PLATES={0,1,4,3,3,2,5,7,6}, STORY_ART={1,2,3,4,7,6,5};
    private int spread;
    private boolean tall;
    private void pages() {
        // A narrow game viewport collapses the illustrated flyleaf, never the controls.
        int bound=-spread;
        g.fill(bound-4,1,W+5,H+7,0x6602030c);
        box(g,bound-4,-4,W+8+spread,H+9,0xff5a4a3e,0xff243562);
        g.renderOutline(bound-3,-3,W+6+spread,H+7,0xffb29363);
        g.fill(bound,-1,W,H+3,0xff967654);
        g.fill(bound,0,W,H+2,0xfff3dfbc);
        if (spread>0) {
            vellum(g,-spread,0,spread,H);
            flyleaf();
        }
        panel(g,0,0,W,H);
        if (spread>0) picture(g,SPINE,-10,-2,16,224);
        boolean signed=d.getInt("role")!=0;
        if (tall) {
            for(int t=0;t<TABS.length;t++) {
                int target=t,xx=10+t*33;
                boolean hot=over(xx,-22,31,45),on=t==tab;
                int yy=hot?-24:on?-19:-22;
                if(on || hot) light(g,xx+16,0,28,on?MINT:GOLD,.58f,false);
                graphic(g,TIES,xx,yy,32,48,t*64,on||hot?96:0,64,96,576,192);
                seal(g,xx+9,yy+9,15,t);
                center(g,TABS[t],xx+16,yy+28,on||hot?GOLD:WHITE);
                hit(xx,-22,31,45,()->go(target));
                if(hot)tooltip=(t+1)+"  ·  "+LINES[t];
            }
        } else {
            for(int t=0;t<TABS.length;t++){
                int target=t;
                btn(10+t*33,25,30,17,TABS[t],tab==t,()->go(target));
            }
        }
        int y=tall?32:10;
        seal(g,11,y-3,14,8);
        text(g,"时空深渊  ·  第十三刻",29,y,GOLD);
        right(g,signed?TimeLedger.display(d.getLong("balance")):"未签约",276,y,signed?MINT:MUTED);
        btn(286,y-3,17,14,"×",false,this::onClose);
        if(tall)g.fill(12,45,302,46,0x705770a3);
    }
    private void flyleaf() {
        int cx=-spread/2-3;
        int cursor=d.getInt("step");
        boolean signed=d.getInt("role")!=0, onStory=tab==0 && signed;
        int pos=Math.max(0,Math.min(onStory?page:cursor,Story.STEPS.size()-1));
        int chapter=CHAPTERS.indexOf(Story.STEPS.get(pos).chapter());
        boolean entry=!signed && tab!=4 && tab!=5 && tab!=8;
        int plate=entry?0:onStory?STORY_ART[Math.min(chapter,STORY_ART.length-1)]:PLATES[tab];
        int size=Math.min(spread-25,120);
        int top=25+(120-size)/2;
        String title=entry?"时之书":onStory?"卷 "+(chapter+1)+"  ·  "+CHAPTERS.get(chapter):LINES[tab];
        center(g,trim(title,spread-23),cx,11,INK);
        miniature(g,cx-size/2,top,size,plate);
        picture(g,GILT,cx-size/2-1,top-1,size+2,size+2);
        int[] sx={64,49,63,59,54,93,64,77},sy={41,13,42,48,38,43,54,48};
        light(g,cx-size/2+sx[plate]*size/128,top+sy[plate]*size/128,17,
              plate==1||plate==3||plate==7?GOLD:MINT,.57f+.33f*(float)Math.sin(now()*Math.PI*.5),true);
        String caption=entry?"你寻求力量":onStory?Story.STEPS.get(pos).title():CAPTIONS[tab];
        center(g,trim(caption,spread-20),cx,152,INK);
        if (!signed) {
            center(g,entry?"而我会赠予你知识":"星图尚未展开",cx,166,RUST);
            picture(g,DIVIDER,cx-49,183,98,20);
            return;
        }
        int traversed=0;
        int grid=spread-38;
        int[] dy={1,-5,1,6,0,-5,-2};
        int lastX=cx-grid/2, lastY=185;
        for(int i=0;i<CHAPTERS.size();i++) {
            int j=i,target=traversed;
            while (traversed<Story.STEPS.size() && Story.STEPS.get(traversed).chapter().equals(CHAPTERS.get(i))) traversed++;
            int x=cx-grid/2+i*grid/(CHAPTERS.size()-1),y=184+dy[i%dy.length];
            boolean done=cursor>=traversed,hot=over(x-6,y-6,13,13);
            if (i>0) line(g,lastX,lastY,x,y,done?0xff3e6494:0xff937858);
            lastX=x;lastY=y;
            if(i==chapter || hot) {
                light(g,x,y,15,0xff4b6595,.85f,false);
                g.renderOutline(x-5,y-5,11,11,INK);
            }
            gem(g,x,y,done?0xff2283ae:i==chapter?RUST:0xff937450);
            if(hot) tooltip="卷 "+(i+1)+"  ·  "+CHAPTERS.get(i)+"  "+(done?"已完成":target<=cursor?"进行中":"预览");
            hit(x-6,y-6,13,13,()->{go(0);page=target;});
        }
        center(g,Math.min(cursor,Story.STEPS.size())+" / "+Story.STEPS.size()+"  ·  章节",cx,201,INK);
    }
    @Override public void render(GuiGraphics graphics,int x,int y,float partialTick) {
        vault(graphics,width,height);
        g=graphics;hoverX=x-offX;hoverY=y-offY;
        d=ClientBridge.state;
        hits.clear(); hovered=ItemStack.EMPTY;tooltip=null;total=1;
        g.pose().pushPose();
        g.pose().translate(offX,offY,0);
        pages();
        if (d.getBoolean("adrift")) adrift();
        else if (d.getInt("role")==0 && tab!=4 && tab!=5 && tab!=8) intro();
        else switch(tab) {
            case 0->journal();case 1->bank();case 2->travel();case 3->market();case 4->atlas();
            case 5->rites();case 6->sky();case 7->memories();case 8->settings();
        }
        if (noticeTicks>0) {
            g.pose().pushPose();g.pose().translate(0,0,190);
            box(g,50,192,214,19,COPPER,NAVY);
            center(g,trim(notice,208),157,198,GOLD);
            g.pose().popPose();
        }
        g.pose().popPose();
        if (!hovered.isEmpty()) g.renderTooltip(font,hovered,x,y);
        else if (tooltip!=null) g.renderTooltip(font,font.split(Component.literal(tooltip),180),x,y);
        super.render(graphics,x,y,partialTick);
    }
    private void adrift() {
        head("钟声之间","灵魂离体");
        center(g,"时钟归零。这里的三十秒属于你自己。",157,94,WHITE);
        center(g,"自动回归还剩 "+d.getInt("driftLeft")+" 秒",157,115,MINT);
        btn(80,147,154,21,"立即回到肉身  +10分",true,()->request(Relay.RESCUE,0));
    }
    private void intro() {
        head("选择一种身份","仅能签约一次");
        if (choice>0) {
            int role=choice;
            center(g,ROLES[role-1][0],157,80,GOLD);
            center(g,ROLES[role-1][1],157,98,MINT);
            para(g,ROLES[role-1][2],38,118,238,MUTED,3);
            center(g,"签约后时钟开始运行。离线期间不计时。",157,159,WHITE);
            btn(51,183,93,19,"再看看",false,()->choice=0);
            btn(165,183,95,19,"登记身份",true,()->request(Relay.SIGN,role));
            return;
        }
        for(int i=0;i<3;i++) {
            int yy=69+46*i,role=i+1;
            boolean hot=over(12,yy,290,42);
            g.fillGradient(12,yy,302,yy+42,hot?0xdf354c79:0xcb202d50,0x96141c3b);
            g.renderOutline(12,yy,290,42,hot?GOLD:LINE);
            light(g,32,yy+21,21,i==0?MINT:i==1?GOLD:RED,hot?.88f:.39f,false);
            seal(g,20,yy+9,24,i+9);
            text(g,ROLES[i][0],51,yy+6,i==0?MINT:i==1?GOLD:RED);
            text(g,ROLES[i][1],96,yy+6,WHITE);
            para(g,ROLES[i][2],51,yy+18,244,MUTED,2);
            hit(12,yy,290,42,()->choice=role);
        }
    }
    private void journal() {
        int n=Story.STEPS.size(),cursor=d.getInt("step");
        if (lastStep!=cursor && page==lastStep) page=Math.min(cursor,n-1);
        lastStep=cursor;
        page=Math.min(page,n-1);
        var step=Story.STEPS.get(page);
        if (page==n-1 && cursor>=n-1) {endings();return;}
        head(step.chapter(),"第 "+(page+1)+" 页 · "+(page<cursor?"已完成":page==cursor?"进行中":"预览"));
        bar(g,13,69,288,5,cursor,n,GOLD);
        light(g,27,95,27,MINT,.42f,false);
        box(g,14,82,26,26,COPPER,DARK);
        icon(step.icon(),19,87);
        text(g,step.title(),47,83,WHITE);
        text(g,Story.has(d,step.flag())?"已留下记录":"等待你亲自完成",47,98,MINT);
        btn(230,84,70,18,"查制作方法",false,()->jump(item(step.icon())));
        para(g,step.text(),15,117,283,WHITE,4);
        g.fillGradient(13,166,301,188,0xd924365f,0xe0111834);
        g.renderOutline(13,166,288,22,LINE);
        text(g,"完成后",20,173,MUTED);
        icon(new ItemStack(item(step.item()),step.count()),63,169,true);
        text(g,trim(item(step.item()).getDescription().getString()+" × "+step.count(),126),84,173,MINT);
        if (step.credit()>0) right(g,"+"+words(step.credit()),292,173,GOLD);
        pager(n);
        btn(61,193,51,17,"当前",true,()->page=Math.min(n-1,cursor));
        btn(199,193,55,17,"下一章",false,()->{
            int pos=page+1;
            while(pos<n && Story.STEPS.get(pos).chapter().equals(step.chapter())) pos++;
            page=pos%n;
        });
    }
    private void endings() {
        int active=d.getInt("ending");
        head("写在钟面的背后",active==0?"只能选择一次":"档案已封存");
        for(int i=1;i<=3;i++) {
            int index=i;
            if (active==0 || active==i) btn(14+96*(i-1),72,93,18,Story.ENDINGS[i],active==i || choice==i,()->choice=index);
        }
        int selected=active==0?choice:active;
        para(g,Story.END_TEXT[selected],18,105,277,WHITE,5);
        if (active==0 && selected>0) btn(89,162,136,19,"写下这个结局",true,()->request(Relay.ENDING,selected));
        if (active>0) center(g,"时之书完结  ·  愿钟声长鸣",157,163,GOLD);
        pager(Story.STEPS.size());
    }
    private void bank() {
        head("时间银行","存款不计入死亡损失");
        text(g,"存款  "+words(d.getLong("bank")),14,70,MINT);
        String[] amt={"10 分","1 时","6 时","1 天"};
        for(int i=0;i<4;i++) {
            int k=i;
            btn(13+73*i,86,69,16,"存 "+amt[i],false,()->request(Relay.BANK,k));
            btn(13+73*i,105,69,16,"取 "+amt[i],true,()->request(Relay.BANK,k+4));
        }
        for (int i=0;i<2;i++) {
            boolean death=i==0;
            String key=death?"deathPolicy":"lifePolicy";
            int k=i+8,x=13+147*i;
            g.fillGradient(x,128,x+141,208,0xd82a3863,0x900b122e);
            g.renderOutline(x,128,141,80,LINE);
            seal(g,x+115,131,15,death?9:18);
            text(g,death?"死亡保险":"时尽保险",x+7,135,GOLD);
            para(g,death?"死亡损失超过保费两倍时全部赔付一次。下次保费加半。":"生命归零时，免去离体并补充 30 分钟。单次生效。",x+7,149,127,MUTED,3);
            boolean insured=d.getBoolean(key);
            btn(x+6,186,129,17,insured?"已承保":"投保  "+words(death?TimeLedger.premium(d):3600),insured,()->{if(!insured)request(Relay.BANK,k);});
        }
    }
    private void travel() {
        String[] names={"零世界 · 初始落点","时砂矿港  13 / 364","白陶城  -134 / 189","四相环城  543 / 271","折返上一站","私人坐标锚"};
        head("三界航线","身上须留一秒");
        for (int i=0;i<6;i++) {
            int y=69+i*21,k=i;
            String lock=Transit.lock(d,i);
            long cost=d.getLong("fare"+i);
            if (choice==i+1 && confirmedFare!=cost) choice=0;
            boolean ok=lock.isBlank() && d.getLong("balance")>cost;
            g.fill(13,y,301,y+19,over(13,y,288,19)?0xcf354978:0x9f1b2749);
            seal(g,17,y+3,13,new int[]{2,1,16,15,18,6}[i]);
            text(g,names[i],34,y+5,ok?WHITE:MUTED);
            String label=lock.isBlank()?(cost==0?"免票":words(cost)):"未解锁";
            right(g,trim(label,95),238,y+5,ok?GOLD:RED);
            btn(243,y+1,57,17,choice==i+1?"确认":"前往",ok,()->{
                if (!ok) {notifyUser(lock.isBlank()?"时间不足，请在回收页续命。":lock);return;}
                if (choice==k+1 && confirmedFare==cost) {Relay.requestTrip(k,cost);choice=0;}
                  else {choice=k+1;confirmedFare=cost;}
            });
            if (over(13,y,288,19)) tooltip=lock.isBlank()?switch(k) {
                case 1->"一世界按次传送，每次 180 秒。";
                case 2->"二世界本地每格 3 秒。跨界按原站牌价 6 小时。";
                case 3->"三世界本地每格 10 秒。跨界费 12 小时。";
                case 4->Transit.format(d,"last");case 5->Transit.format(d,"home");
                default->"不收费。若从下界或末地迷路，可以返回初始点。";
            }:lock;
        }
        text(g,trim(d.contains("graveDim")?"回声  "+Transit.format(d,"grave"):"点两次确认。保护结束后 /enter 三分钟内免票。",288),14,200,MUTED);
    }
    private void market() {
        int tier=Market.tier(d);
        head("流动回收站","可回收 "+words(Market.quota(d)));
        String[] tiers={"简易","初级","中级","高级"};
        for(int i=0;i<4;i++) {
            int key=i;
            btn(13+i*73,69,69,16,tiers[i]+(i>tier?" · 锁":""),page==i,()->page=key);
        }
        total=4;
        for(int i=0;i<4;i++) {
            int index=page*4+i,y=89+i*23;
            var lot=Market.LOTS[index];
            int stock=Market.count(minecraft.player,lot);
            icon(new ItemStack(lot.icon()),17,y+1,false);
            text(g,lot.name()+" × "+lot.count(),41,y+5,WHITE);
            text(g,"持有 "+stock,128,y+5,stock<lot.count()?MUTED:MINT);
            right(g,"+"+words(lot.worth()),243,y+5,GOLD);
            btn(250,y,50,18,"卖一批",tier>=page,()->{
                if (tier<page) notifyUser("需要先解锁本页。");
                else if (stock<lot.count()) notifyUser("材料不足，或带有额外数据。");
                else if (Market.quota(d)<lot.worth()) notifyUser("本次回收超出额度。");
                else request(Relay.SELL,index);
            });
        }
        bar(g,13,183,288,5,Market.quota(d),Market.cap(d),MINT);
        text(g,new String[]{"额度在线恢复。命名或有数据的物品不回收。","解锁条件  到达下界或取得空间合金","解锁条件  到达二世界","解锁条件  到达三世界"}[page],14,195,MUTED);
    }
    public static String planDescription(Plans.Plan plan) {
        return plan.first().getHoverName().getString()+" ×"+plan.ac()+(plan.bc()>0?" + "+plan.second().getHoverName().getString()+" ×"+plan.bc():"")+
                " → "+plan.result().getHoverName().getString()+" ×"+plan.count()+(plan.kind().modeCount()>1?" · "+plan.kind().modeName(plan.mode()):"");
    }
    private void atlas() {
        for (int i=0;i<4;i++) {
            int key=i;
            btn(13+73*i,48,69,16,new String[]{"工作台","机加工","多方块","速查"}[i],i==sub,()->{sub=key;page=0;layer=0;});
        }
        switch(sub) {
            case 0->craft();case 1->machine();case 2->frame();case 3->notes();
        }
    }
    private void craft() {
        if (recipes.isEmpty()) {text(g,"还没有同步工作台配方。",14,89,MUTED);return;}
        page=Math.floorMod(page,recipes.size());
        Craft rec=recipes.get(page);
        ItemStack result=rec.result;
        text(g,trim(result.getHoverName().getString()+" ×"+result.getCount(),198),13,71,GOLD);
        boolean shaped=rec.recipe instanceof ShapedRecipe;
        int w=shaped?((ShapedRecipe)rec.recipe).getWidth():3;
        right(g,shaped?"有序合成":"无序合成",301,71,MUTED);
        List<Ingredient> entries=rec.recipe.getIngredients();
        for (int i=0;i<9;i++) {
            int x=17+i%3*20, y=88+i/3*20;
            box(g,x,y,20,20,LINE,DARK);
            int index=i/3*w+i%3;
            if (i%3>=w || index>=entries.size()) continue;
            var variants=entries.get(index).getItems();
            if (variants.length>0) icon(variants[(minecraft.player.tickCount/30)%variants.length],x+2,y+2,true);
        }
        center(g,"→",91,113,GOLD);box(g,107,105,26,26,COPPER,NAVY);icon(result,112,110,false);
        var key=ForgeRegistries.ITEMS.getKey(result.getItem());
        String tip="tip.underneathtime."+key.getPath();
        String msg=net.minecraft.client.resources.language.I18n.exists(tip)?net.minecraft.client.resources.language.I18n.get(tip).replace('|',' '):
            "将鼠标放在图标上查看说明。点材料追溯来源。下方图标条可以快速翻页。";
        para(g,msg,144,88,155,MUTED,5);
        carousel(recipes.size(),n->recipes.get(n).result);
        pager(recipes.size());
    }
    private void carousel(int count,IntFunction<ItemStack> get) {
        int first=Math.max(0,Math.min(page-6,count-13));
        for (int i=0;i<13 && i+first<count;i++) {
            int index=i+first,x=15+i*22;
            box(g,x,159,20,22,index==page?GOLD:LINE,index==page?SLATE:DARK);
            icon(get.apply(index),x+2,162,false);
            hit(x,159,20,22,()->page=index);
        }
    }
    private void machine() {
        var p=Plans.all().get(page);
        text(g,p.kind().name,14,72,GOLD);
        if (p.kind().large()) btn(220,68,80,17,"查看结构",true,()->{sub=2;page=LARGE.indexOf(p.kind());layer=0;});
        else right(g,p.kind().modeName(p.mode()),300,72,MUTED);
        icon(new ItemStack(item(p.kind().id)),15,92,true);
        icon(p.first(),63,92,true);
        if (p.bc()>0) {text(g,"+",84,96,MUTED);icon(p.second(),96,92,true);}
        text(g,"→",127,96,GOLD);
        icon(p.result(),149,92,true);
        text(g,trim(p.result().getHoverName().getString()+" × "+p.count(),125),172,96,WHITE);
        text(g,compact(p.mb())+" mB   +   "+compact(p.fe())+" FE     /     "+p.ticks()/20+" 秒",15,119,MINT);
        text(g,p.kind()==Kind.PARADOX_FURNACE?"清空出料格。两成概率只产出 3 个铁粒。":"库存达到整批用量后启动，完成时扣料。",15,135,MUTED);
        carousel(Plans.all().size(),n->Plans.all().get(n).result());
        pager(Plans.all().size());
    }
    private void frame() {
        Kind k=LARGE.get(page);
        List<Frames.Cell> cells=Frames.pattern(k);
        int top=cells.stream().mapToInt(Frames.Cell::y).max().orElse(0);
        int y=layer-1;
        text(g,k.name+"  ·  Y"+(y<0?"":"+")+y,14,71,GOLD);
        btn(203,68,46,16,"下一层",false,()->layer=Math.floorMod(layer-1,top+2));
        btn(254,68,46,16,"上一层",false,()->layer=(layer+1)%(top+2));
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) box(g,14+(x+2)*19,89+(z+2)*19,19,19,LINE,DARK);
        Map<Block,Integer> bill=new LinkedHashMap<>();
        for(var c:cells) {
            bill.merge(c.block().get(),1,Integer::sum);
            if (c.y()==y) icon(new ItemStack(c.block().get()),16+(c.x()+2)*19,91+(c.z()+2)*19,true);
        }
        if (y==0) icon(k.id,54,129);
        text(g,"上北下南，控制器位于零层中心。",117,91,MUTED);
        int n=0;
        for(var entry:bill.entrySet()) {
            text(g,entry.getKey().getName().getString(),118,106+12*n,WHITE);
            right(g,"× "+entry.getValue(),295,106+12*n,MINT);n++;
        }
        btn(115,169,184,16,"追踪控制器合成",true,()->jump(item(k.id)));
        pager(LARGE.size());
    }
    private static final String[][] HELP={
        {"能源与管道","集时器面向所有相邻设备输出流体。燃机向相邻机器输出 FE。两种资源共用双相导管，一次最多流经 64 根。也可以用通用管道抽取。","空桶右击装 1000 mB。燃机液槽上限 10000 mB，选择增压或过载才会消耗液体。库存不足时机器保留进度。红石信号会停机。"},
        {"机器与自动化","漏斗可送入有效原料，自动取物只取右格。拆除机器前请排空液体并用完电量。时空商店在绑定者在线时接收其已解锁的回收物。","跨界收发台打通自己的八条私人频道。发送与接收各用 360 mB、4800 FE。每条频道只存一叠，设备拆除不会丢邮件。"},
        {"随身时间","时间同步器左放可损耗装备，右放沙漏或手表。切换解绑模式可取回容器。修复模式用一份时之砂恢复 256 耐久。","手持绑定工具输入 /ut charge 充能，/ut boost 开关急迫，/ut uncharge 取出。刻盘装备有自己的装配界面，潜行右击打开。"},
        {"刻盘装配","左击模块安装，再点两槽换位，右击拆卸。左到右结算。复制继承副作用，断尾再生只复写前一项的约三分之一正收益，循环重放前序。","稳定可解决冲突和热负荷。反转把热量变为动力。强化砍去一半槽数，提升单槽威力。磨损用刻盘基板修复。"},
        {"灵魂与回声","未受保护的死亡可能损失时间。人类对手可以夺取损失，环境死亡允许你找到回声取回一半。请预先在银行投保。","时间归零会离体，半分钟后回到原处并获十分钟。输入 /ut return 可立即回来。用 /ut t 玩家 10m 向别人转账。"},
        {"空间站的旧地图","一世界的时砂矿港是新建。二世界白陶城与三世界四相环城参考矿港旧牌、快照和小地图重建，无法辨认的内部留给了故事。","用指引牌前往三世界地标。寻找东门的踏板、空间站会议室与沙庭东农庄。早年四笔可追溯的成交价保存在商店。"},
        {"裂隙与试炼","在三座主城外至少 112 格的平坦露天实地，主手裂隙钥匙，副手对应封印。简单及以上难度。多人可协作，胜利时请在目标 48 格内。","红色是即将被击中的区域，蓝色是安全区，金色轨道须横向移出。守门者不会改写地形。第一次击败可获得下一段旅费。"},
        {"星穹观测台","在时流祭坛四向两格处摆好时砂基座。手持星砂嵌板，蓝光指示天球还缺的嵌板，金光表示就位。粒子调至最少时装饰隐藏。","以祭坛方块为原点，东西各六格再向上五格，南北各六格再向下一格。四块嵌板拼成金环。天球只作装饰，普通仪式照常进行。"},
        {"各地特产","在主世界地底寻找时砂矿与深层时隙晶。天空有时会下起时间碎片。成熟的时隙花可摘花瓣，用骨粉催熟。制图师偶尔也收集时间。","末地虚空矿、紫颂果和主世界地牢都有研究价值。回溯罗盘绑定后放在背包即可，致命时花一小时回到落点。宿命怀表只能回拨自身。"}
    };
    private void notes() {
        var note=HELP[page];text(g,note[0],14,73,GOLD);
        para(g,note[1],14,92,284,WHITE,4);
        para(g,note[2],14,140,284,MUTED,4);pager(HELP.length);
    }
    private void rites() {
        var r=Rites.ALL.get(page);
        head("仪式  ·  "+r.name(),Celestial.SIGNS[r.aspect()]+"  /  "+words(r.cost()));
        int x=66,y=124;
        light(g,x,y,61,r.aspect()==0?GOLD:r.aspect()==1?MINT:0xffb092fc,.57f,false);
        rotate(g,RITE,x,y,112,now()*3f);
        for(int i=0;i<4;i++) {
            int a=x+new int[]{0,40,0,-40}[i],b=y+new int[]{-40,0,40,0}[i];
            line(g,x,y,a,b,COPPER);
            box(g,a-11,b-11,23,23,LINE,DARK);
            icon(r.ring()[i],a-8,b-8);
        }
        box(g,x-12,y-12,25,25,GOLD,NAVY);icon(r.focus(),x-8,y-8);
        icon(new ItemStack(item(r.product()),r.count()),136,72,false);
        text(g,trim(item(r.product()).getDescription().getString()+" × "+r.count(),139),157,76,MINT);
        text(g,trim("主手  "+item(r.focus()).getDescription().getString(),164),135,98,GOLD);
        para(g,"祭坛在正中。每个方向隔一格放时砂基座。四份材料顺序随意，最后手持引物点祭坛。",135,115,166,WHITE,4);
        String study=Story.has(d,Celestial.KEYS[r.aspect()])?"已观测":"未观测";
        int cost=d.getInt("aspect")==r.aspect()+1?r.cost()*3/4:r.cost();
        text(g,study+"  ·  实付 "+words(cost),135,163,MUTED);
        pager(Rites.ALL.size());
    }
    private void sky() {
        int index=d.getInt("study");
        if (index<0 || index>2) index=0;
        for(int i=0;i<3;i++) {
            int n=i;
            btn(13+97*i,48,94,17,(Story.has(d,Celestial.KEYS[i])?"◆ ":"◇ ")+Celestial.SIGNS[i],index==i,()->request(Relay.TUNE,n));
        }
        int cx=73,cy=131;
        light(g,cx,cy,65,index==0?GOLD:index==1?MINT:0xffb092fc,.71f,false);
        picture(g,DIAL,cx-64,cy-64,128,128);
        for(int i=2;i>=0;i--) {
            int radius=25+15*i;
            int wanted=Celestial.target(index,i);
            int angle=d.getInt("dial"+i);
            double a=Math.PI*angle/6,b=Math.PI*wanted/6;
            int xx=cx+(int)Math.round(radius*Math.sin(a)),yy=cy-(int)Math.round(radius*Math.cos(a));
            int tx=cx+(int)Math.round(radius*Math.sin(b)),ty=cy-(int)Math.round(radius*Math.cos(b));
            g.renderOutline(tx-4,ty-4,9,9,GOLD);
            light(g,xx,yy,14,MINT,.91f,true);
            gem(g,xx,yy,angle==wanted?WHITE:MINT);
            int k=i,y=94+21*i;
            text(g,new String[]{"内","中","外"}[i],146,y+4,MUTED);
            btn(163,y,22,16,"−",false,()->request(Relay.TUNE,4+k*2));
            center(g,angle+"  /  "+wanted,217,y+4,angle==wanted?MINT:GOLD);
            btn(248,y,22,16,"+",false,()->request(Relay.TUNE,3+k*2));
            text(g,angle==wanted?"合":"偏",279,y+4,angle==wanted?MINT:MUTED);
        }
        icon("astrolabe",cx-8,cy-8);
        boolean visible=d.getBoolean("visible"+index);
        text(g,Celestial.CONDITIONS[index],146,75,visible?MINT:RED);
        right(g,visible?"可见":"不可见",298,75,visible?MINT:RED);
        btn(145,162,73,19,"记录星象",true,()->request(Relay.TUNE,9));
        btn(225,162,73,19,"切换同调",d.getInt("aspect")==index+1,()->request(Relay.TUNE,10));
        center(g,"手持星盘操作  ·  三环对齐后记录  ·  同调减免 25% 仪式费",157,197,MUTED);
    }
    private void memories() {
        int known=(int)Story.MEMORIES.stream().filter(m->Story.has(d,m.key())).count();
        head("旧日手记",known+" / "+Story.MEMORIES.size());
        for (int j=0;j<4;j++) {
            int n=page*4+j;
            if (n>=Story.MEMORIES.size()) break;
            var m=Story.MEMORIES.get(n);
            int y=68+j*30;
            boolean done=Story.has(d,m.key());
            seal(g,14,y,12,done?8:7);
            text(g,m.name(),31,y+2,done?MINT:GOLD);
            text(g,trim(m.clue(),277),15,y+15,MUTED);
            right(g,"+"+words(m.time()),298,y+2,done?MINT:WHITE);
        }
        pager((Story.MEMORIES.size()+3)/4);
    }
    private void settings() {
        head("时钟与契约",TimeLedger.ROLES[d.getInt("role")]);
        String[] hud={"左上","居中","右上","隐藏"};
        for(int i=0;i<4;i++) {int m=i;btn(13+i*73,71,69,16,hud[i],d.getInt("hud")==i,()->request(Relay.HUD,m));}
        text(g,"在线  "+words(d.getLong("played")),14,97,MINT);
        right(g,"最高  "+words(d.getLong("record")),300,97,GOLD);
        text(g,"挖石  "+d.getInt("mined")+"     击杀  "+d.getInt("kills"),14,112,WHITE);
        text(g,"快捷键  "+ClientBridge.BOOK.getTranslatedKeyMessage().getString()+"  /  指令  /ut",14,127,MUTED);
        if (d.getInt("protection")>0) para(g,"/skipprotect 可提前结束保护，随后三分钟内使用 /enter 免票。",14,143,285,MUTED,2);
        else if (d.getInt("role")==2) para(g,"持续挑战 2 / 50 / 300 小时  ·  挖矿一千、一万、五万次。存活奖励和财富挑战自动结算。",14,143,285,MUTED,3);
        else para(g,"绑定工具才能使用下方三项。装配刻盘的存取请直接潜行右击武器。",14,143,285,MUTED,3);
        for(int i=0;i<3;i++) {
            int k=i;
            btn(13+97*i,185,93,19,new String[]{"开关加速","充能","取回"}[i],false,()->request(Relay.BOOST,k));
        }
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if (button==0) {
            for (int i=hits.size()-1;i>=0;i--) {
                Hit h=hits.get(i);
                if (!h.inside((int)x-offX,(int)y-offY)) continue;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK,.93F));
                h.action.run();return true;
            }
        }
        if (button==1 && (tab==4 || tab==5)) {go(0); return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta) {
        if (total>1) {move(delta>0?-1:1);return true;}
        return super.mouseScrolled(x,y,delta);
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (key==GLFW.GLFW_KEY_LEFT || key==GLFW.GLFW_KEY_RIGHT) {if (total>1) move(key==GLFW.GLFW_KEY_LEFT?-1:1);return true;}
        if (key>=GLFW.GLFW_KEY_1 && key<=GLFW.GLFW_KEY_9) {go(key-GLFW.GLFW_KEY_1);return true;}
        if (ClientBridge.BOOK.matches(key,scan) || minecraft.options.keyInventory.matches(key,scan)) {onClose();return true;}
        return super.keyPressed(key,scan,mods);
    }
}
