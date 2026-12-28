package first.robot.mechanism;

import static first.robot.constants.Constants.MAX_WHEEL_SPEED_MPS;
import static first.robot.constants.Constants.TRACK_WIDTH_METERS;
import static first.robot.constants.Constants.WHEELBASE_METERS;

import com.revrobotics.spark.A301;

import org.wpilib.command3.Command;
import org.wpilib.command3.button.CommandGamepad;
import org.wpilib.hardware.imu.OnboardIMU;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.kinematics.ChassisVelocities;
import org.wpilib.math.kinematics.MecanumDriveKinematics;
import org.wpilib.telemetry.TelemetryTable;

import first.robot.constants.RobotHardware;
import first.util.lib.a301.A301Config;
import first.util.lib.hardware.HardwareMap;
import first.util.lib.module.Module;

/** Open-loop mecanum drive. Chassis velocities are requests, not measurements. */
public class Drivetrain implements Module {

    private static final double HALF_BASE = WHEELBASE_METERS / 2;
    private static final double HALF_TRACK = TRACK_WIDTH_METERS / 2;
    private static final MecanumDriveKinematics KINEMATICS = new MecanumDriveKinematics(
            new Translation2d(HALF_BASE, HALF_TRACK),
            new Translation2d(HALF_BASE, -HALF_TRACK),
            new Translation2d(-HALF_BASE, HALF_TRACK),
            new Translation2d(-HALF_BASE, -HALF_TRACK));

    record Throttles(double frontLeft, double frontRight, double backLeft, double backRight) {}

    private static final Throttles STOPPED = new Throttles(0, 0, 0, 0);

    private final A301 frontLeft, frontRight, backLeft, backRight;
    private final OnboardIMU imu;
    private final double periodSeconds;
    private final ChassisVelocities commanded = new ChassisVelocities();
    private Throttles throttles = STOPPED;

    public Drivetrain(HardwareMap hardwareMap, double periodSeconds) {
        this.periodSeconds = periodSeconds;
        // Positive throttle drives each corner forward. Wiring team: adjust inversions, TODO-verify-on-blocks.
        var left = new A301Config(false, A301.IdleMode.kCoast);
        var right = new A301Config(true, A301.IdleMode.kCoast);
        frontLeft = a301(RobotHardware.FRONT_LEFT, hardwareMap, left);
        frontRight = a301(RobotHardware.FRONT_RIGHT, hardwareMap, right);
        backLeft = a301(RobotHardware.BACK_LEFT, hardwareMap, left);
        backRight = a301(RobotHardware.BACK_RIGHT, hardwareMap, right);
        imu = hardwareMap.get(OnboardIMU.class, RobotHardware.IMU);
        setDefaultCommand(runRepeatedly(this::stop).named("Idle drivetrain"));
    }

    public Rotation2d getHeading() {
        return imu.getRotation2d();
    }

    /** Use the current orientation as zero via the IMU's software yaw offset. */
    public void resetHeading() {
        imu.resetYaw();
    }

    public void driveFieldRelative(ChassisVelocities fieldRelative, Rotation2d heading) {
        driveRobotRelative(fieldRelative.discretize(periodSeconds).toRobotRelative(heading));
    }

    public void driveRobotRelative(ChassisVelocities velocities) {
        commanded.vx = velocities.vx;
        commanded.vy = velocities.vy;
        commanded.omega = velocities.omega;
        setThrottles(mix(velocities));
    }

    static Throttles mix(ChassisVelocities velocities) {
        var wheels = KINEMATICS.toWheelVelocities(velocities).desaturate(MAX_WHEEL_SPEED_MPS);
        return new Throttles(
                wheels.frontLeft / MAX_WHEEL_SPEED_MPS, wheels.frontRight / MAX_WHEEL_SPEED_MPS,
                wheels.rearLeft / MAX_WHEEL_SPEED_MPS, wheels.rearRight / MAX_WHEEL_SPEED_MPS);
    }

    private void setThrottles(Throttles output) {
        throttles = output;
        frontLeft.setThrottle(output.frontLeft());
        frontRight.setThrottle(output.frontRight());
        backLeft.setThrottle(output.backLeft());
        backRight.setThrottle(output.backRight());
    }

    @Override
    public void stop() {
        commanded.vx = commanded.vy = commanded.omega = 0;
        setThrottles(STOPPED);
    }

    public Command driveWithGamepad(CommandGamepad driver) {
        // Gamepad already calls MathUtil.applyDeadband with 0.1 on each stick axis.
        return runRepeatedly(() -> driveRobotRelative(
                gamepadVelocities(driver.getLeftX(), driver.getLeftY(), driver.getRightX())))
                .whenExited(this::stop)
                .named("Drive with gamepad");
    }

    static ChassisVelocities gamepadVelocities(double leftX, double leftY, double rightX) {
        // WPILib is forward+, left+, CCW+: right stick right turns clockwise (negative omega).
        double maxOmega = MAX_WHEEL_SPEED_MPS / (HALF_BASE + HALF_TRACK);
        return new ChassisVelocities(
                -leftY * MAX_WHEEL_SPEED_MPS, -leftX * MAX_WHEEL_SPEED_MPS, -rightX * maxOmega);
    }

    @Override
    public void log(TelemetryTable table) {
        table.log("vx", commanded.vx);
        table.log("vy", commanded.vy);
        table.log("omega", commanded.omega);
        table.log("frontLeftThrottle", throttles.frontLeft());
        table.log("frontRightThrottle", throttles.frontRight());
        table.log("backLeftThrottle", throttles.backLeft());
        table.log("backRightThrottle", throttles.backRight());
    }
}
