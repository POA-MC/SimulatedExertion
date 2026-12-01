package cn.foliagepeer.simulatedexertion;

import cn.foliagepeer.simulatedexertion.network.JumpFactorPayload;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;

public final class SimulatedExertionManager {
    public static final Identifier MODIFIER_ID = SimulatedExertionCommon.id("penalty");
    public static final double MAX_FOOD = 20.0D;
    private static final int MAX_FOOD_LEVEL = 20;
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
        double y = SimulatedExertionConfig.getA() * x * x
                + SimulatedExertionConfig.getB() * x
                + SimulatedExertionConfig.getC();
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

    public static void tickPlayer(ServerPlayer player, BiConsumer<ServerPlayer, JumpFactorPayload> packetSender) {
        if (player == null) {
            return;
        }
        regenerateHunger(player);
        apply(player, packetSender);
    }

    public static void apply(ServerPlayer player, BiConsumer<ServerPlayer, JumpFactorPayload> packetSender) {
        if (player == null) {
            return;
        }
        AttributeInstance attribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute == null) {
            return;
        }
        FoodData foodData = player.getFoodData();
        int foodLevel = foodData.getFoodLevel();
        double multiplier = combinedMultiplier(player.getHealth(), player.getMaxHealth(), foodLevel);
        syncJumpFactor(player, multiplier, packetSender);
        AttributeModifier existing = attribute.getModifier(MODIFIER_ID);

        if (multiplier >= 1.0D - EPSILON) {
            if (existing != null) {
                attribute.removeModifier(MODIFIER_ID);
            }
            return;
        }

        double amount = multiplier - 1.0D;
        if (existing != null && Math.abs(existing.amount() - amount) < EPSILON) {
            return;
        }
        attribute.addOrUpdateTransientModifier(
                new AttributeModifier(MODIFIER_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
        );
    }

    private static void syncJumpFactor(
            ServerPlayer player,
            double multiplier,
            BiConsumer<ServerPlayer, JumpFactorPayload> packetSender
    ) {
        if (packetSender == null) {
            return;
        }
        float factor = (float) multiplier;
        UUID id = player.getUUID();
        Float previous = sentJumpFactors.get(id);
        if (previous != null && Math.abs(previous - factor) <= EPSILON) {
            return;
        }
        sentJumpFactors.put(id, factor);
        packetSender.accept(player, new JumpFactorPayload(factor));
    }

    /**
     * Slowly restores hunger while standing or walking, as long as not sprinting and not jumping.
     */
    public static void regenerateHunger(ServerPlayer player) {
        if (player == null || !player.isAlive()) {
            return;
        }
        FoodData foodData = player.getFoodData();
        int foodLevel = foodData.getFoodLevel();
        UUID id = player.getUUID();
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
            int add = Math.min(points, MAX_FOOD_LEVEL - foodLevel);
            foodData.eat(add, 0.0F);
            if (foodData.getFoodLevel() > MAX_FOOD_LEVEL) {
                foodData.setFoodLevel(MAX_FOOD_LEVEL);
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
    public static void addJumpExtraExhaustion(ServerPlayer player) {
        if (player == null) {
            return;
        }
        float multiplier = SimulatedExertionConfig.getJumpDecayMultiplier();
        if (multiplier <= 1.0F) {
            return;
        }
        FoodData foodData = player.getFoodData();
        float vanilla = player.isSprinting() ? 0.2F : 0.05F;
        foodData.addExhaustion((multiplier - 1.0F) * vanilla);
    }

    private static boolean canRegenerate(ServerPlayer player) {
        return player.onGround()
                && !player.isSprinting()
                && !player.isSpectator()
                && !player.isPassenger()
                && !player.isFallFlying()
                && !player.getAbilities().flying;
    }

    public static void remove(ServerPlayer player) {
        if (player == null) {
            return;
        }
        regenAccumulators.remove(player.getUUID());
        sentJumpFactors.remove(player.getUUID());
        AttributeInstance attribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute != null) {
            attribute.removeModifier(MODIFIER_ID);
        }
    }
}
