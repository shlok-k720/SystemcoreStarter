package first.util.lib.health;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.wpilib.command3.Command;

/**
 * A small preflight health checker. Register named checks, run them before a
 * match (or in init), and read one report instead of hunting through logs.
 * A check that throws counts as a failure with the exception as its message,
 * so one broken check cannot hide the rest.
 *
 * <pre>{@code
 * Preflight.Report report = new Preflight()
 *         .check("battery", () -> power.volts() > 12, "battery low")
 *         .warn("camera", camera::isConnected, "no camera")
 *         .run();
 * if (!report.ok()) {
 *     System.out.println(report.summary());
 * }
 * }</pre>
 */
public final class Preflight {

    public enum Level {
        PASS,
        WARN,
        FAIL
    }

    public record Result(String name, Level level, String message) {
        public Result {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(level, "level");
            Objects.requireNonNull(message, "message");
        }
    }

    public record Report(List<Result> results) {
        public Report {
            results = List.copyOf(results);
        }

        /** True when at least one check ran and nothing failed.
         * Warnings do not block; zero checks is not a pass. */
        public boolean ok() {
            return !results.isEmpty()
                    && results.stream().noneMatch(result -> result.level() == Level.FAIL);
        }

        public List<Result> failures() {
            return results.stream().filter(result -> result.level() == Level.FAIL).toList();
        }

        public List<Result> warnings() {
            return results.stream().filter(result -> result.level() == Level.WARN).toList();
        }

        /** One line per non-pass, or a single all-clear line. */
        public String summary() {
            List<String> lines = new ArrayList<>();
            for (Result result : results) {
                if (result.level() != Level.PASS) {
                    lines.add(result.level() + " " + result.name() + ": " + result.message());
                }
            }
            if (results.isEmpty()) {
                return "Preflight: no checks registered";
            }
            return lines.isEmpty()
                    ? "Preflight OK (" + results.size() + " checks)"
                    : String.join("\n", lines);
        }
    }

    private record Check(String name, Level failLevel, Supplier<Result> run) {}

    private final List<Check> checks = new ArrayList<>();

    /** A check that must pass; {@code message} explains the failure. */
    public Preflight check(String name, BooleanSupplier passes, String message) {
        return add(name, Level.FAIL, passes, message);
    }

    /** A check that should pass; failure is a warning, not a blocker. */
    public Preflight warn(String name, BooleanSupplier passes, String message) {
        return add(name, Level.WARN, passes, message);
    }

    /** A check with full control over its result. */
    public Preflight add(String name, Supplier<Result> check) {
        requireUnique(name);
        checks.add(new Check(
                Objects.requireNonNull(name, "name"),
                Level.FAIL,
                Objects.requireNonNull(check, "check")));
        return this;
    }

    private Preflight add(String name, Level failLevel, BooleanSupplier passes, String message) {
        Objects.requireNonNull(name, "name");
        requireUnique(name);
        Objects.requireNonNull(passes, "passes");
        checks.add(new Check(name, failLevel, () -> passes.getAsBoolean()
                ? new Result(name, Level.PASS, "")
                : new Result(name, failLevel, message)));
        return this;
    }

    private void requireUnique(String name) {
        if (checks.stream().anyMatch(check -> check.name().equals(name))) {
            throw new IllegalArgumentException("duplicate preflight check name: " + name);
        }
    }

    /** Run every check once, in registration order. */
    public Report run() {
        List<Result> results = new ArrayList<>();
        for (Check check : checks) {
            try {
                Result result = Objects.requireNonNull(check.run().get(), "check returned null");
                // The registered name wins, so reports stay searchable.
                results.add(new Result(check.name(), result.level(), result.message()));
            } catch (RuntimeException e) {
                results.add(new Result(
                        check.name(),
                        check.failLevel(),
                        "threw " + e.getClass().getSimpleName() + ": " + e.getMessage()));
            }
        }
        return new Report(results);
    }

    /** Run preflight as a command and hand the report to {@code onReport}. */
    public Command command(String name, Consumer<Report> onReport) {
        Objects.requireNonNull(onReport, "onReport");
        return Command.noRequirements(coroutine -> onReport.accept(run())).named(name);
    }
}
