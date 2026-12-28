package cn.mukai.underneathtime.industry;

import cn.mukai.underneathtime.Registry;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

final class Ports {
    record Energy(Engine machine) implements IEnergyStorage {
        public boolean canReceive() {return !machine.kind.producer();}
        public boolean canExtract() {return machine.kind.emitsFE();}
        public int getEnergyStored() {return machine.energy;}
        public int getMaxEnergyStored() {return machine.kind.energyMax();}
        public int receiveEnergy(int amount,boolean simulate) {
            int n=canReceive()?Math.min(getMaxEnergyStored()-machine.energy,Math.max(0,amount)):0;
            if (!simulate && n>0) {machine.energy+=n;machine.setChanged();}
            return n;
        }
        public int extractEnergy(int amount,boolean simulate) {
            int n=canExtract()?Math.min(machine.energy,Math.max(0,amount)):0;
            if (!simulate && n>0) {machine.energy-=n;machine.setChanged();}
            return n;
        }
    }
    record Liquid(Engine machine) implements IFluidHandler {
        public int getTanks(){return 1;}
        public @NotNull FluidStack getFluidInTank(int i){return machine.tank.getFluid();}
        public int getTankCapacity(int i){return machine.tank.getCapacity();}
        public boolean isFluidValid(int i,@NotNull FluidStack f){return machine.tank.isFluidValid(f);}
        public int fill(FluidStack f, FluidAction action){
            return machine.kind.emitsTime()?0:machine.tank.fill(f,action);
        }
        public @NotNull FluidStack drain(FluidStack f,FluidAction action) {
            return machine.kind.emitsTime()?machine.tank.drain(f,action):FluidStack.EMPTY;
        }
        public @NotNull FluidStack drain(int n,FluidAction action) {
            return machine.kind.emitsTime()?machine.tank.drain(n,action):FluidStack.EMPTY;
        }
    }
    record Items(Engine machine) implements IItemHandler {
        public int getSlots() {return machine.items.getSlots();}
        public @NotNull ItemStack getStackInSlot(int i) {return machine.items.getStackInSlot(i);}
        public int getSlotLimit(int i) {return machine.items.getSlotLimit(i);}
        public boolean isItemValid(int i,@NotNull ItemStack s) {return machine.items.isItemValid(i,s);}
        public @NotNull ItemStack insertItem(int i,@NotNull ItemStack s,boolean simulate) {
            if (i>1 || !isItemValid(i,s)) return s;
            return machine.items.insertItem(i,s,simulate);
        }
        public @NotNull ItemStack extractItem(int i,int n,boolean simulate) {
            return i==2?machine.items.extractItem(i,n,simulate):ItemStack.EMPTY;
        }
    }
}
