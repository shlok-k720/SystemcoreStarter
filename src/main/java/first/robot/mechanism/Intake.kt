package first.robot.mechanism

import first.util.lib.module.Module
import org.wpilib.telemetry.TelemetryTable

/**
 * Example Kotlin mechanism, living next to the Java [Drivetrain] in
 * `src/main/java`. Kotlin and Java sources share this one folder (see the
 * `sourceSets` block in build.gradle); the folder a file is in decides
 * which compiler picks it up, not what it can access. Java code uses this
 * class like any other: `new Intake(0.8)`, `intake.run()`,
 * `intake.getPower()` — the Kotlin property [power] appears to Java as a
 * generated getter.
 *
 * Replace this with a real mechanism, or delete it if your team is
 * Java-only. Deleting every `.kt` file is safe: the Kotlin plugin then
 * simply has nothing to compile.
 */
class Intake(private val maxPower: Double = 1.0) : Module {

    /** Current commanded power. Only this class may change it. */
    var power: Double = 0.0
        private set

    override fun getName(): String = "Intake"

    fun run() {
        power = maxPower
    }

    override fun stop() {
        power = 0.0
    }

    override fun log(telemetryTable: TelemetryTable) {
        telemetryTable.log("power", power)
    }
}
