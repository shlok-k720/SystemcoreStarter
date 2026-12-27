package first.robot.constants;

import org.wpilib.hardware.bus.CANPort;

import first.util.lib.hardware.HardwareMap;

public class RobotHardware extends HardwareMap {
    private static RobotHardware instance;
    public static RobotHardware getInstance() {
        if (instance==null) instance = new RobotHardware();
        return instance;
    }

    public RobotHardware() {
        registerA301("frontLeft", CANPort.CAN_D0);
        //TODO and so on
    }
}
