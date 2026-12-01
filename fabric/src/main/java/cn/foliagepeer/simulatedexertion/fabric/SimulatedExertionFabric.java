package cn.foliagepeer.simulatedexertion.fabric;

import cn.foliagepeer.simulatedexertion.SimulatedExertionCommands;
import cn.foliagepeer.simulatedexertion.SimulatedExertionCommon;
import cn.foliagepeer.simulatedexertion.SimulatedExertionManager;
import cn.foliagepeer.simulatedexertion.network.JumpFactorPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

public final class SimulatedExertionFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SimulatedExertionCommon.init(FabricLoader.getInstance().getConfigDir());
        PayloadTypeRegistry.clientboundPlay().register(JumpFactorPayload.TYPE, JumpFactorPayload.STREAM_CODEC);

        CommandRegistrationCallback.EVENT.register((dispatcher, _, _) ->
                SimulatedExertionCommands.register(dispatcher)
        );

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                SimulatedExertionManager.tickPlayer(player, SimulatedExertionFabric::sendJumpFactor);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, _) ->
                SimulatedExertionManager.remove(handler.getPlayer())
        );

        SimulatedExertionCommon.LOGGER.info("SimulatedExertion (Fabric) initialized.");
    }

    private static void sendJumpFactor(ServerPlayer player, JumpFactorPayload payload) {
        if (ServerPlayNetworking.canSend(player, JumpFactorPayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
