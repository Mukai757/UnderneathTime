package cn.mukai.underneathtime.industry;

import net.minecraft.world.item.*;
import java.util.*;
import static cn.mukai.underneathtime.UnderneathTime.item;
import static cn.mukai.underneathtime.industry.Kind.*;

/** The same table drives the machine, field guide, in-world tooltips and JEI integration. */
public final class Plans {
    public record Plan(Kind kind,String a,int ac,String b,int bc,String output,int count,int ticks,int mb,int fe,int mode) {
        public ItemStack first() {return new ItemStack(item(a),ac);}
        public ItemStack second() {return bc==0?ItemStack.EMPTY:new ItemStack(item(b),bc);}
        public ItemStack result() {return new ItemStack(item(output),count);}
        public boolean accepts(ItemStack s,int slot) {
            if (s.isEmpty()) return false;
            if (slot==0) return s.is(item(a));
            return slot==1 && bc>0 && s.is(item(b));
        }
        public boolean test(ItemStack in, ItemStack catalyst,int dial) {
            return mode==dial && accepts(in,0) && in.getCount()>=ac && (bc==0 || (accepts(catalyst,1) && catalyst.getCount()>=bc));
        }
    }
    private static final List<Plan> TABLE=new ArrayList<>();
    private static final EnumMap<Kind,List<Plan>> GROUP=new EnumMap<>(Kind.class);
    private static void add(Kind k,String a,int ac,String b,int bc,String out,int n,int ticks,int mb,int fe,int mode) {
        Plan p=new Plan(k,a,ac,b,bc,out,n,ticks,mb,fe,mode);
        TABLE.add(p);
        GROUP.computeIfAbsent(k,key->new ArrayList<>()).add(p);
    }
    private static void add(Kind k,String a,int ac,String b,int bc,String out,int n,int ticks,int mb,int fe) {
        add(k,a,ac,b,bc,out,n,ticks,mb,fe,0);
    }
    private static void grind(String a,String v,int n,int m,int f) {
        add(TIME_PULVERIZER,a,1,"",0,v,n,80,m,f);
    }
    public static List<Plan> of(Kind k) {return GROUP.getOrDefault(k,List.of());}
    public static List<Plan> all() {return Collections.unmodifiableList(TABLE);}
    public static Plan find(Kind k,ItemStack a,ItemStack b,int mode) {
        for (Plan p:of(k)) if (p.test(a,b,mode)) return p;
        return null;
    }
    static {
        grind("minecraft:amethyst_shard","time_sand",3,5,400);
        grind("minecraft:clock","time_fragment",3,45,800);
        grind("minecraft:ender_pearl","space_dust",4,12,800);
        grind("minecraft:quartz","space_dust",2,15,800);
        grind("minecraft:glowstone_dust","prismatic_dust",2,60,2000);
        grind("minecraft:end_stone","space_dust",2,30,1400);
        grind("minecraft:obsidian","paradox_dust",2,200,4000);
        grind("minecraft:raw_iron","minecraft:iron_ingot",2,16,1600);
        grind("minecraft:raw_copper","minecraft:copper_ingot",2,10,800);
        grind("minecraft:raw_gold","minecraft:gold_ingot",2,30,2000);
        grind("minecraft:gravel","minecraft:sand",2,0,200);
        grind("minecraft:cobblestone","minecraft:gravel",1,0,200);
        grind("minecraft:bone","minecraft:bone_meal",6,0,240);
        grind("minecraft:blaze_rod","minecraft:blaze_powder",4,50,1600);
        grind("minecraft:ancient_debris","minecraft:netherite_scrap",2,18000,64000);
        grind("minecraft:chorus_fruit","prismatic_dust",6,240,3200);
        add(ALLOY_PRESS,"minecraft:copper_ingot",2,"minecraft:gold_nugget",1,"brass_plate",4,60,6,600);
        add(ALLOY_PRESS,"minecraft:iron_ingot",2,"space_dust",2,"space_alloy",2,100,30,1600);
        add(ALLOY_PRESS,"brass_plate",1,"minecraft:redstone",2,"resonant_wire",6,60,8,800);
        add(ALLOY_PRESS,"space_alloy",2,"time_crystal",1,"orbital_gear",2,140,180,6000);
        add(ALLOY_PRESS,"time_sand",4,"minecraft:amethyst_shard",1,"time_crystal",2,100,80,1600);
        add(ALLOY_PRESS,"minecraft:gold_ingot",1,"prismatic_dust",2,"memory_foil",3,80,500,6000);
        add(ALLOY_PRESS,"space_alloy",2,"void_crystal",1,"horizon_plate",2,240,36000,120000);
        add(ALLOY_PRESS,"minecraft:iron_ingot",2,"chrono_ingot",1,"dispatch",4,100,3600,24000);
        add(ALLOY_PRESS,"minecraft:sand",4,"space_dust",1,"rift_glass",6,100,180,5000);
        add(PARADOX_FURNACE,"minecraft:iron_ingot",1,"time_sand",1,"minecraft:iron_ore",1,140,120,2400);
        add(PARADOX_FURNACE,"minecraft:gold_ingot",1,"time_sand",1,"minecraft:gold_ore",1,160,300,4800);
        add(PARADOX_FURNACE,"minecraft:diamond",1,"paradox_dust",1,"minecraft:diamond_ore",1,200,3600,18000);
        add(PARADOX_FURNACE,"minecraft:ender_pearl",1,"paradox_dust",2,"void_pearl",1,260,7200,24000);
        add(PARADOX_FURNACE,"minecraft:echo_shard",1,"time_crystal",3,"yesterday",2,360,86400,288000);
        add(PARADOX_FURNACE,"minecraft:emerald",1,"paradox_dust",2,"minecraft:emerald_ore",1,220,6800,20000);
        for (String metal:new String[]{"iron","gold","copper"}) {
            String base="minecraft:"+metal+"_ingot";
            add(REVERSE_FURNACE,base,1,"",0,"minecraft:raw_"+metal,1,60,300,2000,0);
            add(REVERSE_FURNACE,base,1,"",0,"minecraft:"+metal+"_ore",1,120,2400,8000,1);
            add(REVERSE_FURNACE,"minecraft:"+metal+"_block",1,"",0,base,11,240,18000,28000,2);
        }
        add(REVERSE_FURNACE,"minecraft:obsidian",1,"",0,"minecraft:crying_obsidian",1,140,1200,8000,0);
        add(REVERSE_FURNACE,"minecraft:diamond",1,"",0,"minecraft:deepslate_diamond_ore",1,360,86400,120000,1);
        add(REVERSE_FURNACE,"minecraft:amethyst_block",1,"",0,"minecraft:echo_shard",1,360,36000,40000,2);
        add(REVERSE_FURNACE,"minecraft:netherite_scrap",1,"",0,"minecraft:ancient_debris",1,400,259200,128000,1);
        add(REVERSE_FURNACE,"minecraft:book",1,"",0,"minecraft:leather",1,100,300,4000,0);
        add(STAR_LOOM,"resonant_wire",2,"prismatic_dust",1,"light_spool",2,120,450,9600);
        add(STAR_LOOM,"time_diamond",1,"space_alloy",2,"chrono_ingot",2,240,1800,14400);
        add(STAR_LOOM,"space_dust",4,"minecraft:chorus_fruit",1,"void_crystal",2,200,3600,22000);
        add(STAR_LOOM,"chrono_ingot",1,"memory_foil",2,"time_capsule",2,300,36000,180000);
        add(STAR_LOOM,"void_pearl",1,"minecraft:amethyst_cluster",1,"zenith_prism",1,300,86400,220000);
        add(STAR_LOOM,"minecraft:phantom_membrane",2,"light_spool",1,"minecraft:phantom_membrane",4,200,7200,26000);
        add(STAR_LOOM,"minecraft:shulker_shell",1,"horizon_plate",1,"minecraft:shulker_shell",2,300,252000,280000);
        add(STAR_LOOM,"time_crystal",1,"minecraft:quartz",2,"time_fragment",4,140,2400,14400);
        add(SPINDLE,"chrono_ingot",2,"horizon_plate",1,"spacetime_alloy",2,360,360000,360000);
        add(SPINDLE,"star_core",1,"spacetime_alloy",2,"void_frame",1,480,2592000,1200000);
        add(SPINDLE,"yesterday",1,"tomorrow",1,"midnight",1,600,31104000,12000000);
        add(SPINDLE,"void_frame",2,"minecraft:nether_star",1,"eternity",1,1000,311040000,72000000);
        add(SPINDLE,"void_crystal",2,"light_spool",4,"minecraft:elytra",1,1400,15552000,5400000);
        add(SPINDLE,"spacetime_alloy",1,"minecraft:end_crystal",1,"star_core",2,600,2592000,2600000);
        add(SPINDLE,"minecraft:netherite_ingot",1,"time_diamond",4,"minecraft:netherite_ingot",2,660,5800000,7800000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:iron_ingot",1,"minecraft:raw_iron_block",6,480,360000,720000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:gold_ingot",1,"minecraft:raw_gold_block",5,480,500000,960000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:diamond",1,"minecraft:diamond",9,540,1080000,2400000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:emerald",1,"minecraft:emerald",12,540,1080000,2000000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:netherite_scrap",1,"minecraft:ancient_debris",5,800,3500000,5000000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:amethyst_shard",1,"minecraft:amethyst_cluster",4,440,220000,560000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:ender_pearl",1,"void_crystal",3,540,760000,900000);
        add(RIFT_MINER,"void_crystal",1,"minecraft:soul_sand",4,"minecraft:wither_skeleton_skull",1,960,5184000,8400000);
        add(DISTILLER,"time_sand",4,"minecraft:glass_bottle",1,"time_fragment",8,200,86400,48000);
        add(DISTILLER,"time_crystal",2,"memory_foil",2,"yesterday",1,450,2592000,1440000);
        add(DISTILLER,"void_pearl",1,"zenith_prism",1,"tomorrow",1,540,5184000,2640000);
        add(DISTILLER,"chrono_ingot",2,"midnight",1,"eternity",1,960,373248000,86000000);
        add(DISTILLER,"minecraft:honey_bottle",1,"chronostice_petals",4,"time_capsule",3,360,108000,90000);
    }
}
