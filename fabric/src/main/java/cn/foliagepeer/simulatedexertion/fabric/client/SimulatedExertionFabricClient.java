package cn.foliagepeer.simulatedexertion.fabric.client;

import cn.foliagepeer.simulatedexertion.client.ClientJumpFactor;
import cn.foliagepeer.simulatedexertion.client.ClientJumpHandler;
import cn.foliagepeer.simulatedexertion.network.JumpFactorPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class SimulatedExertionFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(JumpFactorPayload.TYPE, (payload, _) ->
                ClientJumpFactor.set(payload.factor())
        );
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> ClientJumpFactor.reset());
        ClientTickEvents.START_CLIENT_TICK.register(_ -> ClientJumpHandler.onStartClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(_ -> ClientJumpHandler.onEndClientTick());
    }
}
