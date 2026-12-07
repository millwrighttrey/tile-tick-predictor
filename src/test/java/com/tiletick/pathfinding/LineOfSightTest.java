package com.tiletick.pathfinding;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class LineOfSightTest
{
	private static ArrayCollisionGrid open(int w, int h)
	{
		return new ArrayCollisionGrid(new int[w][h]);
	}

	@Test
	public void openGroundHasSightEverywhere()
	{
		CollisionGrid g = open(20, 20);
		assertTrue(LineOfSight.between(g, 2, 2, 15, 9));
		assertTrue(LineOfSight.between(g, 15, 9, 2, 2));
		assertTrue(LineOfSight.between(g, 5, 5, 5, 5));
		assertTrue(LineOfSight.between(g, 5, 5, 5, 15));
	}

	@Test
	public void fullLosBlockerOnTheLineBlocks()
	{
		int[][] f = new int[20][20];
		f[10][5] |= LineOfSight.BLOCK_LOS_FULL;
		CollisionGrid g = new ArrayCollisionGrid(f);
		assertFalse(LineOfSight.between(g, 2, 5, 18, 5));
		assertTrue("line that misses the blocker", LineOfSight.between(g, 2, 7, 18, 7));
	}

	@Test
	public void directionalWallBlocksOnlyCrossingItsEdge()
	{
		int[][] f = new int[20][20];
		// Wall on the WEST edge of (10,5): blocks sight entering (10,5) from the west.
		f[10][5] |= LineOfSight.BLOCK_LOS_WEST;
		CollisionGrid g = new ArrayCollisionGrid(f);
		assertFalse(LineOfSight.between(g, 2, 5, 18, 5));
		// Looking from the east, the walk enters (10,5) from the east side, which is open.
		assertTrue(LineOfSight.between(g, 18, 5, 2, 5));
	}

	@Test
	public void movementBlockersDoNotBlockSight()
	{
		int[][] f = new int[20][20];
		f[10][5] |= Traversal.BLOCK_MOVEMENT_OBJECT; // a fence post without LOS flags
		CollisionGrid g = new ArrayCollisionGrid(f);
		assertTrue(LineOfSight.between(g, 2, 5, 18, 5));
	}

	@Test
	public void footprintSightUsesAnyEdgeTile()
	{
		int[][] f = new int[20][20];
		// Pillar in front of the south-west corner tile only.
		f[8][8] |= LineOfSight.BLOCK_LOS_FULL;
		CollisionGrid g = new ArrayCollisionGrid(f);
		PathTarget boss = PathTarget.actor(10, 8, 3);
		assertTrue(LineOfSight.toFootprint(g, 4, 8, boss));
	}
}
