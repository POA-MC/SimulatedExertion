package cn.foliagepeer.simulatedexertion.mixin;

import cn.foliagepeer.simulatedexertion.SimulatedExertionManager;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityPlayer.class)
public class EntityPlayerMixin {
    @Inject(method = "jump", at = @At("RETURN"))
    private void simulatedexertion$addJumpExhaustion(CallbackInfo ci) {
        SimulatedExertionManager.addJumpExtraExhaustion((EntityPlayer) (Object) this);
    }
}
