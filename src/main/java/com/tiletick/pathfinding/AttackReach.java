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
 * Cuts a route to an actor at the first tile from which the actor can be
 * attacked. The server walks the player along the route to the target and
 * stops as soon as the player is within attack range with line of sight, so
 * the ticks that matter are those up to that tile, not to adjacency.
 *
 * <p>Range 1 (ordinary melee) means cardinally adjacent, which is exactly the
 * actor arrival rule. Range 2 or more (halberds, ranged, magic) means the
 * Chebyshev distance to the footprint is at most the range and the projectile
 * line is clear.
 */
public final class AttackReach
{
	public static final int MELEE_RANGE = 1;
	public static final int MAX_RANGE = 10;

	private AttackReach()
	{
	}

	/** True when a player on (x, y) can attack the actor from there. */
	public static boolean inRange(CollisionGrid grid, int x, int y, PathTarget actor, int range)
	{
		if (range <= MELEE_RANGE)
		{
			return actor.arrived(grid, x, y);
		}
		if (actor.contains(x, y))
		{
			return false;
		}
		return actor.distance(x, y) <= range && LineOfSight.toFootprint(grid, x, y, actor);
	}

	/**
	 * Shortens {@code route} (a route to {@code actor}) at the first in-range
	 * tile. The start tile counts: if the player can already attack from where
	 * they stand the result is an exact, zero-length route. If no tile on the
	 * route is in range the route is returned unchanged.
	 */
	public static PathResult apply(CollisionGrid grid, PathResult route, PathTarget actor, int range)
	{
		if (!route.isFound() || range <= MELEE_RANGE)
		{
			return route;
		}
		int startX = route.getStartX();
		int startY = route.getStartY();
		if (inRange(grid, startX, startY, actor, range))
		{
			return new PathResult(true, true, startX, startY, route.getTargetX(), route.getTargetY(),
				startX, startY, new int[0], new int[0], 0, 0, false);
		}
		int[] xs = route.getPathX();
		int[] ys = route.getPathY();
		for (int i = 0; i < xs.length; i++)
		{
			if (inRange(grid, xs[i], ys[i], actor, range))
			{
				int len = i + 1;
				if (len == xs.length)
				{
					return route.isExact() ? route
						: new PathResult(true, true, startX, startY, route.getTargetX(), route.getTargetY(),
						xs[i], ys[i], xs, ys, route.getCheckpointCount(), route.getFullLength(), route.isTruncated());
				}
				return new PathResult(true, true, startX, startY, route.getTargetX(), route.getTargetY(),
					xs[i], ys[i], Arrays.copyOf(xs, len), Arrays.copyOf(ys, len),
					route.getCheckpointCount(), len, false);
			}
		}
		return route;
	}
}
