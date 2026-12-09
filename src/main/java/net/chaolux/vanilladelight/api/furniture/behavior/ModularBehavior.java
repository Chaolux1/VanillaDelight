package net.chaolux.vanilladelight.api.furniture.behavior;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Map;

public interface ModularBehavior {
    boolean value(BehaviorBuilder behavoirBuilder);
    default Map<String,Boolean> map(BehaviorBuilder behavoirBuilder) {
        return Map.of();
    }

    default void setCurrent(BehaviorBuilder behavoirBuilder) {

    }

    default void setPrevious(BehaviorBuilder behavoirBuilder) {

    }

    default void tick(BehaviorBuilder behavoirBuilder) {

    }

    default void handle(BehaviorBuilder behavoirBuilder) {

    }

    default void remove(BehaviorBuilder behavoirBuilder) {

    }

    default InteractionResult use(BehaviorBuilder behavoirBuilder, String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        return InteractionResult.PASS;
    }

    default boolean matches(ResourceLocation resourceLocation) {
        return true;
    }

    default ItemStack output(BehaviorBuilder behaviorBuilder,ItemStack itemStack) {
        return itemStack;
    }
}
