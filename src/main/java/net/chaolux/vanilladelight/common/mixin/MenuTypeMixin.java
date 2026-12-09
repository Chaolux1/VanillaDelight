package net.chaolux.vanilladelight.common.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.chaolux.vanilladelight.api.furniture.behavior.VirtualBehaviorRegistry;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualMenu;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualMenuNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Supplier;

@Mixin(MenuType.class)
public class MenuTypeMixin {
    @WrapMethod(method = "create(ILnet/minecraft/world/entity/player/Inventory;)Lnet/minecraft/world/inventory/AbstractContainerMenu;", remap = false)
    private AbstractContainerMenu vanilladelight$create(int value, Inventory inventory, Operation<AbstractContainerMenu> abstractContainerMenuOperation) {
        return vanilladelight$createMenu(value, inventory, () -> abstractContainerMenuOperation.call(value, inventory));
    }

    @WrapMethod(method = "create(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/network/RegistryFriendlyByteBuf;)Lnet/minecraft/world/inventory/AbstractContainerMenu;", remap = false)
    private AbstractContainerMenu vanilladelight$create(int value, Inventory inventory, RegistryFriendlyByteBuf registryFriendlyByteBuf, Operation<AbstractContainerMenu> abstractContainerMenuOperation) {
        return vanilladelight$createMenu(value, inventory, () -> abstractContainerMenuOperation.call(value, inventory, registryFriendlyByteBuf));
    }

    @Unique
    private AbstractContainerMenu vanilladelight$createMenu(int value, Inventory inventory, Supplier<AbstractContainerMenu> abstractContainerMenuSupplier) {
        Level level = inventory.player.level();
        if (!level.isClientSide) return abstractContainerMenuSupplier.get();
        VirtualMenuNetwork.Marker marker = VirtualMenuNetwork.marker(value);
        if (marker == null) return abstractContainerMenuSupplier.get();
        BlockPos blockPos = marker.blockPos();
        if (!level.hasChunkAt(blockPos) || !(level.getBlockEntity(blockPos) instanceof VirtualBehaviorRegistry virtualBehaviorRegistry))
            return abstractContainerMenuSupplier.get();
        VirtualBlock virtualBlock = virtualBehaviorRegistry.virtualBlockEntity().get(marker.string());
        if (virtualBlock == null || !virtualBehaviorRegistry.virtualBlockEntity().isValue(virtualBlock) || !virtualBlock.setClientBlockEntity())
            return abstractContainerMenuSupplier.get();
        AbstractContainerMenu abstractContainerMenu = virtualBlock.setVirtualBlockThreadLocal(abstractContainerMenuSupplier);
        if (abstractContainerMenu != null) VirtualMenu.set(abstractContainerMenu, virtualBlock);
        return abstractContainerMenu;
    }
}
