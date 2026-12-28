package first.util.lib.behavior.tree;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import org.wpilib.command3.Command;
import org.wpilib.command3.Coroutine;

/**
 * Small behavior-tree factories. Every tree compiles down to one ordinary
 * Commands v3 command; leaf commands keep their own mechanism requirements,
 * so the scheduler still prevents hardware conflicts. There is no second
 * scheduler.
 *
 * <pre>{@code
 * Command auto = Behavior.sequence(
 *         Behavior.condition(intake::hasBall),
 *         Behavior.command(shooter::spinUp),
 *         Behavior.command(shooter::feed)).asCommand("Score");
 * }</pre>
 */
public final class Behavior {

    private Behavior() {}

    /** Run this tree as a command. Finishes when the root succeeds or fails. */
    public static Command command(String name, Node root) {
        Objects.requireNonNull(root, "root");
        return Command.noRequirements(coroutine -> {
            // A leaf that cannot start is a tree FAILURE, not a canceled tree.
            coroutine.setCancelOnForkFailure(false);
            root.reset();
            try {
                while (root.tick(coroutine) == Status.RUNNING) {
                    coroutine.yield();
                }
            } finally {
                root.halt(coroutine);
            }
        }).named(name);
    }

    /** Succeed only if every child succeeds, in order. Stops at first failure. */
    public static Node sequence(Node... children) {
        return new Sequence(List.of(children));
    }

    /** Succeed if any child succeeds, in order. Stops at first success. */
    public static Node selector(Node... children) {
        return new Selector(List.of(children));
    }

    /** Tick all children each loop; succeed when all succeed, fail on first failure. */
    public static Node parallelAll(Node... children) {
        return new Parallel(List.of(children), true);
    }

    /** Tick all children each loop; succeed on first success, fail when all fail. */
    public static Node parallelAny(Node... children) {
        return new Parallel(List.of(children), false);
    }

    /** SUCCESS when the condition is true, FAILURE otherwise. Never RUNNING. */
    public static Node condition(BooleanSupplier condition) {
        Objects.requireNonNull(condition, "condition");
        return coroutine -> condition.getAsBoolean() ? Status.SUCCESS : Status.FAILURE;
    }

    /** Run an instant action once, then succeed. */
    public static Node action(Runnable action) {
        Objects.requireNonNull(action, "action");
        return new Node() {
            private boolean done;

            @Override
            public Status tick(Coroutine coroutine) {
                if (!done) {
                    action.run();
                    done = true;
                }
                return Status.SUCCESS;
            }

            @Override
            public void reset() {
                done = false;
            }
        };
    }

    /** Run a child command; RUNNING until it finishes, then SUCCESS. */
    public static Node command(Supplier<Command> command) {
        return command(command, () -> true);
    }

    /**
     * Run a child command; when it finishes, SUCCESS if {@code successWhen}
     * holds, otherwise FAILURE. If the child cannot start (a higher-priority
     * command owns its mechanism), FAILURE immediately.
     *
     * <p>The supplier must return a fresh, unscheduled command each time.
     * Commands v3 does not tell the tree whether a child finished or was
     * canceled, so for a leaf where preemption must not read as success,
     * pass a real {@code successWhen} condition (for example
     * {@code shooter::atSpeed}) instead of relying on the default.
     */
    public static Node command(Supplier<Command> command, BooleanSupplier successWhen) {
        return new CommandNode(command, successWhen);
    }

    /** Swap SUCCESS and FAILURE; RUNNING stays RUNNING. */
    public static Node invert(Node child) {
        Objects.requireNonNull(child, "child");
        return new Node() {
            @Override
            public Status tick(Coroutine coroutine) {
                return switch (child.tick(coroutine)) {
                    case SUCCESS -> Status.FAILURE;
                    case FAILURE -> Status.SUCCESS;
                    case RUNNING -> Status.RUNNING;
                };
            }

            @Override
            public void reset() {
                child.reset();
            }

            @Override
            public void halt(Coroutine coroutine) {
                child.halt(coroutine);
            }
        };
    }

    /** Run the child until it succeeds or {@code maxAttempts} failures; then FAILURE. */
    public static Node retry(Node child, int maxAttempts) {
        Objects.requireNonNull(child, "child");
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
        return new Node() {
            private int attempts;

            @Override
            public Status tick(Coroutine coroutine) {
                Status status = child.tick(coroutine);
                if (status == Status.FAILURE) {
                    attempts++;
                    if (attempts >= maxAttempts) {
                        return Status.FAILURE;
                    }
                    child.reset();
                    return Status.RUNNING;
                }
                return status;
            }

            @Override
            public void reset() {
                attempts = 0;
                child.reset();
            }

            @Override
            public void halt(Coroutine coroutine) {
                child.halt(coroutine);
            }
        };
    }

    /** RUNNING for {@code seconds}, then SUCCESS. Uses the wall clock. */
    public static Node waitSeconds(double seconds) {
        return waitSeconds(seconds, () -> System.nanoTime() / 1e9);
    }

    static Node waitSeconds(double seconds, DoubleSupplier clockSeconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("seconds must not be negative");
        }
        return new Node() {
            private double startedAt = Double.NaN;

            @Override
            public Status tick(Coroutine coroutine) {
                if (Double.isNaN(startedAt)) {
                    startedAt = clockSeconds.getAsDouble();
                }
                return clockSeconds.getAsDouble() - startedAt >= seconds
                        ? Status.SUCCESS
                        : Status.RUNNING;
            }

            @Override
            public void reset() {
                startedAt = Double.NaN;
            }
        };
    }

    private abstract static class Composite implements Node {
        final List<Node> children;

        Composite(List<Node> children) {
            if (children.isEmpty()) {
                throw new IllegalArgumentException("a composite needs at least one child");
            }
            children.forEach(child -> Objects.requireNonNull(child, "child"));
            // The same node instance twice in one composite would share its
            // progress state between both slots.
            if (children.stream().distinct().count() != children.size()) {
                throw new IllegalArgumentException("same node instance used twice in one composite");
            }
            this.children = List.copyOf(children);
        }

        @Override
        public void reset() {
            children.forEach(Node::reset);
        }

        @Override
        public void halt(Coroutine coroutine) {
            children.forEach(child -> child.halt(coroutine));
        }
    }

    private static final class Sequence extends Composite {
        private int index;

        Sequence(List<Node> children) {
            super(children);
        }

        // Bounded loop: it only advances past finished children and returns
        // on RUNNING, so it cannot starve the scheduler. No yield belongs
        // here; ticking is one loop iteration of the tree command, which
        // yields between ticks.
        @Override
        @SuppressWarnings("WPILib.CoroutineYieldInLoop")
        public Status tick(Coroutine coroutine) {
            while (index < children.size()) {
                Status status = children.get(index).tick(coroutine);
                if (status == Status.RUNNING) {
                    return Status.RUNNING;
                }
                if (status == Status.FAILURE) {
                    return Status.FAILURE;
                }
                index++;
            }
            return Status.SUCCESS;
        }

        @Override
        public void reset() {
            index = 0;
            super.reset();
        }
    }

    private static final class Selector extends Composite {
        private int index;

        Selector(List<Node> children) {
            super(children);
        }

        // Bounded loop: it only advances past finished children and returns
        // on RUNNING, so it cannot starve the scheduler. No yield belongs
        // here; ticking is one loop iteration of the tree command, which
        // yields between ticks.
        @Override
        @SuppressWarnings("WPILib.CoroutineYieldInLoop")
        public Status tick(Coroutine coroutine) {
            while (index < children.size()) {
                Status status = children.get(index).tick(coroutine);
                if (status == Status.RUNNING) {
                    return Status.RUNNING;
                }
                if (status == Status.SUCCESS) {
                    return Status.SUCCESS;
                }
                index++;
            }
            return Status.FAILURE;
        }

        @Override
        public void reset() {
            index = 0;
            super.reset();
        }
    }

    private static final class Parallel extends Composite {
        private final boolean allMustSucceed;
        private final List<Status> results = new ArrayList<>();

        Parallel(List<Node> children, boolean allMustSucceed) {
            super(children);
            this.allMustSucceed = allMustSucceed;
            children.forEach(child -> results.add(Status.RUNNING));
        }

        @Override
        public Status tick(Coroutine coroutine) {
            boolean anyRunning = false;
            for (int i = 0; i < children.size(); i++) {
                if (results.get(i) != Status.RUNNING) {
                    continue;
                }
                Status status = children.get(i).tick(coroutine);
                results.set(i, status);
                if (status == Status.RUNNING) {
                    anyRunning = true;
                } else if (allMustSucceed && status == Status.FAILURE) {
                    halt(coroutine);
                    return Status.FAILURE;
                } else if (!allMustSucceed && status == Status.SUCCESS) {
                    halt(coroutine);
                    return Status.SUCCESS;
                }
            }
            if (anyRunning) {
                return Status.RUNNING;
            }
            return allMustSucceed ? Status.SUCCESS : Status.FAILURE;
        }

        @Override
        public void reset() {
            for (int i = 0; i < results.size(); i++) {
                results.set(i, Status.RUNNING);
            }
            super.reset();
        }

        @Override
        public void halt(Coroutine coroutine) {
            super.halt(coroutine);
            for (int i = 0; i < results.size(); i++) {
                results.set(i, Status.RUNNING);
            }
        }
    }

    private static final class CommandNode implements Node {
        private final Supplier<Command> supplier;
        private final BooleanSupplier successWhen;
        private Command running;
        private org.wpilib.command3.Scheduler scheduler;

        CommandNode(Supplier<Command> supplier, BooleanSupplier successWhen) {
            this.supplier = Objects.requireNonNull(supplier, "command");
            this.successWhen = Objects.requireNonNull(successWhen, "successWhen");
        }

        @Override
        public Status tick(Coroutine coroutine) {
            if (running == null) {
                scheduler = coroutine.scheduler();
                running = Objects.requireNonNull(supplier.get(), "command supplier returned null");
                if (scheduler.isScheduledOrRunning(running)) {
                    // Already running elsewhere: do not adopt (or later cancel) it.
                    running = null;
                    return Status.FAILURE;
                }
                coroutine.fork(running);
                if (!coroutine.scheduler().isScheduledOrRunning(running)) {
                    running = null;
                    return Status.FAILURE;
                }
                return Status.RUNNING;
            }
            if (coroutine.scheduler().isScheduledOrRunning(running)) {
                return Status.RUNNING;
            }
            running = null;
            return successWhen.getAsBoolean() ? Status.SUCCESS : Status.FAILURE;
        }

        @Override
        public void reset() {
            if (running != null && scheduler != null) {
                scheduler.cancel(running);
            }
            running = null;
        }

        @Override
        public void halt(Coroutine coroutine) {
            if (running != null && coroutine != null) {
                coroutine.scheduler().cancel(running);
            }
            running = null;
        }
    }
}
