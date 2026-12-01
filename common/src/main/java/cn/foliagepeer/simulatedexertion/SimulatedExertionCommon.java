package cn.foliagepeer.simulatedexertion;

import java.nio.file.Path;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SimulatedExertionCommon {
    public static final String MOD_ID = "simulatedexertion";
    public static final String MOD_NAME = "SimulatedExertion";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private SimulatedExertionCommon() {
    }

    public static void init(Path configDir) {
        SimulatedExertionConfig.init(configDir);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
