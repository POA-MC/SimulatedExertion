package com.scott.simulatedexertiontest;

import java.io.File;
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
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.FoodStats;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = "simulatedexertiontest", name = "SimulatedExertion Test", version = "1.0")
public class SimulatedExertionTest {
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        try {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            WorldServer world = server.getWorld(0);
            FakePlayer speedPlayer = player(world, "SpeedTest");
            IAttributeInstance attr = speedPlayer.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
            log("attr base=" + attr.getBaseValue() + " initial=" + attr.getAttributeValue());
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
            walker.onGround = true;
            walker.motionX = 0.1D;
            walker.motionZ = 0.0D;
            walker.setSprinting(false);
            tick(walker, 20);
            log("regen-walk food=" + walker.getFoodStats().getFoodLevel() + " (expected 12)");

            FakePlayer sprinter = player(world, "SprintUser");
            setStats(sprinter, 20.0F, 10);
            sprinter.onGround = true;
            sprinter.motionX = 0.1D;
            sprinter.setSprinting(true);
            tick(sprinter, 20);
            log("regen-sprint food=" + sprinter.getFoodStats().getFoodLevel() + " (expected 10)");

            FakePlayer jumper = player(world, "JumpUser");
            setStats(jumper, 20.0F, 10);
            jumper.onGround = false;
            jumper.motionX = 0.1D;
            jumper.motionY = 0.1D;
            jumper.setSprinting(false);
            tick(jumper, 20);
            log("regen-jump food=" + jumper.getFoodStats().getFoodLevel() + " (expected 10)");

            FakePlayer idle = player(world, "IdleUser");
            setStats(idle, 20.0F, 10);
            idle.onGround = true;
            idle.motionX = 0.0D;
            idle.motionZ = 0.0D;
            idle.setSprinting(false);
            tick(idle, 20);
            log("regen-idle food=" + idle.getFoodStats().getFoodLevel() + " (expected 12)");

            // Cap regression: high rate must never exceed food level 20.
            SimulatedExertionConfig.setRegenPerSecond(20.0D);
            FakePlayer capFull = player(world, "CapFull");
            setStats(capFull, 20.0F, 20);
            capFull.onGround = true;
            capFull.setSprinting(false);
            tick(capFull, 40);
            log("cap-full food=" + capFull.getFoodStats().getFoodLevel() + " (expected 20)");

            FakePlayer capEdge = player(world, "CapEdge");
            setStats(capEdge, 20.0F, 19);
            capEdge.onGround = true;
            capEdge.setSprinting(false);
            tick(capEdge, 40);
            log("cap-edge food=" + capEdge.getFoodStats().getFoodLevel() + " (expected 20)");

            // Airborne state must not change the movement attribute; jump impulse is applied client-side.
            SimulatedExertionConfig.reset();
            SimulatedExertionConfig.setRegenPerSecond(0.0D);
            FakePlayer airSprint = player(world, "AirSprint");
            IAttributeInstance airAttr = airSprint.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
            setStats(airSprint, 10.0F, 10);
            airSprint.onGround = false;
            airSprint.setSprinting(true);
            tick(airSprint, 1);
            double baseMultiplier = SimulatedExertionManager.combinedMultiplier(10.0F, 20.0F, 10);
            AttributeModifier airMod = airAttr.getModifier(SimulatedExertionManager.MODIFIER_ID);
            log("air-sprint modifier=" + (airMod == null ? "none" : airMod.getAmount())
                    + " expected=" + (baseMultiplier - 1.0D));
            airSprint.onGround = true;
            tick(airSprint, 1);
            AttributeModifier landedMod = airAttr.getModifier(SimulatedExertionManager.MODIFIER_ID);
            log("air-sprint-landed modifier=" + (landedMod == null ? "none" : landedMod.getAmount())
                    + " expected=" + (baseMultiplier - 1.0D));

            // Mixin regression: all FoodStats exhaustion must be scaled by the configured multiplier.
            SimulatedExertionConfig.setDecayMultiplier(2.0D);
            FoodStats scaledStats = new FoodStats();
            scaledStats.addExhaustion(1.0F);
            checkExhaustion("mixin-decay-2x", scaledStats, 2.0F);

            SimulatedExertionConfig.setDecayMultiplier(1.0D);
            FoodStats vanillaStats = new FoodStats();
            vanillaStats.addExhaustion(1.0F);
            checkExhaustion("mixin-decay-1x", vanillaStats, 1.0F);

            SimulatedExertionConfig.setDecayMultiplier(1.0D);
            SimulatedExertionConfig.setJumpDecayMultiplier(2.0D);
            FakePlayer jumpCost = player(world, "JumpCost");
            jumpCost.onGround = true;
            jumpCost.setSprinting(false);
            jumpCost.jump();
            checkExhaustion("jump-decay-2x non-sprint", jumpCost.getFoodStats(), 0.1F);

            FakePlayer sprintJumpCost = player(world, "SprintJumpCost");
            sprintJumpCost.onGround = true;
            sprintJumpCost.setSprinting(true);
            sprintJumpCost.jump();
            checkExhaustion("jump-decay-2x sprint", sprintJumpCost.getFoodStats(), 0.4F);

            SimulatedExertionConfig.setDecayMultiplier(2.0D);
            SimulatedExertionConfig.setJumpDecayMultiplier(2.0D);
            FakePlayer combinedJumpCost = player(world, "CombinedJumpCost");
            combinedJumpCost.onGround = true;
            combinedJumpCost.setSprinting(false);
            combinedJumpCost.jump();
            checkExhaustion("jump-decay-combined", combinedJumpCost.getFoodStats(), 0.2F);

            SimulatedExertionConfig.setDecayMultiplier(1.0D);
            SimulatedExertionConfig.setJumpDecayMultiplier(1.0D);
            SimulatedExertionConfig.reset();
            int setRes = server.getCommandManager().executeCommand(server, "simulatedexertion set -1 2.5 0.1");
            log("cmd-set result=" + setRes + " a=" + SimulatedExertionConfig.getA()
                    + " b=" + SimulatedExertionConfig.getB() + " c=" + SimulatedExertionConfig.getC());
            int regenRes = server.getCommandManager().executeCommand(server, "simulatedexertion regen 0.5");
            log("cmd-regen result=" + regenRes + " regen=" + SimulatedExertionConfig.getRegenPerSecond());
            int decayRes = server.getCommandManager().executeCommand(server, "simulatedexertion decay 3.5");
            log("cmd-decay result=" + decayRes + " decay=" + SimulatedExertionConfig.getDecayMultiplier());
            int jumpDecayRes = server.getCommandManager().executeCommand(server, "simulatedexertion jumpdecay 2.5");
            log("cmd-jumpdecay result=" + jumpDecayRes
                    + " jumpdecay=" + SimulatedExertionConfig.getJumpDecayMultiplier());
            int getRes = server.getCommandManager().executeCommand(server, "simulatedexertion get");
            log("cmd-get result=" + getRes);
            int resetRes = server.getCommandManager().executeCommand(server, "simulatedexertion reset");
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
        player.setHealth(health);
        player.getFoodStats().setFoodLevel(food);
    }

    private static void checkExhaustion(String label, FoodStats stats, float expected) {
        NBTTagCompound tag = new NBTTagCompound();
        stats.writeNBT(tag);
        float actual = tag.getFloat("foodExhaustionLevel");
        if (!(Math.abs(actual - expected) < 0.00001F)) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
        log(label + " exhaustion=" + actual);
    }

    private static void tick(FakePlayer player, int times) {
        for (int i = 0; i < times; i++) {
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        }
    }

    private static void check(FakePlayer player, IAttributeInstance attr, float health, int food, String label) {
        setStats(player, health, food);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        AttributeModifier mod = attr.getModifier(SimulatedExertionManager.MODIFIER_ID);
        double expected = SimulatedExertionManager.combinedMultiplier(health, player.getMaxHealth(), food);
        log(label + " health=" + health + " food=" + food + " expectedY=" + expected
                + " attrValue=" + attr.getAttributeValue()
                + " modifier=" + (mod == null ? "none" : mod.getAmount()));
    }

    private static void log(String message) {
        System.out.println("[SETEST] " + message);
    }
}
