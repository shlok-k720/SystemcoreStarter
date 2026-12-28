# SystemcoreStarter

Starter code for a Systemcore ftc bot

## Java and Kotlin together

This project compiles both Java and Kotlin in one Gradle module (joint
compilation): Kotlin classes can call Java classes, Java classes can call
Kotlin classes, and they may reference each other. Both languages produce
ordinary JVM class files in the same jar, so WPILib neither knows nor
cares which language a class was written in.

Layout, like the Biobuzz repo: **one source folder per source set**, with
`.java` and `.kt` files side by side.

```text
src/main/java/first/...    Java and Kotlin robot code
src/test/java/first/...    Java and Kotlin tests
```

There is no `src/main/kotlin` folder, on purpose. The Kotlin plugin
compiles `.kt` files found in `src/main/java` by default, and the
`sourceSets` block in `build.gradle` makes that layout explicit. (The
asymmetry matters: `.java` files placed in a `kotlin` folder would not be
compiled at all.)

Examples of each direction:

- `first.robot.mechanism.Intake` — a Kotlin mechanism next to the Java
  `Drivetrain`. Java uses it as `new Intake(0.8)`, `intake.run()`,
  `intake.getPower()`.
- OpModes are discovered by runtime package scanning, so a Kotlin
  opmode class registers the same way a Java one does, as long as it has
  a public constructor taking the robot. The example teleop is Java
  (`PrototypeTeleop`); add a Kotlin opmode beside it if your team wants
  one, and verify it appears in the Driver Station list in simulation.
- `IntakeTest.java` and `IntakeKotlinTest.kt` — one test in each
  language, in the same test folder.

A Java-only team can delete every `.kt` file and keep working; a
Kotlin-only team can do the reverse for the example files, but keep the
spine (`Main`, `MainRobot`/`Robot`, `EnhancedOpMode`) in Java, for the
reasons below.

### Version pins

- WPILib / GradleRIO `2027.0.0-alpha-8`, which ships Gradle 9.4.1 and
  Java 25.
- Kotlin `2.5.0`. This is a compatibility requirement, not a preference:
  Kotlin 2.3.x is only fully supported up to Gradle 9.3.0, while 2.5.0
  supports Gradle up to 9.8.1 and generates Java 25 bytecode. When
  WPILib moves to a new alpha/beta, re-check the Kotlin/Gradle
  compatibility table before bumping either one.
- Vendordeps are a matched set for alpha-8 (Commands v3, REVLib
  alpha-9). Pin to the SystemcoreTesting compatibility matrix, not to
  "latest".

### Rules at the Java/Kotlin boundary

- Epilogue `@Logged` is a Java annotation processor. It never sees
  Kotlin sources, so `@Logged` on a Kotlin class is silently ignored.
  Keep logged classes in Java. (KSP cannot run it either; KSP only runs
  processors written for KSP, and nothing in this stack ships one.)
- WPILib's compile-time checks, including the Commands v3 "while loop
  without yield" check, also only see Java sources. Kotlin command
  loops get no yield safety net.
- Commands v3 coroutines are WPILib's own (Java continuations owned by
  the scheduler), not `kotlinx.coroutines`. Do not add
  kotlinx-coroutines; one coroutine system per robot.
- Kotlin properties generate Java getters. A Kotlin `val robot` plus an
  explicit `fun getRobot()` is a platform declaration clash — pick one.
- Kotlin classes are `final` by default. Anything meant to be
  subclassed or mocked needs `open`.
- Java sees a Kotlin `object` singleton as `INSTANCE` unless its members
  are marked `@JvmStatic`.

### Verify

```bash
./gradlew compileKotlin compileJava   # both compilers, no target mismatch
./gradlew test                        # Java and Kotlin tests
./gradlew run                         # simulation (2027; not simulateJava)
```

## Library features: behavior, power, preflight

Everything below lives in `first.util.lib`, touches no robot code, and is
independently deletable. Java-first, with a Kotlin DSL beside each piece.

**Behavior trees** (`behavior.tree`) — decide, then act. A tree ticks once
per loop and runs as one Commands v3 command; leaf commands keep their own
mechanism requirements.

```java
Command auto = Behavior.sequence(
        Behavior.condition(intake::hasBall),
        Behavior.command(shooter::spinUp),
        Behavior.command(shooter::feed)).asCommand("Score");
```

Also: `selector`, `parallelAll`, `parallelAny`, `invert`, `retry`,
`waitSeconds`, `action`. Sequence/selector remember progress while a child
is RUNNING; they do not re-check earlier children each loop.

**GOAP** (`behavior.goap`) — describe facts, actions (preconditions,
effects, cost), and a goal; the planner finds the cheapest action sequence
and replans from the live world after each action. Use it when the order of
steps should adapt; use a plain sequence when it should not.

**Streams** (`behavior.stream`) — a tiny pull-based reactive value:
`Stream.source(...)`, `map`, `combine`, listeners on change, and
`trigger(...)` / `waitUntil(...)` to connect a value to Commands v3.

**Power** (`power.Power`) — brownout derating plus a priority current
budget. Call `power.update()` each loop (voltage defaults to
`RobotController.getBatteryVoltage()`), register loads with
`power.load(name, priority, amps)`, and multiply outputs by
`load.factor()` (already includes derating; do not also multiply by
`power.derate()` on the same output). Defaults (11.5 V warn, 10.5 V critical, 60 A) are starting
points to tune, not measurements.

**Preflight** (`health.Preflight`) — named pass/warn/fail checks with one
report: `new Preflight().check("battery", () -> volts > 12, "battery low").run()`.
A throwing check fails with its exception instead of hiding the rest.
