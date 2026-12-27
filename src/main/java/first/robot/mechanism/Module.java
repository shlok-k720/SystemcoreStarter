package first.robot.mechanism;

import org.wpilib.command3.Mechanism;
import org.wpilib.telemetry.TelemetryTable;

public interface Module extends Mechanism {
    default void log(TelemetryTable telemetryTable) {}
    void stop();
    
}
