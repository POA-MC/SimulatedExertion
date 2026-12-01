package cn.foliagepeer.simulatedexertion.mixin;

import cn.foliagepeer.simulatedexertion.SimulatedExertionManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "jumpFromGround", at = @At("RETURN"))
    private void simulatedexertion$addJumpExhaustion(CallbackInfo ci) {
        SimulatedExertionManager.addJumpExtraExhaustion((ServerPlayer) (Object) this);
    }
}
