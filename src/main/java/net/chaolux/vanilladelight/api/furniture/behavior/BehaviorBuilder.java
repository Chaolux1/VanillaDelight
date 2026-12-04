package net.chaolux.vanilladelight.api.furniture.behavior;

import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockBuilder;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockInteractionHandler;
import net.chaolux.vanilladelight.common.block.entity.CommonStoveBlockEntity;
import net.chaolux.vanilladelight.common.furniture.FurnitureAppearance;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class BehaviorBuilder {
    private final VirtualBehaviorRegistry virtualBehaviorRegistry;
    private final CompoundTag compoundTag;
    public BehaviorBuilder(VirtualBehaviorRegistry virtualBehaviorRegistry,CompoundTag compoundTag) {
        this.virtualBehaviorRegistry=virtualBehaviorRegistry;
        this.compoundTag=compoundTag;
    }

    public VirtualBehaviorRegistry virtualBehaviorRegistry() {
        return virtualBehaviorRegistry;
    }

    public FurnitureAppearance furnitureAppearance() {
        return virtualBehaviorRegistry.getFurnitureAppearance();
    }

    public boolean matches(String string,String value) {
        MaterialState materialState=furnitureAppearance().material(string);
        return furnitureAppearance().isInstallMaterial(string) && materialState != null && FurnitureMaterial.matches(value,materialState.state());
    }

    @Nullable
    public VirtualBlock virtualBlock(String string) {
        VirtualBlock virtualBlock=virtualBehaviorRegistry.virtualBlockEntity().get(string);
        return virtualBlock != null && virtualBehaviorRegistry.virtualBlockEntity().isValue(virtualBlock) ? virtualBlock : null;
    }

    public <T> T get(String string, Supplier<T> supplier) {
        VirtualBlock virtualBlock=virtualBlock(string);
        if(virtualBlock == null) throw new IllegalStateException("Invalid virtual behavior block " + string);
        return virtualBlock.setVirtualBlockThreadLocal(supplier);
    }

    @Nullable
    private static IItemHandler iItemHandler(BlockEntity blockEntity,@Nullable Direction direction) {
        IItemHandler iItemHandler=blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER,direction).orElse(null);
        if(iItemHandler != null) return iItemHandler;
        if(direction == null && blockEntity instanceof CommonStoveBlockEntity commonStoveBlockEntity) return commonStoveBlockEntity.getItems();
        return direction == null && blockEntity instanceof Container container ? new InvWrapper(container) : null;
    }

    @Nullable
    public IItemHandler inventory(String string, @Nullable Direction direction) {
        VirtualBlock virtualBlock=virtualBlock(string);
        if(virtualBlock == null || virtualBlock.blockEntity() == null) return null;
        IItemHandler iItemHandler=virtualBlock.setVirtualBlockThreadLocal(() -> iItemHandler(virtualBlock.blockEntity(),direction));
        return iItemHandler == null ? null : new BehaviorInteractionHandler(virtualBlock,iItemHandler);
    }

    @Nullable
    public IItemHandler currentInventory(@Nullable Direction direction) {
        return VirtualBlockBuilder.getVirtualBlockThreadLocal(() -> iItemHandler(virtualBehaviorRegistry.setBlockEntity(),direction));
    }

    public InteractionResult use(String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        return VirtualBlockInteractionHandler.interactionResult(virtualBehaviorRegistry,string,player,interactionHand,blockHitResult);
    }

    public CompoundTag compoundTag() {
        return compoundTag;
    }

    public void set() {
        VirtualBlockBuilder.getVirtualBlockThreadLocal(virtualBehaviorRegistry::setChange);
    }

    public int transferItem(IItemHandler iItemHandler,int value,IItemHandler itemHandler,int data) {
        return BehaviorBlockEntity.transferItem(virtualBehaviorRegistry,iItemHandler,value,itemHandler,data);
    }
}
