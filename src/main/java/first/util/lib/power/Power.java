package first.util.lib.power;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;

import org.wpilib.system.RobotController;

/**
 * Brownout protection plus a current budget, in one small object.
 *
 * <p>Call {@link #update()} once per robot loop. It reads battery voltage
 * (by default {@code RobotController.getBatteryVoltage()}), decides a derate
 * factor, and shares the current budget between registered loads by priority:
 * higher-priority loads get their requested amps first, lower-priority loads
 * get what is left. Mechanisms multiply their output by their load's
 * {@link Load#factor()} — that factor already includes the derate, because
 * the budget itself shrinks as voltage sags. Use {@link #derate()} only for
 * outputs that are not registered loads, never both on the same output.
 *
 * <pre>{@code
 * Power power = new Power();
 * Power.Load drive = power.load("drive", 10, 40);   // name, priority, amps wanted
 * Power.Load intake = power.load("intake", 1, 15);
 * // each loop: power.update();
 * // drive output *= drive.factor();
 * }</pre>
 *
 * <p>Defaults (warn 11.5 V, critical 10.5 V, 60 A budget) are starting
 * points, not measurements. Tune them on your robot.
 */
public final class Power {

    public enum State {
        OK,
        WARN,
        CRITICAL
    }

    /** Thresholds and derate factors. Hysteresis stops state flapping. */
    public record Config(
            double warnVolts,
            double criticalVolts,
            double hysteresisVolts,
            double warnDerate,
            double criticalDerate,
            double budgetAmps) {

        public Config {
            if (!Double.isFinite(warnVolts) || !Double.isFinite(criticalVolts)
                    || !(criticalVolts > 0) || !(warnVolts > criticalVolts)) {
                throw new IllegalArgumentException("need 0 < criticalVolts < warnVolts");
            }
            if (!Double.isFinite(hysteresisVolts) || hysteresisVolts < 0
                    || !Double.isFinite(warnDerate) || warnDerate < 0 || warnDerate > 1
                    || !Double.isFinite(criticalDerate) || criticalDerate < 0
                    || criticalDerate > warnDerate) {
                throw new IllegalArgumentException("bad hysteresis or derate factors");
            }
            if (!Double.isFinite(budgetAmps) || !(budgetAmps > 0)) {
                throw new IllegalArgumentException("budgetAmps must be positive and finite");
            }
        }

        public static Config defaults() {
            return new Config(11.5, 10.5, 0.2, 0.75, 0.5, 60);
        }
    }

    /** One registered current consumer. */
    public static final class Load {
        private final String name;
        private final int priority;
        private double requestedAmps;
        private double allowedAmps;

        private Load(String name, int priority, double requestedAmps) {
            this.name = name;
            this.priority = priority;
            setRequest(requestedAmps);
            // Nothing is funded until the first update() measures voltage.
            this.allowedAmps = 0;
        }

        public String name() {
            return name;
        }

        /** Amps this load currently wants. Update it as demand changes. */
        public void setRequest(double amps) {
            if (!Double.isFinite(amps) || amps < 0) {
                throw new IllegalArgumentException("requested amps must not be negative");
            }
            requestedAmps = amps;
        }

        public double requestedAmps() {
            return requestedAmps;
        }

        /** Amps the budget granted at the last {@link Power#update()}. */
        public double allowedAmps() {
            return allowedAmps;
        }

        /** Multiply output by this: 1 when fully funded, less when shed. */
        public double factor() {
            return requestedAmps <= 0 ? 1 : Math.min(1, allowedAmps / requestedAmps);
        }
    }

    private final Config config;
    private final DoubleSupplier voltage;
    private final List<Load> loads = new ArrayList<>();
    private State state = State.OK;
    private double lastVolts = Double.NaN;

    /** Default config, voltage from {@code RobotController.getBatteryVoltage()}. */
    public Power() {
        this(Config.defaults(), RobotController::getBatteryVoltage);
    }

    public Power(Config config, DoubleSupplier voltage) {
        this.config = Objects.requireNonNull(config, "config");
        this.voltage = Objects.requireNonNull(voltage, "voltage");
    }

    /** Register a load. Higher priority is funded first; equal priorities
     * are funded in registration order. Call {@link #update()} before
     * trusting {@link Load#factor()}. */
    public Load load(String name, int priority, double requestedAmps) {
        Load load = new Load(Objects.requireNonNull(name, "name"), priority, requestedAmps);
        loads.add(load);
        return load;
    }

    /** Read voltage, update state/derate, and re-share the budget. Call each loop. */
    public void update() {
        lastVolts = voltage.getAsDouble();
        state = nextState(lastVolts);
        // Every load is derated, and the total budget shrinks too, so the
        // biggest load slows down and low-priority loads shed first.
        double remaining = config.budgetAmps() * derate();
        List<Load> byPriority = new ArrayList<>(loads);
        byPriority.sort(Comparator.comparingInt((Load load) -> load.priority).reversed());
        for (Load load : byPriority) {
            load.allowedAmps = Math.min(
                    load.requestedAmps * derate(), Math.max(0, remaining));
            remaining -= load.allowedAmps;
        }
    }

    private State nextState(double volts) {
        if (!Double.isFinite(volts)) {
            // A broken reading must not read as a healthy battery.
            return State.CRITICAL;
        }
        return switch (state) {
            case OK -> volts <= config.criticalVolts() ? State.CRITICAL
                    : volts <= config.warnVolts() ? State.WARN : State.OK;
            case WARN -> volts <= config.criticalVolts() ? State.CRITICAL
                    : volts > config.warnVolts() + config.hysteresisVolts() ? State.OK : State.WARN;
            case CRITICAL -> volts > config.warnVolts() + config.hysteresisVolts() ? State.OK
                    : volts > config.criticalVolts() + config.hysteresisVolts()
                            ? State.WARN : State.CRITICAL;
        };
    }

    public State state() {
        return state;
    }

    /** Voltage at the last {@link #update()}, NaN before the first. */
    public double volts() {
        return lastVolts;
    }

    /** Output scale for the current state: 1, warnDerate, or criticalDerate. */
    public double derate() {
        return switch (state) {
            case OK -> 1;
            case WARN -> config.warnDerate();
            case CRITICAL -> config.criticalDerate();
        };
    }

    /** Scale a throttle/voltage request by the current derate. */
    public double scale(double output) {
        return output * derate();
    }
}
