package first.util.lib.behavior.tree

import org.wpilib.command3.Command

/** Kotlin builder for behavior trees: `sequence { +condition { ... }; +command { ... } }`. */
class NodeBuilder {
    internal val nodes = mutableListOf<Node>()

    operator fun Node.unaryPlus() {
        nodes += this
    }

    fun condition(condition: () -> Boolean) {
        nodes += Behavior.condition(condition)
    }

    fun action(action: () -> Unit) {
        nodes += Behavior.action(action)
    }

    fun command(command: () -> Command) {
        nodes += Behavior.command(command)
    }

    fun command(successWhen: () -> Boolean, command: () -> Command) {
        nodes += Behavior.command(command, successWhen)
    }

    // Nested composites add themselves; without these, a nested
    // `selector { ... }` would resolve to the top-level function and
    // its node would be silently discarded.
    fun sequence(init: NodeBuilder.() -> Unit) {
        nodes += Behavior.sequence(*NodeBuilder().apply(init).nodes.toTypedArray())
    }

    fun selector(init: NodeBuilder.() -> Unit) {
        nodes += Behavior.selector(*NodeBuilder().apply(init).nodes.toTypedArray())
    }

    fun parallelAll(init: NodeBuilder.() -> Unit) {
        nodes += Behavior.parallelAll(*NodeBuilder().apply(init).nodes.toTypedArray())
    }

    fun parallelAny(init: NodeBuilder.() -> Unit) {
        nodes += Behavior.parallelAny(*NodeBuilder().apply(init).nodes.toTypedArray())
    }

    fun waitSeconds(seconds: Double) {
        nodes += Behavior.waitSeconds(seconds)
    }
}

fun sequence(init: NodeBuilder.() -> Unit): Node =
    Behavior.sequence(*NodeBuilder().apply(init).nodes.toTypedArray())

fun selector(init: NodeBuilder.() -> Unit): Node =
    Behavior.selector(*NodeBuilder().apply(init).nodes.toTypedArray())

fun parallelAll(init: NodeBuilder.() -> Unit): Node =
    Behavior.parallelAll(*NodeBuilder().apply(init).nodes.toTypedArray())

fun parallelAny(init: NodeBuilder.() -> Unit): Node =
    Behavior.parallelAny(*NodeBuilder().apply(init).nodes.toTypedArray())
