package net.chaolux.vanilladelight.api.furniture.behavior;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface BehaviorInteraction {
    InteractionResult use(BehaviorBuilder behaviorBuilder, @Nullable Interaction interaction);
    record Interaction(String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {

    }
}
