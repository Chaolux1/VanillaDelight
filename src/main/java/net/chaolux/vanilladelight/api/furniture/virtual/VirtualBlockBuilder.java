package net.chaolux.vanilladelight.api.furniture.virtual;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class VirtualBlockBuilder {
    private static final ThreadLocal<VirtualBlock> VIRTUAL_BLOCK_THREAD_LOCAL=new ThreadLocal<>();

    @Nullable
    public static VirtualBlock getVirtualBlock() {
        return VIRTUAL_BLOCK_THREAD_LOCAL.get();
    }

    @Nullable
    public static VirtualBlock getBlock(Level level, BlockPos blockPos) {
        VirtualBlock virtualBlock=VIRTUAL_BLOCK_THREAD_LOCAL.get();
        return virtualBlock != null && virtualBlock.level() == level && virtualBlock.blockPos().equals(blockPos) ? virtualBlock : null;
    }

    public static <T> T setVirtualBlockThreadLocal(@Nullable VirtualBlock virtualBlock, Supplier<T> supplier) {
        VirtualBlock block=VIRTUAL_BLOCK_THREAD_LOCAL.get();
        if(virtualBlock == null) {
            VIRTUAL_BLOCK_THREAD_LOCAL.remove();
        } else {
            VIRTUAL_BLOCK_THREAD_LOCAL.set(virtualBlock);
        }
        try {
            return supplier.get();
        } finally {
            if(block == null) {
                VIRTUAL_BLOCK_THREAD_LOCAL.remove();
            } else {
                VIRTUAL_BLOCK_THREAD_LOCAL.set(block);
            }
        }
    }

    public static void setVirtualBlockThreadLocal(@Nullable VirtualBlock virtualBlock,Runnable runnable) {
        setVirtualBlockThreadLocal(virtualBlock,() -> {
            runnable.run();
            return null;
        });
    }

    public static <T> T getVirtualBlockThreadLocal(Supplier<T> supplier) {
        return setVirtualBlockThreadLocal(null,supplier);
    }

    public static void getVirtualBlockThreadLocal(Runnable runnable) {
        setVirtualBlockThreadLocal(null,runnable);
    }
 }
