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

/**
 * Result of a movement-range query: for every tile within reach, the number of
 * run ticks needed to arrive there (1..maxTicks). Coordinates are scene tiles.
 */
public final class MovementRange
{
	public static final byte UNREACHED = 0;
	public static final byte ORIGIN = -1;

	private final int originX;
	private final int originY;
	private final int maxTicks;
	private final int minX;
	private final int minY;
	private final byte[][] tiers;

	MovementRange(int originX, int originY, int maxTicks, int minX, int minY, byte[][] tiers)
	{
		this.originX = originX;
		this.originY = originY;
		this.maxTicks = maxTicks;
		this.minX = minX;
		this.minY = minY;
		this.tiers = tiers;
	}

	public int getOriginX()
	{
		return originX;
	}

	public int getOriginY()
	{
		return originY;
	}

	public int getMaxTicks()
	{
		return maxTicks;
	}

	/** Lowest scene x covered by {@link #tierAt(int, int)} without being {@link #UNREACHED}. */
	public int getMinX()
	{
		return minX;
	}

	public int getMinY()
	{
		return minY;
	}

	public int getSpan()
	{
		return tiers.length;
	}

	/**
	 * @return run ticks to reach the tile (1..maxTicks), {@link #ORIGIN} for the
	 * player's own tile, or {@link #UNREACHED}.
	 */
	public byte tierAt(int sceneX, int sceneY)
	{
		int lx = sceneX - minX;
		int ly = sceneY - minY;
		if (lx < 0 || ly < 0 || lx >= tiers.length || ly >= tiers.length)
		{
			return UNREACHED;
		}
		return tiers[lx][ly];
	}
}
