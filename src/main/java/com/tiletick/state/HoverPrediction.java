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
import net.runelite.api.coords.WorldPoint;

/**
 * Immutable estimate for whatever the mouse is over: a tile, an object, an NPC,
 * a player or a ground item. Everything the overlays draw about the hover
 * comes from this object; they never compute.
 */
@Value
public class HoverPrediction
{
	public enum Status
	{
		/** The target is reachable and the route ends where the game needs the player to be. */
		REACHABLE,
		/** The player already stands where the target is reached. */
		AT_DESTINATION,
		/** Target is blocked; the game will walk to the nearest reachable tile instead. */
		NEAREST_TILE,
		/** The route has more than 25 corners; the game stops at the 25th. */
		TRUNCATED,
		/** Nothing near the target can be reached. A click would not move the player. */
		UNREACHABLE,
		/** Target is on a different level than the player. */
		DIFFERENT_PLANE
	}

	TargetKind kind;
	/** Display name of the target (object or NPC name), or null for a plain tile. */
	@Nullable
	String targetName;
	/** South-west tile of the target footprint. */
	WorldPoint target;
	/** Footprint size in tiles (1x1 for tiles, items and players). */
	int sizeX;
	int sizeY;
	/** The scene-coordinate target used for pathing, or null when no path was attempted. */
	@Nullable
	PathTarget pathTarget;
	/** Where the player would actually end up. */
	WorldPoint endpoint;
	Status status;
	/** Tiles stepped on, in order, start excluded. Empty when no movement would happen. */
	List<WorldPoint> pathTiles;
	TickEstimate estimate;
	/** Whether the headline estimate assumes running. */
	boolean running;
	/** Tiles between the walked endpoint and the target; 0 unless NEAREST_TILE or TRUNCATED. */
	int shortfall;
	/** Attack range the route was cut to (0 when the target is not being attacked). */
	int attackRange;

	public boolean movesPlayer()
	{
		return !pathTiles.isEmpty();
	}

	public boolean reachesTarget()
	{
		return status == Status.REACHABLE || status == Status.AT_DESTINATION;
	}

	public boolean isPlainTile()
	{
		return kind == TargetKind.TILE;
	}
}
