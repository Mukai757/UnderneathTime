package cn.mukai.underneathtime.test;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.industry.*;
import cn.mukai.underneathtime.magic.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import static cn.mukai.underneathtime.UnderneathTime.*;
import static cn.mukai.underneathtime.TimeLedger.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class CampaignTest {
    @GameTest(template="empty")
    public static void empty_banks_only(GameTestHelper h){
        int checked=0;
        for(var r:h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)){
            if(!r.getId().getNamespace().equals(ID)) continue;
            for(var ing:r.getIngredients()){
                for(var sample:ing.getItems()) {
                    if(Relics.capacity(sample)<=0) continue;
                    var changed=sample.copy();
                    changed.getOrCreateTag().putInt("Seconds",Relics.capacity(changed));
                    h.assertTrue(!ing.test(changed),"Full bank accepted by "+r.getId());
                    var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
                    try{
                        ing.toNetwork(buf);
                        var copy=net.minecraft.world.item.crafting.Ingredient.fromNetwork(buf);
                        h.assertTrue(!copy.test(changed),"Lost charge guard in sync");
                        changed.getOrCreateTag().putInt("Seconds",0);
                        changed.setHoverName(net.minecraft.network.chat.Component.literal("夜班"));
                        h.assertTrue(copy.test(changed)&&ing.test(changed)&&ing.test(sample),"Cannot craft with empty bank");
                    } finally {buf.release();}
                    checked++;
                }
            }
        }
        h.assertTrue(checked>=4,"Missing time bank recipes: "+checked);
        h.succeed();
    }
    /** Fixed point of the actual loaded recipes. Deliberately does not credit story or boss rewards. */
    @GameTest(template="empty")
    public static void reachability_without_gifts(GameTestHelper h) {
        var level=h.getLevel();
        var can=new HashSet<Item>();
        for (Item i : ForgeRegistries.ITEMS.getValues()) {
            var loc=ForgeRegistries.ITEMS.getKey(i);
            if (loc!=null && loc.getNamespace().equals("minecraft") && i!=Items.AIR) can.add(i);
        }
        for (String id : List.of("liber","time_fragment","time_sand","time_diamond","void_crystal","chronostice","chronostice_petals","timesand_ore","deep_time_ore","void_ore","spectacles")) can.add(item(id));
        var craft=level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(r->r.getId().getNamespace().equals(ID)).toList();
        var registry=level.registryAccess();
        for(int pass=0;pass<200;pass++){
            int n=can.size();
            for(var r:craft) if (r.getIngredients().stream().allMatch(i->i.isEmpty() || Arrays.stream(i.getItems()).anyMatch(s->can.contains(s.getItem()))))
                can.add(r.getResultItem(registry).getItem());
            if (can.contains(item("time_altar")) && can.contains(item("pedestal")) && can.contains(item("astrolabe"))) {
                for (var r:Rites.ALL) if (can.contains(item(r.focus())) && Arrays.stream(r.ring()).allMatch(id->can.contains(item(id)))) can.add(item(r.product()));
            }
            if (can.contains(item("second_producer")) && can.contains(item("space_producer_0"))) {
                can.add(item("chronoplasm_bucket"));
                for(var r:Plans.all()) {
                    if(!can.contains(item(r.kind().id)) || !can.contains(item(r.a())) || r.bc()>0 && !can.contains(item(r.b())))continue;
                    if(Frames.pattern(r.kind()).stream().allMatch(c->can.contains(c.block().get().asItem())))can.add(item(r.output()));
                    h.assertTrue(r.fe()<=r.kind().energyMax() && r.mb()<=r.kind().timeMax(),"Tank or FE limit too small for "+r.output());
                }
            }
            if(n==can.size())break;
        }
        var missing=ForgeRegistries.ITEMS.getKeys().stream().filter(key->key.getNamespace().equals(ID) && !can.contains(item(key.getPath()))).map(Object::toString).sorted().toList();
        h.assertTrue(missing.isEmpty(),"Cannot make without story or boss gifts: "+missing);
        for(var step:Story.STEPS) h.assertTrue(can.contains(item(step.icon())) && can.contains(item(step.item())), "Unavailable quest item "+step.title());
        h.succeed();
    }
    @GameTest(template="empty")
    public static void all_three_choices_are_final(GameTestHelper h) {
        for(int ending=1;ending<=3;ending++){
            var p=AbyssTests.player(h);
            var d=data(p);
            int i=0;
            Story.choose(p,ending);
            h.assertTrue(d.getInt("ending")==0,"Early ending");
            for(var step:Story.STEPS) {
                if(step.flag().equals("ending"))Story.choose(p,ending);else Story.signal(p,step.flag());
                p.getInventory().clearContent();
                Story.tick(p);
                h.assertTrue(d.getInt("step")==++i,"Stuck at "+step.title());
            }
            Story.choose(p,ending%3+1);
            h.assertTrue(d.getInt("ending")==ending && d.getBoolean("eternal")==(ending==1),"Choice was not committed exactly once");
            h.assertTrue((Transit.price(p,2)==0)==(ending==2),"Rail ending");
            d.putLong("played",20);long before=balance(p);
            Story.tick(p);h.assertTrue(balance(p)==before+(ending==3?60:0),"Shared clock ending");
        }
        h.succeed();
    }
    @GameTest(template="empty")
    public static void field_tools(GameTestHelper h) {
        var p=AbyssTests.player(h);
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(item("dusk_dial")));
        Relics.tick(p);
        h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION),"Tide dial did not work");
        var s=new ItemStack(item("time_fragment"),3);
        p.setItemInHand(InteractionHand.MAIN_HAND,s);
        long before=balance(p);
        s.use(p.level(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(balance(p)==before+300 && s.getCount()==2 && !s.hasTag(),"No empty NBT after redeeming a stack");
        data(p).putInt("pass",0);
        data(p).putInt("role",3);data(p).putInt("highest",0);
        var ticket=new ItemStack(item("dispatch"),2);
        p.setItemInHand(InteractionHand.MAIN_HAND,ticket);
        ticket.use(p.level(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(ticket.getCount()==2 && !ticket.hasTag(),"Blocked travel consumed ticket");
        h.succeed();
    }
}
