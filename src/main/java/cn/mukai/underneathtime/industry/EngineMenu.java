package cn.mukai.underneathtime.industry;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** The server sends two unsigned halves for counters that exceed a vanilla menu's signed short. */
public final class EngineMenu extends AbstractContainerMenu {
    public final Engine engine;
    private final int[] view=new int[11];
    public static EngineMenu client(int id,Inventory inv,FriendlyByteBuf buf) {
        return new EngineMenu(id,inv,(Engine)inv.player.level().getBlockEntity(buf.readBlockPos()));
    }
    public EngineMenu(int id,Inventory inv,Engine e) {
        super(Workshop.MENU.get(),id);
        this.engine=e;
        addSlot(new SlotItemHandler(e.items,0,49,45));
        addSlot(new SlotItemHandler(e.items,1,77,45));
        addSlot(new SlotItemHandler(e.items,2,142,45) {
            @Override public boolean mayPlace(ItemStack s){return false;}
        });
        for(int y=0;y<3;y++) for(int x=0;x<9;x++) addSlot(new Slot(inv,x+9*y+9,23+x*18,121+18*y));
        for(int x=0;x<9;x++) addSlot(new Slot(inv,x,23+x*18,179));
        addDataSlots(new ContainerData() {
            public int get(int i) {
                int v=switch (i>>1) {
                    case 0 -> e.energy; case 1 -> e.tank.getFluidAmount();
                    case 2 -> e.progress; case 3 -> e.goal;
                    case 4 -> e.burn; case 5 -> e.fuel;
                    case 6 -> e.status; case 7 -> e.mode;
                    case 8 -> e.missing; case 9 -> e.paused?1:0;
                    default -> e.comparator();
                };
                return (v>>>((i&1)*16))&65535;
            }
            public void set(int i,int n) {
                int shift=(i&1)*16;
                view[i>>1]=(view[i>>1]&~(65535<<shift))|((n&65535)<<shift);
            }
            public int getCount() {return view.length*2;}
        });
    }
    public int val(int i) {return view[i];}
    @Override public boolean stillValid(Player p) {
        return !engine.isRemoved() && p.level()==engine.getLevel() && engine.getBlockPos().closerToCenterThan(p.position(),8) && !engine.restricted(p);
    }
    @Override public boolean clickMenuButton(Player p,int button) {
        if (!(p instanceof ServerPlayer) || !stillValid(p) || button<0 || button>2 || p.isSpectator()) return false;
        engine.control(button);
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player p,int index) {
        if (index<0 || index>=slots.size()) return ItemStack.EMPTY;
        var slot=slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
        var stack=slot.getItem();
        var old=stack.copy();
        boolean moved;
        if (index<3) moved=moveItemStackTo(stack,3,39,true);
        else {
            moved=moveItemStackTo(stack,0,2,false);
            if (!moved) moved=index<30?moveItemStackTo(stack,30,39,false):moveItemStackTo(stack,3,30,false);
        }
        if (!moved || stack.getCount()==old.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(p,stack);
        return old;
    }
}
