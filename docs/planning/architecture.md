# Architecture

## The one rule

**If another team, or the same team next season, could copy a folder
unchanged, it belongs in `first.util.lib`. If it mentions this robot, this
game, these ports, or `MainRobot`, it belongs in `first.robot`.**

Every placement question is that rule applied. The dependency direction
follows from it:

```text
first.Main  ──▶  first.robot  ──▶  first.util.lib  ──▶  WPILib / vendordeps
```

`first.robot` may import `first.util.lib`. `first.util.lib` must never
import `first.robot`. There is no third layer: a package such as
`first.util.context` that sits outside `lib` but imports it is a mistake to
fix, not a pattern to copy.

Why this matters for a starter: teams adopt a starter by copying it and
deleting what they do not need. If the library half secretly depends on the
example robot half, deleting the example breaks the library, and the team
either gives up or carries code they do not understand. A clean one-way
dependency is what makes the starter deletable, and deletable is what makes
it adoptable.

## Package map

```text
src/main/java/first/
  Main.java                     entry point only
  robot/                        example robot (rewrite this)
    MainRobot.java              composition root: builds and wires everything
    constants/
      Constants.java            fixed values (ports, geometry, limits)
      RobotHardware.java        this robot's hardware registrations
      Tunables.java             WPILib Tunables/Preferences-backed values
    mechanism/
      Drivetrain.java           the one real mechanism (mecanum)
      Intake.kt                 example only; demonstrates Kotlin interop
    opmode/
      tele/                     teleop opmodes (Java and Kotlin examples)
      auto/                     autonomous opmodes and routines
    controls/                   gamepad bindings, shared by opmodes
    localization/               robot-specific pose estimation wiring
    vision/                     robot-specific camera/tag wiring
  util/lib/                     reusable library (copy unchanged)
    opmode/
      EnhancedOpMode.java       PeriodicOpMode with utilities and hooks
      Context.java              what utilities receive (robot, opmode, match)
      utility/                  Clock, LoopProfiler, Status, OpModeUtility
    robot/
      Robot.java                abstract OpModeRobot: modules, scheduler, log
    module/
      Module.java               Mechanism plus log/stop contract
    hardware/
      HardwareMap.java          typed registry of named devices
      Hardware.java             device factories by type
      PortConvertor.java        port representation conversions
    a301/
      A301Config.java           REV A301 configuration helpers
    command/                    (planned) command helpers beyond WPILib's
    behavior/                   (planned) behavior trees/GOAP/streams → cmd3
    health/                     (planned) preflight checks
    power/                      (planned) power/brownout policy
    math/                       (planned) small math utilities
    sim/                        (planned) simulation helpers
```

Java and Kotlin sources share `src/main/java` (and tests share
`src/test/java`); see the README's Java-and-Kotlin section for the layout
rules and boundary warnings. Language choice does not change layering: a
Kotlin file follows the same lib/robot rule as a Java file.

## What belongs in `first.util.lib`

Only things that are true for every Systemcore FTC robot:

- **OpMode framework.** `EnhancedOpMode` with its lifecycle hooks
  (`init`, `initLoop`, `onStart`, `loop`, `onEnd`, `onClose`), the utility
  system (`OpModeUtility` with priority-ordered pre/post periodic calls,
  per-utility telemetry tables, exception isolation so one bad utility
  cannot spam errors every loop), and the always-registered utilities:
  clock (opmode time and loop dt), loop profiler (per-stage timing marks
  and an end-of-opmode report), and status (match/opmode state logging).
- **Robot base.** The abstract `Robot`: module registry, running the
  Commands v3 scheduler in `robotPeriodic`, module logging with the same
  exception isolation, and `stopAll`. It must not construct or reference
  any concrete robot; `first.Main` constructs `MainRobot`.
- **Module contract.** `Module extends Mechanism` with default `log` and
  `stop`, so every mechanism gets telemetry and a safe-stop hook without
  boilerplate.
- **Hardware registry.** A typed, named registry (`HardwareMap`) so
  mechanisms ask for `"frontLeft"` as an `A301` instead of scattering port
  constants and casts. Required semantics (some not yet implemented):
  - Creating a device happens once per name; repeated `get` calls return
    the same instance. Two objects for one physical motor is a bug.
  - A missing name fails immediately with the name in the error message,
    not as a bare `NullPointerException`.
  - Registering the same name twice is an error, caught at startup.
  - Mechanisms receive the hardware map (or their devices) from
    `MainRobot` rather than pulling a singleton, so tests can substitute
    fakes. The singleton, if kept, lives in robot code as a convenience,
    not as the mechanism's dependency.
- **A301 helpers.** Configuration application and, once proven on hardware,
  velocity control adapters. REV-specific but robot-independent.
- **Command helpers.** Small building blocks Commands v3 does not ship:
  standard command shapes, trigger/binding helpers, default-command
  patterns. Each helper must earn its place by being used in the example
  robot or tests; no speculative API surface.
- **Behavior architectures** (planned, see `behavior-architectures.md`):
  behavior trees, GOAP, and streams that compile down to Commands v3
  commands, so they compose with the scheduler instead of competing with
  it.
- **Health/preflight and power policy** (planned). WPILib provides power
  *readings* and alerts; it does not provide a preflight checklist
  (hardware present, battery sane, config valid, opmode selected) or a
  brownout policy (what to shed, in what order, at what voltage). Those
  policies are generic and belong in lib; the thresholds a team tunes
  belong in robot constants.
- **Math and sim helpers** (planned) as they prove out in the example
  robot. Simulation helpers include a mecanum physics model (WPILib ships
  no mecanum chassis physics; per-wheel motor simulation is the expected
  approach) so autos can run without hardware.

What does **not** belong in lib, even if it is tempting:

- Port assignments, geometry of a specific robot, gamepad layouts.
- Anything naming a season game element, field position, or scoring rule.
- A variables/config framework of our own. Decision: use WPILib's Tunables
  and Preferences for now (see `decisions.md`). If that proves insufficient,
  revisit with evidence, not preference.
- KSP processors, kapt, or annotation processing beyond WPILib's own
  Epilogue. Nothing in the stack needs them; see the README.

## What belongs in `first.robot`

Everything a team rewrites. In the starter it is a worked example, kept as
small as honesty allows:

- **`MainRobot`, the composition root.** Constructs the hardware map,
  mechanisms, and localizer; registers modules with the `Robot` base;
  nothing else constructs hardware. If a reader wants to know what the
  robot is made of, this one file answers it.
- **`constants`.** Fixed values, this robot's hardware registrations
  (names to ports), and tunables backed by WPILib Tunables/Preferences.
  Constants that describe geometry or limits are documented with units in
  the name or comment; a bare number with no unit is a future bug.
- **`mechanism`.** One class per mechanism. Commands are methods on the
  mechanism returning Commands v3 commands (the RebuiltCmdv3 pattern), so
  autos and bindings compose mechanism behavior without a separate
  commands package duplicating mechanism knowledge. The drivetrain is the
  only real mechanism in the starter; others are labeled examples.
- **`opmode.tele` / `opmode.auto`.** Thin opmodes: construct bindings or
  routines, hand them to the scheduler, get out of the way. Logic that
  needs testing does not live in an opmode; it lives in a mechanism,
  routine, or lib class with a test.
- **`controls`.** Gamepad objects and bindings, shared between teleop and
  test opmodes so the driver layout exists exactly once.
- **`localization` / `vision`.** Wiring of pose estimation and cameras for
  this robot's sensor placement. Interfaces may graduate to lib after they
  survive a season; they start in robot.

## Cross-cutting rules

- **Commands v3 is the only command system.** Behavior architectures
  compile down to it; there is no second scheduler. No
  `kotlinx.coroutines`: Commands v3 coroutines are WPILib's, owned by the
  scheduler, and a second coroutine system means commands that suspend in
  the wrong place and stall the loop.
- **The spine stays Java.** `Main`, `MainRobot`/`Robot`, and
  `EnhancedOpMode` are Java because Epilogue `@Logged` processing and
  WPILib's compile-time checks (including the Commands v3 yield check)
  only see Java sources. Mechanisms, opmodes, constants, and utilities may
  be Kotlin.
- **Logging is structured, not printed.** Modules and utilities log to
  telemetry tables under known roots (`Modules`, `Utilities`). Epilogue
  `@Logged` classes stay in Java.
- **Tests mirror packages.** `src/test/java` mirrors `src/main/java`
  package-for-package, in either language. Lib classes are expected to
  have tests; example robot code is tested where it demonstrates a pattern
  (for example, Java calling Kotlin and Kotlin calling Java).
- **Simulation is a first-class target.** `includeDesktopSupport` stays on,
  `./gradlew run` is the sim entry point, and code that cannot run in sim
  must fail soft there rather than crash the sim for everyone.
- **Version pins move as a set.** WPILib/GradleRIO, Gradle wrapper, Kotlin,
  and vendordeps are a matched matrix (see README). Bump them together,
  against the SystemcoreTesting compatibility matrix, never one at a time
  to "latest".
