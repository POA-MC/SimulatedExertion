package cn.foliagepeer.simulatedexertion;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;

import java.util.function.DoublePredicate;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SimulatedExertionCommands {
    public static final String USAGE = "/simulatedexertion <set <a> <b> [c] | regen <点/秒> | decay <倍率> | jumpdecay <倍率> | get | reset>";

    private SimulatedExertionCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("simulatedexertion")
                .requires(Commands.hasPermission(Commands.LEVEL_OWNERS))
                .executes(ctx -> {
                    reply(ctx.getSource(), ChatFormatting.RED, "用法：" + USAGE);
                    return 0;
                })
                .then(buildSetCommand())
                .then(buildDoubleOptionCommand("regen", "rate", SimulatedExertionCommands::executeRegen))
                .then(buildDoubleOptionCommand("decay", "multiplier", SimulatedExertionCommands::executeDecay))
                .then(buildDoubleOptionCommand("jumpdecay", "multiplier", SimulatedExertionCommands::executeJumpDecay))
                .then(Commands.literal("get").executes(ctx -> executeGet(ctx.getSource())))
                .then(Commands.literal("reset").executes(ctx -> executeReset(ctx.getSource())));

        dispatcher.register(root);
        SimulatedExertionCommon.LOGGER.info("SimulatedExertion command registered: /simulatedexertion");
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSetCommand() {
        RequiredArgumentBuilder<CommandSourceStack, Double> cArg = Commands.argument("c", DoubleArgumentType.doubleArg())
                .executes(ctx -> executeSet(
                        ctx.getSource(),
                        DoubleArgumentType.getDouble(ctx, "a"),
                        DoubleArgumentType.getDouble(ctx, "b"),
                        DoubleArgumentType.getDouble(ctx, "c")
                ));
        RequiredArgumentBuilder<CommandSourceStack, Double> bArg = Commands.argument("b", DoubleArgumentType.doubleArg())
                .executes(ctx -> executeSet(
                        ctx.getSource(),
                        DoubleArgumentType.getDouble(ctx, "a"),
                        DoubleArgumentType.getDouble(ctx, "b"),
                        0.0D
                ))
                .then(cArg);
        RequiredArgumentBuilder<CommandSourceStack, Double> aArg = Commands.argument("a", DoubleArgumentType.doubleArg())
                .then(bArg);
        return Commands.literal("set").then(aArg);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildDoubleOptionCommand(
            String literal,
            String argumentName,
            OptionExecutor executor
    ) {
        RequiredArgumentBuilder<CommandSourceStack, Double> arg = Commands.argument(argumentName, DoubleArgumentType.doubleArg())
                .executes(ctx -> executor.execute(ctx.getSource(), DoubleArgumentType.getDouble(ctx, argumentName)));
        return Commands.literal(literal).then(arg);
    }

    @FunctionalInterface
    private interface OptionExecutor {
        int execute(CommandSourceStack source, double value);
    }

    private static int executeSet(CommandSourceStack source, double a, double b, double c) {
        if (!Double.isFinite(a) || !Double.isFinite(b) || !Double.isFinite(c)) {
            reply(source, ChatFormatting.RED, "a、b、c 必须是有限数字。");
            return 0;
        }
        if (!SimulatedExertionConfig.set(a, b, c)) {
            reply(source, ChatFormatting.RED, "参数设置失败。");
            return 0;
        }
        SimulatedExertionCommon.LOGGER.info("Admin {} set simulatedexertion a={} b={} c={}", source.getTextName(), a, b, c);
        reply(
                source,
                ChatFormatting.GREEN,
                "公式已更新（生命值与饥饿值共用，乘法叠加）："
                        + SimulatedExertionConfig.formula()
                        + "（x=当前/最大值，y 限制 0~1）"
        );
        return 1;
    }

    private static int executeRegen(CommandSourceStack source, double rate) {
        return updateSingleOption(
                source,
                rate,
                0.0D,
                SimulatedExertionConfig.MAX_REGEN_PER_SECOND,
                "回复速率必须在 0 到 " + SimulatedExertionConfig.MAX_REGEN_PER_SECOND + " 点/秒之间。",
                "回复速率设置失败。",
                "regen",
                "饥饿回复速率已设为 " + rate + " 点/秒（站立或步行回复；疾跑、跳跃不回复）。",
                SimulatedExertionConfig::setRegenPerSecond
        );
    }

    private static int executeDecay(CommandSourceStack source, double multiplier) {
        return updateSingleOption(
                source,
                multiplier,
                SimulatedExertionConfig.MIN_DECAY_MULTIPLIER,
                SimulatedExertionConfig.MAX_DECAY_MULTIPLIER,
                "消耗倍率必须在 "
                        + SimulatedExertionConfig.MIN_DECAY_MULTIPLIER
                        + " 到 "
                        + SimulatedExertionConfig.MAX_DECAY_MULTIPLIER
                        + " 之间（1=原版，>1 更快）。",
                "消耗倍率设置失败。",
                "decay",
                "饥饿消耗倍率已设为 " + multiplier + "×（1=原版，>1 消耗更快，<1 更慢）。",
                SimulatedExertionConfig::setDecayMultiplier
        );
    }

    private static int executeJumpDecay(CommandSourceStack source, double multiplier) {
        return updateSingleOption(
                source,
                multiplier,
                SimulatedExertionConfig.MIN_JUMP_DECAY_MULTIPLIER,
                SimulatedExertionConfig.MAX_JUMP_DECAY_MULTIPLIER,
                "跳跃消耗倍率必须在 "
                        + SimulatedExertionConfig.MIN_JUMP_DECAY_MULTIPLIER
                        + " 到 "
                        + SimulatedExertionConfig.MAX_JUMP_DECAY_MULTIPLIER
                        + " 之间（1=原版，>1 更快）。",
                "跳跃消耗倍率设置失败。",
                "jumpdecay",
                "跳跃消耗倍率已设为 " + multiplier + "×（在总消耗倍率基础上再乘；1=原版，>1 跳得更费饥饿）。",
                SimulatedExertionConfig::setJumpDecayMultiplier
        );
    }

    private static int updateSingleOption(
            CommandSourceStack source,
            double value,
            double min,
            double max,
            String rangeError,
            String applyError,
            String key,
            String successMessage,
            DoublePredicate updater
    ) {
        if (!Double.isFinite(value) || value < min || value > max) {
            reply(source, ChatFormatting.RED, rangeError);
            return 0;
        }
        if (!updater.test(value)) {
            reply(source, ChatFormatting.RED, applyError);
            return 0;
        }
        SimulatedExertionCommon.LOGGER.info("Admin {} set simulatedexertion {}={}", source.getTextName(), key, value);
        reply(source, ChatFormatting.GREEN, successMessage);
        return 1;
    }

    private static int executeGet(CommandSourceStack source) {
        reply(
                source,
                ChatFormatting.AQUA,
                "当前公式（生命值/饥饿值乘法叠加）："
                        + SimulatedExertionConfig.formula()
                        + "；回饿速率："
                        + SimulatedExertionConfig.getRegenPerSecond()
                        + " 点/秒（站立/步行回复，疾跑/跳跃不回复）；饥饿消耗倍率："
                        + SimulatedExertionConfig.getDecayMultiplier()
                        + "×；跳跃消耗倍率："
                        + SimulatedExertionConfig.getJumpDecayMultiplier()
                        + "×（1=原版，>1 更快）；默认 a=-1, b=2, c=0，regen=0.1，decay=1，jumpdecay=1"
        );
        return 1;
    }

    private static int executeReset(CommandSourceStack source) {
        SimulatedExertionConfig.reset();
        SimulatedExertionCommon.LOGGER.info("Admin {} reset SimulatedExertion.", source.getTextName());
        reply(
                source,
                ChatFormatting.GREEN,
                "已恢复默认："
                        + SimulatedExertionConfig.formula()
                        + "；回饿速率 "
                        + SimulatedExertionConfig.DEFAULT_REGEN_PER_SECOND
                        + " 点/秒（站立/步行回复）；消耗倍率 "
                        + SimulatedExertionConfig.DEFAULT_DECAY_MULTIPLIER
                        + "×；跳跃消耗倍率 "
                        + SimulatedExertionConfig.DEFAULT_JUMP_DECAY_MULTIPLIER
                        + "×"
        );
        return 1;
    }

    private static void reply(CommandSourceStack source, ChatFormatting color, String message) {
        Component component = Component.empty()
                .append(Component.literal("[SimulatedExertion] ").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(message).withStyle(color));
        source.sendSystemMessage(component);
    }
}
