package cn.mukai.underneathtime;

import cn.mukai.underneathtime.gear.Gear;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.Locale;
import static cn.mukai.underneathtime.UnderneathTime.item;

/** 所有余额以整秒保存。交易预留最后一秒，只有生命时钟能把余额归零。 */
public final class TimeLedger {
    public static final String KEY = "UnderneathTime";
    public static final long LIMIT = 311_039_999_999L;
    public static final String[] ROLES = {"未签约","生存者","挑战者","觉醒者"};
    public static CompoundTag data(Player p) {
        CompoundTag tag = p.getPersistentData();
        if (!tag.contains(KEY, Tag.TAG_COMPOUND)) tag.put(KEY,new CompoundTag());
        return tag.getCompound(KEY);
    }
    public static boolean isActive(ServerPlayer p) { return role(p)>0 && balance(p)>0 && !data(p).getBoolean("adrift"); }
    public static boolean playing(ServerPlayer p) { return p.isAlive() && p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL; }
    public static long balance(ServerPlayer p) { return data(p).getLong("balance"); }
    public static int role(ServerPlayer p) { return data(p).getInt("role"); }
    public static boolean spend(ServerPlayer p,long seconds) {
        if (seconds<0 || balance(p)<=seconds || !isActive(p)) return false;
        CompoundTag d=data(p);
        d.putLong("balance",balance(p)-seconds);
        d.putLong("spent",Math.min(d.getLong("spent")+seconds,Long.MAX_VALUE/2));
        return true;
    }
    public static void credit(ServerPlayer p,long seconds) {
        if (seconds<=0 || role(p)==0) return;
        CompoundTag d=data(p);
        long time=Math.min(LIMIT,balance(p)+Math.min(seconds,LIMIT));
        d.putLong("balance",time);
        if (time>d.getLong("record")) d.putLong("record",time);
        if (d.getBoolean("adrift") && !d.getBoolean("relocating")) returnLife(p);
    }
    public static void tell(ServerPlayer p,String msg) {
        p.sendSystemMessage(Component.literal("§3◇ §r"+msg));
        var d=data(p);
        d.putInt("noticeId",d.getInt("noticeId")+1);
        d.putString("notice",msg);
    }
    public static String display(long s) {
        return String.format(Locale.ROOT,"%04d:%02d:%02d:%02d:%02d:%02d",s/31104000,(s/2592000)%12,(s/86400)%30,s/3600%24,s/60%60,s%60);
    }
    public static String words(long s) {
        if (s==0) return "0秒";
        long[] ticks={31104000,2592000,86400,3600,60,1};
        String[] labels={"年","月","天","时","分","秒"};
        StringBuilder b=new StringBuilder();
        for (int i=0;i<ticks.length;i++) if (s>=ticks[i]) { b.append(s/ticks[i]).append(labels[i]); s%=ticks[i]; }
        return b.toString();
    }
    public static void give(ServerPlayer p,Item item,int n) {
        if (item==Items.AIR || n<=0) return;
        while (n>0) {
            int count=Math.min(n,item.getMaxStackSize());
            ItemStack stack=new ItemStack(item,count);
            if (!p.getInventory().add(stack) && !stack.isEmpty()) p.drop(stack,false);
            n-=count;
        }
    }
    public static void sign(ServerPlayer p,int choice) {
        if (choice<1 || choice>3 || role(p)!=0 || p.isSpectator() || !p.isAlive()) return;
        CompoundTag d=data(p);
        d.putInt("role",choice);
        credit(p,choice==1?28800:choice==2?3600:1200);
        if (choice==1) {
            d.putInt("protection",10800);
            for (Item i:new Item[]{Items.IRON_HELMET,Items.IRON_CHESTPLATE,Items.IRON_LEGGINGS,Items.IRON_BOOTS,Items.IRON_SWORD,Items.IRON_AXE,Items.IRON_PICKAXE,Items.IRON_SHOVEL}) give(p,i,1);
            give(p,Items.BREAD,16);
        } else if (choice==2) {
            for (Item i:new Item[]{Items.STONE_SWORD,Items.STONE_AXE,Items.STONE_PICKAXE,Items.STONE_SHOVEL}) give(p,i,1);
        }
        Transit.save(d,"origin",p);
        tell(p,"§b"+ROLES[choice]+"§r 已在战忽局登记。右击时之书或输入 §e/ut§r 随时打开手册。");
        Story.signal(p,"sign");
        if (choice!=3) Transit.arrival(p,choice==2);
        else tell(p,"世界 0 的考验开始了。挖取 32 块石头或击败 3 只敌怪，再从时之书进入一世界。");
    }
    public static void endProtection(ServerPlayer p) {
        var d=data(p);
        if (d.getInt("protection")<=0) return;
        d.putInt("protection",0);
        d.putInt("pass",180);
        tell(p,"§e保护结束。三分钟内输入 /enter 免费前往二世界。");
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone ev) {
        var old=ev.getOriginal().getPersistentData();
        if (old.contains(KEY)) ev.getEntity().getPersistentData().put(KEY,old.getCompound(KEY).copy());
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        var d=data(p);
        if (!d.getBoolean("intro")) {
            give(p,item("liber"),1);
            d.putBoolean("intro",true);
        }
        if (role(p)==0) tell(p,"§6欢迎光临时空深渊。§r右击时之书，或输入 §b/ut §r选择开局。签约前时间静止。");
        else if (d.getBoolean("adrift")) tell(p,"§d你正停在钟声之间。输入 /ut return 返回肉身。");
        Relay.sync(p,-1);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        if (role(p)>0 && !p.getInventory().contains(new ItemStack(item("liber")))) give(p,item("liber"),1);
        if (data(p).contains("graveDim")) tell(p,"§7你的回声停在 "+Transit.format(data(p),"grave")+"。靠近它可取回部分损失。");
        Relay.sync(p,-1);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase!=TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p.tickCount%20!=0 || !p.isAlive()) return;
        CompoundTag d=data(p);
        if (role(p)==0) return;
        if (d.getBoolean("adrift")) {
            int left=d.getInt("driftLeft")-1;
            d.putInt("driftLeft",left);
            if (left<=0 || !p.isSpectator()) rebirth(p);
        } else if (playing(p)) {
            d.putLong("played",d.getLong("played")+1);
            int pass=d.getInt("pass");
            if (pass>0) d.putInt("pass",pass-1);
            int safe=d.getInt("protection");
            int frozen=d.getInt("still");
            if (frozen>0) d.putInt("still",frozen-1);
            if (safe==1) endProtection(p);
            else if (safe>1) {
                d.putInt("protection",safe-1);
                if (safe==61 || safe==301) tell(p,"保护还剩 "+words(safe-1)+"。到期有三分钟免票期。");
            } else if (frozen<=0 && !Gear.staticTime(p) && !p.getInventory().armor.get(3).is(Registry.GLASSES.get()) && !d.getBoolean("eternal")) {
                d.putLong("balance",Math.max(0,balance(p)-1));
                if (balance(p)==0) timeUp(p);
                else if (balance(p)==300 || balance(p)==60 || balance(p)==15) {
                    tell(p,"§c生命只剩"+words(balance(p))+"。用 /ut shop 卖原木、圆石，或右击时间碎片。");
                    p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(),net.minecraft.sounds.SoundSource.PLAYERS,0.65F,1.1F);
                }
            }
            if (isActive(p)) {
                reclaim(p);
                Story.tick(p);
                Relics.tick(p);
                Market.tick(p);
            }
        } else if (p.isCreative()) Story.tick(p);
        Relay.sync(p,-1);
    }
    private static void timeUp(ServerPlayer p) {
        CompoundTag d=data(p);
        if (d.getBoolean("lifePolicy")) {
            d.putBoolean("lifePolicy",false);
            credit(p,1800);
            tell(p,"§b时尽保险兑付，时钟回拨 30 分钟。");
            Story.signal(p,"insured");
            return;
        }
        Transit.save(d,"body",p);
        d.putBoolean("adrift",true);
        d.putInt("driftLeft",30);
        p.setGameMode(GameType.SPECTATOR);
        tell(p,"§d时间耗尽。30 秒后回到肉身，或输入 /ut return 立即领取十分钟救济。背包会保留。");
    }
    public static void rebirth(ServerPlayer p) {
        if (!data(p).getBoolean("adrift")) return;
        if (balance(p)==0) credit(p,600);
        else returnLife(p);
        if (!data(p).getBoolean("adrift")) Story.signal(p,"rebirth");
    }
    private static void returnLife(ServerPlayer p) {
        var d=data(p);
        if (!d.getBoolean("adrift") || !p.isAlive() || p.isChangingDimension()) return;
        // A transfer can trigger a dimension reward synchronously while we're still relocating.
        d.putBoolean("relocating",true);
        boolean safe;
        try {
            if (p.getCamera()!=p) p.setCamera(p);
            safe=Transit.safeReturn(p,d);
        } finally { d.remove("relocating"); }
        if (!safe || p.isSpectator() && !p.setGameMode(GameType.SURVIVAL)) {
            d.putInt("driftLeft",10);
            tell(p,"§e落点不安全，正在寻找其他落点。余额已保留，十秒后重试，或输入 /ut return。");
            return;
        }
        d.remove("adrift");
        d.remove("driftLeft");
        p.clearFire();
        p.setAirSupply(p.getMaxAirSupply());
        d.remove("bodyDim");
        p.setHealth(Math.max(10,p.getHealth()));
        p.getFoodData().setFoodLevel(16);
        p.invulnerableTime=100;
        tell(p,"§a你又听见了自己的心跳。余额 "+words(balance(p))+"。");
    }
    public static long premium(CompoundTag d) { return Math.max(3600,d.getLong("premium")); }
    /** 沿用原服寿命与到达世界的差值修正，环境死亡可回尸找回一半。 */
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !isActive(p) || p.isCreative() || p.isSpectator()) return;
        var d=data(p);
        if (d.getInt("protection")>0 || d.getBoolean("eternal")) return;
        int world=Math.max(0,Transit.which(p));
        var killer=ev.getSource().getEntity() instanceof ServerPlayer k && k!=p && isActive(k) && data(k).getInt("protection")==0 && playing(k) ? k : null;
        double ratio;
        if (killer!=null) {
            ratio=Mth.clamp(0.35+(d.getLong("played")-data(killer).getLong("played"))/3600.0,0.1,0.6);
            ratio-=0.05*(data(killer).getInt("highest")-d.getInt("highest"));
        } else {
            ratio=Mth.clamp(0.35+d.getLong("played")/3600.0-Math.pow(world+1,3),0.1,0.8-0.1*world);
            ratio-=0.05*(world-d.getInt("highest"));
        }
        long loss=(long)(balance(p)*Mth.clamp(ratio,0.0,0.8)*(1.0-0.15*Gear.preservation(p)));
        if (loss<=0) return;
        long fee=premium(d);
        if (d.getBoolean("deathPolicy") && loss>fee*2) {
            d.putBoolean("deathPolicy",false);
            d.putLong("premium",Math.min(31_104_000L,fee+fee/2));
            tell(p,"§b死亡保险承接了 "+words(loss)+" 的损失。");
            Story.signal(p,"insured");
            return;
        }
        if (!spend(p,loss)) return;
        if (killer!=null) {
            credit(killer,loss);
            tell(killer,"§e决斗获得 "+words(loss)+"。");
        } else if (loss>=2) {
            Transit.save(d,"grave",p);
            d.putLong("reclaim",loss/2);
        }
        tell(p,"§c死亡损失 "+words(loss)+"。");
    }
    private static void reclaim(ServerPlayer p) {
        var d=data(p);
        long refund=d.getLong("reclaim");
        if (refund<=0 || !Transit.near(p,d,"grave",6.0)) return;
        d.remove("reclaim");
        d.remove("graveDim");
        credit(p,refund);
        Story.signal(p,"reclaim");
        tell(p,"§b回声归位，找回 "+words(refund)+"。");
    }
}
