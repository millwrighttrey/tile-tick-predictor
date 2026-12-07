# Research notes (2026-12-06)

Working notes taken while reading the reference repositories. The polished
account is in `../RESOURCE_SOURCES.md`; this file keeps the raw observations
that drove design decisions.

## Clones in this folder (gitignored)

- `example-plugin/` - runelite/example-plugin, build template.
- `runelite/` - runelite/runelite, shallow clone, API source of truth.
- `path-marker/` - GeChallengeM/path-marker.
- `shortest-path/` - Skretzo/shortest-path.
- `movement-range/` - mronfim/movement-range.

## Collision flag decode

Path Marker's magic numbers, decoded:

| decimal | hex | meaning |
| --- | --- | --- |
| 19136776 | 0x1240108 | BLOCKED \| EAST (step west onto tile) |
| 19136896 | 0x1240180 | BLOCKED \| WEST (step east) |
| 19136770 | 0x1240102 | BLOCKED \| NORTH (step south) |
| 19136800 | 0x1240120 | BLOCKED \| SOUTH (step north) |
| 19136782 | 0x124010E | BLOCKED \| N \| E \| NE (step south-west) |
| 19136899 | 0x1240183 | BLOCKED \| N \| W \| NW (step south-east) |
| 19136824 | 0x1240138 | BLOCKED \| S \| E \| SE (step north-west) |
| 19136992 | 0x12401E0 | BLOCKED \| S \| W \| SW (step north-east) |

where BLOCKED = 0x1000000 | 0x200000 | 0x40000 | 0x100. RuneLite's
`CollisionDataFlag.BLOCK_MOVEMENT_FULL` is 0x240100 (no 0x1000000). The extra
bit is kept because the game checks it.

## Why BFS and not A*

The game uses plain BFS with a fixed expansion order, and the displayed route
should be the one the player actually walks. A* with a heuristic would find
an equally short but possibly different route. Within a 128 x 128 window BFS
is at most 16k node visits, well under a millisecond.

## Hover detection

`getSelectedSceneTile()` keeps returning the last scene tile while the mouse
is over a widget. The reliable signal that a walk click is possible is the
presence of a `MenuAction.WALK` entry in `client.getMenuEntries()`.

While the right-click menu is open the selected tile should be frozen to the
tile the menu was opened on (Path Marker does the same with
`oldSelectedSceneTile`).

## Tick semantics

Estimate = ticks of movement after the server starts moving the player. The
server processes the click on the next tick; the player is seen moving one
tick after that from the client's point of view. Destination tracking counts
both "elapsed" (since click) and "moving" (ticks in which the true tile
changed) so the user can see the difference.

## Perspective polygon order

`getCanvasTileAreaPoly` builds p1 = SW, p2 = NW, p3 = NE, p4 = SE. Edge 0-1
is therefore the west edge, 1-2 north, 2-3 east, 3-0 south.

## Things deliberately not done

- Pathing to objects / NPCs / items (shape dependent arrival). Out of scope.
- Actor collision. Players and NPCs do not block player movement in OSRS.
- Run energy depletion mid-route. Would need the stamina/weight model.
- Extended scene tiles (sceneX outside 0..103). Treated as unreachable.
