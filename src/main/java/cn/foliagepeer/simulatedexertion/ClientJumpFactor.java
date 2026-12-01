package cn.foliagepeer.simulatedexertion;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ClientJumpFactor {
    private static volatile float factor = 1.0F;

    private ClientJumpFactor() {
    }

    public static void set(float value) {
        factor = value > 0.0F ? value : 1.0F;
    }

    public static float get() {
        return factor;
    }
}
