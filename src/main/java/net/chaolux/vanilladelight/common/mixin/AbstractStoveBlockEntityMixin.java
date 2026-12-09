package net.chaolux.vanilladelight.common.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.chaolux.vanilladelight.common.block.entity.ModularStoveBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vectorwing.farmersdelight.common.block.entity.AbstractStoveBlockEntity;

@Mixin(value = AbstractStoveBlockEntity.class,remap = false)
public abstract class AbstractStoveBlockEntityMixin {
    @WrapOperation(method = "cookAndOutputItems",at = @At(value = "INVOKE", target = "Lvectorwing/farmersdelight/common/utility/ItemUtils;spawnItemEntity(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;DDDDDD)V",remap = false),remap = false)
    private void vanilladelight$cookAndOutputItems(Level level, ItemStack itemStack, double x, double y, double z, double mouseX, double mouseY, double mouseZ, Operation<Void> voidOperation) {
        if((Object)this instanceof ModularStoveBlockEntity modularStoveBlockEntity && !level.isClientSide) itemStack=modularStoveBlockEntity.behaviorBlockEntity().output(itemStack);
        if(!itemStack.isEmpty()) voidOperation.call(level,itemStack,x,y,z,mouseX,mouseY,mouseZ);
    }
}
