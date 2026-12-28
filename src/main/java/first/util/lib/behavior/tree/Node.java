package first.util.lib.behavior.tree;

import org.wpilib.command3.Command;
import org.wpilib.command3.Coroutine;

/**
 * One behavior-tree node. {@link #tick(Coroutine)} is called once per robot
 * loop while the tree command runs; it must return quickly and never block.
 * Long work belongs in a child command (see {@code Behavior.command(...)}),
 * which reports {@link Status#RUNNING} until it finishes.
 */
public interface Node {

    Status tick(Coroutine coroutine);

    /** Forget progress so the node can run again from the start. */
    default void reset() {}

    /** Stop any child command this node started. Called when a parent gives up on it. */
    default void halt(Coroutine coroutine) {
        reset();
    }

    /** Run this tree as an ordinary Commands v3 command. */
    default Command asCommand(String name) {
        return Behavior.command(name, this);
    }
}
