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
 * Read-only view of a single plane of collision flags, indexed by scene
 * coordinates. Implementations must return {@link #OUT_OF_BOUNDS} for any
 * coordinate outside the grid so callers never need their own bounds checks.
 *
 * <p>Flag bit values match {@code net.runelite.api.CollisionDataFlag}; this
 * interface deliberately has no RuneLite dependency so the pathfinder can be
 * unit tested against synthetic grids.
 */
public interface CollisionGrid
{
	/** Every bit set: used for tiles outside the grid. */
	int OUT_OF_BOUNDS = 0xFFFFFFFF;

	int width();

	int height();

	/**
	 * @return the raw collision flags for the tile, or {@link #OUT_OF_BOUNDS}
	 * when the coordinate is outside the grid.
	 */
	int flags(int x, int y);
}
