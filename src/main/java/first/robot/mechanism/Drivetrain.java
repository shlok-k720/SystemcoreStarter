package first.robot.mechanism;

import com.revrobotics.spark.A301;

import org.wpilib.drive.MecanumDrive;

import first.robot.constants.RobotHardware;
import first.util.lib.hardware.HardwareMap;
import first.util.lib.module.Module;

public class Drivetrain implements Module {
    MecanumDrive mecanumDrive;

    public Drivetrain() {
        HardwareMap hardwareMap = RobotHardware.getInstance();

        mecanumDrive = new MecanumDrive(
            
        );
    }
}
