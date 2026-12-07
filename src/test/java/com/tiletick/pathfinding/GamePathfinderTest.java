package com.tiletick.pathfinding;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GamePathfinderTest
{
	private final GamePathfinder pathfinder = new GamePathfinder();

	@Test
	public void straightEastRoute()
	{
		CollisionGrid grid = GridFixture.open(20, 20);
		PathResult r = pathfinder.findPath(grid, 2, 5, 9, 5);
		assertTrue(r.isFound());
		assertTrue(r.isExact());
		assertEquals(7, r.length());
		assertEquals(9, r.getEndX());
		assertEquals(5, r.getEndY());
		assertArrayEquals(new int[]{3, 4, 5, 6, 7, 8, 9}, r.getPathX());
		assertEquals(1, r.getCheckpointCount());
		assertFalse(r.isTruncated());
	}

	@Test
	public void diagonalRouteCountsOneStepPerTile()
	{
		CollisionGrid grid = GridFixture.open(20, 20);
		PathResult r = pathfinder.findPath(grid, 2, 2, 8, 8);
		assertTrue(r.isExact());
		assertEquals(6, r.length());
		for (int i = 0; i < 6; i++)
		{
			assertEquals(3 + i, r.getPathX()[i]);
			assertEquals(3 + i, r.getPathY()[i]);
		}
	}

	@Test
	public void knightMoveIsChebyshevDistance()
	{
		CollisionGrid grid = GridFixture.open(20, 20);
		PathResult r = pathfinder.findPath(grid, 5, 5, 10, 7);
		assertEquals(5, r.length());
	}

	@Test
	public void samTileIsZeroSteps()
	{
		CollisionGrid grid = GridFixture.open(10, 10);
		PathResult r = pathfinder.findPath(grid, 4, 4, 4, 4);
		assertTrue(r.isExact());
		assertEquals(0, r.length());
	}

	@Test
	public void routesAroundWall()
	{
		// Player at x=1, target at x=5 on the same row; a wall column with one gap at the top.
		CollisionGrid grid = GridFixture.parse(
			".......",
			"...#...",
			"...#...",
			"...#...",
			"...#...",
			"...#...",
			"...#...");
		// Row 3 from top -> y = 3. Player at x=0, target at x=6.
		PathResult r = pathfinder.findPath(grid, 0, 3, 6, 3);
		assertTrue(r.isExact());
		// The gap tile (3,6) can only be entered and left cardinally, because the diagonal
		// steps around it would cut the corner of the blocked (3,5). That gives
		// 3 steps to (2,6), 2 across the gap, 3 down to the target = 8.
		assertEquals(8, r.length());
		for (int i = 0; i < r.length(); i++)
		{
			assertTrue("stepped onto wall", Traversal.isStandable(grid, r.getPathX()[i], r.getPathY()[i]));
		}
	}

	@Test
	public void cannotCutCornerOfBlockedTile()
	{
		// Diagonal from (0,0) to (1,1) is blocked when (1,0) or (0,1) is blocked.
		CollisionGrid grid = GridFixture.parse(
			"..",
			"#.");
		// Rows north->south: row0 is y=1 "..", row1 is y=0 "#." -> (0,0) is '#'.
		// Start at (1,0), target (0,1): adjacent cardinal (0,0) blocked -> no diagonal.
		PathResult r = pathfinder.findPath(grid, 1, 0, 0, 1);
		assertTrue(r.isExact());
		assertEquals(2, r.length());
	}

	@Test
	public void thinWallBlocksCardinalAndDiagonalCrossing()
	{
		// '|' = wall on east edge of column 2 for every row: nothing crosses from x<=2 to x>=3.
		CollisionGrid grid = GridFixture.parse(
			"..|..",
			"..|..",
			"..|..");
		PathResult r = pathfinder.findPath(grid, 0, 1, 4, 1);
		assertFalse("wall must be impassable", r.isExact());
		assertTrue("game walks to nearest reachable tile", r.isFound());
		// Nearest tiles to (4,1) on our side are (2,*); the fallback picks (2,1) - squared distance 4.
		assertEquals(2, r.getEndX());
		assertEquals(1, r.getEndY());
		assertEquals(2, r.endDistanceToTarget());
	}

	@Test
	public void northWallWithDoorGap()
	{
		// Wall along north edge of row y=1 except a door at x=3.
		CollisionGrid grid = GridFixture.parse(
			".......",
			"---.---",
			".......");
		PathResult r = pathfinder.findPath(grid, 0, 0, 6, 2);
		assertTrue(r.isExact());
		// The only crossing is the vertical step (3,1)->(3,2); diagonals into (3,2) are refused
		// because their cardinal components cross the wall. That forced step makes the route
		// one longer than the Chebyshev distance of 6.
		boolean passedGap = false;
		for (int i = 0; i < r.length(); i++)
		{
			if (r.getPathX()[i] == 3 && r.getPathY()[i] == 1)
			{
				passedGap = true;
			}
		}
		assertTrue("route must pass through the gap tile", passedGap);
		assertEquals(7, r.length());
	}

	@Test
	public void narrowCorridor()
	{
		CollisionGrid grid = GridFixture.parse(
			"#########",
			"#.......#",
			"#.#####.#",
			"#.#...#.#",
			"#.#.#.#.#",
			"#.#.#.#.#",
			"#...#...#",
			"#########");
		// Start bottom-left interior (1,1); target bottom-right interior (7,1), separated by '#' at (4,1).
		PathResult r = pathfinder.findPath(grid, 1, 1, 7, 1);
		assertTrue(r.isExact());
		for (int i = 0; i < r.length(); i++)
		{
			assertTrue(Traversal.isStandable(grid, r.getPathX()[i], r.getPathY()[i]));
		}
		// Shortest route threads the inner corridors: (2,1) (3,1) (3,2) (3,3) (3,4) (4,4) (5,4)
		// (5,3) (5,2) (5,1) (6,1) (7,1). No diagonal shortcut is legal because every corner has a
		// blocked tile beside it. The outer ring would be 16 steps.
		assertEquals(12, r.length());
		assertTrue(r.getCheckpointCount() >= 3);
	}

	@Test
	public void fullyEnclosedTargetFallsBackToNearest()
	{
		CollisionGrid grid = GridFixture.parse(
			"........",
			"..####..",
			"..#..#..",
			"..#..#..",
			"..####..",
			"........");
		// Target (3,2) is inside the box. Player at (0,0).
		PathResult r = pathfinder.findPath(grid, 0, 0, 3, 2);
		assertTrue(r.isFound());
		assertFalse(r.isExact());
		assertTrue(Traversal.isStandable(grid, r.getEndX(), r.getEndY()));
		// Nearest open tiles to (3,2): (3,0)? dist^2=4; (1,2) dist^2=4; (3,5)? dist^2=9. Tie between
		// squared-distance-4 candidates breaks on shorter path: (1,2) is 2 steps, (3,0) is 3 steps.
		assertEquals(1, r.getEndX());
		assertEquals(2, r.getEndY());
	}

	@Test
	public void playerSealedInReportsNotFoundForFarTarget()
	{
		CollisionGrid grid = GridFixture.parse(
			"............................",
			".###........................",
			".#.#........................",
			".###........................",
			"............................");
		// Player sealed at (2,2); target far away (25,0) is more than 10 tiles from any visited tile.
		PathResult r = pathfinder.findPath(grid, 2, 2, 25, 0);
		assertFalse(r.isFound());
		assertEquals(0, r.length());
	}

	@Test
	public void outOfGridTargetIsUnreachableButNearestEdgeChosen()
	{
		CollisionGrid grid = GridFixture.open(10, 10);
		PathResult r = pathfinder.findPath(grid, 5, 5, 14, 5);
		assertTrue(r.isFound());
		assertFalse(r.isExact());
		assertEquals(9, r.getEndX());
	}

	@Test
	public void checkpointCapTruncatesZigZagRoute()
	{
		// Build a long zig-zag with more than 25 corners: alternating horizontal walls.
		int width = 60;
		int height = 10;
		int[][] flags = new int[width][height];
		// Vertical barriers every 2 columns, alternating gap at top / bottom.
		for (int x = 2; x < width - 1; x += 2)
		{
			boolean gapTop = (x / 2) % 2 == 0;
			for (int y = 0; y < height; y++)
			{
				boolean isGap = gapTop ? y == height - 1 : y == 0;
				if (!isGap)
				{
					flags[x][y] |= Traversal.BLOCK_MOVEMENT_OBJECT;
				}
			}
		}
		CollisionGrid grid = new ArrayCollisionGrid(flags);
		PathResult r = pathfinder.findPath(grid, 0, 0, width - 1, 0);
		assertTrue(r.isFound());
		assertTrue("expected more than 25 corners, got " + r.getCheckpointCount(),
			r.getCheckpointCount() > PathResult.MAX_CHECKPOINTS);
		assertTrue(r.isTruncated());
		assertFalse(r.isExact());
		assertTrue(r.length() < r.getFullLength());
		assertTrue(r.length() > 0);
	}

	@Test
	public void tieBreakFollowsGameExpansionOrder()
	{
		// Two equally short routes exist; the game expands W first, so a target to the
		// north-west with a wide-open field is reached via diagonal moves, never a detour.
		CollisionGrid grid = GridFixture.open(30, 30);
		PathResult r = pathfinder.findPath(grid, 15, 15, 10, 18);
		assertEquals(5, r.length());
		// Game BFS: diagonal steps are expanded last, so the found route goes west first
		// along the row then finishes diagonally. First step must be west.
		assertEquals(14, r.getPathX()[0]);
		assertEquals(15, r.getPathY()[0]);
	}

	@Test
	public void reusableAcrossQueries()
	{
		CollisionGrid grid = GridFixture.open(40, 40);
		PathResult a = pathfinder.findPath(grid, 1, 1, 30, 30);
		PathResult b = pathfinder.findPath(grid, 30, 30, 1, 1);
		assertEquals(29, a.length());
		assertEquals(29, b.length());
		assertEquals(1, b.getEndX());
	}
}
