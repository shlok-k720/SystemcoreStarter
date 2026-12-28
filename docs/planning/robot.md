# The reference robot

The starter needs *some* robot to demonstrate structure against, but it must
not pretend to be a season robot. This document describes the reference
robot: the smallest honest mecanum robot that exercises the architecture.
Teams replace it piece by piece; nothing here is a recommendation for how
to build a competitive robot for an unreleased game.

## Hardware model

Systemcore (Raspberry Pi CM5 based controller) with MotionCore, and REV
A301 smart motors as the actuators on the new system. The starter targets
the full-new stack; the hybrid Systemcore + REV Expansion Hub configuration
is legal but is not what the example code demonstrates. If hybrid support
is ever added, it is added as documented alternatives in `lib.hardware`,
not by complicating the example robot.

Assumed devices, and only these:

| Device | Count | Role in the starter |
| --- | --- | --- |
| REV A301 | 4 | Mecanum drive motors: frontLeft, frontRight, backLeft, backRight |
| Systemcore onboard IMU | 1 | Heading; match the `FLAT` example in `RobotHardware` to the actual mount |
| Gamepad | 1 (driver) | Teleop drive input; a second operator gamepad is a controls-package addition, not assumed |
| Pinpoint odometry computer | 0 or 1 | Optional pose source for the localization example; code must run without it in sim |
| Camera (AprilTag / Limelight) | 0 | Not assumed. Vision wiring is planned structure, not example code, until there is a season reason to include it |

No intake, shooter, lift, or game-element mechanism is part of the
reference robot. The Kotlin `Intake` in the tree is a language-interop
example with a power value and no hardware; it is labeled as such and is
expected to be deleted.

## Drivetrain

Mecanum only. Every public Systemcore/WPILib reference codebase is
swerve-first; FTC is mecanum-first, and that gap is the starter's reason to
exist. Tank and swerve examples are out of scope unless a future decision
reopens it (see `decisions.md`).

Planned drivetrain responsibilities, in dependency order:

1. **Construction from the hardware map.** Four named A301s, configuration
   applied from `A301Config`, inversions declared in one place with a
   comment stating the convention (for example, positive power drives that
   corner forward). Sign conventions are verified on hardware and in sim,
   never assumed from another codebase.
2. **Kinematics.** `MecanumDriveKinematics` with wheel positions from
   robot constants (track width and wheelbase), desaturation so
   combined translation-plus-rotation commands scale instead of clipping
   one wheel.
3. **Drive methods.** Robot-relative drive (forward/strafe/rotation) and
   field-relative drive (using current heading), exposed as plain methods
   for teleop and as Commands v3 commands (default command for teleop,
   timed/pose-target commands for auto examples).
4. **Odometry and pose.** Wheel encoders plus gyro heading into
   `MecanumDriveOdometry` first; `MecanumDrivePoseEstimator` with vision
   measurements only when a vision source exists. Mecanum odometry drifts
   under strafing and wheel slip; the docs must say so plainly and treat
   Pinpoint (dead-wheel) odometry as the accurate option, not an upgrade
   nobody needs.
5. **Logging.** Phase 1 logs commanded chassis velocities and four wheel
   throttles through the module telemetry table. Wheel speed feedback,
   pose and heading logging are later work.
6. **Simulation.** Per-wheel motor simulation feeding the same kinematics
   and odometry, so teleop and auto examples move in sim. WPILib has no
   mecanum chassis physics model; the sim model is an approximation and is
   documented as one (it proves code paths and scheduler behavior, not
   driving performance).

Geometry constants in the example are placeholders with units, clearly
marked TODO-measure. A starter that ships plausible-looking wrong numbers
without marking them teaches teams to trust numbers nobody measured.

## Sensors and localization

Pose is the starter's second teaching topic after driving, because every
auto depends on it:

- Heading source is explicit in code (gyro/IMU or Pinpoint), with the
  zeroing/reset behavior documented where a driver or auto can trigger it.
- The localizer is an interface-shaped seam in robot code
  (`localization` package) so wheel odometry, Pinpoint, and later
  vision-fused estimation are interchangeable without touching autos.
- Vision is planned, not present: AprilTag pose measurements into the pose
  estimator, with measurement rejection (distance/ambiguity) treated as
  required, not optional polish. No vision code ships until it can be
  tested against a real camera or a recorded stream.

## Electrical and safety assumptions

- One battery, Systemcore power distribution; brownout behavior is a
  lib-level policy (planned) with robot-level thresholds.
- `stopAll` on the robot base and `stop` on every module are the safe-stop
  path; disabling the robot must not depend on opmode code remembering to
  zero outputs.
- `A301Config` sets inversion and idle mode (coast). The right side is
  inverted by default; verify each corner on blocks. The A301 API does
  not expose a smart current limit.

## What the reference robot deliberately is not

- Not a season robot: no game mechanisms, no autos beyond a drive example,
  no field coordinates.
- Not a wiring guide: port choices in `RobotHardware` are examples to
  change, documented as such.
- Not tuned: every gain, limit, and geometry value is a marked placeholder
  until measured on hardware. The starter teaches where numbers live and
  how to measure them; it cannot supply the numbers.
