package cn.mukai.underneathtime.industry;

import java.util.Locale;

public enum Kind {
    SECOND_PRODUCER("秒 · 集时器",0,1), MINUTE_PRODUCER("分 · 集时器",1,60),
    HOUR_PRODUCER("时 · 集时器",2,3600), DAY_PRODUCER("日 · 集时器",3,86400),
    MONTH_PRODUCER("月 · 集时器",4,2592000), YEAR_PRODUCER("年 · 集时器",5,31104000),
    SPACE_PRODUCER_0("空间燃机 Ⅰ",0), SPACE_PRODUCER_1("空间燃机 Ⅱ",1),
    SPACE_PRODUCER_2("空间燃机 Ⅲ",2), SPACE_PRODUCER_3("空间燃机 Ⅳ",3),
    SPACE_PRODUCER_4("空间燃机 Ⅴ",4), SPACE_PRODUCER_5("空间燃机 Ⅵ",5),
    SUNDIAL("日冕"), METRONOME("赋格节拍器"),
    TIME_PULVERIZER("时间磨粉机"), ALLOY_PRESS("空间辊压机"),
    PARADOX_FURNACE("悖论熔炉"), REVERSE_FURNACE("逆流熔炉"),
    STAR_LOOM("织星机"), SPINDLE("时轴耦合器"), RIFT_MINER("裂隙采矿机"),
    TIME_BINDER("时间同步器"), TIME_SHOP("时空商店"), RELAY_STATION("跨界收发台"),
    CLOCK_TOWER("星辉时钟座"), DISTILLER("岁月蒸馏塔");
    public final String name, id;
    public final int tier, rate;
    Kind(String name,int tier,int rate) {
        this.name=name;
        this.id=name().toLowerCase(Locale.ROOT);
        this.tier=tier;
        this.rate=rate;
    }
    Kind(String name) { this(name,-1,0); }
    Kind(String name,int tier) { this(name,tier,0); }
    public boolean time() {return rate>0;}
    public boolean power() {return tier>=0 && !time();}
    public boolean emitsFE() {return power() || this==METRONOME;}
    public boolean emitsTime() {return time() || this==SUNDIAL;}
    public boolean producer() {return emitsTime() || emitsFE();}
    public boolean large() {return this==SPINDLE || this==RIFT_MINER || this==CLOCK_TOWER || this==DISTILLER;}
    public int timeMax() {
        if (time()) return (int)(10000*Math.pow(10,tier));
        if (power()) return 10000;
        return large()?1_000_000_000:1_000_000;
    }
    public int energyMax() {
        if (power()) return (int)(20000*Math.pow(10,tier));
        return large()?1_000_000_000:5_000_000;
    }
    public int flux() {return power()?(int)(8*Math.pow(10,tier)):0;}
    public int modeCount() {
        return switch(this) {
            case REVERSE_FURNACE,CLOCK_TOWER,TIME_BINDER -> 3;
            case TIME_SHOP -> 4;
            case RELAY_STATION -> 16;
            default -> power()?3:1;
        };
    }
    public String modeName(int mode) {
        return switch(this) {
            case REVERSE_FURNACE -> new String[]{"解构","复矿","还原"}[mode];
            case TIME_BINDER -> new String[]{"绑定","解绑","修复"}[mode];
            case CLOCK_TOWER -> new String[]{"加速","时停","庇护"}[mode];
            case RELAY_STATION -> (mode<8?"发往 ":"接收 ")+"频道 "+(mode%8+1);
            case TIME_SHOP -> "每笔 ≤ "+new String[]{"5分","15分","1时","4时"}[mode];
            default -> power()?new String[]{"节流","增压","过载"}[mode]:"运行";
        };
    }
}
