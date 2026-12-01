package cn.foliagepeer.simulatedexertion;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

public class MsgJumpFactor implements IMessage {
    private float factor;

    public MsgJumpFactor() {
    }

    public MsgJumpFactor(float factor) {
        this.factor = factor;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        factor = buf.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeFloat(factor);
    }

    public float getFactor() {
        return factor;
    }
}
