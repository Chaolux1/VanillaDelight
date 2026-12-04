package net.chaolux.vanilladelight.api.furniture.virtual;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

public class VirtualMenu {
    private static final Map<AbstractContainerMenu,VirtualBlock> MAP=new WeakHashMap<>();
    public static synchronized void set(AbstractContainerMenu abstractContainerMenu,VirtualBlock virtualBlock) {
        MAP.put(abstractContainerMenu,virtualBlock);
    }

    @Nullable
    public static synchronized VirtualBlock get(AbstractContainerMenu abstractContainerMenu) {
        return MAP.get(abstractContainerMenu);
    }

    public static synchronized void clear(AbstractContainerMenu abstractContainerMenu) {
        MAP.remove(abstractContainerMenu);
    }

    public static boolean is(VirtualBlock virtualBlock, Player player) {
        return virtualBlock.level() == player.level() && player.distanceToSqr(virtualBlock.blockPos().getX() + 0.5,virtualBlock.blockPos().getY() + 0.5,virtualBlock.blockPos().getZ() + 0.5) <= 64 && virtualBlock.virtualBehaviorRegistry().virtualBlockEntity().isValue(virtualBlock);
    }

    public static boolean isMenu(AbstractContainerMenu abstractContainerMenu,Player player) {
        VirtualBlock virtualBlock=get(abstractContainerMenu);
        return virtualBlock == null ? abstractContainerMenu.stillValid(player) : is(virtualBlock,player) && virtualBlock.setVirtualBlockThreadLocal(() -> abstractContainerMenu.stillValid(player));
    }

    public static <T> T setVirtualBlockThreadLocal(AbstractContainerMenu abstractContainerMenu, Supplier<T> supplier) {
        VirtualBlock virtualBlock=get(abstractContainerMenu);
        return virtualBlock == null ? supplier.get() : virtualBlock.setVirtualBlockThreadLocal(supplier);
    }

    public static void close(VirtualBlock virtualBlock) {
        if(!(virtualBlock.level() instanceof ServerLevel serverLevel)) return;
        for(ServerPlayer serverPlayer : serverLevel.players()) {
            if(get(serverPlayer.containerMenu) == virtualBlock) serverPlayer.closeContainer();
        }
    }
}
