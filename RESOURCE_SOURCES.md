# Resource sources

Everything inspected while building this plugin, what it taught, and what (if
anything) was incorporated. All inspections were of cloned source, not README
files, on 2026-12-06. Clones live under `research/` and are gitignored.

| Resource | URL | License | Inspected | Incorporated |
| --- | --- | --- | --- | --- |
| Path Marker | https://github.com/GeChallengeM/path-marker | BSD-2-Clause (c) 2022 GeChallengeM | `Pathfinder.java`, `PathMarkerPlugin.java`, `loc_blocking.txt`, `npc_blocking.txt` | Algorithm understanding (see below), re-implemented. The two data files are bundled unchanged with attribution in `src/main/resources/com/tiletick/NOTICE.txt`. |
| Shortest Path | https://github.com/Skretzo/shortest-path | BSD-2-Clause | `pathfinder/CollisionMap.java`, `pathfinder/astar/GameWalkOrder.java`, `pathfinder/astar/ExactWalks.java`, test fixtures | Confirmation of the game's W, E, S, N, SW, SE, NW, NE expansion order. No code copied. |
| Movement Range | https://github.com/mronfim/movement-range | BSD-2-Clause (c) 2026 mronfim | `MovementRangePlugin.java`, `MovementRangeOverlay.java` | The idea of drawing only the outer edge of each tick ring. Re-implemented. |
| RuneLite client | https://github.com/runelite/runelite | BSD-2-Clause | `runelite-api`: `Client`, `WorldView`, `CollisionData`, `CollisionDataFlag`, `Constants`, `Perspective`, `Tile`, `MenuAction`, `MenuEntry`, `KeyCode`, `coords/LocalPoint`, `coords/WorldPoint`, `coords/WorldArea`, `gameval/VarPlayerID`, `gameval/VarbitID`, events; `runelite-client`: `ui/overlay/*`, `ui/overlay/components/*`, `config/*` | Compile-time dependency. API usage only. |
| RuneLite example plugin | https://github.com/runelite/example-plugin | BSD-2-Clause | `build.gradle`, `settings.gradle`, `runelite-plugin.properties`, `AGENTS.md`, test launcher | Build scaffold copied verbatim (that is what the template is for). |
| RuneLite API docs | https://static.runelite.net/runelite-api/apidocs/ | - | Cross-checked against the cloned source | - |

## What each source taught

### Path Marker (GeChallengeM)

`Pathfinder.java` is a readable port of the deobfuscated client walk-to-tile
routine. From it, verified against the game's behaviour described in the file:

- Search window is 128 x 128 centred on the player, with a 4096-entry ring
  queue.
- Neighbour expansion order W, E, S, N, SW, SE, NW, NE.
- The exact flag masks per direction. Decoded, `19136776` = `0x1240108` =
  `0x1000000 | 0x200000 | 0x40000 | 0x100 | 0x8`: a "border" bit the client
  uses that RuneLite's `CollisionDataFlag.BLOCK_MOVEMENT_FULL` omits, plus
  floor, floor decoration, object, and the directional wall bit. The diagonal
  masks add the two adjacent cardinal wall bits and the corner bit.
- The "came from" direction codes (2, 8, 1, 4, 3, 9, 6, 12) and how a path is
  rebuilt by walking them backwards.
- The unreachable fallback: scan the 21 x 21 square around the target for the
  visited tile with the smallest squared axis distance, ties broken by the
  shorter path, ignoring tiles with distance >= 100.
- The 25 checkpoint cap and that checkpoints are corners counted from the
  start.
- Run detection: VarPlayer 173 for the run orb and Varbit 13132 for the
  Ctrl-click behaviour (0 never, 1 walk-to-run, 2 run-to-walk, 3 always).
- `WorldView.getSelectedSceneTile()` as the hovered tile and
  `client.getLocalDestinationLocation()` as the client's own destination.
- Freezing the hovered tile while the right-click menu is open.

`GamePathfinder.java` in this plugin implements the same algorithm. It was
written fresh with its own structure (a direction table plus a single
`Traversal.canStep` rule shared with the range calculator, a `PathResult`
value object, and truncation handled by index rather than by a second buffer).
No lines were copied; the BSD-2 licence would have permitted it with
attribution, and attribution is given here regardless.

Path Marker also handles pathing to objects, NPCs and ground items. Its
`hasArrived` family (`reachRectangularBoundary`, `reachStraightWall`,
`reachLWall`, `reachDiagonalWallDecoration`) is a port of the client's
arrival tests keyed on the object's shape (low 5 bits of the config) and
rotation (bits 6-7). This plugin's `ArrivalRules` re-implements the same
tests with named constants; the wall-reach base mask `0x12C0100` and the
side-mask rotation formula are kept as the client has them.

The object side-mask table (`loc_blocking.txt`, object id -> which sides a
centrepiece or ground decoration cannot be used from) and the list of NPCs
that block player movement (`npc_blocking.txt`, hand-maintained by the Path
Marker author) are not available from the RuneLite API, so both files are
bundled unchanged. They were last updated upstream in August 2026.

Path Marker resolves the hovered option by taking the last menu entry that
is not an Examine or RuneLite entry (RuneLite appends those even though they
are never the left click), and when the right-click menu is open, by menu
geometry (19 px header, 15 px rows). Both rules are reused.

### Shortest Path (Skretzo)

A large cross-world router with its own packed collision data. Relevant parts:
`GameWalkOrder` states the same expansion order as Path Marker and documents
that the first four are cardinal; `CollisionMap` shows north/east edge
storage with south/west derived from the neighbour, which informed the test
fixture that writes walls on both sides as the game does. Its A* and
transport logic is not applicable to a within-scene estimate and was not
used.

### Movement Range (mronfim)

Flood-fills tiles reachable in up to three run ticks using
`WorldArea.canTravelInDirection`. It draws only the perimeter edges of each
ring. The ring-edge idea is reused; the implementation here uses the plugin's
own `Traversal` rules (which include the game's border bit) and a dense
`byte[][]` tier map instead of a `HashMap<WorldPoint, Integer>`.

Note: Movement Range assumed `Perspective.getCanvasTilePoly` returns points in
SW, SE, NE, NW order. The RuneLite source orders them SW, NW, NE, SE; this
plugin uses the source order.

### RuneLite

Facts verified from source rather than assumed:

- `CollisionData.getFlags()` is indexed `[sceneX][sceneY]`;
  `WorldArea.canTravelInDirection` indexes it with plain scene coordinates.
- `WorldView.getSelectedSceneTile()`, `getCollisionMaps()`, `getPlane()`;
  `Client.getLocalDestinationLocation()`, `getMouseCanvasPosition()`,
  `getEnergy()` (hundredths of a percent), `getTickCount()`,
  `getMenuEntries()`, `isMenuOpen()`, `isKeyPressed(KeyCode.KC_CONTROL)`.
- `VarPlayerID.OPTION_RUN = 173`, `VarbitID.RUNINVERT_MODE = 13132`.
- `MenuAction.WALK` and the object / NPC / ground item / player option families.
- `Perspective.getCanvasTilePoly`, `localToCanvas(client, LocalPoint, plane,
  heightOffset)`; `LocalPoint.fromWorld(WorldView, WorldPoint)`,
  `LocalPoint.fromScene(x, y, WorldView)`, `WorldPoint.fromScene(WorldView,
  x, y, plane)`.
- `WorldArea.hasLineOfSightTo` is the client's projectile line-of-sight walk
  on the `BLOCK_LINE_OF_SIGHT_*` bits; `LineOfSight` ports it to a plain grid.
- The Attack Styles plugin reads the selected style through
  `EnumID.WEAPON_STYLES` -> per-category enum -> style structs with
  `ParamID.ATTACK_STYLE_NAME`; `AttackRangeResolver` does the same.
- `MenuEntryAdded` + `Client.createMenuEntry(-1)` with `MenuAction.RUNELITE`
  and `onClick` is how NPC Indicators adds its Tag option; the Lock ticks
  option is added the same way and sends nothing to the server.
- `Overlay.setMovable` / `setSnappable` are protected setters usable from a
  subclass constructor; `OverlayLayer.ABOVE_WIDGETS` exists.
- `@Alpha`, `@Range`, `@Units`, `@ConfigSection` in `net.runelite.client.config`.
- `Constants.GAME_TICK_LENGTH = 600`, `SCENE_SIZE = 104`,
  `EXTENDED_SCENE_SIZE = 184`.

## OSRS movement mechanics used

- One server tick is 600 ms.
- Walking moves one tile per tick along the route; running moves two. An odd
  final tile still costs a full tick.
- Diagonal steps cost one tile; the route never cuts a corner past a blocked
  tile or wall.
- A click on an unreachable tile walks the player to the nearest reachable
  tile within ten tiles of the target; if none exists the player does not move.
- The client sends at most 25 checkpoints; the server walks only to the last
  one received.
- NPCs and other players do not block player movement, except the handful
  listed in `npc_blocking.txt`.
- Attacking stops the player at the first tile within attack range with line
  of sight; melee range 1 means cardinally adjacent, halberds 2, and ranged or
  magic ranges per the OSRS wiki "Attack range" article, with Longrange adding
  2 up to the cap of 10.
