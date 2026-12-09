package net.chaolux.vanilladelight.common.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualMenu;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;

    @Unique
    private void set(Runnable runnable) {
        if(player.getServer() == null || !player.getServer().isSameThread()) {
            runnable.run();
            return;
        }
        VirtualBlock virtualBlock= VirtualMenu.get(player.containerMenu);
        if(virtualBlock == null) {
            runnable.run();
            return;
        }
        if(!VirtualMenu.is(virtualBlock,player)) {
            player.closeContainer();
            return;
        }
        try {
            virtualBlock.getVirtualBlockThreadLocal(runnable);
            virtualBlock.setChanged(false);
        } catch (Throwable throwable) {
            virtualBlock.fail(throwable);
            player.closeContainer();
        }
    }

    @WrapMethod(method = "handleContainerClick")
    private void vanilladelight$handleContainerClick(ServerboundContainerClickPacket serverboundContainerClickPacket, Operation<Void> voidOperation) {
        set(() -> voidOperation.call(serverboundContainerClickPacket));
    }

    @WrapMethod(method = "handlePlaceRecipe")
    private void vanilladelight$handlePlaceRecipe(ServerboundPlaceRecipePacket serverboundPlaceRecipePacket, Operation<Void> voidOperation) {
        set(() -> voidOperation.call(serverboundPlaceRecipePacket));
    }

    @WrapMethod(method = "handleContainerButtonClick")
    private void vanilladelight$handleContainerButtonClick(ServerboundContainerButtonClickPacket serverboundContainerButtonClickPacket, Operation<Void> voidOperation) {
        set(() -> voidOperation.call(serverboundContainerButtonClickPacket));
    }
}
