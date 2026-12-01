package cn.foliagepeer.simulatedexertion;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class MsgJumpFactorHandler implements IMessageHandler<MsgJumpFactor, IMessage> {
    @Override
    public IMessage onMessage(final MsgJumpFactor message, MessageContext ctx) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                ClientJumpFactor.set(message.getFactor());
            }
        });
        return null;
    }
}