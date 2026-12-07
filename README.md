# Tile Tick Predictor

A RuneLite plugin that tells you how many game ticks it will take to reach
whatever is under your mouse: a tile, a rock, a bank booth, a staircase, an
NPC, another player or a ground item. It uses the same breadth-first
pathfinder and the same arrival rules the game client uses when you click.

```
Tile Tick
Run        6 ticks
Walk      12 ticks
Distance  12 tiles
Time        3.6s
```

Hover anything and a compact tick label follows the cursor. Click it and the
remaining ticks count down above your head until you arrive.

## What it does

- **Collision-aware pathfinding.** Walls, doors, fences, water, objects and the
  no-corner-cutting rule are all respected. The route drawn is the one the game
  will actually walk, not a straight line.
- **Objects, NPCs, players and items.** The left-click option under the mouse
  is resolved to a target with the game's arrival rules: a rock is reached from
  a usable side, a bank booth only from its open side, a door from either end
  or the far side, an NPC from a cardinally adjacent tile. Moving NPCs are
  followed; NPCs that block movement are stamped into the collision map.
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
- **Destination tracking.** After any movement click the plugin keeps the
  target, recounts remaining ticks each tick as you move, shows observed
  elapsed and moving ticks, detects arrival, and compares the result with the
  prediction. Estimated and observed numbers are labelled separately.
- **Attack range.** Attacking an NPC or player counts ticks to the first tile
  you can hit from, not to adjacency: halberds reach 2, darts 3, knives 4,
  blowpipe 5, shortbows and crossbows 7, longbows 9, long-range bows and
  spells 10, plus 2 for the Longrange style. Range and line of sight use the
  game's own rules, read from your equipped weapon and combat style, or set
  manually.
- **Follow while fighting.** Once you are interacting with the NPC or player
  you clicked, the counter stays alive and tracks it as it moves: 0 while in
  range, climbing again when it walks away.
- **Lock on.** A right-click option on any NPC or player keeps a second,
  independent counter on that target (cyan, above it and above you) until
  you pick Unlock, whatever else you click in between.
- **Cursor label and head countdown.** By default a bold "7t" sits beside the
  cursor while hovering and a countdown floats above your head while you
  travel. The full read-out box is available as an option, beside the cursor,
  above the hovered tile, or as a draggable panel.

## Installation

### From source

Requirements: JDK 11 or newer (17 and 21 work), Git.

```bash
git clone https://github.com/millwrighttrey/tile-tick-predictor.git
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
| Estimates | Show run ticks, walk ticks, seconds, distance, coordinates, reachability (detailed panel) | on, on, on, on, off, on |
| Read-out | Tick label at cursor; label format (7 / 7t / 7t 4.2s) | on; 7t |
| Read-out | Countdown after click (Above player / On clicked tile / Both / Off) | Above player |
| Read-out | Hide hover while moving | on |
| Read-out | Detailed panel; panel placement (cursor / tile / fixed); hide when idle; active colour | off; cursor; on; green |
| Path | Path style (Line / Tile outlines / Filled / Off); colours; line width | Line; 2 px |
| Movement range | Show range; range in run ticks (1-5); colour per ring | off; 2 |
| Destination tracking | Track clicked destination; draw remaining route; follow while fighting; arrival linger | on; on; on; 5 ticks |
| Combat | Attack range (Auto from weapon / Manual); manual range; Lock on menu option; locked targets use attack range; locked counter placement; draw route to locked target; locked colour | Auto; 1; on; on; Both; on; cyan |

## How the numbers are computed

1. The target comes from the menu option a left click would perform (the last
   entry of `Client.getMenuEntries()` that is not an Examine or RuneLite entry;
   with the right-click menu open, the entry under the mouse). "Walk here" uses
   the hovered scene tile; object options look the object up on its tile for
   shape, rotation and footprint; NPC and player options use the actor's
   footprint; ground items use their tile. Inventory, spell and widget options
   resolve to nothing.
2. Collision flags come from `WorldView.getCollisionMaps()` for the player's
   plane. They are the same flags the game uses to plan movement.
3. `GamePathfinder` runs the client's algorithm: a breadth-first search in a
   128 x 128 window around the player, expanding neighbours in the order
   W, E, S, N, SW, SE, NW, NE. A cardinal step checks the destination tile for
   a full block and the facing wall bit; a diagonal step also requires both
   adjacent cardinal steps to be open. The search stops on the first tile that
   satisfies the target's arrival rule (`ArrivalRules`: on the tile, next to
   the actor, or on a usable side of the object given its shape, rotation and
   side mask). If nothing qualifies, the nearest visited tile within a 21 x 21
   square is chosen (squared distance, ties to the shorter path). Corners
   become checkpoints; only 25 are kept.
4. For an "Attack" option, a locked target, or a fight in progress,
   `AttackReach` walks that route from the start and cuts it at the first
   tile whose Chebyshev distance to the target footprint is within the attack
   range and from which `LineOfSight` (the client's projectile test on the
   line-of-sight collision bits) reaches an edge of the footprint. Range 1 is
   plain adjacency. The range comes from `AttackRangeResolver`: equipped
   weapon name plus the selected style read through the weapon-styles enum,
   mapped by `AttackRangeTable`.
5. `TickCalculator` converts the step count: walk ticks = steps, run ticks =
   ceil(steps / 2), seconds = ticks x 0.6.
6. `RunStateResolver` decides run or walk from VarPlayer 173 (run orb), Varbit
   13132 (Ctrl-click behaviour), the Ctrl key, and run energy.

The estimate counts ticks of movement. It does not include the tick in which
the server processes your click, and it does not model run energy running
out part way. Players do not block each other; the few NPCs that do block
players are listed in the bundled `npc_blocking.txt` and are stamped into the
collision map each tick.

## Validation

Unit tests cover straight and diagonal routes, Chebyshev distances, wall
avoidance, a door gap in a wall line, a narrow corridor, corner cutting,
blocked destinations with nearest-tile fallback, sealed-in players, targets
outside the grid, the 25-checkpoint cut, the game's tie-break order, run and
walk tick rounding, Ctrl-run decision table, movement range rings against
collision, and the destination tracker's arrival, idle, teleport and
level-change handling. Run them with `./gradlew test`.

In-game confirmation is provided by destination tracking: after a Walk-here
click the panel shows the predicted tick count beside the observed count and
reports "Arrived" with both numbers. A Walk-here click is finalised one client
tick later from the client's own destination marker, so minimap clicks are
tracked too, and any disagreement between the hovered-tile prediction and the
marker is written to the debug log.

Known limits:

- Object side masks and blocking NPC ids come from bundled data last updated
  August 2026; an object added since then is assumed usable from every side.
- Tiles in the extended scene beyond the 104 x 104 collision map are treated
  like any other unreachable target.
- Instanced areas work in scene coordinates; displayed coordinates there are
  instance coordinates.

## Project layout

```
src/main/java/com/tiletick/
  TileTickPredictorPlugin.java   event handling, hover cache, state publishing
  TileTickPredictorConfig.java   settings
  TargetResolver.java            menu entry -> PathTarget (tile, object, NPC, player, item)
  AttackRangeResolver.java       equipped weapon + combat style -> attack range
  DestinationTracker.java        clicked-destination bookkeeping
  pathfinding/                   CollisionGrid, Traversal, ArrivalRules, PathTarget, GamePathfinder, LineOfSight, AttackReach, BlockingData
  movement/                      TickCalculator, MovementRangeCalculator, RunStateResolver
  state/                         immutable PredictionState / HoverPrediction / TrackedDestination
  overlay/                       MouseLabel + Countdown, PathOverlay, MovementRangeOverlay, optional panels
src/main/resources/com/tiletick/ loc_blocking.txt, npc_blocking.txt (from Path Marker, see NOTICE.txt)
src/test/java/com/tiletick/      JUnit 4 tests and the dev launcher
research/                        reference clones (gitignored) and research notes
RESOURCE_SOURCES.md              what was studied and what was incorporated
```

## Credits and license

Made by **OG Usermane**. BSD 2-Clause, see `LICENSE`. Attribution for the
projects studied and the two bundled data files is in `RESOURCE_SOURCES.md`.
