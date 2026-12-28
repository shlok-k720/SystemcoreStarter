package first.util.lib.hardware;

import org.wpilib.hardware.bus.CANPort;
import org.wpilib.hardware.imu.OnboardIMU;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Typed registry of named hardware devices.
 *
 * <p>Robot code registers each device once under a name (for example
 * {@code "frontLeft"}), and mechanisms look devices up by name and type
 * instead of scattering port constants and casts. Registration is lazy:
 * the device object is created on first lookup and then cached, so every
 * lookup of the same name returns the same instance. Two objects for one
 * physical motor is a bug this class exists to prevent.
 *
 * <p>Failures are loud and immediate: registering a name twice, or looking
 * up a name that was never registered, throws with the name in the
 * message. A robot program that starts with the wrong hardware map should
 * say so at startup, not as a NullPointerException mid-match.
 */
public abstract class HardwareMap {

    private static final class Entry<T, S> {
        private final Hardware<T, S> hardware;
        private final S port;
        private T instance;

        Entry(Hardware<T, S> hardware, S port) {
            this.hardware = hardware;
            this.port = port;
        }

        T get() {
            if (instance == null) {
                instance = Objects.requireNonNull(
                        hardware.create(port), "hardware factory returned null");
            }
            return instance;
        }
    }

    private final Map<String, Entry<?, ?>> mappings = new HashMap<>();

    protected <T, S> void register(String name, Hardware<T, S> hardware, S port) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(hardware, "hardware");
        if (mappings.putIfAbsent(name, new Entry<>(hardware, port)) != null) {
            throw new IllegalArgumentException(
                    "Hardware name \"" + name + "\" is already registered");
        }
    }

    /**
     * Returns the device registered under {@code name}, creating it on
     * first lookup and returning the same instance afterwards.
     *
     * @throws IllegalArgumentException if no device is registered under
     *         {@code name}, or it is not of the requested type
     */
    public <T> T get(Class<? extends T> classOrInterface, String name) {
        Entry<?, ?> entry = mappings.get(name);
        if (entry == null) {
            throw new IllegalArgumentException(
                    "No hardware registered as \"" + name + "\"; registered names: "
                            + mappings.keySet());
        }
        Object device = entry.get();
        if (!classOrInterface.isInstance(device)) {
            throw new IllegalArgumentException(
                    "Hardware \"" + name + "\" is a " + device.getClass().getSimpleName()
                            + ", not a " + classOrInterface.getSimpleName());
        }
        return classOrInterface.cast(device);
    }

    /** Like {@link #get}, but returns null when {@code name} is unregistered. */
    public <T> T tryGet(Class<? extends T> classOrInterface, String name) {
        if (!mappings.containsKey(name)) {
            return null;
        }
        return get(classOrInterface, name);
    }

    /** Whether a device is registered under {@code name}. */
    public boolean has(String name) {
        return mappings.containsKey(name);
    }

    protected void registerA301(String name, CANPort port) {
        register(name, Hardware.REV_A301, port);
    }

    protected void registerOnboardIMU(String name, OnboardIMU.MountOrientation orientation) {
        register(name, Hardware.ONBOARD_IMU, orientation);
    }
}
