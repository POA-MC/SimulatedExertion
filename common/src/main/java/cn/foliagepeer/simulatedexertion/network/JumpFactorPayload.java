package cn.foliagepeer.simulatedexertion.network;

import cn.foliagepeer.simulatedexertion.SimulatedExertionCommon;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record JumpFactorPayload(float factor) implements CustomPacketPayload {
    public static final Identifier ID = SimulatedExertionCommon.id("jump_factor");
    public static final CustomPacketPayload.Type<JumpFactorPayload> TYPE = new CustomPacketPayload.Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, JumpFactorPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT,
            JumpFactorPayload::factor,
            JumpFactorPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
