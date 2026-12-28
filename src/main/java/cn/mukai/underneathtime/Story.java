package cn.mukai.underneathtime;

import cn.mukai.underneathtime.magic.Celestial;
import net.minecraft.advancements.Advancement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static cn.mukai.underneathtime.TimeLedger.*;
import static cn.mukai.underneathtime.UnderneathTime.*;

public final class Story {
    public record Step(String chapter,String flag,String icon,String title,String text,int credit,String item,int count) {}
    private static List<Step> load() {
        List<Step> steps=new ArrayList<>();
        try (var r=new BufferedReader(new InputStreamReader(Objects.requireNonNull(Story.class.getResourceAsStream("/underneathtime/chronicle.txt")),StandardCharsets.UTF_8))) {
            String line;
            while ((line=r.readLine())!=null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f=line.split("[|]",-1);
                if (f.length!=8) throw new IOException("Invalid campaign entry: "+line);
                steps.add(new Step(f[0],f[1],f[2],f[3],f[4],Integer.parseInt(f[5]),f[6],Integer.parseInt(f[7])));
            }
        } catch(IOException e){ throw new UncheckedIOException(e); }
        return List.copyOf(steps);
    }
    public static final List<Step> STEPS=load();
    public static final String[] ENDINGS={"第十三刻","长明的观测台","没有末班车的夜","人人都有明天"};
    public static final String[] END_TEXT={
        "当钟声响到第十三下，站台上只剩下你和一封未署名的信。你打算把多出来的这一刻给谁？",
        "你把星核留在观测台，让自己的时钟永远停在黎明前一秒。生命不再自然流逝，死亡不扣时。交易和仪式仍照常计价。",
        "你把钟装进了列车。无论城市相距多远，从此你的所有航线免票。旧站每天都会有人回来，铃声仍旧响两次。",
        "你将多出来的一刻分成了三万六千份。每当你在线，十秒便有一分钟回到你的账户，可以转给下一位旅客。"
    };
    public record Memory(String key,String name,String clue,int time){}
    public static final List<Memory> MEMORIES=List.of(
        new Memory("old_plate","要不要踩呢","在四相环城的东门，找到那块金踏板。",7200),
        new Memory("old_station","空间站会议室","访问旧地图上 Y=13 的会议室。",7200),
        new Memory("old_balloon","黑紫伞下的矿车","在沙庭东农庄寻找旧时的遮阳棚。",7200),
        new Memory("free_pass","三分钟之约","在保护期结束后三分钟内免票进入二世界。",3600),
        new Memory("rhythm","六声赋格","每秒轻敲一次节拍器，连续六次。",1800),
        new Memory("petal","一指流砂","在时隙花盛开时采一片花瓣并使用。",1800),
        new Memory("lucky","八分之一","不用精准采集挖出时间钻石。",3600),
        new Memory("insured","别怕，来得及","让时间银行赔付一次保险。",3600),
        new Memory("reclaim","走过自己的墓碑","抵达上一处死亡回声。",1800),
        new Memory("rewind","复写昨日","用宿命怀表重现一次状态。",3600),
        new Memory("last_chance","比死亡快一秒","被回溯罗盘拯救。",7200),
        new Memory("turbo","一秒的火焰","让燃机用时间加速燃烧。",1800),
        new Memory("binding","随身的发条","在同步器给一件工具绑定时间容器。",1800),
        new Memory("parcel","向昨天寄信","完成一次跨界收发台接收。",7200),
        new Memory("paradox_loss","为什么是铁粒","亲眼见证一次悖论熔炼的失败。",1800),
        new Memory("field_0","快于春天","使星辉时钟座加速邻近机械或农田。",3600),
        new Memory("field_1","雪落无声","使星辉时钟座进入时停模式。",3600),
        new Memory("field_2","不落的星","启动星辉时钟座庇护领域。",3600),
        new Memory("soar","比天空更远","装备时空之翼并飞行。",86400),
        new Memory("awaken","再见，零世界","以觉醒者身份逃出零世界。",10800)
    );
    public static boolean has(CompoundTag d,String name) {return d.getBoolean("f_"+name);}
    private static void advance(ServerPlayer p,String path) {
        Advancement a=p.serverLevel().getServer().getAdvancements().getAdvancement(id(path));
        if (a!=null && !p.getAdvancements().getOrStartProgress(a).isDone()) p.getAdvancements().award(a,"sealed");
    }
    public static void signal(ServerPlayer p,String name) {
        if (role(p)==0 || name==null || name.isEmpty()) return;
        var d=data(p);
        if (has(d,name)) return;
        d.putBoolean("f_"+name,true);
        for (var memory:MEMORIES) if (memory.key.equals(name)) {
            credit(p,memory.time);
            tell(p,"§d旧日手记 · "+memory.name+"  §7+"+words(memory.time));
            advance(p,"memory/"+name);
        }
    }
    private static void inspect(ServerPlayer p,ItemStack stack) {
        if (stack.isEmpty()) return;
        var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key!=null && key.getNamespace().equals(ID)) signal(p,key.getPath());
    }
    @SubscribeEvent public static void crafted(PlayerEvent.ItemCraftedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) inspect(p,e.getCrafting());
    }
    @SubscribeEvent public static void picked(PlayerEvent.ItemPickupEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) inspect(p,e.getStack());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void killed(LivingDeathEvent e) {
        if (e.getEntity() instanceof Enemy && e.getSource().getEntity() instanceof ServerPlayer p && isActive(p)) {
            var d=data(p);
            d.putInt("kills",d.getInt("kills")+1);
            if (d.getInt("kills")==3 && role(p)==3) tell(p,"§e考验完成。一世界航线已开放。");
        }
    }
    private static void challenge(ServerPlayer p,CompoundTag d,String flag,boolean ok,String label,long reward,String id,int count) {
        if (!ok || has(d,flag)) return;
        signal(p,flag);
        advance(p,"challenge/"+flag);
        credit(p,reward);
        if (count>0) give(p,item(id),count);
        tell(p,"§6挑战者 · "+label+" §7+"+words(reward));
    }
    public static void tick(ServerPlayer p) {
        var d=data(p);
        for (ItemStack s:p.getInventory().items) inspect(p,s);
        int i=d.getInt("step");
        if (i<0) return;
        if (i<STEPS.size()) {
            Step step=STEPS.get(i);
            if (has(d,step.flag)) {
                d.putInt("step",i+1);
                credit(p,step.credit);
                give(p,item(step.item),step.count);
                advance(p,"story/"+step.flag);
                p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP,SoundSource.PLAYERS,.7F,1.15F);
                if (i+1<STEPS.size()) {
                    Step next=STEPS.get(i+1);
                    if (!step.chapter.equals(next.chapter)) tell(p,"§6新章 · "+next.chapter);
                    p.displayClientMessage(Component.literal("§b✓ "+step.title+"   §f接下来  §e"+next.title+"  §7/ut"),true);
                } else tell(p,"§6"+ENDINGS[d.getInt("ending")]+" §7· 主线完结。所有工厂、仪式与旧日手记仍可继续。");
            }
        }
        if (p.isCreative()) return;
        if (d.getInt("ending")==3 && d.getLong("played")%10==0) credit(p,60);
        if (role(p)==2) {
            long t=d.getLong("played"),high=d.getLong("record");
            int n=d.getInt("mined");
            challenge(p,d,"survive1",t>=7200,"持续挑战 Ⅰ",3600,"",0);
            challenge(p,d,"survive2",t>=180000,"持续挑战 Ⅱ",432000,"",0);
            challenge(p,d,"survive3",t>=1080000,"持续挑战 Ⅲ",2592000,"eternity",1);
            challenge(p,d,"rich1",high>=259200,"生存保障 Ⅰ",0,"minecraft:diamond",15);
            challenge(p,d,"rich2",high>=2592000,"生存保障 Ⅱ",0,"minecraft:diamond",64);
            challenge(p,d,"rich3",high>=15552000,"生存保障 Ⅲ",0,"minecraft:diamond",128);
            challenge(p,d,"stone1",n>=1000,"矿产狂魔 Ⅰ",0,"minecraft:cooked_beef",64);
            challenge(p,d,"stone2",n>=10000,"矿产狂魔 Ⅱ",0,"minecraft:cooked_beef",192);
            challenge(p,d,"stone3",n>=50000,"矿产狂魔 Ⅲ",0,"minecraft:cooked_beef",384);
        }
    }
    public static void choose(ServerPlayer p,int ending) {
        var d=data(p);
        if (ending<1 || ending>3 || !isActive(p) || d.getInt("step")!=STEPS.size()-1 || d.getInt("ending")!=0) return;
        d.putInt("ending",ending);
        d.putBoolean("eternal",ending==1);
        signal(p,"ending");
        tell(p,"§e"+ENDINGS[ending]+" §r"+END_TEXT[ending]);
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,SoundSource.PLAYERS,.85f,1);
    }
}
