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
import com.tiletick.pathfinding.PathTarget;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;
import net.runelite.api.coords.WorldPoint;

/**
 * Snapshot of a destination the player clicked: a tile, an object, an NPC, a
 * player or a ground item. Predicted values are fixed at click time; observed
 * values are updated every game tick until arrival.
 *
 * <p>The two are kept apart on purpose so the overlay can label them: "est" for
 * what we computed, "observed" for what the game actually did.
 */
@Value
@With
public class TrackedDestination
{
	TargetKind kind;
	@Nullable
	String targetName;
	/** South-west tile of the clicked target's footprint (updated each tick for moving actors). */
	WorldPoint target;
	int sizeX;
	int sizeY;
	/** Scene-coordinate target; rebuilt each tick so it stays valid across scene reloads and actor movement. */
	PathTarget pathTarget;
	/** Tile our pathfinder said the player would stop on at click time. */
	WorldPoint predictedEnd;
	/** Estimate made at click time, from the player's tile at that moment. */
	TickEstimate predictedEstimate;
	/** Whether running was assumed at click time. */
	boolean running;
	int clickTick;
	/** Attack range applied to the route (0 when not attacking). */
	int attackRange;
	/**
	 * Follow mode: an actor being fought or locked. The journey never "ends";
	 * {@link #isArrived()} simply means in range right now.
	 */
	boolean follow;
	/** Explicitly locked through the right-click menu. */
	boolean locked;

	/** Game ticks since the click. Observed. */
	int ticksElapsed;
	/** Game ticks in which the player's true tile changed. Observed. */
	int ticksMoving;
	/** Current estimate from the player's present tile to the target. */
	TickEstimate remainingEstimate;
	/** Remaining route tiles for drawing. */
	List<WorldPoint> remainingTiles;
	/** Destination the game client itself reports (the yellow X), once known. */
	@Nullable
	WorldPoint gameDestination;
	boolean arrived;
	int arrivalTick;

	/** True when the game's own destination disagrees with our prediction (plain tiles only). */
	public boolean hasMismatch()
	{
		return kind == TargetKind.TILE && gameDestination != null && !gameDestination.equals(predictedEnd);
	}

	public int predictedTicks()
	{
		return predictedEstimate.ticks(running);
	}

	public int remainingTicks()
	{
		return remainingEstimate.ticks(running);
	}

	/** Ticks of movement actually observed when the player arrived. */
	public int observedArrivalTicks()
	{
		return arrived ? ticksMoving : -1;
	}

	public boolean isActorTarget()
	{
		return kind == TargetKind.NPC || kind == TargetKind.PLAYER;
	}
}
