package cn.foliagepeer.simulatedexertion;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
        modid = "simulatedexertion",
        name = "SimulatedExertion",
        version = "1.4.0",
        clientSideOnly = true,
        acceptableRemoteVersions = "[1.4.0]",
        acceptedMinecraftVersions = "[1.12.2]"
)
public class SimulatedExertionClientMod {
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("simulatedexertion");

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        NETWORK.registerMessage(MsgJumpFactorHandler.class, MsgJumpFactor.class, 0, Side.CLIENT);
    }
}