package first.robot;

import first.robot.constants.RobotHardware;
import first.robot.controls.Controls;
import first.robot.mechanism.Drivetrain;
import first.util.lib.robot.Robot;

/**
 * The composition root: constructs the hardware map and mechanisms, and
 * registers modules. Nothing else in robot code constructs hardware. If
 * you want to know what this robot is made of, this file answers it.
 *
 * <p>OpMode classes in this package or its sub-packages are automatically
 * registered to display in the Driver Station.
 */
public class MainRobot extends Robot {

    public final RobotHardware hardware;
    public final Controls controls;
    public final Drivetrain drivetrain;

    public MainRobot() {
        super();
        hardware = new RobotHardware();
        controls = new Controls();
        drivetrain = register(new Drivetrain(hardware, getPeriod()));
    }
}
