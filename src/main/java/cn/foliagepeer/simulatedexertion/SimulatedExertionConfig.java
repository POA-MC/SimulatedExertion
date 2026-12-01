package cn.foliagepeer.simulatedexertion;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Properties;

public final class SimulatedExertionConfig {
    public static final double DEFAULT_A = -1.0D;
    public static final double DEFAULT_B = 2.0D;
    public static final double DEFAULT_C = 0.0D;
    public static final double DEFAULT_REGEN_PER_SECOND = 0.1D;
    public static final double MAX_REGEN_PER_SECOND = 20.0D;
    public static final double DEFAULT_DECAY_MULTIPLIER = 1.0D;
    public static final double MIN_DECAY_MULTIPLIER = 0.1D;
    public static final double MAX_DECAY_MULTIPLIER = 20.0D;
    public static final double DEFAULT_JUMP_DECAY_MULTIPLIER = 1.0D;
    public static final double MIN_JUMP_DECAY_MULTIPLIER = 1.0D;
    public static final double MAX_JUMP_DECAY_MULTIPLIER = 20.0D;

    private static double a = DEFAULT_A;
    private static double b = DEFAULT_B;
    private static double c = DEFAULT_C;
    private static double regenPerSecond = DEFAULT_REGEN_PER_SECOND;
    private static volatile float decayMultiplier = (float) DEFAULT_DECAY_MULTIPLIER;
    private static volatile float jumpDecayMultiplier = (float) DEFAULT_JUMP_DECAY_MULTIPLIER;
    private static File file;

    private SimulatedExertionConfig() {
    }

    public static synchronized void init(File configDir) {
        File dir = new File(configDir, "SimulatedExertion");
        if (!dir.exists() && !dir.mkdirs()) {
            SimulatedExertionShared.LOGGER.warning("Could not create config directory: " + dir.getAbsolutePath());
        }
        file = new File(dir, "settings.cfg");

        a = DEFAULT_A;
        b = DEFAULT_B;
        c = DEFAULT_C;
        regenPerSecond = DEFAULT_REGEN_PER_SECOND;
        decayMultiplier = (float) DEFAULT_DECAY_MULTIPLIER;
        jumpDecayMultiplier = (float) DEFAULT_JUMP_DECAY_MULTIPLIER;

        File source = null;
        if (file.isFile()) {
            source = file;
        } else {
            File legacy = new File(new File(configDir, "VitalSpeed"), "settings.cfg");
            if (!legacy.isFile()) {
                legacy = new File(new File(configDir, "HealthSpeed"), "settings.cfg");
            }
            if (legacy.isFile()) {
                source = legacy;
            }
        }

        if (source != null) {
            Properties props = new Properties();
            try (FileInputStream in = new FileInputStream(source)) {
                props.load(in);
            } catch (IOException | IllegalArgumentException e) {
                SimulatedExertionShared.LOGGER.warning("Failed to read SimulatedExertion config: " + e.getMessage());
            }
            a = parseDouble(props, "a", DEFAULT_A);
            b = parseDouble(props, "b", DEFAULT_B);
            c = parseDouble(props, "c", DEFAULT_C);
            double regen = parseDouble(props, "regen", DEFAULT_REGEN_PER_SECOND);
            regenPerSecond = Double.isFinite(regen) && regen >= 0.0D
                    ? Math.min(regen, MAX_REGEN_PER_SECOND) : DEFAULT_REGEN_PER_SECOND;
            decayMultiplier = (float) clampDecay(parseDouble(props, "decay", DEFAULT_DECAY_MULTIPLIER));
            jumpDecayMultiplier = (float) clampJumpDecay(parseDouble(props, "jumpdecay", DEFAULT_JUMP_DECAY_MULTIPLIER));
            if (source != file) {
                SimulatedExertionShared.LOGGER.info("Migrated coefficients from " + source.getAbsolutePath());
            }
        }

        save();
        SimulatedExertionShared.LOGGER.info("SimulatedExertion formula: " + formula()
                + "; hunger regen: " + regenPerSecond + " point(s)/second"
                + "; hunger decay multiplier: " + decayMultiplier + "x"
                + "; jump decay multiplier: " + jumpDecayMultiplier + "x");
    }

    private static double clampJumpDecay(double value) {
        if (!Double.isFinite(value)) {
            return DEFAULT_JUMP_DECAY_MULTIPLIER;
        }
        return Math.max(MIN_JUMP_DECAY_MULTIPLIER, Math.min(MAX_JUMP_DECAY_MULTIPLIER, value));
    }

    private static double clampDecay(double value) {
        if (!Double.isFinite(value)) {
            return DEFAULT_DECAY_MULTIPLIER;
        }
        return Math.max(MIN_DECAY_MULTIPLIER, Math.min(MAX_DECAY_MULTIPLIER, value));
    }

    private static double parseDouble(Properties props, String key, double fallback) {
        String value = props.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            double parsed = Double.parseDouble(value.trim());
            return Double.isFinite(parsed) ? parsed : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static synchronized boolean set(double a, double b, double c) {
        if (!Double.isFinite(a) || !Double.isFinite(b) || !Double.isFinite(c)) {
            return false;
        }
        SimulatedExertionConfig.a = a;
        SimulatedExertionConfig.b = b;
        SimulatedExertionConfig.c = c;
        save();
        SimulatedExertionShared.LOGGER.info("SimulatedExertion formula updated: " + formula());
        return true;
    }

    public static synchronized boolean setRegenPerSecond(double value) {
        if (!Double.isFinite(value) || value < 0.0D || value > MAX_REGEN_PER_SECOND) {
            return false;
        }
        regenPerSecond = value;
        save();
        SimulatedExertionShared.LOGGER.info("SimulatedExertion hunger regen updated: " + value + " point(s)/second");
        return true;
    }

    public static synchronized boolean setDecayMultiplier(double value) {
        if (!Double.isFinite(value) || value < MIN_DECAY_MULTIPLIER || value > MAX_DECAY_MULTIPLIER) {
            return false;
        }
        decayMultiplier = (float) value;
        save();
        SimulatedExertionShared.LOGGER.info("SimulatedExertion hunger decay multiplier updated: " + value + "x");
        return true;
    }

    public static synchronized boolean setJumpDecayMultiplier(double value) {
        if (!Double.isFinite(value) || value < MIN_JUMP_DECAY_MULTIPLIER || value > MAX_JUMP_DECAY_MULTIPLIER) {
            return false;
        }
        jumpDecayMultiplier = (float) value;
        save();
        SimulatedExertionShared.LOGGER.info("SimulatedExertion jump decay multiplier updated: " + value + "x");
        return true;
    }

    public static synchronized void reset() {
        a = DEFAULT_A;
        b = DEFAULT_B;
        c = DEFAULT_C;
        regenPerSecond = DEFAULT_REGEN_PER_SECOND;
        decayMultiplier = (float) DEFAULT_DECAY_MULTIPLIER;
        jumpDecayMultiplier = (float) DEFAULT_JUMP_DECAY_MULTIPLIER;
        save();
        SimulatedExertionShared.LOGGER.info("SimulatedExertion reset: " + formula()
                + "; hunger regen: " + regenPerSecond + " point(s)/second"
                + "; hunger decay multiplier: " + decayMultiplier + "x"
                + "; jump decay multiplier: " + jumpDecayMultiplier + "x");
    }

    private static void save() {
        if (file == null) {
            return;
        }
        Properties props = new Properties();
        props.setProperty("a", Double.toString(a));
        props.setProperty("b", Double.toString(b));
        props.setProperty("c", Double.toString(c));
        props.setProperty("regen", Double.toString(regenPerSecond));
        props.setProperty("decay", Float.toString(decayMultiplier));
        props.setProperty("jumpdecay", Float.toString(jumpDecayMultiplier));
        try (FileOutputStream out = new FileOutputStream(file)) {
            props.store(out, "SimulatedExertion: y = a*x^2 + b*x + c; x = current/max (health or food/20); y clamped to [0,1]; regen = hunger points per second while standing/walking (not sprinting, not jumping); decay = exhaustion multiplier (1 = vanilla, >1 = faster hunger loss); jumpdecay = extra multiplier for jump exhaustion on top of decay");
        } catch (IOException e) {
            SimulatedExertionShared.LOGGER.warning("Failed to save SimulatedExertion config: " + e.getMessage());
        }
    }

    public static synchronized double getA() {
        return a;
    }

    public static synchronized double getB() {
        return b;
    }

    public static synchronized double getC() {
        return c;
    }

    public static synchronized double getRegenPerSecond() {
        return regenPerSecond;
    }

    public static float getDecayMultiplier() {
        return decayMultiplier;
    }

    public static float getJumpDecayMultiplier() {
        return jumpDecayMultiplier;
    }

    public static synchronized String formula() {
        return String.format(Locale.ROOT, "y = %.4f*x^2 + %.4f*x + %.4f", a, b, c);
    }
}
