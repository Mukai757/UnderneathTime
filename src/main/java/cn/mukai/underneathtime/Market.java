package cn.mukai.underneathtime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import static cn.mukai.underneathtime.TimeLedger.*;

/** 单人救济、稳定供货与后期批量收购。木牌采用独立的老服价目表。 */
public final class Market {
    public record Lot(Item icon,String name,int count,int worth,int tier) {
        public boolean accepts(ItemStack s) {
            return !s.isEmpty() && !s.hasTag() && (icon==Items.OAK_LOG?s.is(ItemTags.LOGS_THAT_BURN):s.is(icon));
        }
    }
    public static final Lot[] LOTS={
        new Lot(Items.OAK_LOG,"原木",8,480,0),new Lot(Items.COBBLESTONE,"圆石",32,240,0),
        new Lot(Items.DIRT,"泥土",32,120,0),new Lot(Items.COBBLED_DEEPSLATE,"深板岩圆石",32,360,0),
        new Lot(Items.IRON_BLOCK,"铁块",1,510,1),new Lot(Items.GOLD_BLOCK,"金块",1,900,1),
        new Lot(Items.DIAMOND_BLOCK,"钻石块",1,14400,1),new Lot(Items.EMERALD_BLOCK,"绿宝石块",1,630,1),
        new Lot(Items.GUNPOWDER,"火药",16,600,2),new Lot(Items.ROTTEN_FLESH,"腐肉",32,300,2),
        new Lot(Items.SLIME_BALL,"黏液球",16,540,2),new Lot(Items.STRING,"线",32,300,2),
        new Lot(Items.WHEAT,"小麦",32,360,3),new Lot(Items.MELON_SLICE,"西瓜片",64,180,3),
        new Lot(Items.CARROT,"胡萝卜",32,260,3),new Lot(Items.POTATO,"马铃薯",32,260,3)
    };
    public static int tier(CompoundTag d) {
        if (d.getInt("highest")>=3) return 3;
        if (d.getInt("highest")>=2) return 2;
        if (Story.has(d,"nether") || Story.has(d,"space_alloy")) return 1;
        return 0;
    }
    public static int cap(CompoundTag d) { return 23040+tier(d)*14400; }
    public static int quota(CompoundTag d) { return Math.max(0,cap(d)-d.getInt("quotaUsed")); }
    public static void tick(ServerPlayer p) {
        var d=data(p);
        if (d.getInt("quotaUsed")>0) d.putInt("quotaUsed",Math.max(0,d.getInt("quotaUsed")-6-tier(d)*4));
    }
    public static int count(net.minecraft.world.entity.player.Player p,Lot lot) {
        int num=0;
        for (ItemStack s:p.getInventory().items) if (lot.accepts(s)) num+=s.getCount();
        return num;
    }
    public static boolean sell(ServerPlayer p,int index) {
        if (index<0 || index>=LOTS.length || !isActive(p) || !playing(p)) return false;
        var lot=LOTS[index];
        var d=data(p);
        if (tier(d)<lot.tier) { tell(p,"尚未解锁这一批订单。"); return false; }
        if (quota(d)<lot.worth || balance(p)>LIMIT-lot.worth) { tell(p,"回收额度不足，在线时会逐秒恢复。"); return false; }
        if (count(p,lot)<lot.count) { tell(p,"需要 "+lot.count+" 个未改名的"+lot.name+"。"); return false; }
        int left=lot.count;
        for (ItemStack stack:p.getInventory().items) {
            if (!lot.accepts(stack)) continue;
            int n=Math.min(stack.getCount(),left);
            stack.shrink(n);
            left-=n;
            if (left==0) break;
        }
        settle(p,lot);
        p.getInventory().setChanged();
        p.inventoryMenu.broadcastChanges();
        tell(p,"§a售出 "+lot.name+" × "+lot.count+"，到账 "+words(lot.worth)+"。");
        return true;
    }
    public static int automate(ServerPlayer p,ItemStack s,int batchLimit) {
        if (p==null || !playing(p) || !isActive(p) || batchLimit<=0) return 0;
        var d=data(p);
        for (Lot lot:LOTS) if (tier(d)>=lot.tier && lot.accepts(s) && s.getCount()>=lot.count && quota(d)>=lot.worth && lot.worth<=batchLimit && balance(p)<=LIMIT-lot.worth) {
            settle(p,lot);
            Story.signal(p,"auto_sale");
            return lot.count;
        }
        return 0;
    }
    private static void settle(ServerPlayer p,Lot lot) {
        credit(p,lot.worth);
        var d=data(p);
        d.putInt("quotaUsed",d.getInt("quotaUsed")+lot.worth);
        Story.signal(p,"trade");
        Story.signal(p,"sell");
    }
    private static final int[] SUMS={600,3600,21600,86400};
    public static void bank(ServerPlayer p,int code) {
        if (!isActive(p) || p.isSpectator() || code<0 || code>9) return;
        CompoundTag d=data(p);
        if (code<8) {
            int sum=SUMS[code%4];
            long stored=d.getLong("bank");
            if (code<4) {
                if (stored>LIMIT-sum || !spend(p,sum)) { tell(p,"§e余额不足，需留一秒。"); return; }
                d.putLong("bank",stored+sum);
                Story.signal(p,"bank");
            } else {
                if (stored<sum || balance(p)>LIMIT-sum) { tell(p,"§e存款不足或已达上限。"); return; }
                d.putLong("bank",stored-sum);
                credit(p,sum);
            }
            tell(p,"§b存款 "+words(d.getLong("bank"))+" §7· 身上 "+words(balance(p)));
        } else {
            String key=code==8?"deathPolicy":"lifePolicy";
            long fee=code==8?premium(d):3600;
            if (d.getBoolean(key)) { tell(p,"本张保单还在生效。"); return; }
            if (!spend(p,fee)) { tell(p,"需要 "+words(fee)+" 保费，另留一秒。"); return; }
            d.putBoolean(key,true);
            Story.signal(p,"policy");
            tell(p,code==8?"死亡保险生效。损失大于保费两倍时自动赔付。":"时尽保险生效。归零时会自动补足 30 分钟。");
        }
    }
}
