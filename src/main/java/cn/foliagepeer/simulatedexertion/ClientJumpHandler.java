package cn.foliagepeer.simulatedexertion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = "simulatedexertion")
public final class ClientJumpHandler {
    private static boolean wasOnGround;

    private ClientJumpHandler() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) {
            wasOnGround = false;
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            wasOnGround = player.onGround;
            return;
        }
        if (!wasOnGround || player.onGround || player.motionY <= 0.0D
                || !player.isSprinting()
                || player.isInWater() || player.isInLava()
                || player.isRiding() || player.isElytraFlying()) {
            return;
        }
        float factor = ClientJumpFactor.get();
        if (factor <= 0.0F || factor >= 1.0F) {
            return;
        }
        player.motionX *= factor;
        player.motionZ *= factor;
    }
}
