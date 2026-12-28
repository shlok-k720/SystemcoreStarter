# Behavior architectures

Status: first slice built in `first.util.lib.behavior` (behavior trees,
GOAP, streams), redesigned small for Commands v3 rather than ported from
BehaviorArchitectures. Power/brownout (`first.util.lib.power`) and a small
preflight checker (`first.util.lib.health`) landed with it. The design
intent below still governs; actors, dataflow, and DSL/.auto were
deliberately left out.

## Why this exists

Commands v3 is good at sequencing: do this, then this, in parallel, until a
condition. It is weaker at *deciding*: choosing among behaviors based on
changing world state, recovering when a plan fails, and expressing
priorities ("if we have a game piece, score; else if one is visible, go get
it; else go to the loading zone"). FTC autos and assisted teleop are full
of exactly that shape. Behavior trees, GOAP (goal-oriented action
planning), and reactive streams are three known answers, and they are the
main thing WPILib does not provide — which makes them the starter's
clearest differentiator, provided they integrate instead of competing.

## The integration rule

**Everything compiles down to Commands v3.** A behavior tree node, a GOAP
plan, or a stream pipeline ultimately produces an ordinary Commands v3
`Command` that the scheduler runs, mechanisms require, and opmodes compose
with `sequence`/`parallel`/`race` like any other command. There is no
second scheduler, no separate lifecycle, and no behavior code that bypasses
mechanism requirements. If a design for this package cannot state how it
becomes a `Command`, the design is wrong.

Concretely, that means each architecture provides:

- A builder API for describing behavior (tree nodes, actions/goals, stream
  operators) in plain Java/Kotlin, readable by a student who has never
  seen the pattern before. Every builder ships with a worked example in
  the example robot and a test.
- A `Command` adapter: `BehaviorTree.command()`, `GoapPlanner.command()`,
  stream-to-command bridges, honoring interruption (when the command is
  interrupted, running leaf actions are cancelled and mechanisms are left
  in their stopped state).
- Leaf actions that are mechanism command methods, not raw hardware calls,
  so requirements and safety stops keep working.

## The three architectures, and when each earns its place

- **Behavior trees** for prioritized, reactive decision-making: selector
  and sequence composites, condition leaves, action leaves, decorators
  (retry, timeout, repeat-until). Best fit: assisted teleop and autos
  with fallbacks. Ticking happens inside the command's periodic execution;
  a running action leaf maps to a running child command.
- **GOAP** for planning a sequence from preconditions and effects: actions
  declare what they need and what they change, the planner searches for a
  path to a goal state, and the resulting plan executes as a command
  sequence, replanning when the world disagrees. Best fit: autos with
  many orderings (which game pieces, in what order, from where). State
  facts are typed, not strings or untyped blackboard entries.
- **Streams (FRP)** for continuous reactive logic: sensor streams,
  filtering, combining, and deriving commands from stream events. Best
  fit: driver assistance, alignment holds, and telemetry-driven behavior.
  Streams must not become a second loop; they are sampled by the scheduler
  like everything else.

Not every team needs all three, and the starter must not force them. Each
is independently deletable: removing `lib.behavior` leaves a working
Commands v3 starter. That deletability is a design requirement, tested by
actually deleting it in a scratch copy before release.

## Language and API notes

- APIs work from both Java and Kotlin, with language-specific ergonomics
  where each language wants them (builders in Java, DSL in Kotlin), and
  examples in both. A Kotlin DSL that Java cannot use, or vice versa, is
  half an API.
- No `kotlinx.coroutines`. Commands v3's scheduler-owned coroutines are
  the only coroutine system; behavior code yields through commands.
- Typed labels over strings: node names for telemetry are fine as strings,
  but state facts, action identities, and stream types are typed.
- Telemetry is part of the design, not an afterthought: the currently
  running node/action/plan is logged every loop, because a behavior system
  a team cannot observe is a behavior system they will delete after the
  first match it surprises them.

## Open questions for the design phase

- Tick model: does the tree tick every scheduler loop, or only when a
  running leaf completes? (Reactive trees want every loop; cost must be
  measured, not assumed.)
- GOAP search bounds: maximum plan length and replanning frequency that
  keep worst-case loop time acceptable on Systemcore hardware.
- How much of this is lib API versus example-robot demonstration in the
  first release. Default: smallest useful subset of one architecture
  (behavior trees) proven in the example robot, then expand.
