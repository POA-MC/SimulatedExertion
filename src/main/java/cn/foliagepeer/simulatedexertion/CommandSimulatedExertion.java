package cn.foliagepeer.simulatedexertion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

public class CommandSimulatedExertion implements ICommand {
    private static final String[] SUBCOMMANDS = new String[]{"set", "regen", "decay", "jumpdecay", "get", "reset"};

    @Override
    public String func_71517_b() {
        return "simulatedexertion";
    }

    @Override
    public String func_71518_a(ICommandSender sender) {
        return "/simulatedexertion <set <a> <b> [c] | regen <点/秒> | decay <倍率> | jumpdecay <倍率> | get | reset>";
    }

    @Override
    public List<String> func_71514_a() {
        return Collections.emptyList();
    }

    @Override
    public void func_184881_a(MinecraftServer server, ICommandSender sender, String[] args) {
        if (args.length < 1) {
            reply(sender, TextFormatting.RED, "用法：" + func_71518_a(sender));
            return;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);

        if ("set".equals(sub)) {
            if (args.length != 3 && args.length != 4) {
                reply(sender, TextFormatting.RED, "用法：/simulatedexertion set <a> <b> [c]");
                return;
            }
            double a;
            double b;
            double c = 0.0D;
            try {
                a = Double.parseDouble(args[1]);
                b = Double.parseDouble(args[2]);
                if (args.length == 4) {
                    c = Double.parseDouble(args[3]);
                }
            } catch (NumberFormatException e) {
                reply(sender, TextFormatting.RED, "a、b、c 必须是数字。");
                return;
            }
            if (!Double.isFinite(a) || !Double.isFinite(b) || !Double.isFinite(c)) {
                reply(sender, TextFormatting.RED, "a、b、c 必须是有限数字。");
                return;
            }
            if (!SimulatedExertionConfig.set(a, b, c)) {
                reply(sender, TextFormatting.RED, "参数设置失败。");
                return;
            }
            SimulatedExertionShared.LOGGER.info("Admin " + sender.func_70005_c_()
                    + " set simulatedexertion a=" + a + " b=" + b + " c=" + c);
            reply(sender, TextFormatting.GREEN, "公式已更新（生命值与饥饿值共用，乘法叠加）："
                    + SimulatedExertionConfig.formula() + "（x=当前/最大值，y 限制 0~1）");
            return;
        }

        if ("regen".equals(sub)) {
            if (args.length != 2) {
                reply(sender, TextFormatting.RED, "用法：/simulatedexertion regen <点/秒>");
                return;
            }
            double rate;
            try {
                rate = Double.parseDouble(args[1]);
            } catch (NumberFormatException e) {
                reply(sender, TextFormatting.RED, "回复速率必须是数字。");
                return;
            }
            if (!Double.isFinite(rate) || rate < 0.0D || rate > SimulatedExertionConfig.MAX_REGEN_PER_SECOND) {
                reply(sender, TextFormatting.RED, "回复速率必须在 0 到 "
                        + SimulatedExertionConfig.MAX_REGEN_PER_SECOND + " 点/秒之间。");
                return;
            }
            if (!SimulatedExertionConfig.setRegenPerSecond(rate)) {
                reply(sender, TextFormatting.RED, "回复速率设置失败。");
                return;
            }
            SimulatedExertionShared.LOGGER.info("Admin " + sender.func_70005_c_()
                    + " set simulatedexertion regen=" + rate);
            reply(sender, TextFormatting.GREEN, "饥饿回复速率已设为 " + rate
                    + " 点/秒（站立或步行回复；疾跑、跳跃不回复）。");
            return;
        }

        if ("decay".equals(sub)) {
            if (args.length != 2) {
                reply(sender, TextFormatting.RED, "用法：/simulatedexertion decay <倍率>");
                return;
            }
            double multiplier;
            try {
                multiplier = Double.parseDouble(args[1]);
            } catch (NumberFormatException e) {
                reply(sender, TextFormatting.RED, "消耗倍率必须是数字。");
                return;
            }
            if (!Double.isFinite(multiplier)
                    || multiplier < SimulatedExertionConfig.MIN_DECAY_MULTIPLIER
                    || multiplier > SimulatedExertionConfig.MAX_DECAY_MULTIPLIER) {
                reply(sender, TextFormatting.RED, "消耗倍率必须在 "
                        + SimulatedExertionConfig.MIN_DECAY_MULTIPLIER + " 到 "
                        + SimulatedExertionConfig.MAX_DECAY_MULTIPLIER + " 之间（1=原版，>1 更快）。");
                return;
            }
            if (!SimulatedExertionConfig.setDecayMultiplier(multiplier)) {
                reply(sender, TextFormatting.RED, "消耗倍率设置失败。");
                return;
            }
            SimulatedExertionShared.LOGGER.info("Admin " + sender.func_70005_c_()
                    + " set simulatedexertion decay=" + multiplier);
            reply(sender, TextFormatting.GREEN, "饥饿消耗倍率已设为 " + multiplier
                    + "×（1=原版，>1 消耗更快，<1 更慢）。");
            return;
        }

        if ("jumpdecay".equals(sub)) {
            if (args.length != 2) {
                reply(sender, TextFormatting.RED, "用法：/simulatedexertion jumpdecay <倍率>");
                return;
            }
            double multiplier;
            try {
                multiplier = Double.parseDouble(args[1]);
            } catch (NumberFormatException e) {
                reply(sender, TextFormatting.RED, "跳跃消耗倍率必须是数字。");
                return;
            }
            if (!Double.isFinite(multiplier)
                    || multiplier < SimulatedExertionConfig.MIN_JUMP_DECAY_MULTIPLIER
                    || multiplier > SimulatedExertionConfig.MAX_JUMP_DECAY_MULTIPLIER) {
                reply(sender, TextFormatting.RED, "跳跃消耗倍率必须在 "
                        + SimulatedExertionConfig.MIN_JUMP_DECAY_MULTIPLIER + " 到 "
                        + SimulatedExertionConfig.MAX_JUMP_DECAY_MULTIPLIER + " 之间（1=原版，>1 更快）。");
                return;
            }
            if (!SimulatedExertionConfig.setJumpDecayMultiplier(multiplier)) {
                reply(sender, TextFormatting.RED, "跳跃消耗倍率设置失败。");
                return;
            }
            SimulatedExertionShared.LOGGER.info("Admin " + sender.func_70005_c_()
                    + " set simulatedexertion jumpdecay=" + multiplier);
            reply(sender, TextFormatting.GREEN, "跳跃消耗倍率已设为 " + multiplier
                    + "×（在总消耗倍率基础上再乘；1=原版，>1 跳得更费饥饿）。");
            return;
        }

        if ("get".equals(sub)) {
            if (args.length != 1) {
                reply(sender, TextFormatting.RED, "用法：/simulatedexertion get");
                return;
            }
            reply(sender, TextFormatting.AQUA, "当前公式（生命值/饥饿值乘法叠加）："
                    + SimulatedExertionConfig.formula() + "；回饿速率："
                    + SimulatedExertionConfig.getRegenPerSecond() + " 点/秒"
                    + "（站立/步行回复，疾跑/跳跃不回复）；饥饿消耗倍率："
                    + SimulatedExertionConfig.getDecayMultiplier() + "×"
                    + "；跳跃消耗倍率：" + SimulatedExertionConfig.getJumpDecayMultiplier() + "×"
                    + "（1=原版，>1 更快）；默认 a=-1, b=2, c=0，regen=0.1，decay=1，jumpdecay=1");
            return;
        }

        if ("reset".equals(sub)) {
            if (args.length != 1) {
                reply(sender, TextFormatting.RED, "用法：/simulatedexertion reset");
                return;
            }
            SimulatedExertionConfig.reset();
            SimulatedExertionShared.LOGGER.info("Admin " + sender.func_70005_c_() + " reset SimulatedExertion.");
            reply(sender, TextFormatting.GREEN, "已恢复默认：" + SimulatedExertionConfig.formula()
                    + "；回饿速率 " + SimulatedExertionConfig.DEFAULT_REGEN_PER_SECOND
                    + " 点/秒（站立/步行回复）；消耗倍率 "
                    + SimulatedExertionConfig.DEFAULT_DECAY_MULTIPLIER + "×；跳跃消耗倍率 "
                    + SimulatedExertionConfig.DEFAULT_JUMP_DECAY_MULTIPLIER + "×");
            return;
        }

        reply(sender, TextFormatting.RED, "用法：" + func_71518_a(sender));
    }

    private static void reply(ICommandSender sender, TextFormatting color, String message) {
        sender.func_145747_a(new TextComponentString(TextFormatting.AQUA + "[SimulatedExertion] "
                + TextFormatting.RESET + color + message));
    }

    @Override
    public boolean func_184882_a(MinecraftServer server, ICommandSender sender) {
        return sender.func_70003_b(4, "simulatedexertion");
    }

    @Override
    public List<String> func_184883_a(MinecraftServer server, ICommandSender sender, String[] args, BlockPos targetPos) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> result = new ArrayList<String>();
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(prefix)) {
                    result.add(sub);
                }
            }
            return result;
        }
        return Collections.emptyList();
    }

    @Override
    public boolean func_82358_a(String[] args, int index) {
        return false;
    }

    @Override
    public int compareTo(ICommand other) {
        return func_71517_b().compareTo(other.func_71517_b());
    }
}