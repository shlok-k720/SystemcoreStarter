package first.robot.mechanism;

import com.revrobotics.spark.A301;

import org.wpilib.drive.MecanumDrive;

import first.robot.constants.RobotHardware;
import first.util.lib.module.Module;

public class Drivetrain implements Module {
    MecanumDrive mecanumDrive;

    public Drivetrain() {
        mecanumDrive = new MecanumDrive(
                RobotHardware.getInstance().get(A301.class, "frontLeft"),
                RobotHardware.getInstance().get(A301.class, "frontRight"),
                RobotHardware.getInstance().get(A301.class, "backLeft"),
                RobotHardware.getInstance().get(A301.class, "backRight")
        );
    }
}
