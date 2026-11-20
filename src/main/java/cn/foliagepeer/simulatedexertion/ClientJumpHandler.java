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
        EntityPlayerSP player = Minecraft.func_71410_x().field_71439_g;
        if (player == null) {
            wasOnGround = false;
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            wasOnGround = player.field_70122_E;
            return;
        }
        if (!wasOnGround || player.field_70122_E || player.field_70181_x <= 0.0D
                || !player.func_70051_ag()
                || player.func_70090_H() || player.func_180799_ab()
                || player.func_184218_aH() || player.func_184613_cA()) {
            return;
        }
        float factor = ClientJumpFactor.get();
        if (factor <= 0.0F || factor >= 1.0F) {
            return;
        }
        player.field_70159_w *= factor;
        player.field_70179_y *= factor;
    }
}