package first.robot.mechanism;

import org.wpilib.drive.MecanumDrive;

import first.util.lib.module.Module;

public class Drivetrain implements Module {
    MecanumDrive mecanumDrive;

    public Drivetrain() {
        mecanumDrive = new MecanumDrive(

        );
    }
}
