package net.chaolux.vanilladelight.api.furniture.virtual;

import net.chaolux.vanilladelight.api.furniture.behavior.VirtualBehaviorRegistry;
import net.chaolux.vanilladelight.common.block.entity.FurnitureBlockEntity;
import net.chaolux.vanilladelight.common.mixin.ServerPlayerAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.phys.BlockHitResult;

public class VirtualBlockInteractionHandler {
    public static InteractionResult interactionResult(VirtualBehaviorRegistry virtualBehaviorRegistry, String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        if (virtualBehaviorRegistry.level() == null || player.isShiftKeyDown()) return InteractionResult.PASS;
        VirtualBlock virtualBlock = virtualBehaviorRegistry.virtualBlockEntity().resolve(string);
        if (virtualBlock == null || !virtualBlock.isCurrent() || !virtualBlock.isMenu()) return InteractionResult.PASS;
        if (virtualBehaviorRegistry.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer) || !virtualBehaviorRegistry.virtualBlockEntity().isValue(virtualBlock)) return InteractionResult.PASS;
        try {
            if (serverPlayer.containerMenu != serverPlayer.inventoryMenu) serverPlayer.closeContainer();
            serverPlayer.connection.send(ClientboundBlockEntityDataPacket.create(virtualBehaviorRegistry.setBlockEntity()));
            AbstractContainerMenu abstractContainerMenu = serverPlayer.containerMenu;
            int value = ((ServerPlayerAccessor) serverPlayer).vanilladelight$containerCounter() % 100 + 1;
            InteractionResult interactionResult;
            VirtualMenuNetwork.start(serverPlayer, virtualBlock, value);
            try {
               interactionResult=virtualBlock.setVirtualBlockThreadLocal(() -> {
                   ItemInteractionResult itemInteractionResult=virtualBlock.blockState().useItemOn(player.getItemInHand(interactionHand),virtualBehaviorRegistry.level(),player,interactionHand,blockHitResult);
                   if(itemInteractionResult == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION && interactionHand == InteractionHand.MAIN_HAND) return virtualBlock.blockState().useWithoutItem(virtualBehaviorRegistry.level(),player,blockHitResult);
                   if(itemInteractionResult == ItemInteractionResult.FAIL) return InteractionResult.FAIL;
                   if(itemInteractionResult.consumesAction()) return itemInteractionResult.result();
                   return InteractionResult.PASS;
               });
            } finally {
                VirtualMenuNetwork.previous(serverPlayer);
            }
            if (serverPlayer.containerMenu != abstractContainerMenu && serverPlayer.containerMenu != serverPlayer.inventoryMenu) VirtualMenu.set(serverPlayer.containerMenu, virtualBlock);
            virtualBlock.setChanged(false);
            virtualBehaviorRegistry.virtualBlockEntity().sync();
            return interactionResult;
        } catch (Throwable throwable) {
            virtualBlock.fail(throwable);
            if (serverPlayer.containerMenu != serverPlayer.inventoryMenu) {
                VirtualMenu.set(serverPlayer.containerMenu, virtualBlock);
                serverPlayer.closeContainer();
            }
            virtualBehaviorRegistry.virtualBlockEntity().sync();
            player.displayClientMessage(Component.translatable("message.vanilladelight.furniture.invalid_virtual"), true);
            return InteractionResult.CONSUME;
        }
    }

    public static InteractionResult interactionResult(FurnitureBlockEntity furnitureBlockEntity, String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        return interactionResult((VirtualBehaviorRegistry)furnitureBlockEntity,string,player,interactionHand,blockHitResult);
    }
}