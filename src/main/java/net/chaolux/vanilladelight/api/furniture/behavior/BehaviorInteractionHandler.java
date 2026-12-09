package net.chaolux.vanilladelight.api.furniture.behavior;

import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public class BehaviorInteractionHandler implements IItemHandler {
    private final VirtualBlock virtualBlock;
    private final IItemHandler iItemHandler;
    BehaviorInteractionHandler(VirtualBlock virtualBlock,IItemHandler iItemHandler) {
        this.virtualBlock=virtualBlock;
        this.iItemHandler=iItemHandler;
    }

    private <T> T get(Supplier<T> supplier) {
        if(!virtualBlock.virtualBehaviorRegistry().virtualBlockEntity().isValue(virtualBlock)) throw new IllegalStateException("Invalid behavior block inventory");
        return virtualBlock.setVirtualBlockThreadLocal(supplier);
    }

    public int getSlots() {
        return get(iItemHandler::getSlots);
    }

    public @NotNull ItemStack getStackInSlot(int value) {
        return get(() -> iItemHandler.getStackInSlot(value).copy());
    }

    public @NotNull ItemStack insertItem(int value,ItemStack itemStack,boolean data) {
        ItemStack stack=get(() -> iItemHandler.insertItem(value,itemStack,data));
        if(!data) virtualBlock.setChanged(false);
        return stack;
    }

    public @NotNull ItemStack extractItem(int value,int data,boolean index) {
        ItemStack itemStack=get(() -> iItemHandler.extractItem(value,data,index));
        if(!index && !itemStack.isEmpty()) virtualBlock.setChanged(false);
        return itemStack;
    }

    public int getSlotLimit(int value) {
        return get(() -> iItemHandler.getSlotLimit(value));
    }

    public boolean isItemValid(int value,ItemStack itemStack) {
        return get(() -> iItemHandler.isItemValid(value,itemStack));
    }

    Object object() {
        return virtualBlock;
    }
}
