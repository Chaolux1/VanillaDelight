package net.chaolux.vanilladelight.common.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.chaolux.vanilladelight.api.furniture.behavior.VirtualBehaviorRegistry;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualMenu;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualMenuNetwork;
import net.chaolux.vanilladelight.common.block.entity.FurnitureBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(MenuType.class)
public class MenuTypeMixin {
    @WrapMethod(method = "create(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/network/FriendlyByteBuf;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",remap = false)
    private AbstractContainerMenu vanilladelight$create(int value, Inventory inventory, FriendlyByteBuf friendlyByteBuf, Operation<AbstractContainerMenu> abstractContainerMenuOperation) {
        Level level=inventory.player.level();
        if(!level.isClientSide) return abstractContainerMenuOperation.call(value,inventory,friendlyByteBuf);
        VirtualMenuNetwork.Marker marker=VirtualMenuNetwork.marker(value);
        if(marker == null) return abstractContainerMenuOperation.call(value,inventory,friendlyByteBuf);
        BlockPos blockPos=marker.blockPos();
        if(!level.hasChunkAt(blockPos) || !(level.getBlockEntity(blockPos) instanceof VirtualBehaviorRegistry virtualBehaviorRegistry)) return abstractContainerMenuOperation.call(value,inventory,friendlyByteBuf);
        VirtualBlock virtualBlock=virtualBehaviorRegistry.virtualBlockEntity().get(marker.string());
        if(virtualBlock == null || !virtualBehaviorRegistry.virtualBlockEntity().isValue(virtualBlock) || !virtualBlock.setClientBlockEntity()) return abstractContainerMenuOperation.call(value,inventory,friendlyByteBuf);
        AbstractContainerMenu abstractContainerMenu=virtualBlock.setVirtualBlockThreadLocal(() -> abstractContainerMenuOperation.call(value,inventory,friendlyByteBuf));
        if(abstractContainerMenu != null) VirtualMenu.set(abstractContainerMenu,virtualBlock);
        return abstractContainerMenu;
    }
}
