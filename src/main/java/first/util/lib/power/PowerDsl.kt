package first.util.lib.power

/** Kotlin builder for [Power.Config]; unset fields keep the defaults. */
class PowerConfigBuilder {
    var warnVolts: Double = 11.5
    var criticalVolts: Double = 10.5
    var hysteresisVolts: Double = 0.2
    var warnDerate: Double = 0.75
    var criticalDerate: Double = 0.5
    var budgetAmps: Double = 60.0

    internal fun build(): Power.Config = Power.Config(
        warnVolts, criticalVolts, hysteresisVolts, warnDerate, criticalDerate, budgetAmps,
    )
}

/** `val power = power { budgetAmps = 50.0 }` — voltage still from RobotController. */
fun power(init: PowerConfigBuilder.() -> Unit): Power =
    Power(PowerConfigBuilder().apply(init).build()) {
        org.wpilib.system.RobotController.getBatteryVoltage()
    }
