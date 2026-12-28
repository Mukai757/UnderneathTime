package cn.mukai.underneathtime.magic;

import net.minecraft.world.item.*;
import java.util.*;
import static cn.mukai.underneathtime.UnderneathTime.item;

public final class Rites {
    /** North, east, south, west are interchangeable. The final focus always stays in the player's hand until paid. */
    public record Rite(String name,int aspect,String focus,String[] ring,int cost,String product,int count) {
        public boolean matches(ItemStack held,List<ItemStack> offerings) {
            if (!held.is(item(focus)) || offerings.size()!=4) return false;
            var wanted=new ArrayList<Item>();
            for (var id:ring) wanted.add(item(id));
            for (ItemStack s:offerings) if (s.isEmpty() || !wanted.remove(s.getItem())) return false;
            return wanted.isEmpty();
        }
    }
    private static Rite rite(String name,int aspect,String focus,String a,String b,String c,String d,int cost,String out,int count) {
        return new Rite(name,aspect,focus,new String[]{a,b,c,d},cost,out,count);
    }
    public static final List<Rite> ALL=List.of(
        rite("第一束光",0,"minecraft:clock","time_sand","time_sand","minecraft:glass","minecraft:glass",60,"moon_lens",2),
        rite("曙光定盘",0,"minecraft:sunflower","brass_plate","brass_plate","time_crystal","minecraft:redstone",60,"dawn_dial",1),
        rite("晚潮定盘",1,"minecraft:lapis_lazuli","time_crystal","time_crystal","space_alloy","space_alloy",120,"dusk_dial",1),
        rite("静夜定盘",2,"minecraft:obsidian","moon_lens","moon_lens","space_coil","space_coil",300,"quiet_dial",1),
        rite("旧站来信",0,"minecraft:paper","space_alloy","time_crystal","minecraft:redstone","minecraft:lapis_lazuli",90,"dispatch",2),
        rite("初响",0,"moon_lens","space_alloy","time_diamond","space_alloy","time_crystal",300,"echo_seal",1),
        rite("偏转磁极",1,"minecraft:compass","time_diamond","space_alloy","chrono_ingot","minecraft:ender_pearl",900,"backtrack_compass",1),
        rite("执掌一刻",1,"minecraft:clock","time_diamond","light_spool","light_spool","chrono_ingot",720,"fate_pocket_watch",1),
        rite("影子过站",1,"minecraft:blaze_rod","chrono_ingot","chrono_ingot","orbital_gear","void_pearl",900,"umbra_seal",1),
        rite("长夜星核",2,"void_pearl","chrono_ingot","light_spool","time_diamond","moon_lens",1200,"star_core",1),
        rite("星光六面",2,"minecraft:amethyst_block","light_spool","void_crystal","prismatic_dust","moon_lens",600,"zenith_prism",2),
        rite("一纸晴空",0,"minecraft:paper","chronostice_petals","chronostice_petals","time_sand","time_sand",60,"dawn_scroll",2),
        rite("借来的夜",1,"minecraft:paper","minecraft:ink_sac","minecraft:ink_sac","time_sand","time_sand",60,"vigil_scroll",2),
        rite("光的遗蜕",0,"minecraft:elytra","light_spool","light_spool","chrono_ingot","chrono_ingot",1800,"time_wings",1),
        rite("引力的倒影",1,"minecraft:elytra","void_pearl","void_pearl","horizon_plate","horizon_plate",1800,"space_wings",1),
        rite("终站报时",2,"star_core","spacetime_alloy","yesterday","tomorrow","zenith_prism",3600,"abyss_seal",1),
        rite("双翼合鸣",2,"midnight","time_wings","space_wings","void_frame","spacetime_alloy",7200,"spacetime_wings",1),
        rite("永恒的前一秒",2,"fate_pocket_watch","eternity","midnight","star_core","void_frame",14400,"eternal_watch",1),
        rite("与明日相会",0,"midnight","minecraft:dragon_breath","minecraft:dragon_breath","star_core","spacetime_alloy",3600,"eternity",1),
        rite("一片龙息",2,"minecraft:glass_bottle","void_crystal","void_crystal","minecraft:end_crystal","horizon_plate",1200,"minecraft:dragon_breath",2)
    );
}
