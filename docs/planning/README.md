# Planning

These documents plan the architecture of SystemcoreStarter before more of it
is built. They are planning documents, not documentation of finished code:
where a document describes something that does not exist yet, it says so.

## What this repository is

SystemcoreStarter is a starter repository for **any FTC team** programming a
Systemcore robot in Java and/or Kotlin with WPILib 2027 and Commands v3. It
is not one team's season robot code. The 2027-28 FTC season has not been
released, so the starter must not implement season-specific or
robot-specific features. The single exception is the drivetrain: a mecanum
drivetrain is common enough, and needed early enough, that a working example
belongs in the starter.

Consequences of being generic:

- No game-specific mechanisms, autos, field coordinates, or scoring logic.
  Example mechanisms (such as the Kotlin `Intake`) exist only to demonstrate
  structure and language interop, and are labeled as examples to delete.
- No team number, team name, or season assumptions baked into library code.
  Anything a team must change to make the starter theirs is listed in one
  checklist (see `roadmap.md`).
- The library half (`first.util.lib`) is written so another team can copy it
  unchanged. The robot half (`first.robot`) is a worked example they are
  expected to rewrite.

## Documents

- `architecture.md` — the layering rule, package map, dependency direction,
  and where every kind of code belongs.
- `robot.md` — the reference robot the starter assumes: hardware, wiring
  model, drivetrain geometry, sensors, and what is deliberately absent.
- `decisions.md` — decisions already made, decisions still open, and the
  criteria for closing each open one.
- `behavior-architectures.md` — how behavior trees / GOAP / streams fit in
  `lib` by compiling down to Commands v3 (planned, not built).
- `paths.md` — Choreo versus Pedro Pathing's future Systemcore port
  (planned, not built).
- `roadmap.md` — build order, phases, and the make-it-yours checklist.

## Ground rules while planning

1. Plan in these files first; build only when a plan section is approved.
2. When a decision is made, record it in `decisions.md` with the reason, in
   the same change that implements it.
3. A plan that contradicts the code is a bug in one of them. Fix whichever is
   wrong; do not let them drift.
