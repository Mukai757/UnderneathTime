package cn.mukai.underneathtime.industry;

import cn.mukai.underneathtime.Registry;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import java.util.*;

/** A short, lossless bus for chronoplasm and FE. Iteration never requests an unloaded chunk. */
public final class Conduit extends Block {
    public static final Map<Direction,BooleanProperty> LINKS=PipeBlock.PROPERTY_BY_DIRECTION;
    private static final VoxelShape[] SHAPES=new VoxelShape[64];
    static {
        for(int mask=0;mask<64;mask++) {
            VoxelShape s=box(5,5,5,11,11,11);
            for(Direction dir:Direction.values()) if ((mask&(1<<dir.ordinal()))!=0) {
                int x=dir.getStepX()*5,y=dir.getStepY()*5,z=dir.getStepZ()*5;
                s=Shapes.or(s,box(5+x,5+y,5+z,11+x,11+y,11+z));
            }
            SHAPES[mask]=s.optimize();
        }
    }
    public Conduit() {
        super(Registry.metal().noOcclusion().lightLevel(s->6));
        var state=stateDefinition.any();
        for (var key:LINKS.values()) state=state.setValue(key,false);
        registerDefaultState(state);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        LINKS.values().forEach(b::add);
    }
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        int mask=0;
        for(Direction dir:Direction.values()) if (s.getValue(LINKS.get(dir))) mask|=1<<dir.ordinal();
        return SHAPES[mask];
    }
    private boolean connects(BlockState b) {return b.is(this) || b.hasBlockEntity();}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState state=defaultBlockState();
        for (var d:Direction.values()) state=state.setValue(LINKS.get(d),connects(c.getLevel().getBlockState(c.getClickedPos().relative(d))));
        return state;
    }
    @Override public BlockState updateShape(BlockState s,Direction d,BlockState n,LevelAccessor l,BlockPos p,BlockPos at) {
        return s.setValue(LINKS.get(d),connects(n));
    }
    private record End(BlockEntity be,Direction side) {}
    static void distribute(Engine e,Level level,BlockPos pos,long step) {
        boolean energy=e.kind.emitsFE();
        int available=energy?e.energy:e.tank.getFluidAmount();
        if (available==0) return;
        List<End> ends=new ArrayList<>();
        Set<BlockPos> seen=new HashSet<>();
        Set<BlockPos> connected=new HashSet<>();
        Deque<BlockPos> queue=new ArrayDeque<>();
        seen.add(pos); queue.add(pos);
        while (!queue.isEmpty()) {
            BlockPos node=queue.removeFirst();
            for (var d:Direction.values()) {
                var target=node.relative(d);
                if (seen.contains(target) || !level.hasChunkAt(target)) continue;
                if (level.getBlockState(target).is(Workshop.CONDUIT.get())) {
                    if (seen.size()<=64) {seen.add(target);queue.addLast(target);}
                    continue;
                }
                BlockEntity be=level.getBlockEntity(target);
                if (be==null || be==e || (be instanceof Engine en && (energy?en.kind.producer():en.kind.emitsTime()))) continue;
                if (!connected.contains(target) && (energy?be.getCapability(ForgeCapabilities.ENERGY,d.getOpposite()).isPresent():
                        be.getCapability(ForgeCapabilities.FLUID_HANDLER,d.getOpposite()).isPresent())) {
                    ends.add(new End(be,d.getOpposite()));
                    connected.add(target);
                }
            }
        }
        int size=ends.size();
        // Rotate the first sink as well as dividing capacity, so single mB packets do not starve distant ends.
        for (int n=0;n<size && available>0;n++) {
            End end=ends.get((int)Math.floorMod(step+n,size));
            int limit=(int)(((long)available+size-n-1)/(size-n));
            int used;
            if (energy) {
                var sink=end.be.getCapability(ForgeCapabilities.ENERGY,end.side).orElse(null);
                if (sink==null || !sink.canReceive()) continue;
                used=Math.min(limit,Math.max(0,sink.receiveEnergy(limit,false)));
                e.energy-=used;
            } else {
                var sink=end.be.getCapability(ForgeCapabilities.FLUID_HANDLER,end.side).orElse(null);
                if (sink==null) continue;
                used=Math.min(limit,Math.max(0,sink.fill(new FluidStack(Registry.PLASMA.get(),limit),FluidAction.EXECUTE)));
                if (used>0) e.tank.drain(used,FluidAction.EXECUTE);
            }
            if (used>0) { available-=used;e.setChanged(); }
        }
    }
}
