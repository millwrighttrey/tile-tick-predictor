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
import lombok.With;

/**
 * What a walk request is aimed at, in scene coordinates: a single tile, an
 * actor's footprint, or an object with a shape and rotation. The shape decides
 * where the player must stand for the game to consider the destination reached
 * (see {@link ArrivalRules}).
 */
@Value
@With
public class PathTarget
{
	/** No object: the player must stand inside the rectangle (a plain tile or a ground item). */
	public static final int SHAPE_NONE = -1;
	/** An NPC or player: the player must stand cardinally adjacent to the footprint. */
	public static final int SHAPE_ACTOR = -2;

	/** South-west corner of the footprint. */
	int x;
	int y;
	int sizeX;
	int sizeY;
	/** Object shape (0-22), {@link #SHAPE_NONE} or {@link #SHAPE_ACTOR}. */
	int shape;
	/** Object rotation 0-3. */
	int rotation;
	/**
	 * For centrepiece / ground-decoration objects, which sides cannot be
	 * interacted from, already rotated. Bits: 0x1 north, 0x2 east, 0x4 south, 0x8 west.
	 */
	int blockingFlags;

	public static PathTarget tile(int x, int y)
	{
		return new PathTarget(x, y, 1, 1, SHAPE_NONE, 0, 0);
	}

	public static PathTarget actor(int x, int y, int size)
	{
		return new PathTarget(x, y, size, size, SHAPE_ACTOR, 0, 0);
	}

	/**
	 * @param config the object's packed config as RuneLite exposes it: bits 0-4 shape, bits 6-7 rotation
	 * @param rotatedBlockingFlags object side mask for shapes 10, 11 and 22, already rotated; 0 otherwise
	 */
	public static PathTarget object(int x, int y, int sizeX, int sizeY, int config, int rotatedBlockingFlags)
	{
		int shape = config & 0x1F;
		int rotation = (config >>> 6) & 0x3;
		return new PathTarget(x, y, sizeX, sizeY, shape, rotation, rotatedBlockingFlags);
	}

	public boolean isPlainTile()
	{
		return shape == SHAPE_NONE && sizeX == 1 && sizeY == 1;
	}

	public boolean isActor()
	{
		return shape == SHAPE_ACTOR;
	}

	public int maxX()
	{
		return x + sizeX - 1;
	}

	public int maxY()
	{
		return y + sizeY - 1;
	}

	public boolean contains(int px, int py)
	{
		return px >= x && px <= maxX() && py >= y && py <= maxY();
	}

	/** True when a player standing on (px, py) has reached this target. */
	public boolean arrived(CollisionGrid grid, int px, int py)
	{
		return ArrivalRules.hasArrived(grid, px, py, this);
	}

	/** Squared axis distance from a tile to the footprint rectangle; 0 inside. */
	public int squaredDistance(int px, int py)
	{
		int dx = 0;
		if (px < x)
		{
			dx = x - px;
		}
		else if (px > maxX())
		{
			dx = px - maxX();
		}
		int dy = 0;
		if (py < y)
		{
			dy = y - py;
		}
		else if (py > maxY())
		{
			dy = py - maxY();
		}
		return dx * dx + dy * dy;
	}

	/** Chebyshev distance from a tile to the footprint rectangle; 0 inside. */
	public int distance(int px, int py)
	{
		int dx = px < x ? x - px : (px > maxX() ? px - maxX() : 0);
		int dy = py < y ? y - py : (py > maxY() ? py - maxY() : 0);
		return Math.max(dx, dy);
	}
}
