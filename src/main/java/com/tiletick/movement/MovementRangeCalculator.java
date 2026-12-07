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
package com.tiletick.movement;

import com.tiletick.pathfinding.CollisionGrid;
import com.tiletick.pathfinding.Traversal;

/**
 * Collision-aware breadth-first flood from the player's tile, labelling each
 * tile with the number of run ticks needed to reach it. Uses the same
 * {@link Traversal} rules as the pathfinder, so a tile is "in range" only if
 * the game would actually let the player walk there in that many ticks.
 */
public final class MovementRangeCalculator
{
	public static final int MAX_SUPPORTED_TICKS = 10;

	private MovementRangeCalculator()
	{
	}

	public static MovementRange compute(CollisionGrid grid, int originX, int originY, int maxTicks)
	{
		int ticks = Math.max(1, Math.min(MAX_SUPPORTED_TICKS, maxTicks));
		int maxSteps = ticks * TickCalculator.RUN_TILES_PER_TICK;
		int span = maxSteps * 2 + 1;
		int minX = originX - maxSteps;
		int minY = originY - maxSteps;
		byte[][] tiers = new byte[span][span];
		tiers[maxSteps][maxSteps] = MovementRange.ORIGIN;

		int capacity = span * span;
		int[] frontierX = new int[capacity];
		int[] frontierY = new int[capacity];
		int[] nextX = new int[capacity];
		int[] nextY = new int[capacity];
		int frontierSize = 1;
		frontierX[0] = originX;
		frontierY[0] = originY;

		for (int step = 1; step <= maxSteps && frontierSize > 0; step++)
		{
			byte tier = (byte) ((step + TickCalculator.RUN_TILES_PER_TICK - 1) / TickCalculator.RUN_TILES_PER_TICK);
			int nextSize = 0;
			for (int i = 0; i < frontierSize; i++)
			{
				int x = frontierX[i];
				int y = frontierY[i];
				for (int dir = 0; dir < Traversal.DIRECTION_COUNT; dir++)
				{
					int nx = x + Traversal.DX[dir];
					int ny = y + Traversal.DY[dir];
					int lx = nx - minX;
					int ly = ny - minY;
					if (tiers[lx][ly] != MovementRange.UNREACHED)
					{
						continue;
					}
					if (!Traversal.canStep(grid, x, y, dir))
					{
						continue;
					}
					tiers[lx][ly] = tier;
					nextX[nextSize] = nx;
					nextY[nextSize] = ny;
					nextSize++;
				}
			}
			int[] swapX = frontierX;
			int[] swapY = frontierY;
			frontierX = nextX;
			frontierY = nextY;
			nextX = swapX;
			nextY = swapY;
			frontierSize = nextSize;
		}

		return new MovementRange(originX, originY, ticks, minX, minY, tiers);
	}
}
