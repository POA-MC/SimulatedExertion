package cn.foliagepeer.simulatedexertion;

import java.util.logging.Logger;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
        modid = "simulatedexertion",
        name = "SimulatedExertion",
        version = "1.4.0",
        acceptableRemoteVersions = "[1.4.0]",
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "after:mixinbooter"
)
public class SimulatedExertionMod {
    public static final Logger LOGGER = Logger.getLogger("SimulatedExertion");
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("simulatedexertion");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        SimulatedExertionConfig.init(Loader.instance().getConfigDir());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new SimulatedExertionHandler());
        if (FMLCommonHandler.instance().getSide().isClient()) {
            NETWORK.registerMessage(MsgJumpFactorHandler.class, MsgJumpFactor.class, 0, Side.CLIENT);
        } else {
            NETWORK.registerMessage(MsgJumpFactorServerHandler.class, MsgJumpFactor.class, 0, Side.CLIENT);
        }
        LOGGER.info("SimulatedExertion initialized.");
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandSimulatedExertion());
        LOGGER.info("SimulatedExertion command registered: /simulatedexertion");
    }
}