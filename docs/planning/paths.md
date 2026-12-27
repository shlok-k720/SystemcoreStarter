# Path following (planned)

Status: planned, not built. No path tool is integrated yet, and the
drivetrain API is deliberately path-tool-agnostic until the decision in
`decisions.md` is made.

## Candidates

### Choreo

The WPILib-ecosystem trajectory tool: paths are designed in a GUI,
trajectories are time-optimized against drivetrain constraints, and the
robot follows them with a holonomic controller consuming pose and
producing chassis speeds. Strengths: mature, maintained, designed for
exactly the WPILib stack the starter uses, good simulation story.
Weaknesses for FTC: built around FRC field/robot assumptions, mecanum
support and FTC-sized fields need verification against the actual tool,
and FTC teams have no existing familiarity with it.

### Pedro Pathing's Systemcore port

Pedro Pathing is the FTC-native pathing library (GVF-based follower,
mecanum-first, built for FTC fields and FTC autos), and a Systemcore port
is planned by its developers but not built yet. Strengths: FTC teams
already know it, its follower is designed for mecanum FTC robots, and its
auto idioms match how FTC autos are actually written. Weaknesses: it does
not exist yet, so its API, WPILib integration, Commands v3 support, and
release timing are all unknown. The starter cannot depend on an unbuilt
library, and must not guess its API.

### Not currently a candidate: PathPlanner

PathPlannerLib supports mecanum holonomic following, but its Commands v3
support upstream is unverified, and adding a third candidate dilutes the
evaluation. Revisit only if both candidates fail their criteria.

## What the starter does until the decision

- The drivetrain exposes the two seams every path tool needs and nothing
  tool-specific: a **pose supplier** (current estimated pose) and a
  **chassis-speed consumer** (drive at these robot-relative speeds), plus
  heading. Any follower — Choreo, Pedro, or a hand-written one — plugs
  into those seams.
- Auto examples before the decision are simple mechanism-command sequences
  (drive timed/pose-target commands, turn-to-heading), labeled as
  placeholders for path following, so the auto structure is taught without
  pretending a path tool was chosen.
- No path-tool vendordep, GUI project files, or deploy-directory path
  files ship until the decision is made. A starter carrying two half-
  integrated path tools teaches neither.

## Evaluation criteria, when Pedro's port can be evaluated

Score both candidates on the same mecanum auto (a multi-segment path with
a heading change, run in sim and, when possible, on hardware):

1. **Mecanum correctness.** Following quality under strafing, saturation
   behavior, and whether constraints model mecanum limits honestly.
2. **Commands v3 integration.** Native cmd3 commands or a thin adapter we
   must maintain; interruption and requirement behavior.
3. **Pose integration.** Consumes our pose estimator (including vision
   corrections) rather than demanding its own odometry.
4. **Tooling.** Path editing experience for students, field setup for FTC
   dimensions, version control friendliness of path files.
5. **Maintenance risk.** Release cadence, WPILib alpha/beta tracking, and
   what happens to the starter when WPILib moves and the tool lags.
6. **Teaching cost.** How much a new programmer must learn before their
   first working auto, measured by actually walking one through it.

The decision, the scores, and the losing candidate's strengths are recorded
in `decisions.md` when made. If Pedro's port has not materialized by the
time the roadmap's auto phase starts, Choreo is evaluated alone against
the same criteria and adopted or rejected on its own merits, with Pedro
re-evaluated if/when it ships.
