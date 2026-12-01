package cn.foliagepeer.simulatedexertion.client;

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

    public static void reset() {
        factor = 1.0F;
    }
}
