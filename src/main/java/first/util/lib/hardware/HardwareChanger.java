package first.util.lib.hardware;

/**
 * Changes a hardware device after it is created: inversion, idle mode,
 * mount tweaks, anything that describes how this robot is wired.
 *
 * <p>Changers are declared where the device is registered (robot code,
 * next to its port) and applied by {@link HardwareMap} the first time the
 * device is looked up with {@code get}, before the instance is cached.
 * Mechanisms therefore receive already-configured devices and never decide
 * wiring configuration themselves.
 *
 * @param <T> the device type this changer applies to
 */
@FunctionalInterface
public interface HardwareChanger<T> {

    /** Applies this change to {@code device}. Called once, at creation. */
    void apply(T device);
}
