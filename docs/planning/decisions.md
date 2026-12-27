# Decisions

Decisions are recorded here when they are made, with the reason, so a future
reader does not have to guess whether something was deliberate. Open
decisions list the criteria for closing them; "to decide later" without
criteria is how starters accumulate accidental architecture.

## Made

### Audience: any FTC team

The starter is generic. It is not tied to a specific team or season, and
the example robot is a reference mecanum robot, not a competition robot.
Reason: the season is unreleased, and a starter's value is the structure
teams copy, which must survive contact with a game nobody has seen yet.

### Drivetrain: mecanum only

No tank or swerve examples. Reason: FTC is mecanum-first, every existing
WPILib reference is swerve-first, and doing one drivetrain well (kinematics,
odometry, sim, autos) teaches more than three drivetrains done thinly.

### Languages: Java and Kotlin, one folder

Both languages compile in one module, sources side by side in
`src/main/java`. Kotlin 2.5.0 pinned for Gradle 9.4.1 compatibility. The
spine stays Java for Epilogue and WPILib compile-time checks. Details and
boundary rules are in the README.

### Config: WPILib Tunables and Preferences, for now

No custom variables framework in lib. Reason: WPILib already ships
tunables/preferences; a custom system is a differentiator only if the
built-in one proves insufficient in real use. Revisit trigger: a concrete
need WPILib's system cannot meet (for example, match-locked values or
provenance tracking) encountered while building the example robot, recorded
here with the example that forced it.

### Behavior architectures live in lib and compile down to Commands v3

Behavior trees, GOAP, and streams are planned as `first.util.lib.behavior`,
producing ordinary Commands v3 commands. There is no second scheduler and
no competing command system. Design sketch in `behavior-architectures.md`.
Status: planned, not built; building it is a later phase (see
`roadmap.md`).

### No season or robot-specific features

Except the drivetrain, the starter implements no robot-specific features
until a season exists to design against. Example mechanisms demonstrate
structure only and are labeled for deletion.

## Open

### Hardware pattern: direct hardware vs IO interfaces

**Question.** Do mechanisms talk to hardware directly (current style:
`Drivetrain` holds A301s), or through AdvantageKit-style IO interfaces
(`DrivetrainIO` with Real/Sim/Replay implementations, inputs logged as a
struct)?

**Why it matters.** IO interfaces make simulation and unit testing much
stronger (sim physics and fakes plug into the same seam, replay becomes
possible) at the cost of more files and indirection for every mechanism,
which is real friction for a new team reading the starter. Direct hardware
is simpler to read and matches how most FTC code is written today, but sim
support then grows as special cases inside mechanisms.

**Decide when:** the drivetrain sim work starts, because that is the first
place the cost/benefit becomes concrete instead of theoretical.

**Criteria:** Can a new programmer trace "gamepad stick to wheel voltage"
in under five minutes? Can an auto run end-to-end in sim without hardware
objects? How many files does adding one motor to a mechanism touch? The
pattern that wins on the drivetrain becomes the starter's pattern
everywhere; mixing patterns per mechanism is not allowed.

### Path following: Choreo vs Pedro Pathing's Systemcore port

**Question.** Which path tool do auto examples use: Choreo, or Pedro
Pathing's planned Systemcore port (not built yet)? PathPlanner is not
currently a candidate; its Commands v3 support upstream is unverified.

**Why it matters.** The path tool decides the auto example's shape, the
drivetrain API surface it needs (chassis-speed following, pose supplier),
and what teams must install. Pedro is the FTC-native tool teams already
know; Choreo is the WPILib-ecosystem tool with trajectory optimization.
Details and evaluation criteria in `paths.md`.

**Decide when:** Pedro's port exists in a form that can be evaluated, or
when the auto phase of the roadmap starts, whichever comes first. Until
then, the drivetrain API is designed to be path-tool-agnostic: pose
supplier plus chassis-speed consumer, nothing Pedro- or Choreo-shaped in
lib.

### Hybrid hardware support

**Question.** Does lib support the hybrid Systemcore + REV Expansion Hub
configuration, or only the full-new stack?

**Decide when:** a real team need appears. Default until then: full-new
only, documented as such, because supporting two hardware stacks doubles
the hardware layer's testing burden.

### When lib interfaces graduate

**Question.** Localization and vision start in robot code. What evidence
moves an interface into lib?

**Criteria:** the interface survived a full season (or two independent
robot implementations) without changing shape. Graduating earlier freezes
a guess into an API other teams depend on.
