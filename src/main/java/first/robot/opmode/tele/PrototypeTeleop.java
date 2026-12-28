package first.robot.opmode.tele;

import org.wpilib.opmode.Teleop;

import first.robot.MainRobot;
import first.util.lib.opmode.EnhancedOpMode;

@Teleop
public class PrototypeTeleop extends EnhancedOpMode {

    private final MainRobot robot;

    public PrototypeTeleop(MainRobot robot) {
        super(robot);
        this.robot = robot;
    }

    @Override
    protected void init() {}

    @Override
    protected void onStart() {
        robot.drivetrain.setDefaultCommand(robot.drivetrain.driveWithGamepad(robot.controls.driver));
    }
}