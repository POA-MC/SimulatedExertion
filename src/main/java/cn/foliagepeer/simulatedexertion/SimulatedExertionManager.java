package cn.foliagepeer.simulatedexertion;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.FoodStats;

public final class SimulatedExertionManager {
    public static final UUID MODIFIER_ID = UUID.fromString("3f6a2c48-9d1b-4e7a-b8c3-5d2e6f7a8b9c");
    public static final double MAX_FOOD = 20.0D;
    private static final int MAX_FOOD_LEVEL = 20;

    private static final String MODIFIER_NAME = "simulatedexertion_penalty";
    private static final int OPERATION_MULTIPLY_TOTAL = 2;
    private static final double EPSILON = 1.0E-4D;
    private static final Map<UUID, Double> regenAccumulators = new HashMap<UUID, Double>();
    private static final Map<UUID, Float> sentJumpFactors = new HashMap<UUID, Float>();

    private SimulatedExertionManager() {
    }

    /** Same quadratic curve for both health and hunger; result clamped to [0,1]. */
    public static double curve(double x) {
        if (x < 0.0D) {
            x = 0.0D;
        } else if (x > 1.0D) {
            x = 1.0D;
        }
        double y = SimulatedExertionConfig.getA() * x * x + SimulatedExertionConfig.getB() * x + SimulatedExertionConfig.getC();
        if (!Double.isFinite(y) || y <= 0.0D) {
            return 0.0D;
        }
        return y >= 1.0D ? 1.0D : y;
    }

    public static double healthMultiplier(float health, float maxHealth) {
        if (!(maxHealth > 0.0F) || Float.isNaN(maxHealth) || Float.isInfinite(maxHealth)) {
            return 1.0D;
        }
        return curve((double) health / (double) maxHealth);
    }

    public static double hungerMultiplier(int foodLevel) {
        return curve(foodLevel / MAX_FOOD);
    }

    /** Health and hunger penalties are multiplied together. */
    public static double combinedMultiplier(float health, float maxHealth, int foodLevel) {
        return healthMultiplier(health, maxHealth) * hungerMultiplier(foodLevel);
    }

    public static void apply(EntityPlayerMP player) {
        if (player == null) {
            return;
        }
        IAttributeInstance attribute = player.func_110148_a(SharedMonsterAttributes.field_111263_d);
        if (attribute == null) {
            return;
        }
        FoodStats foodStats = player.func_71024_bL();
        int foodLevel = foodStats == null ? 20 : foodStats.func_75116_a();
        double multiplier = combinedMultiplier(player.func_110143_aJ(), player.func_110138_aP(), foodLevel);
        syncJumpFactor(player, multiplier);
        AttributeModifier existing = attribute.func_111127_a(MODIFIER_ID);

        if (multiplier >= 1.0D - EPSILON) {
            if (existing != null) {
                attribute.func_188479_b(MODIFIER_ID);
            }
            return;
        }

        double amount = multiplier - 1.0D;
        if (existing != null && Math.abs(existing.func_111164_d() - amount) < EPSILON) {
            return;
        }
        if (existing != null) {
            attribute.func_188479_b(MODIFIER_ID);
        }
        attribute.func_111121_a(new AttributeModifier(MODIFIER_ID, MODIFIER_NAME, amount, OPERATION_MULTIPLY_TOTAL));
    }

    private static void syncJumpFactor(EntityPlayerMP player, double multiplier) {
        float factor = (float) multiplier;
        UUID id = player.func_110124_au();
        Float previous = sentJumpFactors.get(id);
        if (previous != null && Math.abs(previous.floatValue() - factor) <= EPSILON) {
            return;
        }
        if (player.field_71135_a == null) {
            return;
        }
        sentJumpFactors.put(id, Float.valueOf(factor));
        SimulatedExertionShared.NETWORK.sendTo(new MsgJumpFactor(factor), player);
    }

    /** Slowly restores hunger while standing or walking, as long as not sprinting and not jumping. */
    public static void regenerateHunger(EntityPlayerMP player) {
        if (player == null || !player.func_70089_S()) {
            return;
        }
        FoodStats foodStats = player.func_71024_bL();
        if (foodStats == null) {
            return;
        }
        int foodLevel = foodStats.func_75116_a();
        UUID id = player.func_110124_au();
        if (foodLevel >= MAX_FOOD_LEVEL) {
            regenAccumulators.remove(id);
            return;
        }
        double rate = SimulatedExertionConfig.getRegenPerSecond();
        if (rate <= 0.0D || !canRegenerate(player)) {
            return;
        }

        Double stored = regenAccumulators.get(id);
        double accumulated = (stored == null ? 0.0D : stored.doubleValue()) + rate / 20.0D;
        int points = (int) Math.floor(accumulated + 1.0E-9D);
        if (points > 0) {
            accumulated -= points;
            int missing = MAX_FOOD_LEVEL - foodLevel;
            int add = Math.min(points, missing);
            if (add > 0) {
                foodStats.func_75122_a(add, 0.0F);
                if (foodStats.func_75116_a() > MAX_FOOD_LEVEL) {
                    foodStats.func_75114_a(MAX_FOOD_LEVEL);
                }
            }
        }
        if (accumulated > EPSILON) {
            regenAccumulators.put(id, Double.valueOf(accumulated));
        } else {
            regenAccumulators.remove(id);
        }
    }

    /**
     * Vanilla jump costs 0.2 exhaustion while sprinting and 0.05 otherwise.
     * Add only the difference above 1x so the global decay multiplier remains independent.
     */
    public static void addJumpExtraExhaustion(EntityPlayer player) {
        if (player == null || player.field_70170_p == null || player.field_70170_p.field_72995_K) {
            return;
        }
        float multiplier = SimulatedExertionConfig.getJumpDecayMultiplier();
        if (multiplier <= 1.0F) {
            return;
        }
        FoodStats foodStats = player.func_71024_bL();
        if (foodStats == null) {
            return;
        }
        float vanilla = player.func_70051_ag() ? 0.2F : 0.05F;
        foodStats.func_75113_a((multiplier - 1.0F) * vanilla);
    }

    private static boolean canRegenerate(EntityPlayerMP player) {
        if (!player.field_70122_E) {
            return false;
        }
        if (player.func_70051_ag()) {
            return false;
        }
        if (player.func_175149_v()) {
            return false;
        }
        if (player.func_184218_aH()) {
            return false;
        }
        if (player.func_184613_cA()) {
            return false;
        }
        if (player.field_71075_bZ != null && player.field_71075_bZ.field_75100_b) {
            return false;
        }
        return true;
    }

    public static void remove(EntityPlayerMP player) {
        if (player == null) {
            return;
        }
        regenAccumulators.remove(player.func_110124_au());
        sentJumpFactors.remove(player.func_110124_au());
        IAttributeInstance attribute = player.func_110148_a(SharedMonsterAttributes.field_111263_d);
        if (attribute != null) {
            attribute.func_188479_b(MODIFIER_ID);
        }
    }

    public static double movementSpeed(EntityPlayerMP player) {
        IAttributeInstance attribute = player.func_110148_a(SharedMonsterAttributes.field_111263_d);
        return attribute == null ? 0.0D : attribute.func_111126_e();
    }
}