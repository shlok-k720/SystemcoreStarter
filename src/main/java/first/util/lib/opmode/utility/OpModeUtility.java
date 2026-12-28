package first.util.lib.opmode.utility;

import org.wpilib.telemetry.TelemetryTable;

import first.util.lib.opmode.Context;

public interface OpModeUtility {
    /** Priority for utilities that everything else depends on, such as {@link ClockUtility}. */
    int PRIORITY_FIRST = Integer.MIN_VALUE;
    int PRIORITY_DEFAULT = 0;
    int PRIORITY_LAST = Integer.MAX_VALUE;

    /** Called once when the utility is registered on an opmode. */
    default void onRegister(Context context) {}

    /** Called periodically while the opmode is selected and the robot is disabled. */
    default void disabledPeriodic() {}

    /** Called once when the opmode becomes enabled. */
    default void start() {}

    /** Called every enabled loop, before the opmode's periodic code. */
    default void prePeriodic() {}

    /** Called every enabled loop, after the opmode's periodic code. */
    default void postPeriodic() {}

    /** Called once when a started opmode stops running. */
    default void end() {}

    /** Called once when the opmode is discarded. Release resources here. */
    default void close() {}

    /**
     * Publishes this utility's telemetry. Called at the end of every loop with the table
     * {@code Utilities/<name()>}. Keep this cheap; it runs every loop.
     */
    default void log(TelemetryTable table) {}

    /** Name of this utility, used for its telemetry table. Defaults to the class name. */
    default String name() {
        String simple = getClass().getSimpleName();
        return simple.isEmpty() ? getClass().getName() : simple;
    }

    /** Ordering of this utility relative to others; lower runs first. */
    default int priority() {
        return PRIORITY_DEFAULT;
    }
}
