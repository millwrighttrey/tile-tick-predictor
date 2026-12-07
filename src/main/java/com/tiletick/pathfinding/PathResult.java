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

import lombok.Value;

/**
 * Immutable result of one pathfinding query, in scene coordinates.
 *
 * <p>Three outcomes are possible and are reported separately rather than as a
 * single boolean, because the game behaves differently in each:
 * <ul>
 *   <li>{@link #isExact()} - the requested tile is reached.</li>
 *   <li>{@link #isFound()} but not exact - the requested tile is not reachable,
 *       and the game will instead walk the player to the nearest reachable tile
 *       ({@link #getEndX()}, {@link #getEndY()}), exactly as a real click would.</li>
 *   <li>not found - nothing near the target is reachable; a click would do nothing.</li>
 * </ul>
 *
 * <p>{@link #getPathX()} / {@link #getPathY()} hold every tile the player will
 * step on, in order, excluding the start tile. When the route has more corner
 * checkpoints than the client can send (25), the arrays are cut at the last
 * sent checkpoint and {@link #isTruncated()} is set; the player really does
 * stop there in game.
 */
@Value
public class PathResult
{
	/** Maximum number of corner checkpoints the client sends to the server per walk request. */
	public static final int MAX_CHECKPOINTS = 25;

	boolean found;
	boolean exact;
	int startX;
	int startY;
	int targetX;
	int targetY;
	int endX;
	int endY;
	/** Tiles stepped on, in order, start excluded. Empty when already at the end tile. */
	int[] pathX;
	int[] pathY;
	/** Number of corner checkpoints on the full route (before truncation). */
	int checkpointCount;
	/** Length of the untruncated route in steps. */
	int fullLength;
	boolean truncated;

	public static PathResult notFound(int startX, int startY, int targetX, int targetY)
	{
		return new PathResult(false, false, startX, startY, targetX, targetY, startX, startY,
			new int[0], new int[0], 0, 0, false);
	}

	/** Number of tile steps the player will actually take. */
	public int length()
	{
		return pathX.length;
	}

	/** Chebyshev distance from the walked endpoint to the requested target. */
	public int endDistanceToTarget()
	{
		return Math.max(Math.abs(endX - targetX), Math.abs(endY - targetY));
	}
}
