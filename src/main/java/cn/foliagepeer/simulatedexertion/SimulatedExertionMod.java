package cn.foliagepeer.simulatedexertion;

import java.util.logging.Logger;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

@Mod(
        modid = "simulatedexertion",
        name = "SimulatedExertion",
        version = "1.3.0",
        serverSideOnly = true,
        acceptableRemoteVersions = "*",
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:mixinbooter"
)
public class SimulatedExertionMod {
    public static final Logger LOGGER = Logger.getLogger("SimulatedExertion");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        SimulatedExertionConfig.init(Loader.instance().getConfigDir());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new SimulatedExertionHandler());
        LOGGER.info("SimulatedExertion initialized.");
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandSimulatedExertion());
        LOGGER.info("SimulatedExertion command registered: /simulatedexertion");
    }
}