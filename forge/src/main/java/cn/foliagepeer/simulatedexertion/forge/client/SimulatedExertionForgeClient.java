package cn.foliagepeer.simulatedexertion.forge.client;

import cn.foliagepeer.simulatedexertion.client.ClientJumpFactor;
import cn.foliagepeer.simulatedexertion.client.ClientJumpHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;

public final class SimulatedExertionForgeClient {
    private SimulatedExertionForgeClient() {
    }

    public static void init() {
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(_ -> ClientJumpFactor.reset());
        TickEvent.ClientTickEvent.Pre.BUS.addListener(_ -> ClientJumpHandler.onStartClientTick());
        TickEvent.ClientTickEvent.Post.BUS.addListener(_ -> ClientJumpHandler.onEndClientTick());
    }
}
