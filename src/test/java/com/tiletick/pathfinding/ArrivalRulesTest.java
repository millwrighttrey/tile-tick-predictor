package com.tiletick.pathfinding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ArrivalRulesTest
{
	private static int config(int shape, int rotation)
	{
		return shape | (rotation << 6);
	}

	@Test
	public void plainTileOnlyArrivesOnTop()
	{
		CollisionGrid g = GridFixture.open(10, 10);
		PathTarget t = PathTarget.tile(5, 5);
		assertTrue(t.arrived(g, 5, 5));
		assertFalse(t.arrived(g, 4, 5));
		assertFalse(t.arrived(g, 6, 6));
	}

	@Test
	public void actorArrivesCardinallyAdjacentOnly()
	{
		CollisionGrid g = GridFixture.open(10, 10);
		PathTarget npc = PathTarget.actor(5, 5, 1);
		assertTrue(npc.arrived(g, 4, 5));
		assertTrue(npc.arrived(g, 6, 5));
		assertTrue(npc.arrived(g, 5, 4));
		assertTrue(npc.arrived(g, 5, 6));
		assertFalse("diagonal is not adjacent for interaction", npc.arrived(g, 4, 4));
		assertFalse("standing on the actor is not arrival", npc.arrived(g, 5, 5));
	}

	@Test
	public void bigActorAdjacencyFollowsFootprint()
	{
		CollisionGrid g = GridFixture.open(20, 20);
		PathTarget boss = PathTarget.actor(5, 5, 3); // occupies 5..7
		assertTrue(boss.arrived(g, 4, 6));
		assertTrue(boss.arrived(g, 8, 7));
		assertTrue(boss.arrived(g, 6, 4));
		assertTrue(boss.arrived(g, 7, 8));
		assertFalse(boss.arrived(g, 4, 8));
		assertFalse(boss.arrived(g, 9, 5));
	}

	@Test
	public void wallBetweenPlayerAndObjectBlocksInteraction()
	{
		// Wall on the EAST edge of (4,5): standing there you cannot use an object at (5,5).
		CollisionGrid g = GridFixture.parse(
			"..........",
			"..........",
			"..........",
			"..........",
			"....|.....",
			"..........",
			"..........",
			"..........",
			"..........",
			"..........");
		PathTarget obj = PathTarget.object(5, 5, 1, 1, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), 0);
		assertFalse(obj.arrived(g, 4, 5));
		assertTrue(obj.arrived(g, 6, 5));
		assertTrue(obj.arrived(g, 5, 4));
	}

	@Test
	public void objectSideMaskForbidsSides()
	{
		CollisionGrid g = GridFixture.open(10, 10);
		// Bank booth style: only usable from the south.
		int mask = ArrivalRules.SIDE_NORTH | ArrivalRules.SIDE_EAST | ArrivalRules.SIDE_WEST;
		PathTarget booth = PathTarget.object(5, 5, 1, 1, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), mask);
		assertTrue(booth.arrived(g, 5, 4));
		assertFalse(booth.arrived(g, 5, 6));
		assertFalse(booth.arrived(g, 4, 5));
		assertFalse(booth.arrived(g, 6, 5));
	}

	@Test
	public void sideMaskRotates()
	{
		int north = ArrivalRules.SIDE_NORTH;
		assertEquals(ArrivalRules.SIDE_NORTH, ArrivalRules.rotateSideMask(north, 0));
		assertEquals(ArrivalRules.SIDE_EAST, ArrivalRules.rotateSideMask(north, 1));
		assertEquals(ArrivalRules.SIDE_SOUTH, ArrivalRules.rotateSideMask(north, 2));
		assertEquals(ArrivalRules.SIDE_WEST, ArrivalRules.rotateSideMask(north, 3));
		// Two adjacent sides rotate together and wrap.
		int northWest = ArrivalRules.SIDE_NORTH | ArrivalRules.SIDE_WEST;
		assertEquals(ArrivalRules.SIDE_NORTH | ArrivalRules.SIDE_EAST, ArrivalRules.rotateSideMask(northWest, 1));
	}

	@Test
	public void straightWallReachableFromFarSideAndEnds()
	{
		CollisionGrid g = GridFixture.open(10, 10);
		// Rotation 0: wall on the west edge of (5,5).
		PathTarget door = PathTarget.object(5, 5, 1, 1, config(ArrivalRules.SHAPE_STRAIGHT_WALL, 0), 0);
		assertTrue("standing on the wall's own tile", door.arrived(g, 5, 5));
		assertTrue("far side", door.arrived(g, 4, 5));
		assertTrue("north end", door.arrived(g, 5, 6));
		assertTrue("south end", door.arrived(g, 5, 4));
		assertFalse(door.arrived(g, 6, 5));
		// Rotation 1: wall on the north edge.
		PathTarget north = PathTarget.object(5, 5, 1, 1, config(ArrivalRules.SHAPE_STRAIGHT_WALL, 1), 0);
		assertTrue(north.arrived(g, 5, 6));
		assertTrue(north.arrived(g, 4, 5));
		assertTrue(north.arrived(g, 6, 5));
		assertFalse(north.arrived(g, 5, 4));
	}

	@Test
	public void lWallReachableFromFourNeighbours()
	{
		CollisionGrid g = GridFixture.open(10, 10);
		PathTarget corner = PathTarget.object(5, 5, 1, 1, config(ArrivalRules.SHAPE_L_WALL, 0), 0);
		assertTrue(corner.arrived(g, 4, 5));
		assertTrue(corner.arrived(g, 5, 6));
		assertTrue(corner.arrived(g, 6, 5));
		assertTrue(corner.arrived(g, 5, 4));
		assertFalse(corner.arrived(g, 4, 4));
	}

	@Test
	public void diagonalWallDecorationHasTwoOpenSides()
	{
		CollisionGrid g = GridFixture.open(10, 10);
		PathTarget deco = PathTarget.object(5, 5, 1, 1, config(ArrivalRules.SHAPE_DIAGONAL_WALL_DECORATION_OFFSET, 0), 0);
		assertTrue(deco.arrived(g, 6, 5));
		assertTrue(deco.arrived(g, 5, 4));
		assertFalse(deco.arrived(g, 4, 5));
		assertFalse(deco.arrived(g, 5, 6));
	}

	@Test
	public void distanceToFootprint()
	{
		PathTarget big = PathTarget.object(5, 5, 2, 2, config(ArrivalRules.SHAPE_CENTREPIECE_STRAIGHT, 0), 0);
		assertEquals(0, big.distance(6, 6));
		assertEquals(1, big.distance(4, 5));
		assertEquals(1, big.distance(7, 7));
		assertEquals(3, big.distance(2, 9));
		assertEquals(9 + 9, big.squaredDistance(2, 9));
	}
}
