package cn.mukai.underneathtime.magic;

import cn.mukai.underneathtime.TimeLedger;
import cn.mukai.underneathtime.Transit;
import cn.mukai.underneathtime.UnderneathTime;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;
import java.util.*;

/** A stationary arena is never pasted into the player's terrain. All attacks are telegraphed and non-destructive. */
public final class Chronarch extends Monster {
    private static final EntityDataAccessor<Integer> FORM=SynchedEntityData.defineId(Chronarch.class,EntityDataSerializers.INT);
    // One snapshot per cast (and per radius change). Both endpoints use the very same
    // centre, axis and distances. Never infer the ground mark from an interpolated model.
    private static final EntityDataAccessor<CompoundTag> OMEN=SynchedEntityData.defineId(Chronarch.class,EntityDataSerializers.COMPOUND_TAG);
    public static final double TRACK_HALF_WIDTH=1.7, TRACK_LENGTH=20;
    public record Omen(int pattern,Vec3 centre,Vec3 axis,double radius,long end,int duration) {}
    private int castTicks;
    private long castEnd;
    private final ServerBossEvent bar=new ServerBossEvent(Component.empty(),BossEvent.BossBarColor.BLUE,BossEvent.BossBarOverlay.NOTCHED_12);
    private static final DustParticleOptions RED=new DustParticleOptions(new Vector3f(1,.26F,.32F),.76F);
    private static final DustParticleOptions BLUE=new DustParticleOptions(new Vector3f(.2F,.7F,1),.79F);
    private static final DustParticleOptions GOLD=new DustParticleOptions(new Vector3f(1,.66F,.12F),.74F);
    private UUID caller;
    private BlockPos home=BlockPos.ZERO;
    private int phase=0,age=0,attacks=0,delay=90,warning=0,pattern=0,abandoned=0;
    private Vec3 mark=Vec3.ZERO,axis=Vec3.ZERO;
    public Chronarch(EntityType<? extends Chronarch> type,Level level) {super(type,level);xpReward=50;}
    @Override protected void defineSynchedData() {super.defineSynchedData();entityData.define(FORM,0);entityData.define(OMEN,new CompoundTag());}
    public int form() {return entityData.get(FORM);}
    public Omen omen() {
        CompoundTag d=entityData.get(OMEN);
        if(d.isEmpty())return null;
        return new Omen(d.getInt("p"),new Vec3(d.getDouble("x"),d.getDouble("y"),d.getDouble("z")),
                new Vec3(d.getDouble("u"),0,d.getDouble("v")),d.getDouble("r"),d.getLong("end"),d.getInt("duration"));
    }
    private void announce() {
        CompoundTag d=new CompoundTag();
        d.putInt("p",pattern);d.putDouble("x",mark.x);d.putDouble("y",mark.y);d.putDouble("z",mark.z);
        d.putDouble("u",axis.x);d.putDouble("v",axis.z);d.putDouble("r",radius());
        d.putLong("end",castEnd);d.putInt("duration",castTicks);
        entityData.set(OMEN,d);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.02,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,32));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    public void configure(int stage,ServerPlayer p) {
        entityData.set(FORM,stage);
        home=blockPosition();
        caller=p.getUUID();
        getPersistentData().putBoolean("utTrial",true);
        setPersistenceRequired();
        setCustomName(Component.literal(Eclipses.NAMES[stage]));
        setCustomNameVisible(true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(new double[]{96,190,360}[stage]);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(new double[]{5,8,11}[stage]);
        getAttribute(Attributes.ARMOR).setBaseValue(3+stage*3);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.235+stage*.022);
        setHealth(getMaxHealth());
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(new Item[]{Items.IRON_SWORD,Items.DIAMOND_AXE,Items.NETHERITE_SWORD}[stage]));
        setDropChance(EquipmentSlot.MAINHAND,0);
        refreshBar();
    }
    private void refreshBar() {
        bar.setName(Component.literal(Eclipses.NAMES[form()]+"  ·  "+(phase==0?"初鸣":phase==1?"逆行":"终响")));
        bar.setColor(new BossEvent.BossBarColor[]{BossEvent.BossBarColor.BLUE,BossEvent.BossBarColor.PURPLE,BossEvent.BossBarColor.RED}[phase]);
    }
    @Override public void addAdditionalSaveData(CompoundTag d) {
        super.addAdditionalSaveData(d);
        d.putInt("UTForm",form()); d.putInt("UTAge",age);d.putInt("UTPhase",phase);
        if (caller!=null) d.putUUID("UTOwner",caller);
        d.putLong("UTCenter",home.asLong());
    }
    @Override public void readAdditionalSaveData(CompoundTag d) {
        super.readAdditionalSaveData(d);
        entityData.set(FORM,Mth.clamp(d.getInt("UTForm"),0,2));
        age=d.getInt("UTAge");phase=Mth.clamp(d.getInt("UTPhase"),0,2);
        if (d.hasUUID("UTOwner")) caller=d.getUUID("UTOwner");
        home=BlockPos.of(d.getLong("UTCenter"));
        refreshBar();
    }
    @Override public void startSeenByPlayer(ServerPlayer p) {super.startSeenByPlayer(p);bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p) {super.stopSeenByPlayer(p);bar.removePlayer(p);}
    @Override public boolean hurt(DamageSource src,float damage) {
        if (src.is(DamageTypes.FALL) || src.is(DamageTypes.IN_WALL) || src.is(DamageTypes.DROWN)) return false;
        if (src.is(DamageTypes.GENERIC_KILL) || src.is(DamageTypes.FELL_OUT_OF_WORLD)) return super.hurt(src,damage);
        if (age<20) return false;
        return super.hurt(src,Math.min(damage,getMaxHealth()*.18F));
    }
    @Override public void die(DamageSource source) {
        if (!isDeadOrDying() || this.dead) {super.die(source);return;}
        if (level() instanceof ServerLevel l) {
            for (var p:l.players()) if (TimeLedger.isActive(p) && p.isAlive() && !p.isSpectator() && distanceToSqr(p)<=48*48)
                Eclipses.finish(p,form());
            spawnAtLocation(UnderneathTime.item(new String[]{"time_diamond","void_pearl","star_core"}[form()]));
            l.sendParticles(ParticleTypes.END_ROD,getX(),getY()+1.5,getZ(),120,1.2,1.5,1.2,.1);
            l.playSound(null,blockPosition(),SoundEvents.END_PORTAL_SPAWN,SoundSource.HOSTILE,.65F,1.35F);
            bar.removeAllPlayers();
        }
        super.die(source);
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel l) || !isAlive()) return;
        age++;
        bar.setProgress(Mth.clamp(getHealth()/getMaxHealth(),0,1));
        int next=getHealth()<getMaxHealth()*.28F?2:getHealth()<getMaxHealth()*.65F?1:0;
        if (phase<next) {
            phase=next; refreshBar();
            l.playSound(null,blockPosition(),SoundEvents.WARDEN_SONIC_CHARGE,SoundSource.HOSTILE,.9F,1.4F);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,45,1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,240,phase-1));
            delay=32;
            if(warning>0 && pattern==1)announce();
        }
        if (age%20==0) {
            if (!home.closerToCenterThan(position(),40) || getY()<home.getY()-6) {
                var dest=Transit.safe(l,home);
                if (dest!=null) teleportTo(dest.getX()+.5,dest.getY()+.1,dest.getZ()+.5);
            }
            if (l.getNearestPlayer(getX(),getY(),getZ(),46,false)==null) abandoned+=20;else abandoned=0;
            if (abandoned>3600 || age>36000) {
                bar.removeAllPlayers();discard();return;
            }
        }
        if (warning>0) {
            getNavigation().stop();
            if (warning%5==0) draw(l);
            if (--warning==0) {entityData.set(OMEN,new CompoundTag());strike(l);}
            return;
        }
        LivingEntity target=getTarget();
        if (target==null || !target.isAlive() || distanceToSqr(target)>900) return;
        if (--delay>0) return;
        pattern=Math.floorMod(attacks++,form()==0?2:3);
        warning=48-phase*5;
        delay=98-12*form()-15*phase;
        mark=pattern==0?target.position():position();
        axis=target.position().subtract(position()).multiply(1,0,1).normalize();
        if (axis.lengthSqr()<.1) axis=new Vec3(1,0,0);
        castTicks=warning;
        castEnd=l.getGameTime()+warning;
        announce();
        String call=switch(pattern) {
            case 0->"§c逆秒 · 离开红圈";
            case 1->"§b潮汐 · 进入蓝圈";
            default->"§6断轨 · 避开金线";
        };
        for (ServerPlayer p:l.players()) if (distanceToSqr(p)<900) p.displayClientMessage(Component.literal(call),true);
        l.playSound(null,blockPosition(),SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.HOSTILE,1.8f,.6f+pattern*.23f);
        draw(l);
    }
    private double radius() {return pattern==0?3.1+form()*.4:6.5-phase*.6;}
    private void draw(ServerLevel l) {
        if (pattern!=2) {
            for(int i=0;i<40;i++) {
                var a=i*Math.PI/20;
                l.sendParticles(pattern==0?RED:BLUE,mark.x+Math.cos(a)*radius(),mark.y+.25,mark.z+Math.sin(a)*radius(),1,0,.1,0,0);
            }
        } else {
            for(int j=-1;j<=1;j+=2) for(int i=0;i<=25;i++) {
                var point=mark.add(axis.scale(i*TRACK_LENGTH/25)).add(-axis.z*TRACK_HALF_WIDTH*j,.3,axis.x*TRACK_HALF_WIDTH*j);
                l.sendParticles(GOLD,point.x,point.y,point.z,1,0,.25,0,0);
            }
        }
    }
    private void strike(ServerLevel l) {
        draw(l);
        for (ServerPlayer p:l.players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive() || !TimeLedger.isActive(p)) continue;
            var delta=p.position().subtract(mark);
            if (Math.abs(delta.y)>7 || delta.horizontalDistance()>22) continue;
            var along=delta.dot(axis);
            boolean hit=switch(pattern) {
                case 0->delta.horizontalDistance()<=radius();
                case 1->delta.horizontalDistance()>=radius() && delta.horizontalDistance()<18;
                default->along>=0 && along<=TRACK_LENGTH && Math.abs(delta.z*axis.x-delta.x*axis.z)<=TRACK_HALF_WIDTH;
            };
            if (!hit) continue;
            p.hurt(damageSources().indirectMagic(this,this),3+form()*1.5F+phase*.5F);
            if (pattern==0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,50,1));
            if (pattern==1) p.knockback(.55,delta.x,delta.z);
            l.sendParticles(ParticleTypes.SONIC_BOOM,p.getX(),p.getY()+1,p.getZ(),1,0,0,0,0);
        }
        l.playSound(null,blockPosition(),SoundEvents.WARDEN_SONIC_BOOM,SoundSource.HOSTILE,.7F,1.6F);
    }
}
