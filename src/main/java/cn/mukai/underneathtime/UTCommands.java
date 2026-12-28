package cn.mukai.underneathtime;

import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.*;
import java.util.regex.*;
import static net.minecraft.commands.Commands.*;
import static cn.mukai.underneathtime.TimeLedger.*;

public final class UTCommands {
    private static final Pattern PARTS=Pattern.compile("([0-9]{1,12})([yMdhms])");
    public static long parse(String text) {
        if (text==null || text.isEmpty() || text.length()>42) return -1;
        long seconds=0;
        if (text.matches("[0-9]{1,12}")) return Math.min(Long.parseLong(text),LIMIT);
        if (text.matches("[0-9]{1,6}(:[0-9]{1,2}){1,5}")) {
            String[] split=text.split(":");
            long[] mult={1,60,3600,86400,2592000,31104000};
            for (int i=0;i<split.length;i++) seconds+=Long.parseLong(split[split.length-1-i])*mult[i];
            return seconds<=LIMIT?seconds:-1;
        }
        var matcher=PARTS.matcher(text);
        int last=0;
        while (matcher.find()) {
            if (matcher.start()!=last) return -1;
            long scale=switch (matcher.group(2)){case "y"->31104000;case "M"->2592000;case "d"->86400;case "h"->3600;case "m"->60;default->1;};
            long n=Long.parseLong(matcher.group(1));
            if (n>LIMIT/scale) return -1;
            seconds+=n*scale;
            if (seconds>LIMIT) return -1;
            last=matcher.end();
        }
        return last==text.length()?seconds:-1;
    }
    private static int send(CommandContext<CommandSourceStack> c,boolean rescue) throws CommandSyntaxException {
        ServerPlayer sender=c.getSource().getPlayerOrException(),to=EntityArgument.getPlayer(c,"player");
        if (!isActive(sender) || !playing(sender) || role(to)==0 || to==sender) {tell(sender,"双方都要已签约，且不能发给自己。");return 0;}
        String value=rescue?"30m":StringArgumentType.getString(c,"duration").trim();
        long n=value.equals("d")?balance(sender)/2:parse(value);
        if (n<=0 || n>=balance(sender) || balance(to)>LIMIT-n) {tell(sender,"时间无效或余量不足。例 /ut t 玩家 1h30m 或 01:30:00，d 为平分。");return 0;}
        if (rescue) {
            ItemStack star=new ItemStack(Items.NETHER_STAR);
            if (!data(to).getBoolean("adrift") || !sender.getInventory().contains(star)) {
                tell(sender,"需要一颗下界之星，并且对方处于时尽状态。");return 0;
            }
            sender.getInventory().clearOrCountMatchingItems(s->s.is(Items.NETHER_STAR),1,sender.inventoryMenu.getCraftSlots());
        }
        if (!spend(sender,n)) return 0;
        credit(to,n);
        tell(sender,"你给 "+to.getGameProfile().getName()+" 转交了 "+words(n)+"。");
        tell(to,sender.getGameProfile().getName()+" 转给你 "+words(n)+"。");
        Story.signal(sender,"transfer");
        return 1;
    }
    @SubscribeEvent public static void register(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> r=literal("ut").executes(c->{Relay.sync(c.getSource().getPlayerOrException(),0);return 1;});
        var names=new String[]{"guide","bank","travel","shop","atlas","rites","stars","memory","settings"};
        for (int i=0;i<names.length;i++) {
            int tab=i;
            r.then(literal(names[i]).executes(c->{Relay.sync(c.getSource().getPlayerOrException(),tab);return 1;}));
        }
        for(String key:new String[]{"t","transfer"}) r.then(literal(key).then(argument("player",EntityArgument.player()).then(argument("duration",StringArgumentType.greedyString()).executes(c->send(c,false)))));
        for(String key:new String[]{"r","resurrect"}) r.then(literal(key).then(argument("player",EntityArgument.player()).executes(c->send(c,true))));
        r.then(literal("time").executes(c->{var p=c.getSource().getPlayerOrException();tell(p,display(balance(p))+"  存款 "+words(data(p).getLong("bank")));return 1;}));
        r.then(literal("return").executes(c->{rebirth(c.getSource().getPlayerOrException());return 1;}));
        r.then(literal("home").executes(c->Transit.travel(c.getSource().getPlayerOrException(),5)?1:0));
        r.then(literal("back").executes(c->Transit.travel(c.getSource().getPlayerOrException(),4)?1:0));
        r.then(literal("city").then(argument("world",IntegerArgumentType.integer(0,3)).executes(c->Transit.travel(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"world"))?1:0)));
        for (int i=0;i<3;i++) {
            int mode=i;
            r.then(literal(new String[]{"boost","charge","uncharge"}[i]).executes(c->{Relics.bindAction(c.getSource().getPlayerOrException(),mode);return 1;}));
        }
        r.then(literal("display").then(argument("mode",IntegerArgumentType.integer(0,3)).executes(c->{var p=c.getSource().getPlayerOrException();data(p).putInt("hud",IntegerArgumentType.getInteger(c,"mode"));Relay.sync(p,-1);return 1;})));
        e.getDispatcher().register(r);
        e.getDispatcher().register(literal("skipprotect").executes(c->{endProtection(c.getSource().getPlayerOrException());return 1;}));
        e.getDispatcher().register(literal("enter").executes(c->{var p=c.getSource().getPlayerOrException();
            if (data(p).getInt("pass")<=0) {tell(p,"免费入场只在生存者保护结束后三分钟内有效。");return 0;}
            return Transit.travel(p,2)?1:0;}));
    }
}
