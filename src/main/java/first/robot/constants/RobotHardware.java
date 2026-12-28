package first.robot.constants;

import org.wpilib.hardware.bus.CANPort;
import org.wpilib.hardware.imu.OnboardIMU;

import first.util.lib.hardware.HardwareMap;

/**
 * This robot's hardware registrations: names to ports.
 *
 * <p>Constructed once by {@code MainRobot} (the composition root) and
 * passed to mechanisms. There is deliberately no singleton: mechanisms
 * receive the hardware map as a constructor argument so tests can pass a
 * fake map instead.
 *
 * <p>Port assignments below are examples. Change them to match your
 * robot's wiring, and verify motor directions on blocks before driving.
 */
public class RobotHardware extends HardwareMap {

    public static final String FRONT_LEFT = "frontLeft";
    public static final String FRONT_RIGHT = "frontRight";
    public static final String BACK_LEFT = "backLeft";
    public static final String BACK_RIGHT = "backRight";
    public static final String IMU = "imu";

    public RobotHardware() {
        // TODO-measure: example ports only; match these to your wiring.
        registerA301(FRONT_LEFT, CANPort.CAN_D0);
        registerA301(FRONT_RIGHT, CANPort.CAN_D1);
        registerA301(BACK_LEFT, CANPort.CAN_D2);
        registerA301(BACK_RIGHT, CANPort.CAN_D3);

        // Match this to how the Systemcore is mounted.
        registerOnboardIMU(IMU, OnboardIMU.MountOrientation.FLAT);
    }
}
