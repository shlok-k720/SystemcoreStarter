package first.util.lib.behavior.goap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.function.Supplier;

import org.wpilib.command3.Command;

/**
 * Tiny goal-oriented action planning. You describe facts about the world,
 * actions with preconditions and effects, and a goal; the planner finds the
 * cheapest action sequence, and {@link #command} executes it one action at a
 * time, replanning from the live world after each action. Actions run as
 * ordinary Commands v3 commands, so requirements still apply.
 *
 * <pre>{@code
 * Fact<Boolean> HAS_BALL = Fact.of("hasBall");
 * Fact<Boolean> SCORED = Fact.of("scored");
 * Command auto = Goap.command("Score", () -> world, Goap.condition(SCORED, true),
 *         Goap.action("intake").sets(HAS_BALL, true).run(intake::runUntilLoaded),
 *         Goap.action("shoot").requires(HAS_BALL, true).sets(SCORED, true)
 *                 .run(shooter::shoot));
 * }</pre>
 */
public final class Goap {

    private Goap() {}

    /** A typed world fact. Identity matters: reuse the same Fact object everywhere. */
    public static final class Fact<T> {
        private final String name;

        private Fact(String name) {
            this.name = name;
        }

        public static <T> Fact<T> of(String name) {
            return new Fact<>(Objects.requireNonNull(name, "name"));
        }

        public String name() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /** One required fact value, used for preconditions, effects, and goals. */
    public record Condition<T>(Fact<T> fact, T value) {
        public Condition {
            Objects.requireNonNull(fact, "fact");
            Objects.requireNonNull(value, "value (a null value would match a missing fact)");
        }
    }

    public static <T> Condition<T> condition(Fact<T> fact, T value) {
        return new Condition<>(fact, value);
    }

    /** A snapshot of fact values. Missing facts simply do not match. */
    public static final class World {
        private final Map<Fact<?>, Object> values = new HashMap<>();

        public <T> World set(Fact<T> fact, T value) {
            // Null is indistinguishable from an unset fact; reject it.
            values.put(
                    Objects.requireNonNull(fact, "fact"),
                    Objects.requireNonNull(value, "value"));
            return this;
        }

        @SuppressWarnings("unchecked")
        public <T> T get(Fact<T> fact) {
            return (T) values.get(fact);
        }

        public boolean satisfies(Condition<?> condition) {
            return Objects.equals(values.get(condition.fact()), condition.value());
        }

        public boolean satisfiesAll(List<Condition<?>> conditions) {
            return conditions.stream().allMatch(this::satisfies);
        }

        World copy() {
            World copy = new World();
            copy.values.putAll(values);
            return copy;
        }

        void apply(Action action) {
            action.effects.forEach(effect -> values.put(effect.fact(), effect.value()));
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof World world && values.equals(world.values);
        }

        @Override
        public int hashCode() {
            return values.hashCode();
        }
    }

    /** One plannable action: preconditions, effects, cost, and its command. */
    public static final class Action {
        private final String name;
        private final List<Condition<?>> preconditions = new ArrayList<>();
        private final List<Condition<?>> effects = new ArrayList<>();
        private double cost = 1;
        private Supplier<Command> command = () -> Command.noRequirements(coroutine -> {})
                .named("goap noop");

        private Action(String name) {
            this.name = Objects.requireNonNull(name, "name");
        }

        public <T> Action requires(Fact<T> fact, T value) {
            preconditions.add(condition(fact, value));
            return this;
        }

        public <T> Action sets(Fact<T> fact, T value) {
            effects.add(condition(fact, value));
            return this;
        }

        /** Relative cost; cheaper plans win. Must be positive. Default 1. */
        public Action cost(double cost) {
            if (!Double.isFinite(cost) || cost <= 0) {
                throw new IllegalArgumentException("cost must be positive");
            }
            this.cost = cost;
            return this;
        }

        /** The command that performs this action on the real robot. */
        public Action run(Supplier<Command> command) {
            this.command = Objects.requireNonNull(command, "command");
            return this;
        }

        public String name() {
            return name;
        }

        Action snapshot() {
            Action copy = new Action(name);
            copy.preconditions.addAll(preconditions);
            copy.effects.addAll(effects);
            copy.cost = cost;
            copy.command = command;
            return copy;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static Action action(String name) {
        return new Action(name);
    }

    /**
     * Cheapest action sequence from {@code world} to {@code goal}, or an empty
     * list if the goal already holds or no plan exists. Use
     * {@link World#satisfiesAll} to tell those two apart.
     */
    public static List<Action> plan(World world, List<Condition<?>> goal, List<Action> actions) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(goal, "goal");
        Objects.requireNonNull(actions, "actions");
        if (world.satisfiesAll(goal)) {
            return List.of();
        }
        record SearchNode(World world, List<Action> path, double cost) {}
        var open = new PriorityQueue<>(Comparator.comparingDouble(SearchNode::cost));
        var bestCost = new HashMap<World, Double>();
        open.add(new SearchNode(world.copy(), List.of(), 0));
        bestCost.put(world.copy(), 0.0);
        while (!open.isEmpty()) {
            SearchNode node = open.poll();
            if (node.cost() > bestCost.getOrDefault(node.world(), Double.POSITIVE_INFINITY)) {
                continue;
            }
            // Goal check on pop, not on generation: the first goal node
            // popped is the cheapest, a generated one may not be.
            if (!node.path().isEmpty() && node.world().satisfiesAll(goal)) {
                return List.copyOf(node.path());
            }
            for (Action action : actions) {
                if (!node.world().satisfiesAll(action.preconditions)) {
                    continue;
                }
                World next = node.world().copy();
                next.apply(action);
                if (next.equals(node.world())) {
                    continue;
                }
                double cost = node.cost() + action.cost;
                if (cost >= bestCost.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                    continue;
                }
                List<Action> path = new ArrayList<>(node.path());
                path.add(action);
                bestCost.put(next, cost);
                open.add(new SearchNode(next, path, cost));
            }
        }
        return List.of();
    }

    /** How a GOAP command ended. */
    public enum Outcome {
        GOAL_REACHED,
        NO_PLAN,
        /** An action ran but the world did not change: its command could not
         * start, or it finished without producing its modeled effect. */
        NO_PROGRESS,
        MAX_ACTIONS
    }

    /**
     * Execute toward {@code goal}: plan from the live world, run the first
     * action's command, then replan. Actions are snapshotted at construction,
     * so later builder calls on them do not change this command.
     */
    public static Command command(
            String name,
            Supplier<World> world,
            List<Condition<?>> goal,
            int maxActions,
            java.util.function.Consumer<Outcome> onOutcome,
            Action... actions) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(goal, "goal");
        Objects.requireNonNull(onOutcome, "onOutcome");
        if (maxActions < 1) {
            throw new IllegalArgumentException("maxActions must be at least 1");
        }
        List<Action> actionList = List.of(actions).stream().map(Action::snapshot).toList();
        List<Condition<?>> goalCopy = List.copyOf(goal);
        return Command.noRequirements(coroutine -> {
            coroutine.setCancelOnForkFailure(false);
            for (int step = 0; step < maxActions; step++) {
                World current = Objects.requireNonNull(world.get(), "world supplier returned null");
                if (current.satisfiesAll(goalCopy)) {
                    onOutcome.accept(Outcome.GOAL_REACHED);
                    return;
                }
                List<Action> plan = plan(current, goalCopy, actionList);
                if (plan.isEmpty()) {
                    onOutcome.accept(Outcome.NO_PLAN);
                    return;
                }
                World before = current.copy();
                coroutine.await(plan.get(0).command.get());
                World after = Objects.requireNonNull(world.get(), "world supplier returned null");
                if (after.equals(before) && !after.satisfiesAll(goalCopy)) {
                    onOutcome.accept(Outcome.NO_PROGRESS);
                    return;
                }
            }
            // The final allowed action may have reached the goal.
            World current = Objects.requireNonNull(world.get(), "world supplier returned null");
            onOutcome.accept(current.satisfiesAll(goalCopy)
                    ? Outcome.GOAL_REACHED
                    : Outcome.MAX_ACTIONS);
        }).named(name);
    }

    /** {@link #command(String, Supplier, List, int, java.util.function.Consumer, Action...)}
     * ignoring the outcome. Prefer the outcome version while tuning. */
    public static Command command(
            String name,
            Supplier<World> world,
            List<Condition<?>> goal,
            int maxActions,
            Action... actions) {
        return command(name, world, goal, maxActions, outcome -> {}, actions);
    }

    /** {@link #command(String, Supplier, List, int, Action...)} with a 20-action safety stop. */
    public static Command command(
            String name, Supplier<World> world, Condition<?> goal, Action... actions) {
        return command(name, world, List.of(goal), 20, actions);
    }
}
