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

import java.util.Arrays;

/**
 * Breadth-first pathfinder that reproduces the game client's walk-to-tile
 * algorithm for a 1x1 player:
 *
 * <ul>
 *   <li>Search window of 128x128 tiles centred on the start tile.</li>
 *   <li>Neighbours expanded in the order W, E, S, N, SW, SE, NW, NE, so ties
 *       between equally short routes resolve the way the game resolves them.</li>
 *   <li>If the target is unreachable, the nearest visited tile within a 21x21
 *       square around the target is chosen instead (closest by squared axis
 *       distance, ties broken by shorter path), matching the "walk as close as
 *       you can" behaviour of a real click.</li>
 *   <li>The route is split into corner checkpoints and cut after the 25th,
 *       which is as many as the client sends to the server.</li>
 * </ul>
 *
 * <p>Instances reuse their scratch arrays and are therefore not thread safe.
 * Use one instance per thread (the plugin uses one, on the client thread).
 *
 * <p>Independently implemented from a reading of the deobfuscated client
 * algorithm as exposed by the Path Marker plugin (BSD-2); see RESOURCE_SOURCES.md.
 */
public final class GamePathfinder
{
	public static final int SEARCH_SIZE = 128;
	private static final int SEARCH_HALF = SEARCH_SIZE / 2;
	private static final int QUEUE_SIZE = SEARCH_SIZE * SEARCH_SIZE;
	private static final int QUEUE_MASK = QUEUE_SIZE - 1;
	/** Distance beyond which the client's nearest-tile fallback ignores a visited tile. */
	private static final int FALLBACK_MAX_DISTANCE = 100;
	private static final int FALLBACK_RANGE = 10;
	private static final int START_CODE = 99;

	// Indexed by [searchX][searchY]; search coords = scene coords - start + SEARCH_HALF.
	private final int[][] cameFrom = new int[SEARCH_SIZE][SEARCH_SIZE];
	private final int[][] distance = new int[SEARCH_SIZE][SEARCH_SIZE];
	private final int[] queueX = new int[QUEUE_SIZE];
	private final int[] queueY = new int[QUEUE_SIZE];

	/**
	 * Finds the route a walk click on (targetX, targetY) would produce for a
	 * player standing on (startX, startY). All coordinates are scene tiles on
	 * the plane described by {@code grid}.
	 */
	public PathResult findPath(CollisionGrid grid, int startX, int startY, int targetX, int targetY)
	{
		return findPath(grid, startX, startY, PathTarget.tile(targetX, targetY));
	}

	/**
	 * Finds the route the game would walk to interact with {@code target}: the
	 * search stops on the first tile that satisfies the target's arrival rule
	 * (standing on a tile, next to an actor, or on a usable side of an object).
	 */
	public PathResult findPath(CollisionGrid grid, int startX, int startY, PathTarget target)
	{
		int targetX = target.getX();
		int targetY = target.getY();
		if (target.arrived(grid, startX, startY))
		{
			return new PathResult(true, true, startX, startY, targetX, targetY, startX, startY,
				new int[0], new int[0], 0, 0, false);
		}

		for (int[] row : cameFrom)
		{
			Arrays.fill(row, 0);
		}
		for (int[] row : distance)
		{
			Arrays.fill(row, Integer.MAX_VALUE);
		}

		cameFrom[SEARCH_HALF][SEARCH_HALF] = START_CODE;
		distance[SEARCH_HALF][SEARCH_HALF] = 0;
		queueX[0] = startX;
		queueY[0] = startY;
		int head = 0;
		int tail = 1;

		boolean reached = false;
		int curX = startX;
		int curY = startY;

		while (head != tail)
		{
			curX = queueX[head];
			curY = queueY[head];
			head = (head + 1) & QUEUE_MASK;

			if (target.arrived(grid, curX, curY))
			{
				reached = true;
				break;
			}

			int sx = curX - startX + SEARCH_HALF;
			int sy = curY - startY + SEARCH_HALF;
			int nextDistance = distance[sx][sy] + 1;

			for (int dir = 0; dir < Traversal.DIRECTION_COUNT; dir++)
			{
				int nx = sx + Traversal.DX[dir];
				int ny = sy + Traversal.DY[dir];
				if (nx < 0 || ny < 0 || nx >= SEARCH_SIZE || ny >= SEARCH_SIZE)
				{
					continue;
				}
				if (cameFrom[nx][ny] != 0)
				{
					continue;
				}
				if (!Traversal.canStep(grid, curX, curY, dir))
				{
					continue;
				}
				cameFrom[nx][ny] = Traversal.DIRECTION_CODE[dir];
				distance[nx][ny] = nextDistance;
				queueX[tail] = curX + Traversal.DX[dir];
				queueY[tail] = curY + Traversal.DY[dir];
				tail = (tail + 1) & QUEUE_MASK;
			}
		}

		if (!reached)
		{
			int bestMetric = Integer.MAX_VALUE;
			int bestDistance = Integer.MAX_VALUE;
			for (int x = targetX - FALLBACK_RANGE; x <= targetX + FALLBACK_RANGE; x++)
			{
				for (int y = targetY - FALLBACK_RANGE; y <= targetY + FALLBACK_RANGE; y++)
				{
					int sx = x - startX + SEARCH_HALF;
					int sy = y - startY + SEARCH_HALF;
					if (sx < 0 || sy < 0 || sx >= SEARCH_SIZE || sy >= SEARCH_SIZE)
					{
						continue;
					}
					int d = distance[sx][sy];
					if (d >= FALLBACK_MAX_DISTANCE)
					{
						continue;
					}
					int metric = target.squaredDistance(x, y);
					if (metric < bestMetric || (metric == bestMetric && d < bestDistance))
					{
						bestMetric = metric;
						bestDistance = d;
						curX = x;
						curY = y;
					}
				}
			}
			if (bestMetric == Integer.MAX_VALUE)
			{
				return PathResult.notFound(startX, startY, targetX, targetY);
			}
		}

		return buildResult(startX, startY, targetX, targetY, curX, curY, reached);
	}

	private PathResult buildResult(int startX, int startY, int targetX, int targetY, int endX, int endY, boolean exact)
	{
		int endSx = endX - startX + SEARCH_HALF;
		int endSy = endY - startY + SEARCH_HALF;
		int steps = distance[endSx][endSy];
		if (steps == 0)
		{
			// Fallback chose the start tile itself: the game would not move.
			return new PathResult(true, exact, startX, startY, targetX, targetY, startX, startY,
				new int[0], new int[0], 0, 0, false);
		}

		int[] fullX = new int[steps];
		int[] fullY = new int[steps];
		int[] codes = new int[steps];

		int x = endX;
		int y = endY;
		for (int i = steps - 1; i >= 0; i--)
		{
			fullX[i] = x;
			fullY[i] = y;
			int code = cameFrom[x - startX + SEARCH_HALF][y - startY + SEARCH_HALF];
			codes[i] = code;
			if ((code & 2) != 0)
			{
				x++;
			}
			else if ((code & 8) != 0)
			{
				x--;
			}
			if ((code & 1) != 0)
			{
				y++;
			}
			else if ((code & 4) != 0)
			{
				y--;
			}
		}

		// A tile is a checkpoint when the step into it differs from the step out of it,
		// plus the final tile. Only the first MAX_CHECKPOINTS (nearest the start) are sent.
		int checkpoints = 0;
		int cutIndex = steps - 1;
		boolean truncated = false;
		for (int i = 0; i < steps; i++)
		{
			boolean corner = i == steps - 1 || codes[i] != codes[i + 1];
			if (!corner)
			{
				continue;
			}
			checkpoints++;
			if (checkpoints == PathResult.MAX_CHECKPOINTS && i < steps - 1)
			{
				cutIndex = i;
				truncated = true;
			}
		}

		int walked = truncated ? cutIndex + 1 : steps;
		int[] pathX = walked == steps ? fullX : Arrays.copyOf(fullX, walked);
		int[] pathY = walked == steps ? fullY : Arrays.copyOf(fullY, walked);
		int finalX = pathX[walked - 1];
		int finalY = pathY[walked - 1];
		boolean exactAfterCut = exact && !truncated;

		return new PathResult(true, exactAfterCut, startX, startY, targetX, targetY, finalX, finalY,
			pathX, pathY, checkpoints, steps, truncated);
	}
}
