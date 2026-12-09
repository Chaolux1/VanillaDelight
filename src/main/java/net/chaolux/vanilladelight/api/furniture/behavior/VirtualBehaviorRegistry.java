package net.chaolux.vanilladelight.api.furniture.behavior;

import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockEntity;
import net.chaolux.vanilladelight.common.furniture.FurnitureAppearanceHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public interface VirtualBehaviorRegistry extends FurnitureAppearanceHolder {
    VirtualBlockEntity virtualBlockEntity();
    BehaviorBlockEntity behaviorBlockEntity();
    void sync();
    boolean material(String string, BlockState blockState,boolean value);
    default BlockPos blockPos() {
        return setBlockEntity().getBlockPos();
    }

    default boolean remove() {
        return setBlockEntity().isRemoved();
    }

    default void setChange() {
        setBlockEntity().setChanged();
    }

    @Nullable
    default Level level() {
        return setBlockEntity().getLevel();
    }

    default BlockEntity setBlockEntity() {
        return (BlockEntity)this;
    }
}
