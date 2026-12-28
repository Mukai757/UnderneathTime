package cn.mukai.underneathtime.industry;

import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.TimeLedger;
import cn.mukai.underneathtime.Story;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class EngineBlock extends BaseEntityBlock {
    public static final BooleanProperty LIT=BlockStateProperties.LIT;
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public final Kind kind;
    public EngineBlock(Kind kind) {
        super(Registry.metal().lightLevel(s->s.getValue(LIT)?12:2).noOcclusion());
        this.kind=kind;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACING,LIT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override public BlockState rotate(BlockState state,Rotation rot) { return state.setValue(FACING,rot.rotate(state.getValue(FACING))); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new Engine(p,s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t) {
        return l.isClientSide?null:createTickerHelper(t,Workshop.ENGINE.get(),Engine::tick);
    }
    @Override public void setPlacedBy(Level l,BlockPos pos,BlockState state,@Nullable LivingEntity placer,ItemStack stack) {
        if (l.getBlockEntity(pos) instanceof Engine e && placer instanceof ServerPlayer player) {
            e.owner=player.getUUID();
            e.setChanged();
            Story.signal(player,kind.id);
        }
    }
    @Override public InteractionResult use(BlockState state,Level l,BlockPos at,Player p,InteractionHand hand,BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(p instanceof ServerPlayer player) || !(l.getBlockEntity(at) instanceof Engine e)) return InteractionResult.PASS;
        if (e.restricted(player)) {
            TimeLedger.tell(player,"这台设备只接受绑定者的操作。");
            return InteractionResult.CONSUME;
        }
        if (FluidUtil.interactWithFluidHandler(p,hand,e.manual())) return InteractionResult.CONSUME;
        if (e.kind==Kind.METRONOME && !p.isShiftKeyDown()) e.beat(player);
        else {
            if (e.owner==null) { e.owner=player.getUUID(); e.setChanged(); }
            NetworkHooks.openScreen(player,e,at);
        }
        return InteractionResult.CONSUME;
    }
    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override public int getAnalogOutputSignal(BlockState s,Level l,BlockPos at) {
        return l.getBlockEntity(at) instanceof Engine e ? e.comparator() : 0;
    }
    @Override public void onRemove(BlockState s,Level level,BlockPos pos,BlockState next,boolean moving) {
        if (s.getBlock()!=next.getBlock() && level.getBlockEntity(pos) instanceof Engine e) {
            if (!level.isClientSide) e.release(level,pos);
            level.updateNeighbourForOutputSignal(pos,this);
        }
        super.onRemove(s,level,pos,next,moving);
    }
}
