package first.util.lib.health

/** Kotlin builder: `val report = preflight { check("battery", "battery low") { volts > 12 } }.run()`. */
fun preflight(init: Preflight.() -> Unit): Preflight = Preflight().apply(init)

fun Preflight.check(name: String, message: String, passes: () -> Boolean): Preflight =
    check(name, passes, message)

fun Preflight.warn(name: String, message: String, passes: () -> Boolean): Preflight =
    warn(name, passes, message)
