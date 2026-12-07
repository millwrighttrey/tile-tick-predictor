# Tile Tick Predictor

A RuneLite plugin that tells you how many game ticks it will take to reach the
tile under your mouse, using the same breadth-first pathfinder the game client
uses to plan a "Walk here" click.

```
Tile Tick
Run        6 ticks
Walk      12 ticks
Distance  12 tiles
Time        3.6s
```

Hover any ground tile and the read-out updates immediately. No click required.

## What it does

- **Collision-aware pathfinding.** Walls, doors, fences, water, objects and the
  no-corner-cutting rule are all respected. The route drawn is the one the game
  will actually walk, not a straight line.
- **Run and walk estimates.** Running covers two tiles per 0.6 s tick, walking
  one. A diagonal step is one tile, like in game. Odd-length runs round up.
- **Nearest-tile fallback.** Click a blocked tile in game and you walk to the
  closest reachable tile instead. The plugin predicts that tile and labels the
  estimate "Stops N away".
- **Unreachable detection.** If nothing within ten tiles of the target can be
  reached, the tile is marked red and the status reads "Unreachable".
- **Checkpoint cap.** The client only sends 25 route corners to the server. A
  very twisty route is cut where the game would cut it ("Too many turns").
- **Other level / scene edge.** Tiles on another level, or outside the loaded
  scene, are reported as such instead of guessed.
- **Run state detection.** Reads the run orb, the Ctrl-click run setting and
  your run energy, so the highlighted estimate is the one that will happen.
- **Path drawing.** Green route for running, blue for walking, yellow hovered
  destination, red unreachable destination. Independently switchable.
- **Movement range.** Optional rings showing every tile reachable in 1, 2, 3
  (up to 5) run ticks, computed against collision.
- **Destination tracking.** After a Walk-here click the plugin keeps the
  destination, recounts remaining ticks each tick as you move, shows observed
  elapsed and moving ticks, detects arrival, and compares the result with the
  prediction. Estimated and observed numbers are labelled separately.
- **Three read-out placements.** Beside the cursor, floating above the hovered
  tile, or a normal draggable RuneLite panel.

## Installation

### From source

Requirements: JDK 11 or newer (17 and 21 work), Git.

```bash
git clone <this repository> tile-tick-predictor
cd tile-tick-predictor
./gradlew build
```

On Windows use `gradlew.bat`. The build runs the unit tests. To start a
RuneLite development client with the plugin loaded:

```bash
./gradlew run
```

Log in through the normal launcher flow. If you use a Jagex account, follow
the RuneLite wiki page *Using Jagex Accounts* to make the development client
accept your credentials.

### Sideloading the built jar

`./gradlew shadowJar` writes `build/libs/tile-tick-predictor-1.0.0-all.jar`,
a self-contained client with the plugin built in. Run it with
`java -jar build/libs/tile-tick-predictor-1.0.0-all.jar --developer-mode`.

The plugin follows the Plugin Hub template, so it can also be submitted to
`runelite/plugin-hub` as is.

## Configuration

| Section | Setting | Default |
| --- | --- | --- |
| Estimates | Movement mode (Auto / Always run / Always walk) | Auto |
| Estimates | Show run ticks, walk ticks, seconds, distance, coordinates, reachability | on, on, on, on, off, on |
| Read-out | Placement (Beside cursor / Above hovered tile / Fixed) | Beside cursor |
| Read-out | Hide fixed panel when idle; active mode colour | on; green |
| Path | Show path; running, walking, destination, unreachable colours; border width | on |
| Movement range | Show range; range in run ticks (1-5); colour per ring | off; 2 |
| Destination tracking | Track clicked destination; draw remaining route; arrival linger | on; on; 5 ticks |

## How the numbers are computed

1. The hovered tile comes from `WorldView.getSelectedSceneTile()`, accepted
   only while the game is offering a "Walk here" option for it, so hovering
   the inventory or chat shows nothing.
2. Collision flags come from `WorldView.getCollisionMaps()` for the player's
   plane. They are the same flags the game uses to plan movement.
3. `GamePathfinder` runs the client's algorithm: a breadth-first search in a
   128 x 128 window around the player, expanding neighbours in the order
   W, E, S, N, SW, SE, NW, NE. A cardinal step checks the destination tile for
   a full block and the facing wall bit; a diagonal step also requires both
   adjacent cardinal steps to be open. If the target is not reached, the
   nearest visited tile within a 21 x 21 square is chosen (squared distance,
   ties to the shorter path). Corners become checkpoints; only 25 are kept.
4. `TickCalculator` converts the step count: walk ticks = steps, run ticks =
   ceil(steps / 2), seconds = ticks x 0.6.
5. `RunStateResolver` decides run or walk from VarPlayer 173 (run orb), Varbit
   13132 (Ctrl-click behaviour), the Ctrl key, and run energy.

The estimate counts ticks of movement. It does not include the tick in which
the server processes your click, and it does not model run energy running
out part way. Players do not block each other and NPCs do not block players,
so actors are not part of the collision test.

## Validation

Unit tests cover straight and diagonal routes, Chebyshev distances, wall
avoidance, a door gap in a wall line, a narrow corridor, corner cutting,
blocked destinations with nearest-tile fallback, sealed-in players, targets
outside the grid, the 25-checkpoint cut, the game's tie-break order, run and
walk tick rounding, Ctrl-run decision table, movement range rings against
collision, and the destination tracker's arrival, idle, teleport and
level-change handling. Run them with `./gradlew test`.

In-game confirmation is provided by destination tracking: after a Walk-here
click the panel shows the predicted tick count beside the observed count,
flags any disagreement between the plugin's predicted end tile and the
client's own destination marker, and reports "Arrived" with both numbers.

Known limits:

- Clicking objects, NPCs or ground items starts movement with different
  arrival rules (adjacent tile, reachable side). Those clicks cancel tracking
  rather than being mispredicted.
- Tiles in the extended scene beyond the 104 x 104 collision map are treated
  like any other unreachable target.
- Instanced areas work in scene coordinates; displayed coordinates there are
  instance coordinates.

## Project layout

```
src/main/java/com/tiletick/
  TileTickPredictorPlugin.java   event handling, hover cache, state publishing
  TileTickPredictorConfig.java   settings
  DestinationTracker.java        clicked-destination bookkeeping
  pathfinding/                   CollisionGrid, Traversal rules, GamePathfinder, PathResult
  movement/                      TickCalculator, MovementRangeCalculator, RunStateResolver
  state/                         immutable PredictionState / HoverPrediction / TrackedDestination
  overlay/                       InfoLines (text), Floating + Fixed read-outs, PathOverlay, MovementRangeOverlay
src/test/java/com/tiletick/      JUnit 4 tests and the dev launcher
research/                        reference clones (gitignored) and research notes
RESOURCE_SOURCES.md              what was studied and what was incorporated
```

## License

BSD 2-Clause. See `LICENSE`. Attribution for studied projects is in
`RESOURCE_SOURCES.md`.
