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
 * Converts a route length into server ticks.
 *
 * <p>Movement in OSRS is processed once per 600 ms server tick. Walking
 * advances the player one tile along the route per tick; running advances two
 * tiles per tick, with an odd final tile costing a whole tick on its own. A
 * diagonal step counts as one tile, the same as a cardinal step. Direction
 * changes cost nothing: the server simply follows the checkpoint route.
 *
 * <p>The estimate counts ticks of movement. It does not include the tick in
 * which the click itself is processed, nor the run-energy drain that may force
 * a long run back to walking part way.
 */
public final class TickCalculator
{
	public static final int WALK_TILES_PER_TICK = 1;
	public static final int RUN_TILES_PER_TICK = 2;

	private TickCalculator()
	{
	}

	public static TickEstimate estimate(int steps)
	{
		if (steps < 0)
		{
			throw new IllegalArgumentException("steps must be >= 0: " + steps);
		}
		int walk = steps / WALK_TILES_PER_TICK;
		int run = (steps + RUN_TILES_PER_TICK - 1) / RUN_TILES_PER_TICK;
		return new TickEstimate(steps, walk, run);
	}
}
