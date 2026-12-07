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
package com.tiletick;

import com.tiletick.movement.TickCalculator;
import com.tiletick.movement.TickEstimate;
import com.tiletick.pathfinding.PathResult;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.TrackedDestination;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.runelite.api.coords.WorldPoint;

/**
 * Follows one clicked destination across game ticks. Pure bookkeeping: the
 * plugin feeds it the player's tile, the game's reported destination and a
 * fresh remaining-path each tick; it decides arrival, abandonment and expiry.
 *
 * <p>Runs on the client thread only.
 */
final class DestinationTracker
{
	/** Ticks without movement after which an unfinished journey is considered abandoned. */
	static final int IDLE_ABANDON_TICKS = 8;
	/** A per-tick jump larger than a run step means a teleport or similar; stop tracking. */
	static final int MAX_LEGIT_STEP = TickCalculator.RUN_TILES_PER_TICK;

	@Nullable
	private TrackedDestination current;
	@Nullable
	private WorldPoint lastTile;
	private int idleTicks;

	@Nullable
	TrackedDestination current()
	{
		return current;
	}

	boolean isActive()
	{
		return current != null;
	}

	void start(HoverPrediction prediction, WorldPoint playerTile, int tick)
	{
		current = new TrackedDestination(
			prediction.getTarget(),
			prediction.getEndpoint(),
			prediction.getEstimate(),
			prediction.isRunning(),
			tick,
			0,
			0,
			prediction.getEstimate(),
			prediction.getPathTiles(),
			null,
			false,
			-1);
		lastTile = playerTile;
		idleTicks = 0;
	}

	void clear()
	{
		current = null;
		lastTile = null;
		idleTicks = 0;
	}

	/**
	 * Advance one game tick.
	 *
	 * @param playerTile      the player's true tile this tick
	 * @param gameDestination the client's own walk destination (yellow X), or null if none
	 * @param remaining       fresh route from playerTile to the predicted end, or null if it could not be computed
	 * @param remainingTiles  the tiles of that route as world points
	 * @param lingerTicks     how long to keep an arrived journey visible
	 */
	void onGameTick(int tick, WorldPoint playerTile, @Nullable WorldPoint gameDestination,
					@Nullable PathResult remaining, List<WorldPoint> remainingTiles, int lingerTicks)
	{
		TrackedDestination t = current;
		if (t == null)
		{
			return;
		}

		if (t.isArrived())
		{
			if (tick - t.getArrivalTick() >= lingerTicks)
			{
				clear();
			}
			return;
		}

		if (playerTile.getPlane() != t.getPredictedEnd().getPlane())
		{
			clear();
			return;
		}

		boolean moved = lastTile == null || !lastTile.equals(playerTile);
		if (moved && lastTile != null && lastTile.distanceTo(playerTile) > MAX_LEGIT_STEP)
		{
			// Teleport, stair, or other non-walking relocation.
			clear();
			return;
		}
		lastTile = playerTile;

		int elapsed = t.getTicksElapsed() + 1;
		int moving = t.getTicksMoving() + (moved ? 1 : 0);
		idleTicks = moved ? 0 : idleTicks + 1;

		WorldPoint knownDestination = t.getGameDestination();
		if (knownDestination == null && gameDestination != null)
		{
			knownDestination = gameDestination;
		}

		TickEstimate remainingEstimate = remaining != null
			? TickCalculator.estimate(remaining.length())
			: t.getRemainingEstimate();

		boolean arrived = playerTile.equals(t.getPredictedEnd())
			|| (knownDestination != null && playerTile.equals(knownDestination) && gameDestination == null);

		if (!arrived && idleTicks >= IDLE_ABANDON_TICKS)
		{
			clear();
			return;
		}

		current = t
			.withTicksElapsed(elapsed)
			.withTicksMoving(moving)
			.withRemainingEstimate(arrived ? TickCalculator.estimate(0) : remainingEstimate)
			.withRemainingTiles(arrived ? Collections.emptyList() : remainingTiles)
			.withGameDestination(knownDestination)
			.withArrived(arrived)
			.withArrivalTick(arrived ? tick : -1);
	}
}
