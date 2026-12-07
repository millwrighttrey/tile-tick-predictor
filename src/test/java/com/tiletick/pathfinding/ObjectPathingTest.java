package com.tiletick.pathfinding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** Pathing to objects and actors through the full pathfinder. */
public class ObjectPathingTest
{
	private final GamePathfinder pathfinder = new GamePathfinder();

	private static int config(int shape, int rotation)
	{
		return shape | (rotation << 6);
	}

	@Test
	public void pathToRockStopsBesideIt()
	{
		// Rock is a blocked tile; the player must stand next to it.
		CollisionGrid g = GridFixture.parse(
			"..........",
			"..........",
			".....#....",
			"..........",
			"..........");
		// '#' at (5,2). Object shape 10, all sides usable.
		PathTarget rock = PathTarget.object(5, 2, 1, 1, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), 0);
		PathResult r = pathfinder.findPath(g, 0, 2, rock);
		assertTrue(r.isExact());
		assertEquals(4, r.getEndX());
		assertEquals(2, r.getEndY());
		assertEquals(4, r.length());
	}

	@Test
	public void bankBoothUsableOnlyFromOpenSide()
	{
		// Booth at (5,2) blocked tile; only its south side is usable. Player is north of it.
		CollisionGrid g = GridFixture.parse(
			"..........",
			"..........",
			".....#....",
			"..........",
			"..........");
		int mask = ArrivalRules.SIDE_NORTH | ArrivalRules.SIDE_EAST | ArrivalRules.SIDE_WEST;
		PathTarget booth = PathTarget.object(5, 2, 1, 1, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), mask);
		PathResult r = pathfinder.findPath(g, 5, 4, booth);
		assertTrue(r.isExact());
		assertEquals(5, r.getEndX());
		assertEquals(1, r.getEndY());
		// (5,4) -> (4,3) -> (4,2)? that is beside the booth on the west, not allowed; must reach (5,1):
		// (5,4)->(4,3)->(4,2)->(5,1) = 3 steps, diagonal into (5,1) from (4,2) requires (5,2) open - it is blocked.
		// So (5,4)->(4,3)->(4,2)->(4,1)->(5,1) = 4 steps, or via the east side symmetric.
		assertEquals(4, r.length());
	}

	@Test
	public void twoByTwoObjectReachedOnAnySide()
	{
		CollisionGrid g = GridFixture.parse(
			"..........",
			"....##....",
			"....##....",
			"..........");
		// Object occupies (4,1),(5,1),(4,2),(5,2).
		PathTarget tree = PathTarget.object(4, 1, 2, 2, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), 0);
		PathResult fromEast = pathfinder.findPath(g, 9, 2, tree);
		assertTrue(fromEast.isExact());
		assertEquals(6, fromEast.getEndX());
		PathResult fromBelow = pathfinder.findPath(g, 4, 0, tree);
		assertTrue(fromBelow.isExact());
		assertEquals(0, fromBelow.length());
	}

	@Test
	public void npcAdjacentArrivalThroughWalls()
	{
		// NPC at (5,2) behind a wall line on the north edge of row y=1; only reachable round the end.
		CollisionGrid g = GridFixture.parse(
			"..........",
			"..........",
			"..........",
			"-------...",
			"..........");
		PathTarget npc = PathTarget.actor(5, 2, 1);
		PathResult r = pathfinder.findPath(g, 5, 0, npc);
		assertTrue(r.isExact());
		assertTrue(npc.arrived(g, r.getEndX(), r.getEndY()));
		assertTrue("must detour past the wall", r.length() > 2);
	}

	@Test
	public void alreadyAdjacentToObjectIsZeroSteps()
	{
		CollisionGrid g = GridFixture.parse(
			"....",
			".#..",
			"....");
		PathTarget obj = PathTarget.object(1, 1, 1, 1, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), 0);
		PathResult r = pathfinder.findPath(g, 0, 1, obj);
		assertTrue(r.isExact());
		assertEquals(0, r.length());
	}

	@Test
	public void unreachableObjectFallsBackToNearest()
	{
		// Object sealed inside a ring.
		CollisionGrid g = GridFixture.parse(
			".........",
			"..#####..",
			"..#...#..",
			"..#.#.#..",
			"..#...#..",
			"..#####..",
			".........");
		PathTarget obj = PathTarget.object(4, 3, 1, 1, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), 0);
		PathResult r = pathfinder.findPath(g, 0, 0, obj);
		assertTrue(r.isFound());
		assertFalse(r.isExact());
		assertTrue(Traversal.isStandable(g, r.getEndX(), r.getEndY()));
	}

	@Test
	public void blockingNpcLayerDivertsTheRoute()
	{
		CollisionGrid base = GridFixture.open(10, 5);
		BlockedTilesGrid layered = new BlockedTilesGrid(base);
		for (int y = 0; y < 4; y++)
		{
			layered.block(5, y); // a column of guards, gap at y=4
		}
		PathResult open = pathfinder.findPath(base, 0, 0, 9, 0);
		PathResult blocked = pathfinder.findPath(layered, 0, 0, 9, 0);
		assertEquals(9, open.length());
		assertTrue(blocked.isExact());
		assertTrue(blocked.length() > open.length());
	}
}
