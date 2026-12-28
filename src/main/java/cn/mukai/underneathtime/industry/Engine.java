package cn.mukai.underneathtime.industry;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.gear.Gear;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.*;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.*;
import java.util.*;
import static cn.mukai.underneathtime.UnderneathTime.item;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;

public final class Engine extends BlockEntity implements MenuProvider {
    public static final int IDLE=0, ACTIVE=1, NO_FLUID=2, NO_POWER=3, FULL=4, MISSING=5, WAIT=6, PAUSED=7, BAD=8, OWNER_OFFLINE=9;
    public final Kind kind;
    public final FluidTank tank;
    public final ItemStackHandler items;
    UUID owner;
    int mode, energy, progress, goal, burn, fuel, status, missing=-1;
    boolean paused;
    private boolean assembled;
    private long lastBeat=-100;
    private int chain, lastPlan=-1;
    private long fieldUntil;
    private LazyOptional<IItemHandler> hopper;
    private LazyOptional<IEnergyStorage> power;
    private LazyOptional<IFluidHandler> fluid;

    public Engine(BlockPos pos,BlockState state) {
        super(Workshop.ENGINE.get(),pos,state);
        this.kind=((EngineBlock)state.getBlock()).kind;
        assembled=!kind.large();
        tank=new FluidTank(kind.timeMax(),f->f.getFluid()==Registry.PLASMA.get()){
            @Override protected void onContentsChanged() {setChanged();}
        };
        items=new ItemStackHandler(3) {
            @Override public boolean isItemValid(int slot,ItemStack stack) {
                return Engine.this.accepts(slot,stack);
            }
            @Override protected void onContentsChanged(int slot) { setChanged(); }
        };
        ports();
    }
    public boolean restricted(Player p) {
        return (kind==Kind.TIME_SHOP || kind==Kind.RELAY_STATION) && owner!=null && !p.getUUID().equals(owner);
    }
    public FluidTank manual() {return tank;}
    private void ports() {
        power=LazyOptional.of(()->new Ports.Energy(this));
        fluid=LazyOptional.of(()->new Ports.Liquid(this));
        hopper=LazyOptional.of(()->new Ports.Items(this));
    }
    @Override public void invalidateCaps() {
        super.invalidateCaps();
        if (power!=null) {power.invalidate();fluid.invalidate();hopper.invalidate();}
    }
    @Override public void reviveCaps() {super.reviveCaps();ports();}
    @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap,@Nullable Direction side) {
        if (!isRemoved() && power!=null) {
            if (cap==ForgeCapabilities.ENERGY && !kind.emitsTime()) return power.cast();
            if (cap==ForgeCapabilities.FLUID_HANDLER && kind!=Kind.METRONOME) return fluid.cast();
            if (cap==ForgeCapabilities.ITEM_HANDLER && (!kind.producer() || kind.power()) && kind!=Kind.CLOCK_TOWER) return hopper.cast();
        }
        return super.getCapability(cap,side);
    }
    public int comparator() {
        if (kind.emitsTime()) return (int)(15L*tank.getFluidAmount()/kind.timeMax());
        if (kind.emitsFE()) return (int)(15L*energy/kind.energyMax());
        return items.getStackInSlot(2).isEmpty()?0:15;
    }
    private boolean accepts(int slot,ItemStack stack) {
        if (stack.isEmpty() || slot>1) return false;
        if (kind.power()) return slot==0 && ForgeHooks.getBurnTime(stack,RecipeType.SMELTING)>0;
        if (kind==Kind.TIME_BINDER) return slot==0?(stack.isDamageableItem() && stack.getMaxStackSize()==1):
            Relics.capacity(stack)>0 || stack.is(item("time_sand"));
        if (kind==Kind.RELAY_STATION) return slot==0 && mode<8 && stack.getItem().canFitInsideContainerItems();
        if (kind==Kind.TIME_SHOP) {
            if (slot!=0) return false;
            for (var lot:Market.LOTS) if (lot.accepts(stack)) return true;
            return false;
        }
        for (var recipe:Plans.of(kind)) if (recipe.accepts(stack,slot)) return true;
        return false;
    }
    @Override protected void saveAdditional(CompoundTag d) {
        super.saveAdditional(d);
        if (owner!=null) d.putUUID("owner",owner);
        d.put("inventory",items.serializeNBT());
        d.put("tank",tank.writeToNBT(new CompoundTag()));
        d.putInt("energy",energy);
        d.putInt("mode",mode);
        d.putInt("progress",progress);
        d.putInt("burn",burn);
        d.putInt("fuel",fuel);
        d.putInt("plan",lastPlan);
        d.putBoolean("paused",paused);
    }
    @Override public void load(CompoundTag d) {
        super.load(d);
        owner=d.hasUUID("owner")?d.getUUID("owner"):null;
        if (d.contains("inventory")) items.deserializeNBT(d.getCompound("inventory"));
        if (d.contains("tank")) tank.readFromNBT(d.getCompound("tank"));
        energy=Mth.clamp(d.getInt("energy"),0,kind.energyMax());
        mode=Mth.clamp(d.getInt("mode"),0,kind.modeCount()-1);
        progress=Math.max(0,d.getInt("progress"));
        burn=Math.max(0,d.getInt("burn"));
        fuel=Math.max(0,d.getInt("fuel"));
        lastPlan=d.getInt("plan");
        paused=d.getBoolean("paused");
    }
    void release(Level level,BlockPos pos) {
        for(int i=0;i<3;i++) {
            var s=items.extractItem(i,Integer.MAX_VALUE,false);
            if (!s.isEmpty()) Containers.dropItemStack(level,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,s);
        }
    }
    @Override public Component getDisplayName() {return getBlockState().getBlock().getName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player p) {return new EngineMenu(id,inv,this);}
    private ServerPlayer player() {
        return owner!=null && level instanceof ServerLevel sl?sl.getServer().getPlayerList().getPlayer(owner):null;
    }
    void record(String name) {
        var p=player();
        if (p!=null && TimeLedger.isActive(p)) Story.signal(p,name);
    }
    void control(int button) {
        if (button==0) paused=!paused;
        if (button==1) {
            mode=(mode+1)%kind.modeCount();
            progress=0;
        }
        if (button==2 && level!=null) missing=Frames.missing(level,worldPosition,kind,true);
        setChanged();
    }
    private boolean fits(ItemStack output) {
        var existing=items.getStackInSlot(2);
        return existing.isEmpty() || (ItemStack.isSameItemSameTags(existing,output) && existing.getCount()+output.getCount()<=existing.getMaxStackSize());
    }
    private void output(ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack out=items.getStackInSlot(2);
        if (out.isEmpty()) items.setStackInSlot(2,stack);
        else {out.grow(stack.getCount());setChanged();}
    }
    private void remove(int slot,int count) {
        if (count>0) items.extractItem(slot,count,false);
    }
    private boolean ready(int mb,int fe) {
        if (tank.getFluidAmount()<mb) {status=NO_FLUID;return false;}
        if (energy<fe) {status=NO_POWER;return false;}
        return true;
    }
    private void pay(int mb,int fe) {
        energy-=fe;
        if (mb>0) tank.drain(mb,EXECUTE);
        setChanged();
    }
    public static void tick(Level l,BlockPos pos,BlockState state,Engine e) {
        if (!(l instanceof ServerLevel sl)) return;
        long now=l.getGameTime();
        long t=now+(pos.asLong()&0xFF);
        boolean enabled=!e.paused && !l.hasNeighborSignal(pos);
        if (e.kind.large() && (t%20==0 || e.missing==-1 && !e.assembled)) {
            e.missing=Frames.missing(l,pos,e.kind,false);
            e.assembled=e.missing<0;
        }
        if (!enabled) e.status=PAUSED;
        else if (!e.assembled) e.status=MISSING;
        else if (e.kind.emitsTime()) {
            if (t%20==0) e.gather(sl,pos);
        } else if (e.kind.power()) e.generate(now);
        else if (e.kind==Kind.METRONOME) { e.status=now-e.lastBeat<20?ACTIVE:WAIT; }
        else if (e.kind==Kind.CLOCK_TOWER) { if (t%20==0) e.field(sl,pos,now); }
        else if (e.kind==Kind.RELAY_STATION || e.kind==Kind.TIME_SHOP || e.kind==Kind.TIME_BINDER) {
            if (t%20==0) e.special(sl);
        } else e.process(sl,now);

        if (enabled && e.kind.producer() && t%5==0) Conduit.distribute(e,l,pos,e.kind.emitsTime()?t/20:t/5);
        if (t%10==0 && state.getValue(EngineBlock.LIT)!=(e.status==ACTIVE)) {
            l.setBlock(pos,state.setValue(EngineBlock.LIT,e.status==ACTIVE),Block.UPDATE_CLIENTS);
        }
        if (t%20==0 && e.status==ACTIVE) {
            l.updateNeighbourForOutputSignal(pos,state.getBlock());
            if (e.kind.large() || e.kind.emitsTime()) sl.sendParticles(ParticleTypes.ENCHANT,pos.getX()+.5,pos.getY()+1.12,pos.getZ()+.5,3,.28,.12,.28,.15);
        }
    }
    private void gather(ServerLevel l,BlockPos pos) {
        if (tank.getSpace()==0) {status=FULL;return;}
        boolean solar=kind==Kind.SUNDIAL;
        boolean open=l.canSeeSky(pos.above()) && !l.dimensionType().hasCeiling();
        if (solar && (!open || !l.isDay() || l.isRainingAt(pos.above()))) {status=WAIT;return;}
        int n=solar?12:kind.rate;
        if (open && !l.isDay() && kind.tier>=1) n+=Math.max(1,(int)(n*l.getMoonBrightness()*0.5f));
        if (l.getGameTime()<fieldUntil) n*=2;
        tank.fill(new FluidStack(Registry.PLASMA.get(),Math.min(n,tank.getSpace())),EXECUTE);
        status=ACTIVE;
        record("first_drop");
    }
    private void generate(long now) {
        int base=kind.flux();
        int room=(kind.energyMax()-energy)/base;
        if (room<=0) {status=FULL;return;}
        if (burn<=0) {
            ItemStack stack=items.getStackInSlot(0);
            int length=ForgeHooks.getBurnTime(stack,RecipeType.SMELTING);
            if (length<=0) {status=IDLE;return;}
            ItemStack remainder=stack.getCraftingRemainingItem();
            if (!remainder.isEmpty() && !fits(remainder)) {status=FULL;return;}
            burn=fuel=length;
            remove(0,1);
            output(remainder);
        }
        int free=now<fieldUntil?2:1;
        int boost=mode==0?0:Math.min(mode==1?1:100,Math.min(tank.getFluidAmount(),Math.max(0,(Math.min(room,burn)-free)/20)));
        int steps=Math.min(room,Math.min(burn,free+boost*20));
        if (boost>0) {tank.drain(boost,EXECUTE);record("turbo");}
        energy+=steps*base;
        burn-=steps;
        status=ACTIVE;
        if (burn==0 || burn+steps==fuel) record("first_flux");
        setChanged();
    }
    public void beat(ServerPlayer p) {
        if (!(level instanceof ServerLevel l) || paused || l.hasNeighborSignal(worldPosition)) return;
        long now=l.getGameTime(), dt=now-lastBeat;
        if (dt<5) return;
        chain=dt>=17 && dt<=23?Math.min(8,chain+1):1;
        lastBeat=now;
        int gain=250*chain;
        energy=Math.min(kind.energyMax(),energy+gain);
        l.playSound(null,worldPosition,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,0.75F,0.7F+chain*0.085F);
        l.sendParticles(ParticleTypes.NOTE,worldPosition.getX()+.5,worldPosition.getY()+1.25,worldPosition.getZ()+.5,1,0.1,0.1,0.1,0);
        p.displayClientMessage(Component.literal("§e♪ ×"+chain+"   §b+"+gain+" FE  §7每秒轻敲一次"),true);
        if (chain>=6) Story.signal(p,"rhythm");
        setChanged();
    }

    private void process(ServerLevel l,long now) {
        var a=items.getStackInSlot(0);
        var b=items.getStackInSlot(1);
        Plans.Plan plan=Plans.find(kind,a,b,mode);
        if (plan==null) {
            if (progress!=0) {progress=0;setChanged();}
            goal=0;
            status=a.isEmpty()?IDLE:BAD;
            return;
        }
        int planKey=Plans.all().indexOf(plan);
        if (lastPlan!=planKey) {progress=0;lastPlan=planKey;}
        goal=plan.ticks();
        // A paradox run can leave either the advertised product or iron nuggets. Reserve
        // the output slot before starting so a blocked failure cannot be rolled again.
        if (kind==Kind.PARADOX_FURNACE && !items.getStackInSlot(2).isEmpty()) {status=FULL;return;}
        if (!fits(plan.result())) {status=FULL;return;}
        if (!ready(plan.mb(),plan.fe())) return;
        status=ACTIVE;
        progress+=now<fieldUntil?3:1;
        setChanged();
        if (progress<goal) return;
        // Check structure again at commit to keep the last partial second from bypassing the frame.
        if (kind.large() && Frames.missing(l,worldPosition,kind,false)>=0) {assembled=false;status=MISSING;return;}
        boolean failure=kind==Kind.PARADOX_FURNACE && l.random.nextInt(5)==0;
        ItemStack result=failure?new ItemStack(Items.IRON_NUGGET,3):plan.result();
        if (!fits(result)) {status=FULL;progress=goal;return;}
        progress=0;
        remove(0,plan.ac()); remove(1,plan.bc());
        pay(plan.mb(),plan.fe());
        output(result);
        record("work_"+kind.id);
        if (failure) record("paradox_loss");
        else if (!plan.output().contains(":")) record(plan.output());
        l.playSound(null,worldPosition,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,0.35F,failure?0.5F:1.2F);
    }
    private void field(ServerLevel l,BlockPos pos,long now) {
        if (!ready(720,2400)) return;
        status=ACTIVE;
        pay(720,2400);
        double radius=8;
        if (mode==0) {
            // Only accelerate known processors. Foreign tile entities never receive extra ticks.
            for(int sx=-1;sx<=1;sx++) for(int sz=-1;sz<=1;sz++) {
                int cx=(pos.getX()>>4)+sx, cz=(pos.getZ()>>4)+sz;
                var chunk=l.getChunkSource().getChunkNow(cx,cz);
                if (chunk==null) continue;
                for (var be:chunk.getBlockEntities().values()) if (be instanceof Engine e && e!=this && e.worldPosition.closerThan(pos,radius+1))
                    e.fieldUntil=now+25;
            }
            for(int i=0;i<16;i++) {
                BlockPos crop=pos.offset(l.random.nextInt(13)-6,l.random.nextInt(3)-1,l.random.nextInt(13)-6);
                if (l.hasChunkAt(crop) && l.getBlockState(crop).getBlock() instanceof CropBlock block && !block.isMaxAge(l.getBlockState(crop)))
                    block.growCrops(l,crop,l.getBlockState(crop));
            }
        } else {
            for(LivingEntity e:l.getEntitiesOfClass(LivingEntity.class,new AABB(pos).inflate(radius))) {
                if (mode==1 && e instanceof Enemy && !e.getPersistentData().contains("utTrial")) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,34,9,false,false));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,34,4,false,false));
                    e.setDeltaMovement(0,Math.min(0,e.getDeltaMovement().y),0);
                } else if (mode==2 && e instanceof ServerPlayer player) {
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,45,0,false,false));
                    e.addEffect(new MobEffectInstance(MobEffects.REGENERATION,65,0,false,false));
                    var d=TimeLedger.data(player);
                    d.putInt("still",Math.max(2,d.getInt("still")));
                }
            }
        }
        for(int i=0;i<18;i++) {
            double angle=i*Math.PI/9+now*.01;
            l.sendParticles(mode==0?ParticleTypes.WAX_OFF:mode==1?ParticleTypes.SOUL_FIRE_FLAME:ParticleTypes.END_ROD,
                    pos.getX()+.5+radius*Math.cos(angle),pos.getY()+.25,pos.getZ()+.5+radius*Math.sin(angle),1,0,.15,0,0);
        }
        record("field_"+mode);
    }
    private void special(ServerLevel l) {
        var a=items.getStackInSlot(0);
        if (kind==Kind.TIME_BINDER) {synchronize(a,items.getStackInSlot(1));return;}
        if (owner==null) {status=OWNER_OFFLINE;return;}
        if (kind==Kind.TIME_SHOP) {
            if (a.isEmpty()) {status=IDLE;return;}
            ServerPlayer seller=player();
            if (seller==null || !TimeLedger.playing(seller)) {status=OWNER_OFFLINE;return;}
            if (!ready(60,2000)) return;
            int sold=Market.automate(seller,a,new int[]{300,900,3600,14400}[mode]);
            if (sold<=0) {status=WAIT;return;}
            remove(0,sold);
            pay(60,2000);
        } else {
            var mail=Parcels.of(l);
            if (mode<8) {
                if (a.isEmpty()) {status=IDLE;return;}
                if (!ready(360,4800)) return;
                if (!mail.send(owner,mode,a)) {status=WAIT;return;}
                remove(0,a.getCount());
                pay(360,4800);
            } else {
                ItemStack parcel=mail.peek(owner,mode);
                if (parcel.isEmpty()) {status=WAIT;return;}
                if (!fits(parcel)) {status=FULL;return;}
                if (!ready(360,4800)) return;
                mail.take(owner,mode);
                output(parcel);
                pay(360,4800);
                record("parcel");
            }
        }
        status=ACTIVE;
    }
    private void synchronize(ItemStack tool,ItemStack medium) {
        if (tool.isEmpty()) {status=IDLE;return;}
        if (!items.getStackInSlot(2).isEmpty()) {status=FULL;return;}
        ItemStack modified=tool.copy();
        var tag=modified.getOrCreateTag();
        if (mode==0) {
            if (Gear.isGear(tool) || Relics.capacity(medium)==0 || tag.contains("UTCrystal")) {status=BAD;return;}
            if (!ready(60,1200)) return;
            tag.putString("UTCrystal",Objects.requireNonNull(ForgeRegistries.ITEMS.getKey(medium.getItem())).toString());
            tag.putInt("UTLimit",Relics.capacity(medium));
            tag.putInt("UTCharge",medium.getOrCreateTag().getInt("Seconds"));
            remove(1,1);
            record("binding");
        } else if (mode==1) {
            if (!tag.contains("UTCrystal") || !medium.isEmpty()) {status=BAD;return;}
            if (!ready(60,1200)) return;
            var key=net.minecraft.resources.ResourceLocation.tryParse(tag.getString("UTCrystal"));
            Item container=key==null?null:ForgeRegistries.ITEMS.getValue(key);
            if (container==null || container==Items.AIR || Relics.capacity(new ItemStack(container))==0) {status=BAD;return;}
            ItemStack recovered=new ItemStack(container);
            recovered.getOrCreateTag().putInt("Seconds",Mth.clamp(tag.getInt("UTCharge"),0,Relics.capacity(recovered)));
            tag.remove("UTCrystal");tag.remove("UTLimit");tag.remove("UTCharge");tag.remove("UTBoost");
            items.setStackInSlot(1,recovered);
        } else {
            if (!medium.is(item("time_sand")) || !tool.isDamaged()) {status=BAD;return;}
            if (!ready(60,1200)) return;
            modified.setDamageValue(Math.max(0,tool.getDamageValue()-256));
            remove(1,1);
            record("mending");
        }
        remove(0,1);
        output(modified);
        pay(60,1200);
        status=ACTIVE;
    }
}
