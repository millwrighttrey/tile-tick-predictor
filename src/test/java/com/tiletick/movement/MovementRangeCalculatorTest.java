package com.tiletick.movement;

import static org.junit.Assert.assertEquals;
import com.tiletick.pathfinding.ArrayCollisionGrid;
import com.tiletick.pathfinding.Traversal;
import org.junit.Test;

public class MovementRangeCalculatorTest
{
	@Test
	public void openFieldRingsAreChebyshevBands()
	{
		ArrayCollisionGrid grid = new ArrayCollisionGrid(new int[30][30]);
		MovementRange r = MovementRangeCalculator.compute(grid, 15, 15, 3);
		assertEquals(MovementRange.ORIGIN, r.tierAt(15, 15));
		// 1-2 tiles away -> 1 tick, 3-4 -> 2 ticks, 5-6 -> 3 ticks, 7+ unreached.
		assertEquals(1, r.tierAt(16, 15));
		assertEquals(1, r.tierAt(17, 17));
		assertEquals(2, r.tierAt(18, 15));
		assertEquals(2, r.tierAt(19, 11));
		assertEquals(3, r.tierAt(20, 15));
		assertEquals(3, r.tierAt(21, 21));
		assertEquals(MovementRange.UNREACHED, r.tierAt(22, 15));
	}

	@Test
	public void wallsExtendTheRoute()
	{
		int[][] flags = new int[30][30];
		// Full-height barrier at x=17 except a gap at y=25.
		for (int y = 0; y < 30; y++)
		{
			if (y != 25)
			{
				flags[17][y] |= Traversal.BLOCK_MOVEMENT_OBJECT;
			}
		}
		MovementRange r = MovementRangeCalculator.compute(new ArrayCollisionGrid(flags), 15, 15, 3);
		// Tile just across the barrier is straight-line 3 away but unreachable within 6 steps.
		assertEquals(MovementRange.UNREACHED, r.tierAt(18, 15));
		assertEquals(MovementRange.UNREACHED, r.tierAt(17, 15));
		// Tiles on our side are still ranked by true path length.
		assertEquals(1, r.tierAt(16, 15));
	}

	@Test
	public void clampsTickCount()
	{
		ArrayCollisionGrid grid = new ArrayCollisionGrid(new int[80][80]);
		MovementRange r = MovementRangeCalculator.compute(grid, 40, 40, 99);
		assertEquals(MovementRangeCalculator.MAX_SUPPORTED_TICKS, r.getMaxTicks());
		MovementRange zero = MovementRangeCalculator.compute(grid, 40, 40, 0);
		assertEquals(1, zero.getMaxTicks());
	}
}
