package cn.foliagepeer.simulatedexertion;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class MsgJumpFactorServerHandler implements IMessageHandler<MsgJumpFactor, IMessage> {
    @Override
    public IMessage onMessage(MsgJumpFactor message, MessageContext ctx) {
        return null;
    }
}
