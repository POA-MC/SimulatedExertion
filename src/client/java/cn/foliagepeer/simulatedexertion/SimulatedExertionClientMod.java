package cn.foliagepeer.simulatedexertion;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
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
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        SimulatedExertionShared.NETWORK.registerMessage(MsgJumpFactorHandler.class, MsgJumpFactor.class, 0, Side.CLIENT);
    }
}
