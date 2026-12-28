package first.util.lib.behavior.goap

import org.wpilib.command3.Command

/** Kotlin builder for one GOAP action. */
class GoapActionBuilder internal constructor(private val action: Goap.Action) {
    fun cost(value: Double) {
        action.cost(value)
    }

    fun <T> requires(fact: Goap.Fact<T>, value: T) {
        action.requires(fact, value)
    }

    fun <T> sets(fact: Goap.Fact<T>, value: T) {
        action.sets(fact, value)
    }

    fun run(command: () -> Command) {
        action.run(command)
    }
}

/** Kotlin builder collecting GOAP actions. */
class GoapBuilder {
    internal val actions = mutableListOf<Goap.Action>()

    fun action(name: String, init: GoapActionBuilder.() -> Unit) {
        actions += Goap.action(name).also { GoapActionBuilder(it).init() }
    }
}

/** Build a GOAP command: `goap("Score", { world }, Goap.condition(SCORED, true)) { action("shoot") { ... } }`. */
fun goap(
    name: String,
    world: () -> Goap.World,
    goal: Goap.Condition<*>,
    init: GoapBuilder.() -> Unit,
): Command = Goap.command(name, world, goal, *GoapBuilder().apply(init).actions.toTypedArray())
