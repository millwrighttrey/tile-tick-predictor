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
package com.tiletick.state;

import com.tiletick.movement.TickEstimate;
import java.util.List;
import lombok.Value;
import net.runelite.api.coords.WorldPoint;

/**
 * Immutable estimate for the tile currently under the mouse. Everything the
 * overlays draw about the hover comes from this object; they never compute.
 */
@Value
public class HoverPrediction
{
	public enum Status
	{
		/** The hovered tile is reachable and the route ends on it. */
		REACHABLE,
		/** The player already stands on the hovered tile. */
		AT_DESTINATION,
		/** Hovered tile is blocked; the game will walk to the nearest reachable tile instead. */
		NEAREST_TILE,
		/** The route has more than 25 corners; the game stops at the 25th. */
		TRUNCATED,
		/** Nothing near the hovered tile can be reached. A click would not move the player. */
		UNREACHABLE,
		/** Hovered tile is on a different level than the player. */
		DIFFERENT_PLANE
	}

	/** The tile under the mouse. */
	WorldPoint target;
	/** Where the player would actually end up. Equals target when status is REACHABLE. */
	WorldPoint endpoint;
	Status status;
	/** Tiles stepped on, in order, start excluded. Empty when no movement would happen. */
	List<WorldPoint> pathTiles;
	TickEstimate estimate;
	/** Whether the headline estimate assumes running. */
	boolean running;
	/** Chebyshev distance from endpoint to target; 0 unless NEAREST_TILE or TRUNCATED. */
	int shortfall;

	public boolean movesPlayer()
	{
		return !pathTiles.isEmpty();
	}

	public boolean reachesTarget()
	{
		return status == Status.REACHABLE || status == Status.AT_DESTINATION;
	}
}
