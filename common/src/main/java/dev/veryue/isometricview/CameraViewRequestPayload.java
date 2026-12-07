package dev.veryue.isometricview;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CameraViewRequestPayload(int requestId) implements CustomPacketPayload {
    public static final Type<CameraViewRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("isometricvues", "camera_view_request")
    );
    public static final StreamCodec<ByteBuf, CameraViewRequestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CameraViewRequestPayload::requestId, CameraViewRequestPayload::new
    );

    @Override
    public Type<CameraViewRequestPayload> type() {
        return TYPE;
    }
}
