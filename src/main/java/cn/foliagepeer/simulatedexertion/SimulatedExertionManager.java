package cn.foliagepeer.simulatedexertion;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.FoodStats;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SimulatedExertionManager {
    public static final UUID MODIFIER_ID = UUID.fromString("3f6a2c48-9d1b-4e7a-b8c3-5d2e6f7a8b9c");
    public static final double MAX_FOOD = 20.0D;
    private static final int MAX_FOOD_LEVEL = 20;

    private static final String MODIFIER_NAME = "simulatedexertion_penalty";
    private static final int OPERATION_MULTIPLY_TOTAL = 2;
    private static final double EPSILON = 1.0E-4D;
    private static final Map<UUID, Double> regenAccumulators = new HashMap<>();
    private static final Map<UUID, Float> sentJumpFactors = new HashMap<>();

    private SimulatedExertionManager() {
    }

    /**
     * Same quadratic curve for both health and hunger; result clamped to [0,1].
     */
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
        return Math.min(y, 1.0D);
    }

    public static double healthMultiplier(float health, float maxHealth) {
        if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
            return 1.0D;
        }
        return curve((double) health / (double) maxHealth);
    }

    public static double hungerMultiplier(int foodLevel) {
        return curve(foodLevel / MAX_FOOD);
    }

    /**
     * Health and hunger penalties are multiplied together.
     */
    public static double combinedMultiplier(float health, float maxHealth, int foodLevel) {
        return healthMultiplier(health, maxHealth) * hungerMultiplier(foodLevel);
    }

    public static void apply(EntityPlayerMP player) {
        if (player == null) {
            return;
        }
        IAttributeInstance attribute = player.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        FoodStats foodStats = player.getFoodStats();
        int foodLevel = foodStats.getFoodLevel();
        double multiplier = combinedMultiplier(player.getHealth(), player.getMaxHealth(), foodLevel);
        syncJumpFactor(player, multiplier);
        AttributeModifier existing = attribute.getModifier(MODIFIER_ID);

        if (multiplier >= 1.0D - EPSILON) {
            if (existing != null) {
                attribute.removeModifier(MODIFIER_ID);
            }
            return;
        }

        double amount = multiplier - 1.0D;
        if (existing != null && Math.abs(existing.getAmount() - amount) < EPSILON) {
            return;
        }
        if (existing != null) {
            attribute.removeModifier(MODIFIER_ID);
        }
        attribute.applyModifier(new AttributeModifier(MODIFIER_ID, MODIFIER_NAME, amount, OPERATION_MULTIPLY_TOTAL));
    }

    private static void syncJumpFactor(EntityPlayerMP player, double multiplier) {
        float factor = (float) multiplier;
        UUID id = player.getUniqueID();
        Float previous = sentJumpFactors.get(id);
        if (previous != null && Math.abs(previous - factor) <= EPSILON) {
            return;
        }
        if (player.connection == null) {
            return;
        }
        sentJumpFactors.put(id, factor);
        SimulatedExertionShared.NETWORK.sendTo(new MsgJumpFactor(factor), player);
    }

    /**
     * Slowly restores hunger while standing or walking, as long as not sprinting and not jumping.
     */
    public static void regenerateHunger(EntityPlayerMP player) {
        if (player == null || !player.isEntityAlive()) {
            return;
        }
        FoodStats foodStats = player.getFoodStats();
        int foodLevel = foodStats.getFoodLevel();
        UUID id = player.getUniqueID();
        if (foodLevel >= MAX_FOOD_LEVEL) {
            regenAccumulators.remove(id);
            return;
        }
        double rate = SimulatedExertionConfig.getRegenPerSecond();
        if (rate <= 0.0D || !canRegenerate(player)) {
            return;
        }

        Double stored = regenAccumulators.get(id);
        double accumulated = (stored == null ? 0.0D : stored) + rate / 20.0D;
        int points = (int) Math.floor(accumulated + 1.0E-9D);
        if (points > 0) {
            accumulated -= points;
            int missing = MAX_FOOD_LEVEL - foodLevel;
            int add = Math.min(points, missing);
            if (add > 0) {
                foodStats.addStats(add, 0.0F);
                if (foodStats.getFoodLevel() > MAX_FOOD_LEVEL) {
                    foodStats.setFoodLevel(MAX_FOOD_LEVEL);
                }
            }
        }
        if (accumulated > EPSILON) {
            regenAccumulators.put(id, accumulated);
        } else {
            regenAccumulators.remove(id);
        }
    }

    /**
     * Vanilla jump costs 0.2 exhaustion while sprinting and 0.05 otherwise.
     * Add only the difference above 1x so the global decay multiplier remains independent.
     */
    public static void addJumpExtraExhaustion(EntityPlayer player) {
        if (player == null || player.world == null || player.world.isRemote) {
            return;
        }
        float multiplier = SimulatedExertionConfig.getJumpDecayMultiplier();
        if (multiplier <= 1.0F) {
            return;
        }
        FoodStats foodStats = player.getFoodStats();
        float vanilla = player.isSprinting() ? 0.2F : 0.05F;
        foodStats.addExhaustion((multiplier - 1.0F) * vanilla);
    }

    private static boolean canRegenerate(EntityPlayerMP player) {
        return player.onGround
                && !player.isSprinting()
                && !player.isSpectator()
                && !player.isRiding()
                && !player.isElytraFlying()
                && !player.capabilities.isFlying;
    }

    public static void remove(EntityPlayerMP player) {
        if (player == null) {
            return;
        }
        regenAccumulators.remove(player.getUniqueID());
        sentJumpFactors.remove(player.getUniqueID());
        IAttributeInstance attribute = player.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        attribute.removeModifier(MODIFIER_ID);
    }
}
