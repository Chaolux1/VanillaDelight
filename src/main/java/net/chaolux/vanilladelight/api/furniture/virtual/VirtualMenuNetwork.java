package net.chaolux.vanilladelight.api.furniture.virtual;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Marker;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class VirtualMenuNetwork {
    private static final String PROTOCOL_V="1.0";
    private static final SimpleChannel INSTANCE= NetworkRegistry.newSimpleChannel(new ResourceLocation("vanilladelight","virtual_menu"),() -> PROTOCOL_V,PROTOCOL_V::equals,PROTOCOL_V::equals);
    private static Marker marker;
    public static void register() {
        INSTANCE.messageBuilder(Marker.class,0, NetworkDirection.PLAY_TO_CLIENT).encoder(Marker::encode).decoder(Marker::decode).consumerMainThread((packet, contextSupplier) -> {
            marker=packet.value() ? packet : null;
        }).add();
    }

    public static void start(ServerPlayer serverPlayer,VirtualBlock virtualBlock,int value) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> serverPlayer),new Marker(true,value,virtualBlock.blockPos(),virtualBlock.string()));
    }

    public static void previous(ServerPlayer serverPlayer) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> serverPlayer),new Marker(false,0, BlockPos.ZERO,""));
    }

    public static Marker marker(int value) {
        Marker markers=marker;
        if(markers == null || markers.data != value) return null;
        marker=null;
        return markers;
    }

    public record Marker(boolean value,int data,BlockPos blockPos,String string) {
        public void encode(FriendlyByteBuf friendlyByteBuf) {
            friendlyByteBuf.writeBoolean(value);
            friendlyByteBuf.writeVarInt(data);
            friendlyByteBuf.writeBlockPos(blockPos);
            friendlyByteBuf.writeUtf(string);
        }

        public static Marker decode(FriendlyByteBuf friendlyByteBuf) {
            return new Marker(friendlyByteBuf.readBoolean(),friendlyByteBuf.readVarInt(),friendlyByteBuf.readBlockPos(),friendlyByteBuf.readUtf());
        }
    }
}
