package first.robot.opmode.tele

import first.util.lib.opmode.EnhancedOpMode
import first.util.lib.robot.Robot
import org.wpilib.opmode.Teleop

/**
 * Example Kotlin opmode, the counterpart of the Java [PrototypeTeleop].
 *
 * OpModes are discovered by runtime package scanning: `OpModeRobot` scans
 * its package and subpackages at startup for `@Teleop` / `@Autonomous` /
 * `@Utility` classes. The scanner sees compiled `.class` files, not
 * source, so a Kotlin class registers the same way a Java class does, as
 * long as it has a public constructor taking the robot. Verify this one
 * appears in the Driver Station list in simulation (`./gradlew run`)
 * before relying on Kotlin opmodes.
 *
 * Warning: WPILib's compile-time checks (the javac plugin, including the
 * Commands v3 "while loop without yield" check) and Epilogue `@Logged`
 * processing only see Java sources. Kotlin command loops get no yield
 * check, and `@Logged` on a Kotlin class is silently ignored. Keep
 * logged classes in Java.
 */
@Teleop(name = "Kotlin Prototype Teleop")
class KotlinPrototypeTeleop(robot: Robot) : EnhancedOpMode(robot) {

    override fun init() {
    }
}
