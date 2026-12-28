package cn.mukai.underneathtime.magic;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.Registry;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import java.util.*;
import static cn.mukai.underneathtime.TimeLedger.*;
import static cn.mukai.underneathtime.UnderneathTime.item;

public final class Celestial {
    public static final String[] SIGNS={"曙光","晚潮","静夜"};
    public static final String[] KEYS={"dawn","dusk","quiet"};
    public static final String[] CONDITIONS={"露天白昼","露天夜晚","露天且 Y≥96"};
    public static final RegistryObject<Block> PEDESTAL=Registry.block("pedestal",Plinth::new);
    public static final RegistryObject<Block> ALTAR=Registry.block("time_altar",Altar::new);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,UnderneathTime.ID);
    public static final RegistryObject<BlockEntityType<Pedestal>> PEDESTAL_ENTITY=ENTITIES.register("pedestal",()->
            BlockEntityType.Builder.of(Pedestal::new,PEDESTAL.get()).build(null));
    public static void init(IEventBus bus) {ENTITIES.register(bus);}
    public static boolean visible(ServerPlayer p,int index) {
        var l=p.serverLevel();
        return l.dimensionType().hasSkyLight() && !l.dimensionType().hasCeiling() && l.canSeeSky(p.blockPosition().above())
            && switch(index) {case 0->l.isDay();case 1->!l.isDay();case 2->p.getY()>=96;default->false;};
    }
    public static void observe(ServerPlayer p) {
        if (!isActive(p)) return;
        var d=data(p);
        if (!d.contains("dial0")) {
            for (int i=0;i<3;i++) d.putInt("dial"+i,p.getRandom().nextInt(9));
        }
        Relay.sync(p,6);
    }
    /** Twelve positions, with an independent observed target for each ring. */
    public static int target(int index,int ring) {
        return Math.floorMod((index+1)*5+(ring+1)*(ring+2)+ring*index,12);
    }
    public static void tune(ServerPlayer p,int code) {
        if (!isActive(p) || p.isSpectator() || code<0 || code>12) return;
        boolean holding=p.getMainHandItem().is(item("astrolabe")) || p.getOffhandItem().is(item("astrolabe"));
        if (!holding) {tell(p,"手持星盘方可观测。");return;}
        CompoundTag d=data(p);
        if (code<3) {d.putInt("study",code);return;}
        int index=d.getInt("study");
        if (code<9) {
            int ring=(code-3)/2,delta=(code%2==1?1:-1);
            d.putInt("dial"+ring,Math.floorMod(d.getInt("dial"+ring)+delta,12));
            return;
        }
        if (index<0 || index>=3) return;
        if (code==9) {
            if (!visible(p,index)) {tell(p,"当前星象需要"+CONDITIONS[index]+"。");return;}
            for (int i=0;i<3;i++) if (d.getInt("dial"+i)!=target(index,i)) {tell(p,"第 "+(i+1)+" 环仍有偏差。");return;}
            grant(p,index);
        } else if (code==10 && Story.has(d,KEYS[index])) {
            d.putInt("aspect",index+1);
            tell(p,"与"+SIGNS[index]+"同调。");
        }
    }
    public static boolean grant(ServerPlayer p,int index) {
        if (index<0 || index>=3 || !isActive(p)) return false;
        if (!Story.has(data(p),KEYS[index])) {
            Story.signal(p,KEYS[index]);
            give(p,item("time_fragment"),2);
            tell(p,"§6记录了"+SIGNS[index]+"。此后即使时辰改变，也能使用这一星象的仪式。");
        }
        data(p).putInt("aspect",index+1);
        p.playNotifySound(SoundEvents.BEACON_ACTIVATE,SoundSource.PLAYERS,.7F,1.4F);
        p.serverLevel().sendParticles(ParticleTypes.END_ROD,p.getX(),p.getY()+1.5,p.getZ(),44,.25,.8,.25,.05);
        return true;
    }
    public static final class Plinth extends BaseEntityBlock {
        private static final VoxelShape FORM=Shapes.or(box(1,0,1,15,3,15),box(4,3,4,12,11,12),box(1,11,1,15,14,15));
        public Plinth(){super(Registry.metal().noOcclusion().lightLevel(s->5));}
        @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return FORM;}
        @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Pedestal(p,s);}
        @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving) {
            if (s.getBlock()!=next.getBlock() && !l.isClientSide && l.getBlockEntity(p) instanceof Pedestal be && !be.stack().isEmpty())
                Block.popResource(l,p,be.stack().copy());
            super.onRemove(s,l,p,next,moving);
        }
        @Override public InteractionResult use(BlockState s,Level l,BlockPos pos,Player player,InteractionHand h,BlockHitResult hit) {
            if (l.isClientSide) return InteractionResult.SUCCESS;
            if (!(player instanceof ServerPlayer p) || !(l.getBlockEntity(pos) instanceof Pedestal be)) return InteractionResult.PASS;
            if (!be.owns(p)) {tell(p,"这份供物已由另一位术士锁定。");return InteractionResult.CONSUME;}
            ItemStack held=p.getItemInHand(h);
            if (!be.stack().isEmpty()) {
                ItemStack take=be.stack().copy();
                be.put(p,ItemStack.EMPTY);
                if (!p.addItem(take) && !take.isEmpty()) p.drop(take,false);
            } else if (!held.isEmpty()) {
                ItemStack one=held.copy();
                one.setCount(1);
                if (!p.isCreative()) held.shrink(1);
                be.put(p,one);
            } else tell(p,"持一份仪式材料右击放下，再次右击取回。");
            l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_HIT,SoundSource.BLOCKS,1f,1.25f);
            return InteractionResult.CONSUME;
        }
    }
    public static List<Pedestal> ring(Level level,BlockPos pos) {
        List<Pedestal> result=new ArrayList<>();
        for (Direction dir:Direction.Plane.HORIZONTAL) if (level.getBlockEntity(pos.relative(dir,2)) instanceof Pedestal be) result.add(be);
        return result;
    }
    /** Only the visual announcement crosses the network, using the vanilla block event.
     * Materials, products and every ledger entry stay on the original server-side path. */
    public static final class Projection extends net.minecraftforge.eventbus.api.Event {
        public final Level level;
        public final BlockPos centre;
        public final Rites.Rite rite;
        Projection(Level level,BlockPos centre,Rites.Rite rite) {
            this.level=level;this.centre=centre.immutable();this.rite=rite;
        }
    }
    public static final class Altar extends Block {
        private static final int PROJECT=83;
        @Override public boolean triggerEvent(BlockState state,Level level,BlockPos pos,int id,int code){
            if(id!=PROJECT)return super.triggerEvent(state,level,pos,id,code);
            if(code<0 || code>=Rites.ALL.size())return false;
            if(level.isClientSide)
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new Projection(level,pos,Rites.ALL.get(code)));
            return true;
        }
        public Altar(){super(Registry.metal().lightLevel(s->11).noOcclusion());}
        @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c) {return box(0,0,0,16,14,16);}
        @Override public InteractionResult use(BlockState s,Level level,BlockPos pos,Player player,InteractionHand h,BlockHitResult hit) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel l) || !isActive(p)) return InteractionResult.PASS;
            var held=p.getItemInHand(h);
            if (held.isEmpty() || held.is(item("liber"))) { Relay.sync(p,5);return InteractionResult.CONSUME; }
            var ring=ring(level,pos);
            if (!level.canSeeSky(pos.above())) {tell(p,"祭坛中心的正上方必须通向天空。");return InteractionResult.CONSUME;}
            if (ring.size()!=4) {
                tell(p,"以核心为中心，四个正方向各隔一格放时砂基座。已有 "+ring.size()+" / 4。");
                for (Direction dir:Direction.Plane.HORIZONTAL) {
                    var at=pos.relative(dir,2);
                    if (!(level.getBlockEntity(at) instanceof Pedestal)) l.sendParticles(ParticleTypes.END_ROD,at.getX()+.5,at.getY()+.5,at.getZ()+.5,14,.2,.3,.2,.015);
                }
                return InteractionResult.CONSUME;
            }
            if (ring.stream().anyMatch(a->!a.owns(p))) {tell(p,"请使用你自己的四份供物。");return InteractionResult.CONSUME;}
            var list=ring.stream().map(Pedestal::stack).toList();
            var match=Rites.ALL.stream().filter(r->r.matches(held,list)).findFirst();
            if (match.isEmpty()) {tell(p,"供物未共鸣。空手右击核心查看所有仪式。");return InteractionResult.CONSUME;}
            var rite=match.get();
            if (!Story.has(data(p),KEYS[rite.aspect()])) {tell(p,"还未在星盘上观测到"+SIGNS[rite.aspect()]+"。");return InteractionResult.CONSUME;}
            int cost=data(p).getInt("aspect")==rite.aspect()+1?rite.cost()*3/4:rite.cost();
            if (!spend(p,cost)) {tell(p,"仪式需要 "+words(cost)+"，另留一秒。");return InteractionResult.CONSUME;}
            if (!p.isCreative()) held.shrink(1);
            for (var be:ring) {
                be.put(p,ItemStack.EMPTY);
                var start=be.getBlockPos();
                for (int i=0;i<=16;i++) {
                    double q=i/16.;
                    l.sendParticles(ParticleTypes.END_ROD,.5+Mth.lerp(q,start.getX(),pos.getX()),start.getY()+1+Math.sin(q*Math.PI)*1.3,.5+Mth.lerp(q,start.getZ(),pos.getZ()),1,.03,.03,.03,.005);
                }
            }
            give(p,item(rite.product()),rite.count());
            l.blockEvent(pos,this,PROJECT,Rites.ALL.indexOf(rite));
            l.sendParticles(ParticleTypes.REVERSE_PORTAL,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,60,.55,.45,.55,.12);
            l.playSound(null,pos,SoundEvents.BEACON_POWER_SELECT,SoundSource.BLOCKS,.85f,1.4f);
            tell(p,"§6"+rite.name()+" §7· 消耗 "+words(cost));
            Story.signal(p,"rite");
            if (!rite.product().contains(":")) Story.signal(p,rite.product());
            return InteractionResult.CONSUME;
        }
    }
}
