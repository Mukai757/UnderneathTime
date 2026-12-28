package cn.mukai.underneathtime;

import cn.mukai.underneathtime.magic.Celestial;
import cn.mukai.underneathtime.magic.Eclipses;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.common.loot.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.NotNull;
import java.util.*;
import java.util.function.Supplier;
import static cn.mukai.underneathtime.TimeLedger.*;
import static cn.mukai.underneathtime.UnderneathTime.item;

public final class Relics {
    public static class Artifact extends Item {
        public final String name;
        public Artifact(String id,int limit) {
            super(new Item.Properties().stacksTo(limit).rarity(limit==1?Rarity.RARE:Rarity.UNCOMMON));
            name=id;
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
            ItemStack stack=player.getItemInHand(hand);
            if (player instanceof ServerPlayer p) {
                if (name.equals("liber")) {
                    if (p.isShiftKeyDown() && isActive(p)) Transit.open(p); else Relay.sync(p,0);
                } else if (!isActive(p) || !p.isAlive() || p.isSpectator()) tell(p,"先在时之书中签约。");
                else if (!p.getCooldowns().isOnCooldown(this)) activate(p,stack,name);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
        @Override public boolean isFoil(ItemStack stack) {
            return super.isFoil(stack) || stack.hasTag() && (stack.getTag().contains("heart") || stack.getTag().contains("pointDim") || stack.getTag().getBoolean("woven"));
        }
        @Override public boolean isBarVisible(ItemStack s){return capacity(s)>0 && s.hasTag();}
        @Override public int getBarWidth(ItemStack s) {
            return (int)Math.min(13,13L*s.getOrCreateTag().getInt("Seconds")/Math.max(1,capacity(s)));
        }
        @Override public int getBarColor(ItemStack s){return 0x55e4cd;}
        @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag flag) {
            var t=s.getTag();
            if (capacity(s)>0) {
                lines.add(Component.literal("§b"+words(t==null?0:t.getInt("Seconds"))+" §8/ §7"+words(capacity(s))));
                lines.add(Component.literal("§7潜行右击存入，右击全部取回"));
                if(t!=null&&t.getInt("Seconds")>0) lines.add(Component.literal("§6升级或参与合成前请先右击取空"));
            }
            if (t!=null && t.contains("pointDim")) lines.add(Component.literal("§3"+Transit.format(t,"point")));
            if (t!=null && t.contains("heart")) lines.add(Component.literal("§d生命 "+Math.round(t.getFloat("heart"))+"  饥饿 "+t.getInt("food")));
            if (t!=null && t.contains("woven")) lines.add(Component.literal("§6"+(t.getBoolean("woven")?"昼夜同调":"再选择另一段时间")));
        }
    }
    public static int capacity(ItemStack s) {
        if (!(s.getItem() instanceof Artifact a)) return 0;
        return switch(a.name) {
            case "hourglass_1"->60; case "hourglass_2"->3600; case "hourglass_3"->21600;
            case "wristwatch"->86400; case "grand_watch"->2592000; default->0;
        };
    }
    private static void activate(ServerPlayer p,ItemStack s,String id) {
        CompoundTag d=data(p),t=(capacity(s)>0 || id.equals("backtrack_compass"))?s.getOrCreateTag():null;
        boolean shift=p.isShiftKeyDown();
        int cap=capacity(s);
        if (cap>0) {
            int n=Mth.clamp(t.getInt("Seconds"),0,cap);
            if (shift) {
                int moved=(int)Math.min(cap-n,Math.max(0,balance(p)-1));
                if (moved>0 && spend(p,moved)) {n+=moved;Story.signal(p,"store");}
            } else if (n>0 && balance(p)<=LIMIT-n) {credit(p,n);n=0;}
            t.putInt("Seconds",n);
            tell(p,"容器内 "+words(n)+" §7· 身上 "+words(balance(p)));
            return;
        }
        switch(id) {
            case "time_diamond","time_fragment","time_capsule" -> {
                int value=id.equals("time_fragment")?300:id.equals("time_diamond")?3600:21600;
                int units=shift?s.getCount():1;
                if (balance(p)>LIMIT-(long)value*units) {tell(p,"账户已满。");break;}
                credit(p,(long)value*units);
                if (!p.isCreative()) s.shrink(units);
                tell(p,"§b时间 +"+words((long)value*units));
                Story.signal(p,"extend");
            }
            case "chronostice_petals" -> {
                d.putInt("still",Math.max(d.getInt("still"),5));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,100,2));
                Story.signal(p,"petal");
                consume(p,s,60);
            }
            case "fate_pocket_watch","eternal_watch" -> watch(p,s,id.equals("eternal_watch"),shift);
            case "backtrack_compass" -> {
                if (t.hasUUID("owner") && !t.getUUID("owner").equals(p.getUUID())) {tell(p,"罗盘只认刻下坐标的人。");return;}
                if (shift) {
                    t.putUUID("owner",p.getUUID());
                    Transit.save(t,"point",p);
                    tell(p,"回溯罗盘已绑定。致命伤时消耗一小时回到 "+Transit.format(t,"point"));
                    Story.signal(p,"compass");
                } else tell(p,t.contains("pointDim")?"回溯点 "+Transit.format(t,"point"):"潜行右击绑定一个安全落点。");
            }
            case "anchor" -> {
                if (shift) {
                    Transit.save(d,"home",p);
                    tell(p,"已锚定 "+Transit.format(d,"home"));
                    Story.signal(p,"anchor");
                } else Transit.travel(p,5);
            }
            case "remote" -> Relay.sync(p,3);
            case "astrolabe" -> Celestial.observe(p);
            case "rift_key" -> Eclipses.invoke(p);
            case "return_scroll" -> {if (Transit.travel(p,0)) consume(p,s,20);}
            case "dispatch" -> {
                boolean paid=Transit.price(p,1)>0;
                if (Transit.travelWithTicket(p) && paid) consume(p,s,20);
            }
            case "time_wand","phase_wand","stasis_pearl" -> cast(p,s,id);
            case "dawn_scroll","vigil_scroll" -> {
                if (!p.level().dimensionType().hasSkyLight() || p.level().dimensionType().hasFixedTime()) {tell(p,"这里没有昼夜。");break;}
                int index=id.equals("dawn_scroll")?0:1;
                if (!Celestial.grant(p,index)) break;
                consume(p,s,50);
            }
            case "memory_locket" -> {
                if (!d.contains("graveDim")) {tell(p,"没有等待收回的回声。");break;}
                if (balance(p)<=600) {tell(p,"需要十分钟进行回响定位。");break;}
                if (Transit.recall(p,d,"grave")) {spend(p,600);p.getCooldowns().addCooldown(s.getItem(),600);}
                else tell(p,"回声的位置无法安全抵达。");
            }
            default -> {}
        }
        if (!s.isEmpty() && s.hasTag() && s.getTag().isEmpty()) s.setTag(null);
    }
    private static void consume(ServerPlayer p,ItemStack s,int cooldown) {
        p.getCooldowns().addCooldown(s.getItem(),cooldown);
        if (!p.isCreative()) s.shrink(1);
    }
    private static void watch(ServerPlayer p,ItemStack s,boolean advanced,boolean shift) {
        var tag=s.getOrCreateTag();
        if (shift) {
            tag.putUUID("owner",p.getUUID());
            tag.putFloat("heart",p.getHealth());
            tag.putInt("food",p.getFoodData().getFoodLevel());
            tag.putFloat("sat",p.getFoodData().getSaturationLevel());
            if (advanced) Transit.save(tag,"point",p);
            tell(p,"§d宿命已记录。右击重现这一刻。");
            p.playNotifySound(SoundEvents.AMETHYST_BLOCK_HIT,SoundSource.PLAYERS,1,0.65F);
        } else {
            if (!tag.contains("heart") || !tag.hasUUID("owner") || !tag.getUUID("owner").equals(p.getUUID())) {
                tell(p,"请先潜行右击，记录你自己的状态。");return;
            }
            p.setHealth(Mth.clamp(tag.getFloat("heart"),1,p.getMaxHealth()));
            p.getFoodData().setFoodLevel(tag.getInt("food"));
            p.getFoodData().setSaturation(tag.getFloat("sat"));
            if (advanced) {
                p.removeAllEffects();
                p.clearFire();
                p.setAirSupply(p.getMaxAirSupply());
                Transit.recall(p,tag,"point");
            }
            tag.remove("heart");tag.remove("pointDim");
            p.getCooldowns().addCooldown(s.getItem(),advanced?400:6000);
            p.playNotifySound(SoundEvents.TOTEM_USE,SoundSource.PLAYERS,.7f,1.6f);
            Story.signal(p,"rewind");
        }
    }
    private static void cast(ServerPlayer p,ItemStack s,String id) {
        var l=p.serverLevel();
        if (id.equals("phase_wand")) {
            var trace=p.pick(24,0,false);
            if (!(trace instanceof BlockHitResult hit) || trace.getType()!=HitResult.Type.BLOCK) return;
            var at=hit.getBlockPos().relative(hit.getDirection());
            if (!l.mayInteract(p,at) || !l.getWorldBorder().isWithinBounds(at) || !l.getBlockState(at).isAir() || !l.getBlockState(at.above()).isAir()) return;
            if (!spend(p,30)) {tell(p,"跃迁需要 30 秒。");return;}
            p.teleportTo(at.getX()+.5,at.getY()+.1,at.getZ()+.5);
            p.fallDistance=0;
            p.getCooldowns().addCooldown(s.getItem(),80);
            Story.signal(p,"blink");
        } else {
            boolean pearl=id.equals("stasis_pearl");
            if (!pearl && !spend(p,90)) {tell(p,"凝滞需要 90 秒。");return;}
            for(LivingEntity m:l.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(8),mob->mob instanceof Enemy && !mob.getPersistentData().contains("utTrial"))) {
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,120,9));
                m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,120,3));
                l.sendParticles(ParticleTypes.SNOWFLAKE,m.getX(),m.getY()+.8,m.getZ(),15,.6,.6,.6,.015);
            }
            if (pearl) consume(p,s,200); else p.getCooldowns().addCooldown(s.getItem(),240);
            Story.signal(p,"stasis");
        }
        l.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_CLUSTER_BREAK,SoundSource.PLAYERS,1,.6F);
    }
    public static final class Wing extends ElytraItem {
        public final String name;
        public Wing(String id) {
            super(new Item.Properties().durability(id.equals("spacetime_wings")?4096:1080).rarity(Rarity.EPIC).fireResistant());
            name=id;
        }
    }
    private static void flight(ServerPlayer p) {
        var d=data(p);
        var abilities=p.getAbilities();
        ItemStack chest=p.getItemBySlot(EquipmentSlot.CHEST);
        boolean intact=chest.getItem() instanceof Wing && ElytraItem.isFlyEnabled(chest);
        boolean creativeFlight=intact && chest.is(item("spacetime_wings")) && balance(p)>4 && isActive(p);
        if (creativeFlight) {
            if (!abilities.mayfly) {
                d.putBoolean("wingFlight",true);
                abilities.mayfly=true;
                p.onUpdateAbilities();
            }
            if (abilities.flying && d.getBoolean("wingFlight")) {
                if (!d.getBoolean("eternal")) spend(p,3);
                Story.signal(p,"soar");
            }
        } else if (d.getBoolean("wingFlight")) {
            d.remove("wingFlight");
            abilities.flying=false;
            abilities.mayfly=false;
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,140,0));
            p.onUpdateAbilities();
        }
        if (!intact || !p.isFallFlying()) return;
        if (chest.is(item("time_wings")) && p.isSprinting() && spend(p,2)) {
            Vec3 v=p.getDeltaMovement();
            p.setDeltaMovement(v.scale(.8).add(p.getLookAngle().scale(.6)));
            p.hurtMarked=true;
        }
        if (chest.is(item("space_wings")) && p.isShiftKeyDown() && spend(p,2)) {
            p.setDeltaMovement(p.getDeltaMovement().scale(.8).add(0,.5,0));
            p.hurtMarked=true;
        }
    }
    public static void tick(ServerPlayer p) {
        flight(p);
        var d=data(p);
        var off=p.getOffhandItem();
        if (off.is(item("dawn_dial")) && p.level().isDay())
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,45,0,true,false));
        if (off.is(item("dusk_dial")))
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,260,0,true,false));
        if (off.is(item("quiet_dial")) && !p.level().isDay())
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,45,0,true,false));
        var main=p.getMainHandItem();
        if (main.hasTag() && main.getTag().getBoolean("UTBoost")) {
            var t=main.getTag();
            int charges=t.getInt("UTCharge");
            if (charges>0) {
                t.putInt("UTCharge",charges-1);
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED,26,2,false,false));
            } else t.putBoolean("UTBoost",false);
        }
        if (d.getLong("played")%180==0 && p.serverLevel().canSeeSky(p.blockPosition().above())) {
            var r=p.getRandom();
            BlockPos spawn=p.blockPosition().offset(r.nextInt(20)-10,r.nextInt(20)+10,r.nextInt(20)-10);
            ServerLevel l=p.serverLevel();
            if (l.isInWorldBounds(spawn) && l.getBlockState(spawn).isAir()) {
                var drop=new net.minecraft.world.entity.item.ItemEntity(l,spawn.getX()+.5,spawn.getY(),spawn.getZ()+.5,new ItemStack(item("time_fragment")));
                drop.setGlowingTag(true);
                drop.setDeltaMovement(0,-.14,0);
                l.addFreshEntity(drop);
                l.sendParticles(ParticleTypes.DRAGON_BREATH,drop.getX(),drop.getY(),drop.getZ(),38,.4,1.2,.4,.04);
                p.displayClientMessage(Component.literal("§d一枚时间碎片正从天空坠落。"),true);
            }
        }
    }
    public static void bindAction(ServerPlayer p,int action) {
        var s=p.getMainHandItem();
        if (!s.hasTag() || !s.getTag().contains("UTCrystal") || !isActive(p)) {tell(p,"请手持经时间同步器绑定的工具。");return;}
        var t=s.getTag();
        int stored=t.getInt("UTCharge");
        if (action==1) {
            int n=(int)Math.min(Math.max(0,t.getInt("UTLimit")-stored),Math.max(0,balance(p)-1));
            if (spend(p,n)) t.putInt("UTCharge",stored+n);
        } else if (action==2 && stored>0 && balance(p)<=LIMIT-stored) {
            t.putInt("UTCharge",0);
            credit(p,stored);
        } else if (action==0) {
            boolean enabled=!t.getBoolean("UTBoost") && stored>0;
            t.putBoolean("UTBoost",enabled);
            tell(p,enabled?"时间加速已启动。":"加速关闭。工具须有余量。");
        }
        tell(p,"器内 "+words(t.getInt("UTCharge"))+"。");
    }
    @SubscribeEvent public static void mine(BlockEvent.BreakEvent ev) {
        if (!(ev.getPlayer() instanceof ServerPlayer player) || !playing(player) || !isActive(player) || !(ev.getLevel() instanceof ServerLevel l)) return;
        var block=ev.getState();
        var tool=player.getMainHandItem();
        if (tool.hasTag() && tool.getTag().getBoolean("UTBoost")) {
            var t=tool.getTag();
            int tax=block.is(BlockTags.NEEDS_DIAMOND_TOOL)?4:block.is(BlockTags.NEEDS_IRON_TOOL)?2:1;
            t.putInt("UTCharge",Math.max(0,t.getInt("UTCharge")-tax));
        }
        if (block.is(BlockTags.DIAMOND_ORES) && player.hasCorrectToolForDrops(block) && tool.getEnchantmentLevel(Enchantments.SILK_TOUCH)==0 && l.random.nextInt(8)==0) {
            Block.popResource(l,ev.getPos(),new ItemStack(item("time_diamond")));
            Story.signal(player,"lucky");
        }
        if (block.is(BlockTags.BASE_STONE_OVERWORLD) || block.is(Blocks.COBBLESTONE) || block.is(Blocks.COBBLED_DEEPSLATE)) {
            var d=data(player);
            d.putInt("mined",d.getInt("mined")+1);
            if (d.getInt("mined")==32 && role(player)==3) tell(player,"§e考验完成。时之书已开放一世界航线。");
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGH) public static void lastChance(LivingDeathEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !isActive(p) || p.isSpectator() || p.isCreative() || balance(p)<=3600 || p.getCooldowns().isOnCooldown(item("backtrack_compass"))) return;
        if (ev.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) return;
        for (int i=0;i<p.getInventory().getContainerSize();i++) {
            var s=p.getInventory().getItem(i);
            if (!s.is(item("backtrack_compass")) || !s.hasTag()) continue;
            var t=s.getTag();
            if (!t.hasUUID("owner") || !p.getUUID().equals(t.getUUID("owner")) || !t.contains("pointDim")) continue;
            if (!Transit.recall(p,t,"point")) continue;
            spend(p,3600);
            ev.setCanceled(true);
            p.setHealth(Math.min(8,p.getMaxHealth()));
            p.removeAllEffects();
            p.clearFire();p.setAirSupply(p.getMaxAirSupply());
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,200,1));
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,600,0));
            p.getCooldowns().addCooldown(s.getItem(),1200);
            p.playNotifySound(SoundEvents.TOTEM_USE,SoundSource.PLAYERS,.7f,1.4f);
            Story.signal(p,"last_chance");
            return;
        }
    }
    @SubscribeEvent public static void tooltip(ItemTooltipEvent e) {
        var s=e.getItemStack();
        if (s.hasTag() && s.getTag().contains("UTCrystal")) {
            var t=s.getTag();
            e.getToolTip().add(Component.literal("§b绑定时间 "+t.getInt("UTCharge")+" / "+t.getInt("UTLimit")+" s"));
            e.getToolTip().add(Component.literal("§7/ut boost 切换急迫  /ut charge 充能"));
        }
    }
    @SubscribeEvent public static void trades(VillagerTradesEvent e) {
        if (e.getType()!=net.minecraft.world.entity.npc.VillagerProfession.CARTOGRAPHER) return;
        String[] names={"hourglass_1","time_crystal","wristwatch","grand_watch","fate_pocket_watch"};
        int[] price={4,6,16,24,32};
        for(int i=0;i<names.length;i++) {
            int level=i;
            e.getTrades().get(i+1).add((trader,r)->new net.minecraft.world.item.trading.MerchantOffer(
                    new ItemStack(Items.EMERALD,price[level]),new ItemStack(item(names[level])),6,4+level*3,.06f));
        }
    }
    public static class Bloom extends BushBlock implements BonemealableBlock {
        public static final BooleanProperty RIPE=BooleanProperty.create("ripe");
        public Bloom() {
            super(Properties.copy(Blocks.ALLIUM).randomTicks().lightLevel(s->s.getValue(RIPE)?8:2));
            registerDefaultState(stateDefinition.any().setValue(RIPE,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(RIPE);}
        @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx){return Block.box(4,0,4,12,s.getValue(RIPE)?14:9,12);}
        @Override public boolean isRandomlyTicking(BlockState s){return !s.getValue(RIPE);}
        @Override public void randomTick(BlockState state,ServerLevel l,BlockPos p,RandomSource r) {
            if (r.nextInt(l.isDay()?4:2)==0) l.setBlockAndUpdate(p,state.setValue(RIPE,true));
        }
        @Override public boolean isValidBonemealTarget(LevelReader l,BlockPos p,BlockState s,boolean c){return !s.getValue(RIPE);}
        @Override public boolean isBonemealSuccess(Level l,RandomSource r,BlockPos p,BlockState s){return true;}
        @Override public void performBonemeal(ServerLevel l,RandomSource r,BlockPos p,BlockState s){l.setBlockAndUpdate(p,s.setValue(RIPE,true));}
        @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit) {
            if (!s.getValue(RIPE)) return InteractionResult.PASS;
            if (!l.isClientSide) {
                popResource(l,p,new ItemStack(item("chronostice_petals"),1+l.random.nextInt(2)));
                l.setBlockAndUpdate(p,s.setValue(RIPE,false));
                l.playSound(null,p,SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.BLOCKS,1,1.25F);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }
    public static final class Cache extends LootModifier {
        public static final Supplier<Codec<Cache>> CODEC=()->RecordCodecBuilder.create(i->codecStart(i).apply(i,Cache::new));
        Cache(LootItemCondition[] conditions){super(conditions);}
        @Override public Codec<? extends IGlobalLootModifier> codec(){return Registry.CACHE.get();}
        @Override protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot,LootContext c) {
            var id=c.getQueriedLootTableId();
            if (id==null || !id.getNamespace().equals("minecraft") || !id.getPath().startsWith("chests/")) return loot;
            var r=c.getRandom();
            if (r.nextFloat()<.40F) loot.add(new ItemStack(item("time_fragment"),1+r.nextInt(3)));
            if (r.nextFloat()<.15F) loot.add(new ItemStack(item("hourglass_2")));
            if (id.getPath().contains("village") || id.getPath().contains("supply")) return loot;
            int roll=r.nextInt(100);
            String prize=roll<4?"spectacles":roll<11?"backtrack_compass":roll<18?"fate_pocket_watch":roll<25?"wristwatch":roll<30?"time_diamond":null;
            if (prize!=null) loot.add(new ItemStack(item(prize)));
            return loot;
        }
    }
}
