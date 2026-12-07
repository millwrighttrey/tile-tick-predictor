/*
 * Copyright (c) 2026, Tile Tick Predictor contributors
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.tiletick.pathfinding;

/**
 * The game's projectile line-of-sight test between two tiles, on a
 * {@link CollisionGrid}. A Bresenham-style walk along the major axis that
 * checks the line-of-sight flags (walls, large objects) of each tile entered.
 *
 * <p>Ported from the algorithm RuneLite exposes as
 * {@code WorldArea.hasLineOfSightTo} so it can run on synthetic grids in tests.
 */
public final class LineOfSight
{
	public static final int BLOCK_LOS_NORTH = Traversal.BLOCK_MOVEMENT_NORTH << 9; // 0x400
	public static final int BLOCK_LOS_EAST = Traversal.BLOCK_MOVEMENT_EAST << 9;   // 0x1000
	public static final int BLOCK_LOS_SOUTH = Traversal.BLOCK_MOVEMENT_SOUTH << 9; // 0x4000
	public static final int BLOCK_LOS_WEST = Traversal.BLOCK_MOVEMENT_WEST << 9;   // 0x10000
	public static final int BLOCK_LOS_FULL = 0x20000;

	private LineOfSight()
	{
	}

	/** Line of sight from one tile to another. */
	public static boolean between(CollisionGrid grid, int fromX, int fromY, int toX, int toY)
	{
		if (fromX == toX && fromY == toY)
		{
			return true;
		}
		int dx = toX - fromX;
		int dy = toY - fromY;
		int dxAbs = Math.abs(dx);
		int dyAbs = Math.abs(dy);

		int xFlags = BLOCK_LOS_FULL | (dx < 0 ? BLOCK_LOS_EAST : BLOCK_LOS_WEST);
		int yFlags = BLOCK_LOS_FULL | (dy < 0 ? BLOCK_LOS_NORTH : BLOCK_LOS_SOUTH);

		if (dxAbs > dyAbs)
		{
			int x = fromX;
			int yBig = fromY << 16;
			int slope = (dy << 16) / dxAbs;
			yBig += 0x8000;
			if (dy < 0)
			{
				yBig--;
			}
			int direction = dx < 0 ? -1 : 1;
			while (x != toX)
			{
				x += direction;
				int y = yBig >>> 16;
				if ((grid.flags(x, y) & xFlags) != 0)
				{
					return false;
				}
				yBig += slope;
				int nextY = yBig >>> 16;
				if (nextY != y && (grid.flags(x, nextY) & yFlags) != 0)
				{
					return false;
				}
			}
		}
		else
		{
			int y = fromY;
			int xBig = fromX << 16;
			int slope = (dx << 16) / dyAbs;
			xBig += 0x8000;
			if (dx < 0)
			{
				xBig--;
			}
			int direction = dy < 0 ? -1 : 1;
			while (y != toY)
			{
				y += direction;
				int x = xBig >>> 16;
				if ((grid.flags(x, y) & yFlags) != 0)
				{
					return false;
				}
				xBig += slope;
				int nextX = xBig >>> 16;
				if (nextX != x && (grid.flags(nextX, y) & xFlags) != 0)
				{
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * Line of sight from a tile to any edge tile of a footprint. Enough for a
	 * 1x1 attacker: the game accepts sight to any visible edge of the target.
	 */
	public static boolean toFootprint(CollisionGrid grid, int fromX, int fromY, PathTarget target)
	{
		int minX = target.getX();
		int minY = target.getY();
		int maxX = target.maxX();
		int maxY = target.maxY();
		for (int x = minX; x <= maxX; x++)
		{
			for (int y = minY; y <= maxY; y++)
			{
				boolean edge = x == minX || x == maxX || y == minY || y == maxY;
				if (!edge)
				{
					continue;
				}
				if (between(grid, fromX, fromY, x, y))
				{
					return true;
				}
			}
		}
		return false;
	}
}
