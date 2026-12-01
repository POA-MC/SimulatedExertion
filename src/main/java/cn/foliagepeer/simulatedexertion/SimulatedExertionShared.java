package cn.foliagepeer.simulatedexertion;

import java.util.logging.Logger;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public final class SimulatedExertionShared {
    public static final Logger LOGGER = Logger.getLogger("SimulatedExertion");
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("simulatedexertion");

    private SimulatedExertionShared() {
    }
}
