package net.chaolux.vanilladelight.api.furniture.behavior;

import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface BehaviorCondition {
    boolean value(BehaviorBuilder behaviorBuilder, @Nullable BehaviorInteraction.Interaction interaction);
}
