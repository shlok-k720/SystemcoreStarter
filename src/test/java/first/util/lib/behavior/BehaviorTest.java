package first.util.lib.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import first.util.lib.behavior.goap.Goap;
import first.util.lib.behavior.stream.Stream;
import first.util.lib.behavior.tree.Behavior;
import first.util.lib.behavior.tree.Node;
import first.util.lib.behavior.tree.Status;

class BehaviorTest {

    // Non-command nodes never touch the coroutine, so tests tick with null.
    private static Status tick(Node node) {
        return node.tick(null);
    }

    @Test
    void sequenceStopsAtFirstFailure() {
        AtomicBoolean reached = new AtomicBoolean();
        Node tree = Behavior.sequence(
                Behavior.condition(() -> true),
                Behavior.condition(() -> false),
                Behavior.action(() -> reached.set(true)));
        assertEquals(Status.FAILURE, tick(tree));
        assertFalse(reached.get());
    }

    @Test
    void selectorFallsThroughToSuccess() {
        Node tree = Behavior.selector(
                Behavior.condition(() -> false),
                Behavior.action(() -> {}));
        assertEquals(Status.SUCCESS, tick(tree));
    }

    @Test
    void sequenceRemembersProgressWhileRunning() {
        AtomicInteger ticks = new AtomicInteger();
        Node slow = coroutine -> ticks.incrementAndGet() >= 3 ? Status.SUCCESS : Status.RUNNING;
        Node tree = Behavior.sequence(Behavior.condition(() -> true), slow);
        assertEquals(Status.RUNNING, tick(tree));
        assertEquals(Status.RUNNING, tick(tree));
        assertEquals(Status.SUCCESS, tick(tree));
    }

    @Test
    void parallelAnySucceedsOnFirstSuccess() {
        Node tree = Behavior.parallelAny(
                coroutine -> Status.RUNNING,
                Behavior.condition(() -> true));
        assertEquals(Status.SUCCESS, tick(tree));
    }

    @Test
    void parallelAllFailsFast() {
        Node tree = Behavior.parallelAll(
                coroutine -> Status.RUNNING,
                Behavior.condition(() -> false));
        assertEquals(Status.FAILURE, tick(tree));
    }

    @Test
    void retryGivesUpAfterMaxAttempts() {
        AtomicInteger attempts = new AtomicInteger();
        Node flaky = coroutine -> {
            attempts.incrementAndGet();
            return Status.FAILURE;
        };
        Node tree = Behavior.retry(flaky, 3);
        assertEquals(Status.RUNNING, tick(tree));
        assertEquals(Status.RUNNING, tick(tree));
        assertEquals(Status.FAILURE, tick(tree));
        assertEquals(3, attempts.get());
    }

    @Test
    void goapFindsCheapestPlan() {
        var hasBall = Goap.Fact.<Boolean>of("hasBall");
        var scored = Goap.Fact.<Boolean>of("scored");
        var world = new Goap.World().set(hasBall, false).set(scored, false);
        var intake = Goap.action("intake").sets(hasBall, true);
        var shoot = Goap.action("shoot").requires(hasBall, true).sets(scored, true);
        var magic = Goap.action("magic").sets(scored, true).cost(10);
        List<Goap.Action> plan = Goap.plan(
                world, List.of(Goap.condition(scored, true)), List.of(intake, shoot, magic));
        assertEquals(List.of("intake", "shoot"), plan.stream().map(Goap.Action::name).toList());
    }

    @Test
    void goapNoPlanIsEmpty() {
        var scored = Goap.Fact.<Boolean>of("scored");
        var world = new Goap.World().set(scored, false);
        assertTrue(Goap.plan(world, List.of(Goap.condition(scored, true)), List.of()).isEmpty());
    }

    @Test
    void streamSourceNotifiesOnChangeOnly() {
        var source = Stream.source(1);
        AtomicInteger seen = new AtomicInteger();
        Runnable unsubscribe = source.listen(seen::set);
        source.set(1);
        assertEquals(0, seen.get());
        source.set(2);
        assertEquals(2, seen.get());
        unsubscribe.run();
        source.set(3);
        assertEquals(2, seen.get());
        assertEquals(Integer.valueOf(6), source.map(value -> value * 2).get());
    }

    @Test
    void streamReentrantUpdateSurvivesThrowingListener() {
        var source = Stream.source(0);
        java.util.List<Integer> seen = new java.util.ArrayList<>();
        source.listen(value -> {
            if (value == 1) {
                source.set(2);
                throw new IllegalStateException("boom");
            }
        });
        source.listen(seen::add);
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class, () -> source.set(1));
        assertEquals(java.util.List.of(1, 2), seen);
        assertEquals(Integer.valueOf(2), source.get());
    }

    @Test
    void goapWorldRejectsNullFactValues() {
        var fact = Goap.Fact.<Boolean>of("fact");
        org.junit.jupiter.api.Assertions.assertThrows(
                NullPointerException.class, () -> new Goap.World().set(fact, null));
    }
}
