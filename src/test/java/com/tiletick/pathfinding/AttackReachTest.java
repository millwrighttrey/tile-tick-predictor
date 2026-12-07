package com.tiletick.pathfinding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class AttackReachTest
{
	private final GamePathfinder pathfinder = new GamePathfinder();

	private static ArrayCollisionGrid open(int w, int h)
	{
		return new ArrayCollisionGrid(new int[w][h]);
	}

	@Test
	public void meleeRangeIsAdjacency()
	{
		CollisionGrid g = open(30, 30);
		PathTarget npc = PathTarget.actor(20, 10, 1);
		PathResult route = pathfinder.findPath(g, 10, 10, npc);
		PathResult cut = AttackReach.apply(g, route, npc, AttackReach.MELEE_RANGE);
		assertEquals(9, cut.length());
		assertEquals(19, cut.getEndX());
	}

	@Test
	public void halberdStopsTwoTilesAway()
	{
		CollisionGrid g = open(30, 30);
		PathTarget npc = PathTarget.actor(20, 10, 1);
		PathResult route = pathfinder.findPath(g, 10, 10, npc);
		PathResult cut = AttackReach.apply(g, route, npc, 2);
		assertTrue(cut.isExact());
		assertEquals(8, cut.length());
		assertEquals(18, cut.getEndX());
		assertEquals(10, cut.getEndY());
	}

	@Test
	public void rangedStopsAtRangeWithLineOfSight()
	{
		CollisionGrid g = open(40, 40);
		PathTarget npc = PathTarget.actor(30, 10, 1);
		PathResult route = pathfinder.findPath(g, 10, 10, npc);
		PathResult cut = AttackReach.apply(g, route, npc, 7);
		assertEquals(13, cut.length());
		assertEquals(23, cut.getEndX());
		// Already in range: zero steps.
		PathResult near = AttackReach.apply(g, pathfinder.findPath(g, 25, 10, npc), npc, 7);
		assertTrue(near.isExact());
		assertEquals(0, near.length());
	}

	@Test
	public void rangedKeepsWalkingUntilSightIsClear()
	{
		int[][] f = new int[40][40];
		// A sight-blocking wall column at x=22 from y=5..15 with no gap for sight but passable for movement? Make it both.
		for (int y = 5; y <= 15; y++)
		{
			f[22][y] |= LineOfSight.BLOCK_LOS_FULL | Traversal.BLOCK_MOVEMENT_OBJECT;
		}
		CollisionGrid g = new ArrayCollisionGrid(f);
		PathTarget npc = PathTarget.actor(30, 10, 1);
		PathResult route = pathfinder.findPath(g, 10, 10, npc);
		PathResult cut = AttackReach.apply(g, route, npc, 7);
		assertTrue(cut.isExact());
		// The first in-range tile must also see the NPC: it is on the far side of the wall.
		assertTrue(LineOfSight.toFootprint(g, cut.getEndX(), cut.getEndY(), npc));
		assertTrue(npc.distance(cut.getEndX(), cut.getEndY()) <= 7);
		assertTrue(cut.getEndX() > 22 || cut.getEndY() > 15 || cut.getEndY() < 5);
	}

	@Test
	public void diagonalAdjacencyCountsForHalberdNotMelee()
	{
		CollisionGrid g = open(10, 10);
		PathTarget npc = PathTarget.actor(5, 5, 1);
		assertFalse(AttackReach.inRange(g, 4, 4, npc, 1));
		assertTrue(AttackReach.inRange(g, 4, 4, npc, 2));
	}

	@Test
	public void bigTargetDistanceIsToFootprint()
	{
		CollisionGrid g = open(30, 30);
		PathTarget boss = PathTarget.actor(20, 10, 3); // 20..22
		assertTrue(AttackReach.inRange(g, 13, 11, boss, 7));
		assertFalse(AttackReach.inRange(g, 12, 11, boss, 7));
	}

	@Test
	public void unreachableRouteIsLeftAlone()
	{
		CollisionGrid g = open(10, 10);
		PathResult none = PathResult.notFound(0, 0, 9, 9);
		assertFalse(AttackReach.apply(g, none, PathTarget.actor(9, 9, 1), 7).isFound());
	}
}
