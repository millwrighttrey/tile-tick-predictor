package com.tiletick.pathfinding;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class TraversalTest
{
	@Test
	public void openGridAllowsEveryDirection()
	{
		CollisionGrid g = GridFixture.open(5, 5);
		for (int d = 0; d < Traversal.DIRECTION_COUNT; d++)
		{
			assertTrue(Traversal.canStep(g, 2, 2, d));
		}
	}

	@Test
	public void gridEdgeBlocksLeaving()
	{
		CollisionGrid g = GridFixture.open(5, 5);
		assertFalse(Traversal.canStep(g, 0, 0, Traversal.W));
		assertFalse(Traversal.canStep(g, 0, 0, Traversal.S));
		assertFalse(Traversal.canStep(g, 0, 0, Traversal.SW));
		assertTrue(Traversal.canStep(g, 0, 0, Traversal.NE));
		assertFalse(Traversal.canStep(g, 4, 4, Traversal.E));
		assertFalse(Traversal.canStep(g, 4, 4, Traversal.N));
	}

	@Test
	public void eastWallBlocksBothWays()
	{
		CollisionGrid g = GridFixture.parse(
			"...",
			".|.",
			"...");
		assertFalse(Traversal.canStep(g, 1, 1, Traversal.E));
		assertFalse(Traversal.canStep(g, 2, 1, Traversal.W));
		assertTrue(Traversal.canStep(g, 1, 1, Traversal.N));
		assertTrue(Traversal.canStep(g, 1, 1, Traversal.S));
		// Diagonals that would cross the wall line are blocked too.
		assertFalse(Traversal.canStep(g, 1, 1, Traversal.NE));
		assertFalse(Traversal.canStep(g, 1, 1, Traversal.SE));
		assertFalse(Traversal.canStep(g, 2, 1, Traversal.NW));
		assertFalse(Traversal.canStep(g, 2, 1, Traversal.SW));
	}

	@Test
	public void blockedTileBlocksAdjacentDiagonals()
	{
		CollisionGrid g = GridFixture.parse(
			"...",
			".#.",
			"...");
		// From (0,0): NE would land on (1,1) which is blocked.
		assertFalse(Traversal.canStep(g, 0, 0, Traversal.NE));
		// From (0,1): moving SE to (1,0) needs (1,1) open -> blocked by no-corner-cutting rule.
		assertFalse(Traversal.canStep(g, 0, 1, Traversal.SE));
		assertTrue(Traversal.canStep(g, 0, 1, Traversal.S));
	}

	@Test
	public void waterIsNotStandable()
	{
		CollisionGrid g = GridFixture.parse("~.");
		assertFalse(Traversal.isStandable(g, 0, 0));
		assertTrue(Traversal.isStandable(g, 1, 0));
		assertFalse(Traversal.canStep(g, 1, 0, Traversal.W));
	}
}
