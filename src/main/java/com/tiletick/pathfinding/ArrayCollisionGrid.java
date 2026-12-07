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
 * {@link CollisionGrid} backed by a plain {@code int[x][y]} array. This is the
 * adapter used for the live scene (wrapping the array returned by
 * {@code CollisionData.getFlags()}) and for synthetic grids in tests.
 *
 * <p>The array is not copied; the grid reflects whatever the client writes
 * into it. Callers that need a stable snapshot must copy first.
 */
public final class ArrayCollisionGrid implements CollisionGrid
{
	private final int[][] flags;
	private final int width;
	private final int height;

	public ArrayCollisionGrid(int[][] flags)
	{
		this.flags = flags;
		this.width = flags.length;
		this.height = width == 0 ? 0 : flags[0].length;
	}

	@Override
	public int width()
	{
		return width;
	}

	@Override
	public int height()
	{
		return height;
	}

	@Override
	public int flags(int x, int y)
	{
		if (x < 0 || y < 0 || x >= width || y >= height)
		{
			return OUT_OF_BOUNDS;
		}
		return flags[x][y];
	}
}
