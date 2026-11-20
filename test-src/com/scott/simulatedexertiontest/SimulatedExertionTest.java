package com.scott.simulatedexertiontest;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import cn.foliagepeer.simulatedexertion.SimulatedExertionConfig;
import cn.foliagepeer.simulatedexertion.SimulatedExertionManager;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.FoodStats;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = "simulatedexertiontest", name = "SimulatedExertion Test", version = "1.0")
public class SimulatedExertionTest {
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        try {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            WorldServer world = server.func_71218_a(0);
            FakePlayer speedPlayer = player(world, "SpeedTest");
            IAttributeInstance attr = speedPlayer.func_110148_a(SharedMonsterAttributes.field_111263_d);
            log("attr base=" + attr.func_111125_b() + " initial=" + attr.func_111126_e());
            SimulatedExertionConfig.setRegenPerSecond(0.0D);

            check(speedPlayer, attr, 20.0F, 20, "full-full");
            check(speedPlayer, attr, 10.0F, 20, "half-health");
            check(speedPlayer, attr, 20.0F, 10, "half-food");
            check(speedPlayer, attr, 10.0F, 10, "half-both");
            check(speedPlayer, attr, 1.0F, 1, "low-both");
            check(speedPlayer, attr, 0.0F, 0, "zero-both");

            SimulatedExertionConfig.set(-0.5D, 1.5D, 0.0D);
            check(speedPlayer, attr, 10.0F, 10, "custom-half-both");
            log("formula-custom=" + SimulatedExertionConfig.formula());

            SimulatedExertionConfig.set(1.0D, -2.0D, 0.0D);
            check(speedPlayer, attr, 10.0F, 10, "clamp-zero");

            SimulatedExertionConfig.set(-1.0D, 2.0D, 1.0D);
            check(speedPlayer, attr, 20.0F, 20, "clamp-one");

            // Hunger regeneration: only normal walking (not sprinting, not jumping).
            SimulatedExertionConfig.reset();
            SimulatedExertionConfig.setRegenPerSecond(2.0D);

            FakePlayer walker = player(world, "WalkUser");
            setStats(walker, 20.0F, 10);
            walker.field_70122_E = true;
            walker.field_70159_w = 0.1D;
            walker.field_70179_y = 0.0D;
            walker.func_70031_b(false);
            tick(walker, 20);
            log("regen-walk food=" + walker.func_71024_bL().func_75116_a() + " (expected 12)");

            FakePlayer sprinter = player(world, "SprintUser");
            setStats(sprinter, 20.0F, 10);
            sprinter.field_70122_E = true;
            sprinter.field_70159_w = 0.1D;
            sprinter.func_70031_b(true);
            tick(sprinter, 20);
            log("regen-sprint food=" + sprinter.func_71024_bL().func_75116_a() + " (expected 10)");

            FakePlayer jumper = player(world, "JumpUser");
            setStats(jumper, 20.0F, 10);
            jumper.field_70122_E = false;
            jumper.field_70159_w = 0.1D;
            jumper.field_70181_x = 0.1D;
            jumper.func_70031_b(false);
            tick(jumper, 20);
            log("regen-jump food=" + jumper.func_71024_bL().func_75116_a() + " (expected 10)");

            FakePlayer idle = player(world, "IdleUser");
            setStats(idle, 20.0F, 10);
            idle.field_70122_E = true;
            idle.field_70159_w = 0.0D;
            idle.field_70179_y = 0.0D;
            idle.func_70031_b(false);
            tick(idle, 20);
            log("regen-idle food=" + idle.func_71024_bL().func_75116_a() + " (expected 12)");

            // Cap regression: high rate must never exceed food level 20.
            SimulatedExertionConfig.setRegenPerSecond(20.0D);
            FakePlayer capFull = player(world, "CapFull");
            setStats(capFull, 20.0F, 20);
            capFull.field_70122_E = true;
            capFull.func_70031_b(false);
            tick(capFull, 40);
            log("cap-full food=" + capFull.func_71024_bL().func_75116_a() + " (expected 20)");

            FakePlayer capEdge = player(world, "CapEdge");
            setStats(capEdge, 20.0F, 19);
            capEdge.field_70122_E = true;
            capEdge.func_70031_b(false);
            tick(capEdge, 40);
            log("cap-edge food=" + capEdge.func_71024_bL().func_75116_a() + " (expected 20)");

            // Airborne state must not change the movement attribute; jump impulse is applied client-side.
            SimulatedExertionConfig.reset();
            SimulatedExertionConfig.setRegenPerSecond(0.0D);
            FakePlayer airSprint = player(world, "AirSprint");
            IAttributeInstance airAttr = airSprint.func_110148_a(SharedMonsterAttributes.field_111263_d);
            setStats(airSprint, 10.0F, 10);
            airSprint.field_70122_E = false;
            airSprint.func_70031_b(true);
            tick(airSprint, 1);
            double baseMultiplier = SimulatedExertionManager.combinedMultiplier(10.0F, 20.0F, 10);
            AttributeModifier airMod = airAttr.func_111127_a(SimulatedExertionManager.MODIFIER_ID);
            log("air-sprint modifier=" + (airMod == null ? "none" : airMod.func_111164_d())
                    + " expected=" + (baseMultiplier - 1.0D));
            airSprint.field_70122_E = true;
            tick(airSprint, 1);
            AttributeModifier landedMod = airAttr.func_111127_a(SimulatedExertionManager.MODIFIER_ID);
            log("air-sprint-landed modifier=" + (landedMod == null ? "none" : landedMod.func_111164_d())
                    + " expected=" + (baseMultiplier - 1.0D));

            // Mixin regression: all FoodStats exhaustion must be scaled by the configured multiplier.
            Field exhaustionField = ObfuscationReflectionHelper.findField(FoodStats.class, "field_75126_c");
            SimulatedExertionConfig.setDecayMultiplier(2.0D);
            FoodStats scaledStats = new FoodStats();
            scaledStats.func_75113_a(1.0F);
            log("mixin-decay-2x exhaustion=" + exhaustionField.getFloat(scaledStats) + " (expected 2.0)");

            SimulatedExertionConfig.setDecayMultiplier(1.0D);
            FoodStats vanillaStats = new FoodStats();
            vanillaStats.func_75113_a(1.0F);
            log("mixin-decay-1x exhaustion=" + exhaustionField.getFloat(vanillaStats) + " (expected 1.0)");

            SimulatedExertionConfig.setDecayMultiplier(1.0D);
            SimulatedExertionConfig.setJumpDecayMultiplier(2.0D);
            FakePlayer jumpCost = player(world, "JumpCost");
            jumpCost.field_70122_E = true;
            jumpCost.func_70031_b(false);
            jumpCost.func_70664_aZ();
            log("jump-decay-2x non-sprint exhaustion="
                    + exhaustionField.getFloat(jumpCost.func_71024_bL()) + " (expected 0.1)");

            FakePlayer sprintJumpCost = player(world, "SprintJumpCost");
            sprintJumpCost.field_70122_E = true;
            sprintJumpCost.func_70031_b(true);
            sprintJumpCost.func_70664_aZ();
            log("jump-decay-2x sprint exhaustion="
                    + exhaustionField.getFloat(sprintJumpCost.func_71024_bL()) + " (expected 0.4)");

            SimulatedExertionConfig.setDecayMultiplier(2.0D);
            SimulatedExertionConfig.setJumpDecayMultiplier(2.0D);
            FakePlayer combinedJumpCost = player(world, "CombinedJumpCost");
            combinedJumpCost.field_70122_E = true;
            combinedJumpCost.func_70031_b(false);
            combinedJumpCost.func_70664_aZ();
            log("jump-decay-combined exhaustion="
                    + exhaustionField.getFloat(combinedJumpCost.func_71024_bL())
                    + " (expected 0.2 = 2x global * 2x jump * 0.05)");

            SimulatedExertionConfig.setDecayMultiplier(1.0D);
            SimulatedExertionConfig.setJumpDecayMultiplier(1.0D);
            SimulatedExertionConfig.reset();
            int setRes = server.func_71187_D().func_71556_a(server, "simulatedexertion set -1 2.5 0.1");
            log("cmd-set result=" + setRes + " a=" + SimulatedExertionConfig.getA()
                    + " b=" + SimulatedExertionConfig.getB() + " c=" + SimulatedExertionConfig.getC());
            int regenRes = server.func_71187_D().func_71556_a(server, "simulatedexertion regen 0.5");
            log("cmd-regen result=" + regenRes + " regen=" + SimulatedExertionConfig.getRegenPerSecond());
            int decayRes = server.func_71187_D().func_71556_a(server, "simulatedexertion decay 3.5");
            log("cmd-decay result=" + decayRes + " decay=" + SimulatedExertionConfig.getDecayMultiplier());
            int jumpDecayRes = server.func_71187_D().func_71556_a(server, "simulatedexertion jumpdecay 2.5");
            log("cmd-jumpdecay result=" + jumpDecayRes
                    + " jumpdecay=" + SimulatedExertionConfig.getJumpDecayMultiplier());
            int getRes = server.func_71187_D().func_71556_a(server, "simulatedexertion get");
            log("cmd-get result=" + getRes);
            int resetRes = server.func_71187_D().func_71556_a(server, "simulatedexertion reset");
            log("cmd-reset result=" + resetRes + " a=" + SimulatedExertionConfig.getA()
                    + " b=" + SimulatedExertionConfig.getB() + " c=" + SimulatedExertionConfig.getC()
                    + " regen=" + SimulatedExertionConfig.getRegenPerSecond()
                    + " decay=" + SimulatedExertionConfig.getDecayMultiplier()
                    + " jumpdecay=" + SimulatedExertionConfig.getJumpDecayMultiplier());

            File cfg = new File(Loader.instance().getConfigDir(), "SimulatedExertion/settings.cfg");
            List<String> lines = cfg.exists() ? Files.readAllLines(cfg.toPath(), StandardCharsets.UTF_8) : null;
            log("config-file-exists=" + cfg.exists() + " lines=" + lines);
            log("DONE");
        } catch (Throwable t) {
            log("FAILED");
            t.printStackTrace(System.out);
        }
    }

    private static FakePlayer player(WorldServer world, String name) {
        return new FakePlayer(world, new GameProfile(UUID.randomUUID(), name));
    }

    private static void setStats(FakePlayer player, float health, int food) {
        player.func_70606_j(health);
        player.func_71024_bL().func_75114_a(food);
    }

    private static void tick(FakePlayer player, int times) {
        for (int i = 0; i < times; i++) {
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        }
    }

    private static void check(FakePlayer player, IAttributeInstance attr, float health, int food, String label) {
        setStats(player, health, food);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        AttributeModifier mod = attr.func_111127_a(SimulatedExertionManager.MODIFIER_ID);
        double expected = SimulatedExertionManager.combinedMultiplier(health, player.func_110138_aP(), food);
        log(label + " health=" + health + " food=" + food + " expectedY=" + expected
                + " attrValue=" + attr.func_111126_e()
                + " modifier=" + (mod == null ? "none" : mod.func_111164_d()));
    }

    private static void log(String message) {
        System.out.println("[SETEST] " + message);
    }
}