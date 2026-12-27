package first.util.lib.module;

import org.wpilib.command3.Mechanism;
import org.wpilib.telemetry.TelemetryTable;

public interface Module extends Mechanism {
    default void log(TelemetryTable telemetryTable) {}
    default void stop() {}

    static Module named(String name) {
        return new Module() {
            @Override
            public String getName() {
                return name;
            }
        };
    }
    
}
