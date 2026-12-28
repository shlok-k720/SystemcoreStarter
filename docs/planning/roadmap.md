# Roadmap

Build order for SystemcoreStarter. Phases are sequential; a phase is done
when its exit criteria are met, not when its code exists. Planning
documents are updated in the same change that implements a phase.

## Phase 0 — Make it real

Fix known layering problems and prove the skeleton:

- Remove `Robot.createCurrent()`'s dependency on `MainRobot`; `first.Main`
  constructs the robot.
- Move `Context` into `first.util.lib.opmode`; delete the `first.util`
  package.
- `HardwareMap`: cache created devices per name, fail fast with the name
  on missing/duplicate registration.
- Mechanisms receive hardware from `MainRobot`, not a singleton pull.
- Drivetrain stub compiles (real constructor arguments or an explicit
  placeholder that builds).
- Exit: `./gradlew test` green, `./gradlew run` sim starts, both Java and
  Kotlin teleops appear in the Driver Station list, README verify steps
  are accurate as written.

## Phase 1 — A driving robot

**Complete (2026-12-27).** Verified the Java teleop in the simulated
Driver Station and gamepad input through to commanded wheel throttles.
(The Kotlin teleop example was removed by the owner; Kotlin remains
supported for mechanisms and other code.) Unit tests
cover wheel order, signs and desaturation without constructing motors.
REVLib does not simulate A301 motion; physics is still Phase 5.

1. `MainRobot` creates `RobotHardware`, `Controls` and `Drivetrain`. In
   `./gradlew run`, assign the driver gamepad to port **1** and enable
   `PrototypeTeleop`. Its `onStart` replaces the idle default with
   `driveWithGamepad` for this opmode only.
2. The left stick drives forward/back and strafes; right stick right turns
   clockwise. `Gamepad` applies the 0.1 deadband once. `gamepadVelocities`
   maps the sticks to robot-relative `vx`, `vy` (m/s) and `omega` (rad/s).
3. `driveRobotRelative` uses `mix` to compute wheel speeds, scale all four
   together to fit the limit, then divide by max wheel speed. `setThrottles`
   sends those requests directly to the A301s (see `decisions.md`).
4. Watch `/Telemetry/Modules/Drivetrain` in NetworkTables. In front-left,
   front-right, back-left, back-right order, full forward gives `+ + + +`,
   strafe right `+ - - +`, and clockwise `+ - + -`. Disable to see zeros.

For field-relative drive, pass `getHeading()` to `driveFieldRelative`.
`resetHeading()` makes the current IMU yaw zero. Neither needs a teleop binding.

## Phase 2 — Pose

- Wheel odometry + heading into mecanum odometry; pose logging; Field2d.
- Pinpoint localizer behind the localization seam; documented drift
  behavior of each source.
- Turn-to-heading and drive-to-pose commands as auto building blocks.
- Exit: pose is believable in sim and on hardware (when available), reset
  behavior documented, auto example drives to a pose and stops.

## Phase 3 — One honest auto

- Evaluate path tools per `paths.md` (Choreo, and Pedro's port if it
  exists by then); record the decision.
- Integrate the chosen tool behind the drivetrain's pose/chassis-speed
  seams; one multi-segment example auto, in sim and documented for
  hardware.
- Exit: a team can copy the example auto, change the path, and have it
  run; path files are version-control friendly and documented.

## Phase 4 — Differentiators

Status: first slice built early (behavior trees, GOAP, streams, power/
brownout budget, preflight checker, all lib-only with tests). Remaining:
worked robot example, running-node telemetry, on-robot threshold tuning.

- Health/preflight utility: checks before enable, reported in telemetry
  and Driver Station, with robot-level thresholds.
- Power/brownout policy: staged load shedding with documented order and
  thresholds, tested by simulation of voltage sag.
- Behavior architectures, first slice: behavior trees compiling down to
  Commands v3, one worked example (assisted teleop or fallback auto),
  running-node telemetry, deletability verified. GOAP and streams follow
  only if the first slice proves the integration rule.
- Exit: each feature is independently deletable, tested, and documented
  with when *not* to use it.

## Phase 5 — Starter polish

- Mecanum physics sim good enough to run autos end-to-end.
- Architecture and getting-started docs written for a team that has never
  seen the repo; every placeholder constant marked and listed.
- GitHub template repository settings; issue templates; version-pin update
  procedure documented against the SystemcoreTesting matrix.
- Exit: a team with no context can clone, set their team number, simulate,
  and deploy, following only the README.

## Make-it-yours checklist (for adopting teams)

Maintained here until it graduates to the README in Phase 5:

1. Set team number in `.wpilib/wpilib_preferences.json`.
2. Rename packages if desired (`first` is a placeholder); update
   `ROBOT_MAIN_CLASS` in `build.gradle` and the `Main` class to match.
   OpMode scanning follows the `Robot` subclass's package, so keep
   opmodes in its package or subpackages.
3. Replace `RobotHardware` registrations with your robot's ports; delete
   the example `Intake` and whichever example opmode language you do not
   use.
4. Measure and replace every placeholder constant (geometry, limits,
   gains); search the tree for `TODO-measure`.
5. Verify motor inversions and heading sign on blocks before driving on
   the floor.
6. Re-check version pins against the SystemcoreTesting compatibility
   matrix for your WPILib version.
