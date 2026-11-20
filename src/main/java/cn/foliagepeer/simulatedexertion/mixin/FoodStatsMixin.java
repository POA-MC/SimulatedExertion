package cn.foliagepeer.simulatedexertion.mixin;

import cn.foliagepeer.simulatedexertion.SimulatedExertionConfig;
import net.minecraft.util.FoodStats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FoodStats.class)
public class FoodStatsMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float simulatedexertion$scaleExhaustion(float exhaustion) {
        float multiplier = SimulatedExertionConfig.getDecayMultiplier();
        return multiplier == 1.0F ? exhaustion : exhaustion * multiplier;
    }
}
