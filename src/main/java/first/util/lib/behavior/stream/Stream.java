package first.util.lib.behavior.stream;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.wpilib.command3.Command;
import org.wpilib.command3.Trigger;

/**
 * A tiny reactive value. A {@link Source} holds a value you set; derived
 * streams compute from other streams when read. Streams are pull-based: no
 * threads, no scheduler of their own. Read them in commands, turn a boolean
 * stream into a {@link Trigger}, or wait on one inside a command.
 *
 * <pre>{@code
 * var ballLoaded = Stream.source(false);
 * var readyToShoot = ballLoaded.map(loaded -> loaded && shooter.atSpeed());
 * readyToShoot.trigger().onTrue(shooter.shoot());
 * }</pre>
 */
public interface Stream<T> extends Supplier<T> {

    @Override
    T get();

    default <R> Stream<R> map(Function<? super T, ? extends R> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        return () -> mapper.apply(get());
    }

    /** Combine two streams; recomputed whenever read. */
    default <U, R> Stream<R> combine(Stream<U> other, BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        return () -> combiner.apply(get(), other.get());
    }

    /** A trigger that is true while this stream's value is {@code Boolean.TRUE}. */
    default Trigger trigger() {
        return new Trigger(() -> Boolean.TRUE.equals(get()));
    }

    /** A Commands v3 trigger that polls this stream each scheduler loop. */
    default Trigger trigger(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "condition");
        return new Trigger(() -> condition.test(get()));
    }

    /** A command that finishes when this stream satisfies {@code condition}. */
    default Command waitUntil(String name, Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "condition");
        return Command.noRequirements(coroutine -> coroutine.waitUntil(() -> condition.test(get())))
                .named(name);
    }

    static <T> Source<T> source(T initial) {
        return new Source<>(initial);
    }

    static <T> Stream<T> of(Supplier<T> supplier) {
        Objects.requireNonNull(supplier, "supplier");
        return supplier::get;
    }

    static Stream<Boolean> bool(BooleanSupplier supplier) {
        Objects.requireNonNull(supplier, "supplier");
        return supplier::getAsBoolean;
    }

    /** A stream whose value you set. Listeners fire on change, on your thread. */
    final class Source<T> implements Stream<T> {
        private final List<Consumer<? super T>> listeners = new ArrayList<>();
        private T value;

        private Source(T initial) {
            this.value = initial;
        }

        @Override
        public T get() {
            return value;
        }

        private boolean notifying;
        private RuntimeException pendingFailure;
        private final java.util.ArrayDeque<T> pending = new java.util.ArrayDeque<>();

        /**
         * Set a new value; listeners fire only if it actually changed.
         * A throwing listener does not skip the others (the first exception
         * is rethrown after all have run), and a listener that sets a new
         * value is queued so everyone sees values in order.
         */
        public void set(T newValue) {
            if (notifying) {
                pending.add(newValue);
                return;
            }
            notifying = true;
            try {
                T next = newValue;
                while (true) {
                    if (!Objects.equals(value, next)) {
                        value = next;
                        RuntimeException firstFailure = null;
                        for (Consumer<? super T> listener : List.copyOf(listeners)) {
                            try {
                                listener.accept(next);
                            } catch (RuntimeException e) {
                                if (firstFailure == null) {
                                    firstFailure = e;
                                }
                            }
                        }
                        if (firstFailure != null && pending.isEmpty()) {
                            throw firstFailure;
                        }
                        // A queued reentrant update is never dropped, even
                        // when a listener threw; it is delivered next, and
                        // the failure surfaces once the queue is drained.
                        if (firstFailure != null && pendingFailure == null) {
                            pendingFailure = firstFailure;
                        }
                    }
                    if (pending.isEmpty()) {
                        break;
                    }
                    next = pending.poll();
                }
                if (pendingFailure != null) {
                    throw pendingFailure;
                }
            } finally {
                notifying = false;
                pendingFailure = null;
            }
        }

        /** Listen for changes. Returns a runnable that unsubscribes. */
        public Runnable listen(Consumer<? super T> listener) {
            Objects.requireNonNull(listener, "listener");
            listeners.add(listener);
            return () -> listeners.remove(listener);
        }
    }
}
