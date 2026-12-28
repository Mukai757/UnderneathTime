package cn.mukai.underneathtime.test;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.heritage.Heritage;
import cn.mukai.underneathtime.industry.*;
import cn.mukai.underneathtime.magic.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.*;
import net.minecraftforge.items.IItemHandler;
import java.util.*;
import static cn.mukai.underneathtime.UnderneathTime.item;
import static cn.mukai.underneathtime.TimeLedger.*;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.*;

@GameTestHolder(UnderneathTime.ID)
@PrefixGameTestTemplate(false)
public class AbyssTests {
    static FakePlayer player(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"Chronometer"));
        p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(5,3,5))));
        data(p).putInt("role",1);
        data(p).putLong("balance",40000);
        return p;
    }
    static Engine place(GameTestHelper h,BlockPos p,Kind k) {
        h.setBlock(p,Workshop.ENGINES.get(k).get());
        return (Engine)h.getBlockEntity(p);
    }
    static IItemHandler inv(Engine e) {return e.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new);}
    @GameTest(template="empty")
    public static void account_precision_and_reserve(GameTestHelper h) {
        var p=player(h);
        h.assertTrue(!spend(p,40000) && !spend(p,-1),"Cannot spend final second or negative seconds");
        h.assertTrue(spend(p,39999) && balance(p)==1,"Reserve is one second");
        credit(p,Long.MAX_VALUE);
        h.assertTrue(balance(p)==LIMIT && display(balance(p)).equals("9999:11:29:23:59:59"),"Ledger overflow");
        h.assertTrue(UTCommands.parse("1y2M3d4h5m6s")==36561906 && UTCommands.parse("6:0:0")==21600,"Duration format");
        h.assertTrue(UTCommands.parse("-10")==-1 && UTCommands.parse("1h2hxx")==-1,"Invalid time must fail");
        h.assertTrue(Transit.fare(1,1000)==180 && Transit.fare(2,10)==30 && Transit.fare(3,10)==100,"Historic fares");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void banking_and_budget(GameTestHelper h) {
        var p=player(h);
        Market.bank(p,0);
        h.assertTrue(balance(p)==39400 && data(p).getLong("bank")==600,"Deposit");
        Market.bank(p,4);Market.bank(p,4);
        h.assertTrue(balance(p)==40000 && data(p).getLong("bank")==0,"No overdraft");
        Market.bank(p,8);Market.bank(p,8);
        h.assertTrue(balance(p)==36400 && data(p).getBoolean("deathPolicy"),"One insurance payment only");
        p.getInventory().setItem(3,new ItemStack(Items.OAK_LOG,8));
        h.assertTrue(Market.sell(p,0) && balance(p)==36880,"Emergency sale");
        h.assertTrue(!Market.sell(p,0) && !Market.sell(p,-1) && !Market.sell(p,99),"Invalid sale");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void actual_recipe_book(GameTestHelper h) {
        int n=0;
        for(var r:h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING))
            if (r.getId().getNamespace().equals(UnderneathTime.ID)) {
                h.assertTrue(!r.getResultItem(h.getLevel().registryAccess()).isEmpty(),"Empty "+r.getId());
                n++;
            }
        h.assertTrue(n>=106,"Only "+n+" workbench recipes");
        for(var s:Story.STEPS) {
            h.assertTrue(item(s.icon())!=Items.AIR && item(s.item())!=Items.AIR,"Invalid story item "+s.flag());
            h.assertTrue(h.getLevel().getServer().getAdvancements().getAdvancement(UnderneathTime.id("story/"+s.flag()))!=null,"Missing story advancement "+s.flag());
        }
        for(var p:Plans.all()) {
            h.assertTrue(!p.result().isEmpty() && !p.first().isEmpty() && (p.bc()==0 || !p.second().isEmpty()),"Bad machine recipe "+p);
            h.assertTrue(p.mb()<=p.kind().timeMax() && p.fe()<=p.kind().energyMax(),"Capacity deadlock "+p);
            h.assertTrue(Plans.find(p.kind(),p.first(),p.second(),p.mode())==p,"Masked recipe "+p);
        }
        for(var r:Rites.ALL) h.assertTrue(item(r.product())!=Items.AIR && r.matches(new ItemStack(item(r.focus())),
                Arrays.stream(r.ring()).map(k->new ItemStack(item(k))).toList()),"Broken rite "+r.name());
        UnderneathTime.LOG.info("QA recipes={} industry={} rituals={} story={}",n,Plans.all().size(),Rites.ALL.size(),Story.STEPS.size());
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=240)
    public static void conduit_chain_and_grinding(GameTestHelper h) {
        var time=place(h,new BlockPos(2,2,2),Kind.MINUTE_PRODUCER);
        var dyn=place(h,new BlockPos(2,2,4),Kind.SPACE_PRODUCER_0);
        var mill=place(h,new BlockPos(5,2,3),Kind.TIME_PULVERIZER);
        for(int x=2;x<5;x++)h.setBlock(x,2,3,Workshop.CONDUIT.get());
        h.assertTrue(!inv(dyn).insertItem(0,new ItemStack(Items.STONE),false).isEmpty(),"Reject non-fuel");
        h.assertTrue(inv(dyn).insertItem(0,new ItemStack(Items.COAL),false).isEmpty(),"Accept coal");
        h.assertTrue(inv(mill).insertItem(0,new ItemStack(Items.AMETHYST_SHARD),false).isEmpty(),"Grinding input");
        h.assertTrue(inv(mill).extractItem(0,1,false).isEmpty(),"Automation cannot extract inputs");
        h.succeedWhen(()->{
            var out=inv(mill).getStackInSlot(2);
            h.assertTrue(out.is(item("time_sand")) && out.getCount()==3 && inv(mill).getStackInSlot(0).isEmpty(),"Waiting for both networks");
        });
    }
    @GameTest(template="empty",timeoutTicks=220)
    public static void tank_roundtrip_and_ceiling(GameTestHelper h) {
        var e=place(h,new BlockPos(5,2,5),Kind.YEAR_PRODUCER);
        var f=e.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new);
        h.assertTrue(f.fill(new FluidStack(Registry.PLASMA.get(),1000),EXECUTE)==0,"Cannot refill producer by pipe");
        h.assertTrue(e.tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),EXECUTE)==0,"Cannot mix in water");
        h.runAfterDelay(30,()->{
            int stored=f.getFluidInTank(0).getAmount();
            h.assertTrue(stored>=31104000,"Year output too low");
            h.assertTrue(f.drain(1000,SIMULATE).getAmount()==1000 && e.tank.getFluidAmount()==stored,"Simulation changed tank");
            f.drain(1000,EXECUTE);
            var nbt=e.saveWithoutMetadata();
            var copy=new Engine(e.getBlockPos(),e.getBlockState());
            copy.load(nbt);
            h.assertTrue(copy.tank.getFluidAmount()==stored-1000,"Fluid serialization");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void diamond_contact(GameTestHelper h) {
        var pos=new BlockPos(4,3,4);
        h.setBlock(pos.below(),Blocks.DIAMOND_BLOCK);
        h.setBlock(pos,Registry.LIQUID.get());
        h.succeedWhen(()->h.assertBlockPresent(Blocks.DIAMOND_ORE,pos));
    }
    @GameTest(template="empty")
    public static void structure_registers_missing_cells(GameTestHelper h) {
        var pos=new BlockPos(5,3,5);
        for(var k:Kind.values()) if(k.large()) {
            var e=place(h,pos,k);
            var cells=Frames.pattern(k);
            for(var c:cells)h.setBlock(c.pos(pos),c.block().get());
            h.assertTrue(Frames.missing(h.getLevel(),e.getBlockPos(),k,false)==-1,"Incomplete "+k);
            h.setBlock(cells.get(0).pos(pos),Blocks.AIR);
            h.assertTrue(Frames.missing(h.getLevel(),e.getBlockPos(),k,false)==0,"Did not locate missing corner");
        }
        h.succeed();
    }
    @GameTest(template="empty")
    public static void four_offerings_commit_once(GameTestHelper h) {
        var p=player(h);
        // The Forge test arena lives at y=-60 even if natural terrain reaches the mountains above it.
        var center=new BlockPos(5,255-h.absolutePos(BlockPos.ZERO).getY(),4);
        h.setBlock(center,Celestial.ALTAR.get());
        var pos=h.absolutePos(center);
        p.setPos(Vec3.atBottomCenterOf(pos.above()));
        h.setBlock(center.above(4),Blocks.OBSIDIAN);
        int n=0;
        for (Direction dir:Direction.Plane.HORIZONTAL) {
            var at=center.relative(dir,2);
            h.setBlock(at,Celestial.PEDESTAL.get());
            ((Pedestal)h.getBlockEntity(at)).put(p,new ItemStack(n++<2?item("time_sand"):Items.GLASS));
        }
        Story.signal(p,"dawn");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.CLOCK,2));
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        h.runAfterDelay(10,()->{
            h.getBlockState(center).use(h.getLevel(),p,InteractionHand.MAIN_HAND,hit);
            h.assertTrue(balance(p)==40000 && p.getMainHandItem().getCount()==2,"Covered altar consumed materials");
            h.setBlock(center.above(4),Blocks.AIR);
        });
        h.runAfterDelay(30,()->{
        var s=h.getBlockState(center);
        UnderneathTime.LOG.info("QA sky altar {} above {} light={}",pos,h.getLevel().getBlockState(pos.above()),h.getLevel().getBrightness(net.minecraft.world.level.LightLayer.SKY,pos.above()));
        s.use(h.getLevel(),p,InteractionHand.MAIN_HAND,hit);
        UnderneathTime.LOG.info("QA altar sky={} height={} holders={} focus={} life={}",h.getLevel().canSeeSky(pos.above()),h.getLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,pos.getX(),pos.getZ()),Celestial.ring(h.getLevel(),pos).stream().map(Pedestal::stack).toList(),p.getMainHandItem(),balance(p));
        h.assertTrue(p.getInventory().countItem(item("moon_lens"))==2,"Lens ritual failed");
        h.assertTrue(balance(p)==39940,"Ritual cost");
        s.use(h.getLevel(),p,InteractionHand.MAIN_HAND,hit);
        h.assertTrue(balance(p)==39940 && p.getMainHandItem().getCount()==1,"Offering consumed twice");
        for (Direction dir:Direction.Plane.HORIZONTAL) h.setBlock(center.relative(dir,2),Blocks.AIR);
        h.setBlock(center,Blocks.AIR);
        h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=3000,batch="towns")
    public static void all_towns_generate(GameTestHelper h) {
        var server=h.getLevel().getServer();
        for(int i=1;i<=3;i++) {
            var l=server.getLevel(Transit.WORLDS.get(i));
            h.assertTrue(l!=null,"Absent dimension "+i);
            var land=Heritage.prepare(l,i);
            UnderneathTime.LOG.info("QA town {} arrival={} marker={} protected={}",i,land,l.getBlockState(land.below(2)),Heritage.protectedAt(l,land));
            h.assertTrue(l.getBlockState(land.below(2)).is(Blocks.LODESTONE),"No landing marker for city "+i);
            h.assertTrue(Heritage.protectedAt(l,land),"Unprotected arrival");
        }
        var first=server.getLevel(Transit.WORLDS.get(1));
        var sign=first.getBlockEntity(new BlockPos(13,110,357));
        h.assertTrue(sign instanceof SignBlockEntity,"Missing portal sign");
        var text=((SignBlockEntity)sign).getFrontText().getMessages(false);
        UnderneathTime.LOG.info("QA portal: {}",Arrays.stream(text).map(c->c.getString()).toList());
        h.assertTrue(text[0].getString().contains("Portal") && text[3].getString().contains("6:0:0"),"Incorrect old portal");
        var third=server.getLevel(Transit.WORLDS.get(3));
        h.assertTrue(third.getBlockState(new BlockPos(616,109,263)).is(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE),"East gate pressure plate");
        BlockPos meeting=new BlockPos(411,13,176);
        h.assertTrue(Heritage.protectedAt(third,meeting) && Transit.safe(third,meeting)!=null,"Conference room");
        h.succeed();
    }
}
