package cn.foliagepeer.simulatedexertion;

import cn.foliagepeer.simulatedexertion.client.ClientJumpFactor;
import cn.foliagepeer.simulatedexertion.network.JumpFactorPayload;
import io.netty.buffer.Unpooled;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulatedExertionTest {
    private static final double EPSILON = 1.0E-6D;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        SimulatedExertionConfig.init(tempDir);
        SimulatedExertionConfig.reset();
        ClientJumpFactor.reset();
    }

    @Test
    void testDefaultAndCustomCurves() {
        assertEquals(1.0D, SimulatedExertionManager.combinedMultiplier(20.0F, 20.0F, 20), EPSILON);
        assertEquals(0.75D, SimulatedExertionManager.combinedMultiplier(10.0F, 20.0F, 20), EPSILON);
        assertEquals(0.75D, SimulatedExertionManager.combinedMultiplier(20.0F, 20.0F, 10), EPSILON);
        assertEquals(0.5625D, SimulatedExertionManager.combinedMultiplier(10.0F, 20.0F, 10), EPSILON);
        assertEquals(0.00950625D, SimulatedExertionManager.combinedMultiplier(1.0F, 20.0F, 1), EPSILON);
        assertEquals(0.0D, SimulatedExertionManager.combinedMultiplier(0.0F, 20.0F, 0), EPSILON);

        assertTrue(SimulatedExertionConfig.set(-0.5D, 1.5D, 0.0D));
        assertEquals("y = -0.5000*x^2 + 1.5000*x + 0.0000", SimulatedExertionConfig.formula());
        assertEquals(0.390625D, SimulatedExertionManager.combinedMultiplier(10.0F, 20.0F, 10), EPSILON);

        assertTrue(SimulatedExertionConfig.set(1.0D, -2.0D, 0.0D));
        assertEquals(0.0D, SimulatedExertionManager.combinedMultiplier(10.0F, 20.0F, 10), EPSILON);

        assertTrue(SimulatedExertionConfig.set(-1.0D, 2.0D, 1.0D));
        assertEquals(1.0D, SimulatedExertionManager.combinedMultiplier(20.0F, 20.0F, 20), EPSILON);
    }

    @Test
    void testConfigValidationAndPersistence() {
        assertFalse(SimulatedExertionConfig.set(Double.NaN, 1.0D, 0.0D));
        assertFalse(SimulatedExertionConfig.setRegenPerSecond(-0.1D));
        assertFalse(SimulatedExertionConfig.setRegenPerSecond(20.1D));
        assertFalse(SimulatedExertionConfig.setDecayMultiplier(0.05D));
        assertFalse(SimulatedExertionConfig.setDecayMultiplier(20.1D));
        assertFalse(SimulatedExertionConfig.setJumpDecayMultiplier(0.9D));
        assertFalse(SimulatedExertionConfig.setJumpDecayMultiplier(20.1D));

        assertTrue(SimulatedExertionConfig.set(-1.0D, 2.5D, 0.1D));
        assertTrue(SimulatedExertionConfig.setRegenPerSecond(0.5D));
        assertTrue(SimulatedExertionConfig.setDecayMultiplier(3.5D));
        assertTrue(SimulatedExertionConfig.setJumpDecayMultiplier(2.5D));

        Path cfg = tempDir.resolve("SimulatedExertion/settings.cfg");
        assertTrue(Files.isRegularFile(cfg));

        SimulatedExertionConfig.init(tempDir);
        assertEquals(-1.0D, SimulatedExertionConfig.getA(), EPSILON);
        assertEquals(2.5D, SimulatedExertionConfig.getB(), EPSILON);
        assertEquals(0.1D, SimulatedExertionConfig.getC(), EPSILON);
        assertEquals(0.5D, SimulatedExertionConfig.getRegenPerSecond(), EPSILON);
        assertEquals(3.5F, SimulatedExertionConfig.getDecayMultiplier(), 1.0E-5F);
        assertEquals(2.5F, SimulatedExertionConfig.getJumpDecayMultiplier(), 1.0E-5F);
    }

    @Test
    void testLegacyConfigMigration(@TempDir Path legacyRoot) throws Exception {
        File vitalDir = legacyRoot.resolve("VitalSpeed").toFile();
        assertTrue(vitalDir.mkdirs());
        Files.writeString(
                vitalDir.toPath().resolve("settings.cfg"),
                "a=-0.8\nb=1.8\nc=0.05\nregen=0.5\ndecay=4.0\njumpdecay=1.5\n",
                StandardCharsets.UTF_8
        );

        SimulatedExertionConfig.init(legacyRoot);
        assertEquals(-0.8D, SimulatedExertionConfig.getA(), EPSILON);
        assertEquals(1.8D, SimulatedExertionConfig.getB(), EPSILON);
        assertEquals(0.05D, SimulatedExertionConfig.getC(), EPSILON);
        assertEquals(0.5D, SimulatedExertionConfig.getRegenPerSecond(), EPSILON);
        assertEquals(4.0F, SimulatedExertionConfig.getDecayMultiplier(), 1.0E-5F);
        assertEquals(1.5F, SimulatedExertionConfig.getJumpDecayMultiplier(), 1.0E-5F);
        assertTrue(Files.isRegularFile(legacyRoot.resolve("SimulatedExertion/settings.cfg")));
    }

    @Test
    void testClientJumpFactorAndPayloadCodec() {
        assertEquals(1.0F, ClientJumpFactor.get(), 1.0E-5F);
        ClientJumpFactor.set(0.5625F);
        assertEquals(0.5625F, ClientJumpFactor.get(), 1.0E-5F);
        ClientJumpFactor.set(-1.0F);
        assertEquals(1.0F, ClientJumpFactor.get(), 1.0E-5F);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            JumpFactorPayload original = new JumpFactorPayload(0.75F);
            JumpFactorPayload.STREAM_CODEC.encode(buf, original);
            JumpFactorPayload decoded = JumpFactorPayload.STREAM_CODEC.decode(buf);
            assertEquals(0.75F, decoded.factor(), 1.0E-5F);
            assertEquals(JumpFactorPayload.TYPE, decoded.type());
        } finally {
            buf.release();
        }
    }
}
