package first.robot.mechanism;

import static first.robot.constants.Constants.MAX_WHEEL_SPEED_MPS;
import static first.robot.constants.Constants.TRACK_WIDTH_METERS;
import static first.robot.constants.Constants.WHEELBASE_METERS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.wpilib.math.kinematics.ChassisVelocities;

class DrivetrainTest {

    @Test
    void pushingForwardAtHalfStickKeepsAllFourWheelsAtHalfThrottle() {
        var forward = Drivetrain.gamepadVelocities(0, -0.5, 0);
        assertThrottles(forward, 0.5, 0.5, 0.5, 0.5);
    }

    @Test
    void leftStickRightStrafesRight() {
        var right = Drivetrain.gamepadVelocities(1, 0, 0);
        assertTrue(right.vy < 0);
        assertThrottles(right, 1, -1, -1, 1);
    }

    @Test
    void rightStickRightTurnsClockwise() {
        var clockwise = Drivetrain.gamepadVelocities(0, 0, 0.5);
        assertTrue(clockwise.omega < 0);
        assertThrottles(clockwise, 0.5, -0.5, 0.5, -0.5);
    }

    @Test
    void combinedMotionScalesEveryWheelByTheLargestMagnitude() {
        double speed = MAX_WHEEL_SPEED_MPS;
        double omega = speed / (2 * (WHEELBASE_METERS + TRACK_WIDTH_METERS));
        // Before desaturation: -1.75, -0.25, -0.75, -1.25 times max wheel speed.
        assertThrottles(new ChassisVelocities(-speed, speed / 2, omega),
                -1, -1.0 / 7, -3.0 / 7, -5.0 / 7);
    }

    private static void assertThrottles(ChassisVelocities velocities,
            double frontLeft, double frontRight, double backLeft, double backRight) {
        var output = Drivetrain.mix(velocities);
        assertEquals(frontLeft, output.frontLeft(), 1e-9);
        assertEquals(frontRight, output.frontRight(), 1e-9);
        assertEquals(backLeft, output.backLeft(), 1e-9);
        assertEquals(backRight, output.backRight(), 1e-9);
    }
}
