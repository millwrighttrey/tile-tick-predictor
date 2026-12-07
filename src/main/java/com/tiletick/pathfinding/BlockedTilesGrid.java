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
 * A collision grid with extra tiles marked as fully blocked, used to layer
 * movement-blocking NPCs on top of the scene's static collision map.
 */
public final class BlockedTilesGrid implements CollisionGrid
{
	private final CollisionGrid base;
	private final boolean[][] blocked;

	public BlockedTilesGrid(CollisionGrid base)
	{
		this.base = base;
		this.blocked = new boolean[base.width()][base.height()];
	}

	public void block(int x, int y)
	{
		if (x >= 0 && y >= 0 && x < blocked.length && y < blocked[0].length)
		{
			blocked[x][y] = true;
		}
	}

	@Override
	public int width()
	{
		return base.width();
	}

	@Override
	public int height()
	{
		return base.height();
	}

	@Override
	public int flags(int x, int y)
	{
		int f = base.flags(x, y);
		if (f != OUT_OF_BOUNDS && blocked[x][y])
		{
			f |= Traversal.BLOCK_MOVEMENT_OBJECT;
		}
		return f;
	}
}
