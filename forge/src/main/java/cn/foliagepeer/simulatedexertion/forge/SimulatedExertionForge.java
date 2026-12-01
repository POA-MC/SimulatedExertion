package cn.foliagepeer.simulatedexertion.forge;

import cn.foliagepeer.simulatedexertion.SimulatedExertionCommands;
import cn.foliagepeer.simulatedexertion.SimulatedExertionCommon;
import cn.foliagepeer.simulatedexertion.SimulatedExertionManager;
import cn.foliagepeer.simulatedexertion.client.ClientJumpFactor;
import cn.foliagepeer.simulatedexertion.forge.client.SimulatedExertionForgeClient;
import cn.foliagepeer.simulatedexertion.network.JumpFactorPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;

@Mod(SimulatedExertionCommon.MOD_ID)
public final class SimulatedExertionForge {
    public static final Channel<CustomPacketPayload> CHANNEL = ChannelBuilder.named(JumpFactorPayload.ID)
            .networkProtocolVersion(1)
            .optional()
            .payloadChannel()
            .play()
            .clientbound()
            .addMain(JumpFactorPayload.TYPE, JumpFactorPayload.STREAM_CODEC.cast(), (payload, ctx) -> {
                ClientJumpFactor.set(payload.factor());
                ctx.setPacketHandled(true);
            })
            .build();

    public SimulatedExertionForge() {
        SimulatedExertionCommon.init(FMLPaths.CONFIGDIR.get());

        RegisterCommandsEvent.BUS.addListener(event ->
                SimulatedExertionCommands.register(event.getDispatcher())
        );

        TickEvent.PlayerTickEvent.Post.BUS.addListener(event -> {
            if (event.player() instanceof ServerPlayer serverPlayer) {
                SimulatedExertionManager.tickPlayer(serverPlayer, SimulatedExertionForge::sendJumpFactor);
            }
        });

        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                SimulatedExertionManager.remove(serverPlayer);
            }
        });

        if (FMLEnvironment.dist == Dist.CLIENT) {
            SimulatedExertionForgeClient.init();
        }

        SimulatedExertionCommon.LOGGER.info("SimulatedExertion (Forge) initialized.");
    }

    private static void sendJumpFactor(ServerPlayer player, JumpFactorPayload payload) {
        if (CHANNEL.isRemotePresent(player.connection.getConnection())) {
            CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
        }
    }
}
