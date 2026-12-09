package net.chaolux.vanilladelight.common.mixin;

import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "sendBlockUpdated",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$sendBlockUpdated(BlockPos blockPos, BlockState blockState, BlockState state, int value, CallbackInfo callbackInfo) {
        VirtualBlock virtualBlock= VirtualBlockBuilder.getBlock((ServerLevel)(Object)this,blockPos);
        if(virtualBlock != null) {
            virtualBlock.setChanged(true);
            callbackInfo.cancel();
        }
    }

    @Inject(method = "blockEvent",at = @At("HEAD"),cancellable = true)
    private void vanilladelight$blockEvent(BlockPos blockPos, Block block,int value,int data,CallbackInfo callbackInfo) {
        VirtualBlock virtualBlock=VirtualBlockBuilder.getBlock((ServerLevel)(Object)this,blockPos);
        if(virtualBlock != null) callbackInfo.cancel();
    }
}
