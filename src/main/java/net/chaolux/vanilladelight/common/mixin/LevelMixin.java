package net.chaolux.vanilladelight.common.mixin;

import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.checkerframework.checker.units.qual.A;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin {

    @Unique
    private VirtualBlock virtualBlock(BlockPos blockPos) {
        return VirtualBlockBuilder.getBlock((Level)(Object)this,blockPos);
    }

    @Inject(method = "getBlockState",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$getBlockState(BlockPos blockPos, CallbackInfoReturnable<BlockState> blockStateCallbackInfoReturnable) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) blockStateCallbackInfoReturnable.setReturnValue(virtualBlock.blockState());
    }

    @Inject(method = "getBlockEntity",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$getBlockEntity(BlockPos blockPos, CallbackInfoReturnable<BlockEntity> blockEntityCallbackInfoReturnable) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) blockEntityCallbackInfoReturnable.setReturnValue(virtualBlock.blockEntity());
    }

    @Inject(method = "getFluidState",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$getFluidState(BlockPos blockPos, CallbackInfoReturnable<FluidState> fluidStateCallbackInfoReturnable) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) fluidStateCallbackInfoReturnable.setReturnValue(virtualBlock.blockState().getFluidState());
    }

    @Inject(method = "removeBlock",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$removeBlock(BlockPos blockPos,boolean value,CallbackInfoReturnable<Boolean> booleanCallbackInfoReturnable) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) booleanCallbackInfoReturnable.setReturnValue(false);
    }

    @Inject(method = "setBlockEntity",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$setBlockEntity(BlockEntity blockEntity, CallbackInfo callbackInfo) {
        VirtualBlock virtualBlock=virtualBlock(blockEntity.getBlockPos());
        if(virtualBlock != null) callbackInfo.cancel();
    }

    @Inject(method = "removeBlockEntity",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$removeBlockEntity(BlockPos blockPos, CallbackInfo callbackInfo) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) callbackInfo.cancel();
    }

    @Inject(method = "blockEntityChanged",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$blockEntityChanged(BlockPos blockPos, CallbackInfo callbackInfo) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) {
            virtualBlock.setChanged(false);
            callbackInfo.cancel();
        }
    }

    @Inject(method = "updateNeighbourForOutputSignal",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$updateNeighbourForOutputSignal(BlockPos blockPos, Block block, CallbackInfo callbackInfo) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) callbackInfo.cancel();
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$setBlock(BlockPos blockPos,BlockState blockState,int value,int data,CallbackInfoReturnable<Boolean> booleanCallbackInfoReturnable) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) booleanCallbackInfoReturnable.setReturnValue(virtualBlock.setState(blockState));
    }

    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$destroyBlock(BlockPos blockPos, boolean value, Entity entity, int data, CallbackInfoReturnable<Boolean> booleanCallbackInfoReturnable) {
        VirtualBlock virtualBlock=virtualBlock(blockPos);
        if(virtualBlock != null) booleanCallbackInfoReturnable.setReturnValue(false);
    }
}
