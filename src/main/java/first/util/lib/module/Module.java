package first.util.lib.module;

import com.revrobotics.spark.A301;

import org.wpilib.command3.Mechanism;
import org.wpilib.telemetry.TelemetryTable;

import first.util.lib.a301.A301Config;
import first.util.lib.hardware.HardwareMap;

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


    default A301 a301(String name, HardwareMap hardwareMap) {
        return hardwareMap.get(A301.class, name);
    }


    default A301 a301(String name, HardwareMap hardwareMap, A301Config a301Config) {
        return a301Config.apply(a301(name, hardwareMap));
    }


    
}
