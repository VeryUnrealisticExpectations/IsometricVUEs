package dev.veryue.isometricview;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CameraViewStatePayload(Identifier dimension, boolean enabled,
                                     int requestId) implements CustomPacketPayload {
    public static final int SERVER_UPDATE = 0;
    public static final Type<CameraViewStatePayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath("isometricvues", "camera_view_state")
    );
    public static final StreamCodec<ByteBuf, CameraViewStatePayload> CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, CameraViewStatePayload::dimension,
            ByteBufCodecs.BOOL, CameraViewStatePayload::enabled,
            ByteBufCodecs.VAR_INT, CameraViewStatePayload::requestId,
            CameraViewStatePayload::new
    );

    @Override
    public Type<CameraViewStatePayload> type() {
        return TYPE;
    }
}
