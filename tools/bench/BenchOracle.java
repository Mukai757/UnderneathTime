package cn.mukai.underneathtime.gear;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Compile next to the unmodified Forge-independent implementation. Never a mod source. */
public final class BenchOracle {
    private static String id(Enum<?> e) {return e.name().toLowerCase(Locale.ROOT);}
    private static String join(Collection<? extends Enum<?>> list) {
        return String.join(",",list.stream().map(BenchOracle::id).toList());
    }
    public static void main(String[] args) {
        var out=new PrintWriter(System.out,false,StandardCharsets.UTF_8);
        out.println("constants\t"+Circuit.BASE+"\t"+Circuit.MAX+"\t"+Circuit.CAP);
        for(Mount m:Mount.values()) out.println("gear\t"+id(m)+"\t"+(m.blade()?"blade":m.armour()?"armour":"pickaxe"));
        for(Rune r:Rune.values()) {
            String opposite=r.opposite()==null?"-":id(r.opposite());
            var accepts=Arrays.stream(Mount.values()).filter(r::accepts).toList();
            out.println("rune\t"+id(r)+"\t"+r.heat+"\t"+r.family()+"\t"+r.passive()+"\t"+opposite+"\t"+join(accepts));
        }
        if(args.length>0) {
            var rng=new Random(20170723L);
            for(Mount m:Mount.values()) {
                var pool=new ArrayList<>(Arrays.stream(Rune.values()).filter(r->r.accepts(m)).toList());
                for(int n=0;n<Integer.parseInt(args[0]);n++) {
                    int depth=rng.nextInt(3),pieces=rng.nextInt(5);
                    boolean ench=rng.nextBoolean(),amp=rng.nextInt(5)==0;
                    int limit=Circuit.capacity(depth,amp);
                    Collections.shuffle(pool,rng);
                    List<Rune> slots=new ArrayList<>();
                    if(amp) slots.add(Rune.AMPLIFY);
                    int total=amp?1+rng.nextInt(limit):rng.nextInt(limit+1);
                    if(n%3==0) total=limit;
                    for(Rune r:pool) if(r!=Rune.AMPLIFY && slots.size()<total) slots.add(r);
                    Collections.shuffle(slots,rng);
                    Circuit c=Circuit.evaluate(slots);
                    var s=new StringJoiner("\t");
                    s.add("test").add(id(m)).add(depth+"").add(pieces+"").add(ench?"1":"0").add(join(slots));
                    s.add(limit+"").add(c.steps()+"").add(c.extraCost()+"").add(c.cost(ench,pieces)+"");
                    s.add(c.bladeBoost()+"").add(c.miningBoost()+"").add(c.armourFraction()+"");
                    var history=new StringJoiner(",");
                    for(int i=0;i<slots.size();i++) history.add(c.note(i).name()+":"+c.outgoingHeat(i));
                    s.add(history.toString());
                    var levels=new StringJoiner(",");
                    for(Rune r:Rune.values()) if(c.has(r)) levels.add(id(r)+":"+c.level(r)+":"+c.grade(r));
                    s.add(levels.toString());
                    out.println(s);
                }
            }
        }
        out.flush();
    }
}
