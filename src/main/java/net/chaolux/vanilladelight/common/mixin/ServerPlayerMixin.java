package net.chaolux.vanilladelight.common.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @WrapOperation(method = "tick",at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;stillValid(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean vanilladelight$stillValid(AbstractContainerMenu abstractContainerMenu, Player player, Operation<Boolean> booleanOperation) {
        VirtualBlock virtualBlock= VirtualMenu.get(abstractContainerMenu);
        if(virtualBlock == null) return booleanOperation.call(abstractContainerMenu,player);
        try {
            return VirtualMenu.is(virtualBlock,player) && virtualBlock.setVirtualBlockThreadLocal(() -> booleanOperation.call(abstractContainerMenu,player));
        } catch (Throwable throwable) {
            virtualBlock.fail(throwable);
            return false;
        }
    }

    @WrapOperation(method = "tick",at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;broadcastChanges()V"))
    private void vanilladelight$broadcastChanges(AbstractContainerMenu abstractContainerMenu, Operation<Void> voidOperation) {
        VirtualBlock virtualBlock=VirtualMenu.get(abstractContainerMenu);
        if(virtualBlock == null) {
            voidOperation.call(abstractContainerMenu);
            return;
        }
        if(virtualBlock.isFail()) return;
        try {
            virtualBlock.getVirtualBlockThreadLocal(() -> voidOperation.call(abstractContainerMenu));
        } catch (Throwable throwable) {
            virtualBlock.fail(throwable);
        }
    }

    @WrapOperation(method = "doCloseContainer",at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;removed(Lnet/minecraft/world/entity/player/Player;)V"))
    private void vanilladelight$removed(AbstractContainerMenu abstractContainerMenu, Player player, Operation<Void> voidOperation) {
        VirtualBlock virtualBlock=VirtualMenu.get(abstractContainerMenu);
        if(virtualBlock == null) {
            voidOperation.call(abstractContainerMenu,player);
            return;
        }
        try {
            virtualBlock.getVirtualBlockThreadLocal(() -> voidOperation.call(abstractContainerMenu,player));
        } catch (Throwable throwable) {
            virtualBlock.fail(throwable);
        } finally {
            VirtualMenu.clear(abstractContainerMenu);
        }
    }
}
