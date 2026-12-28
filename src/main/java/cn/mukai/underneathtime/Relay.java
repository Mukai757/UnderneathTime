package cn.mukai.underneathtime;

import cn.mukai.underneathtime.client.ClientBridge;
import cn.mukai.underneathtime.magic.Celestial;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import static cn.mukai.underneathtime.TimeLedger.*;

/** A read-only player snapshot travels out. Travel requests echo a quote. The server rechecks that quote and charges the live fare. */
public final class Relay {
    private static final String VERSION="2";
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(UnderneathTime.id("ledger"),()->VERSION,VERSION::equals,VERSION::equals);
    public static final int SIGN=0,TRAVEL=1,SELL=2,BANK=3,TUNE=4,ENDING=5,BOOST=6,OPEN=7,HUD=8,RESCUE=9;
    private record View(CompoundTag data,int tab){}
    private record Request(int command,int slot,long quote){}
    public static void init() {
        CHANNEL.messageBuilder(View.class,0,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((msg,buf)->{buf.writeNbt(msg.data);buf.writeInt(msg.tab);})
            .decoder(buf->new View(buf.readNbt(),buf.readInt()))
            .consumerMainThread((msg,ctx)->ClientBridge.receive(msg.data,msg.tab)).add();
        CHANNEL.messageBuilder(Request.class,1,NetworkDirection.PLAY_TO_SERVER)
            .encoder((msg,buf)->{buf.writeInt(msg.command);buf.writeInt(msg.slot);buf.writeLong(msg.quote);})
            .decoder(buf->new Request(buf.readInt(),buf.readInt(),buf.readLong()))
            .consumerMainThread((msg,ctx)->handle(ctx.get().getSender(),msg.command,msg.slot,msg.quote)).add();
    }
    public static void request(int op,int arg) {CHANNEL.sendToServer(new Request(op,arg,-1));}
    public static void requestTrip(int route,long quote){CHANNEL.sendToServer(new Request(TRAVEL,route,quote));}
    private static void handle(ServerPlayer p,int op,int arg,long quote) {
        if (p==null || !p.isAlive() || arg<0 || arg>255) return;
        if (op==RESCUE) {rebirth(p);sync(p,-1);return;}
        if (p.isSpectator()) return;
        var d=data(p);
        if (d.getInt("netTick")==p.tickCount && d.getInt("netCount")>=5) return;
        if (d.getInt("netTick")!=p.tickCount) {d.putInt("netTick",p.tickCount);d.putInt("netCount",0);}
        d.putInt("netCount",d.getInt("netCount")+1);
        if (op==OPEN) {sync(p,arg<=8?arg:0);return;}
        if (op==SIGN) {sign(p,arg);sync(p,0);return;}
        if (!isActive(p)) return;
        switch(op) {
            case TRAVEL -> {
                if (arg>=Transit.NAMES.length || Transit.price(p,arg)!=quote)
                    tell(p,"§e票价已变动，请看新的报价后再确认。未扣费。");
                else if (Transit.travel(p,arg)) {sync(p,-2);return;}
            }
            case SELL -> Market.sell(p,arg);
            case BANK -> Market.bank(p,arg);
            case TUNE -> Celestial.tune(p,arg);
            case ENDING -> Story.choose(p,arg);
            case BOOST -> Relics.bindAction(p,arg);
            case HUD -> d.putInt("hud",Math.min(arg,3));
            default -> {return;}
        }
        sync(p,-1);
    }
    public static void sync(ServerPlayer p,int page) {
        if (p.connection==null || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        CompoundTag snap=data(p).copy();
        if (isActive(p)) {
            snap.putInt("world",Transit.which(p));
            for(int i=0;i<6;i++) snap.putLong("fare"+i,Transit.price(p,i));
            for(int i=0;i<3;i++) snap.putBoolean("visible"+i,Celestial.visible(p,i));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new View(snap,page));
    }
}
