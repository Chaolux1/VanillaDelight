package net.chaolux.vanilladelight.api.furniture.virtual;

import net.chaolux.vanilladelight.common.block.entity.FurnitureBlockEntity;
import net.chaolux.vanilladelight.common.mixin.ServerPlayerAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.phys.BlockHitResult;

public class VirtualBlockInteractionHandler {
    public static InteractionResult interactionResult(FurnitureBlockEntity furnitureBlockEntity, String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        if(furnitureBlockEntity.getLevel() == null || player.isShiftKeyDown()) return InteractionResult.PASS;
        VirtualBlock virtualBlock=furnitureBlockEntity.virtualBlockEntity().resolve(string);
        if(virtualBlock == null || !virtualBlock.isCurrent()) return InteractionResult.PASS;
        if(furnitureBlockEntity.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if(!(player instanceof ServerPlayer serverPlayer) || !furnitureBlockEntity.virtualBlockEntity().isValue(virtualBlock)) return InteractionResult.PASS;
        try {
            if(serverPlayer.containerMenu != serverPlayer.inventoryMenu) serverPlayer.closeContainer();
            serverPlayer.connection.send(ClientboundBlockEntityDataPacket.create(furnitureBlockEntity));
            AbstractContainerMenu abstractContainerMenu=serverPlayer.containerMenu;
            int value=((ServerPlayerAccessor)serverPlayer).vanilladelight$containerCounter() % 100 + 1;
            InteractionResult interactionResult;
            VirtualMenuNetwork.start(serverPlayer,virtualBlock,value);
            try {
                interactionResult=virtualBlock.setVirtualBlockThreadLocal(() -> virtualBlock.blockState().use(furnitureBlockEntity.getLevel(),player,interactionHand,blockHitResult));
            } finally {
                VirtualMenuNetwork.previous(serverPlayer);
            }
            if(serverPlayer.containerMenu != abstractContainerMenu && serverPlayer.containerMenu != serverPlayer.inventoryMenu) VirtualMenu.set(serverPlayer.containerMenu,virtualBlock);
            virtualBlock.setChanged(false);
            furnitureBlockEntity.virtualBlockEntity().sync();
            return interactionResult;
        } catch (Throwable throwable) {
            virtualBlock.fail(throwable);
            if(serverPlayer.containerMenu != serverPlayer.inventoryMenu) {
                VirtualMenu.set(serverPlayer.containerMenu,virtualBlock);
                serverPlayer.closeContainer();
            }
            furnitureBlockEntity.virtualBlockEntity().sync();
            player.displayClientMessage(Component.translatable("message.vanilladelight.furniture.invalid_virtual"),true);
            return InteractionResult.CONSUME;
        }
    }
}
