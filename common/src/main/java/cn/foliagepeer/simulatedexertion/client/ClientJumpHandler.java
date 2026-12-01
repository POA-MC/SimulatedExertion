package cn.foliagepeer.simulatedexertion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class ClientJumpHandler {
    private static boolean wasOnGround;

    private ClientJumpHandler() {
    }

    public static void onStartClientTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            wasOnGround = false;
            return;
        }
        wasOnGround = player.onGround();
    }

    public static void onEndClientTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            wasOnGround = false;
            return;
        }
        Vec3 delta = player.getDeltaMovement();
        if (!wasOnGround || player.onGround() || delta.y <= 0.0D
                || !player.isSprinting()
                || player.isInWater() || player.isInLava()
                || player.isPassenger() || player.isFallFlying()) {
            return;
        }
        float factor = ClientJumpFactor.get();
        if (factor <= 0.0F || factor >= 1.0F) {
            return;
        }
        player.setDeltaMovement(delta.x * factor, delta.y, delta.z * factor);
    }
}
