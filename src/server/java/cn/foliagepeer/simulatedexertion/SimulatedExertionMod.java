package cn.foliagepeer.simulatedexertion;


import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
        modid = "simulatedexertion",
        name = "SimulatedExertion",
        version = "1.4.0",
        acceptableRemoteVersions = "[1.4.0]",
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:mixinbooter"
)
public class SimulatedExertionMod {

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        SimulatedExertionConfig.init(Loader.instance().getConfigDir());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new SimulatedExertionHandler());
        SimulatedExertionShared.NETWORK.registerMessage(MsgJumpFactorServerHandler.class, MsgJumpFactor.class, 0, Side.CLIENT);
        SimulatedExertionShared.LOGGER.info("SimulatedExertion initialized.");
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandSimulatedExertion());
        SimulatedExertionShared.LOGGER.info("SimulatedExertion command registered: /simulatedexertion");
    }
}
