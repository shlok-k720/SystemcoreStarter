package first.robot.mechanism;

import java.util.Objects;

import first.util.lib.hardware.HardwareMap;
import first.util.lib.module.Module;

/**
 * Mecanum drivetrain.
 *
 * <p>Phase 0 state: construction and wiring only. The hardware map is
 * received from {@code MainRobot} rather than pulled from a singleton, so
 * tests can substitute a fake. Driving (kinematics, drive methods,
 * commands, logging) is Phase 1 work; see {@code docs/planning/robot.md}
 * for the planned responsibilities and {@code docs/planning/roadmap.md}
 * for the phase exit criteria.
 */
public class Drivetrain implements Module {

    private final HardwareMap hardwareMap;

    public Drivetrain(HardwareMap hardwareMap) {
        this.hardwareMap = Objects.requireNonNull(hardwareMap, "hardwareMap");
    }

    @Override
    public String getName() {
        return "Drivetrain";
    }

    @Override
    public void stop() {
        // Phase 1: zero all four drive motors.
    }

    /** The hardware map this drivetrain was constructed with. */
    public HardwareMap hardwareMap() {
        return hardwareMap;
    }
}
