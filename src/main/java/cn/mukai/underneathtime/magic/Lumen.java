package cn.mukai.underneathtime.magic;

import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.UnderneathTime;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;
import java.util.function.*;

/** Liquid time is transportable with standard Forge tanks, but never forms infinite springs. */
public class Lumen extends FluidType {
    public Lumen() {
        super(Properties.create().descriptionId("fluid.underneathtime.chronoplasm").density(1540).viscosity(4200)
            .lightLevel(10).canSwim(true).canDrown(true).canConvertToSource(false).fallDistanceModifier(0.1F)
            .sound(SoundActions.BUCKET_FILL,SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY,SoundEvents.BUCKET_EMPTY));
    }
    @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() {return UnderneathTime.id("block/chronoplasm_still");}
            @Override public ResourceLocation getFlowingTexture() {return UnderneathTime.id("block/chronoplasm_flow");}
            @Override public int getTintColor() {return 0xdfffffff;}
        });
    }
    public static final class Pool extends LiquidBlock {
        public Pool(Supplier<? extends FlowingFluid> fluid,Properties props) {super(fluid,props);}
        @Override public void onPlace(BlockState state,Level level,BlockPos p,BlockState old,boolean move) {
            super.onPlace(state,level,p,old,move);
            if (state.getFluidState().isSource()) level.scheduleTick(p,this,6);
        }
        @Override public void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos other,boolean moving) {
            super.neighborChanged(s,l,p,b,other,moving);
            if (s.getFluidState().isSource()) l.scheduleTick(p,this,6);
        }
        @Override public void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r) {
            if (!l.getFluidState(p).isSourceOfType(Registry.PLASMA.get())) return;
            for (Direction d:Direction.values()) {
                if (l.getBlockState(p.relative(d)).is(Blocks.DIAMOND_BLOCK)) {
                    l.setBlockAndUpdate(p,Blocks.DIAMOND_ORE.defaultBlockState());
                    l.sendParticles(ParticleTypes.REVERSE_PORTAL,p.getX()+.5,p.getY()+.7,p.getZ()+.5,30,.5,.5,.5,.1);
                    l.playSound(null,p,SoundEvents.AMETHYST_CLUSTER_BREAK,SoundSource.BLOCKS,1,.75f);
                    return;
                }
            }
        }
    }
}
