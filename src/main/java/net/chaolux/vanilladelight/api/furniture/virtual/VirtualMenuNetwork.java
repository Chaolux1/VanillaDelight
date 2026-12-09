package net.chaolux.vanilladelight.api.furniture.virtual;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class VirtualMenuNetwork {
    private static final String PROTOCOL_V="1.0";
    private static Marker marker;
    public static void register(RegisterPayloadHandlersEvent registerPayloadHandlersEvent) {
        registerPayloadHandlersEvent.registrar(PROTOCOL_V).playToClient(Marker.TYPE,Marker.STREAM_CODEC,(packet,contextSupplier) -> {
            marker=packet.value() ? packet : null;
        });
    }

    public static void start(ServerPlayer serverPlayer,VirtualBlock virtualBlock,int value) {
        PacketDistributor.sendToPlayer(serverPlayer,new Marker(true,value,virtualBlock.blockPos(),virtualBlock.string()));
    }

    public static void previous(ServerPlayer serverPlayer) {
        PacketDistributor.sendToPlayer(serverPlayer,new Marker(false,0,BlockPos.ZERO,""));
    }

    public static Marker marker(int value) {
        Marker markers=marker;
        if(markers == null || markers.data != value) return null;
        marker=null;
        return markers;
    }

    public record Marker(boolean value,int data,BlockPos blockPos,String string) implements CustomPacketPayload {
        public static Type<Marker> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("vanilladelight","virtual_menu"));
        public static StreamCodec<FriendlyByteBuf,Marker> STREAM_CODEC=StreamCodec.ofMember(Marker::encode,Marker::decode);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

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
