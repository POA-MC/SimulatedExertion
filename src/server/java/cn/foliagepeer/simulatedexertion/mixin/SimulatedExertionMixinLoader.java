package cn.foliagepeer.simulatedexertion.mixin;

import java.util.Map;

import net.minecraftforge.fml.relauncher.FMLLaunchHandler;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

public class SimulatedExertionMixinLoader implements IFMLLoadingPlugin {
    @Override
    public String[] getASMTransformerClass() {
        return new String[0];
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        if (!FMLLaunchHandler.side().isServer()) {
            return;
        }
        try {
            Class<?> mixins = Class.forName("org.spongepowered.asm.mixin.Mixins");
            mixins.getMethod("addConfiguration", String.class)
                    .invoke(null, "mixins.simulatedexertion.json");
        } catch (Throwable t) {
            System.err.println("[SimulatedExertion] MixinBooter/Mixin is unavailable: " + t);
        }
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
