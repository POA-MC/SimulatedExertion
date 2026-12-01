package cn.foliagepeer.simulatedexertion.mixin;

import cn.foliagepeer.simulatedexertion.SimulatedExertionConfig;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FoodData.class)
public class FoodDataMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float simulatedexertion$scaleExhaustion(float amount) {
        float multiplier = SimulatedExertionConfig.getDecayMultiplier();
        return multiplier == 1.0F ? amount : amount * multiplier;
    }
}
