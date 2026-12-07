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
 * The single definition of "can a 1x1 player step from tile A to neighbour B"
 * used by both the pathfinder and the movement-range calculator.
 *
 * <p>The rules reproduce the game client's own walkability test for a size-1
 * actor. A cardinal step checks the destination tile for a full block and for
 * the wall facing the mover. A diagonal step additionally requires both
 * adjacent cardinal steps to be open (no corner cutting), and checks the
 * destination for the three wall bits that would face the mover.
 *
 * <p>Direction indices are in the client's expansion order
 * (W, E, S, N, SW, SE, NW, NE). The order matters: when several shortest
 * routes exist the game picks the one its breadth-first search discovers
 * first, and this order makes our drawn route match the one the player walks.
 */
public final class Traversal
{
	public static final int W = 0;
	public static final int E = 1;
	public static final int S = 2;
	public static final int N = 3;
	public static final int SW = 4;
	public static final int SE = 5;
	public static final int NW = 6;
	public static final int NE = 7;
	public static final int DIRECTION_COUNT = 8;

	public static final int[] DX = {-1, 1, 0, 0, -1, 1, -1, 1};
	public static final int[] DY = {0, 0, -1, 1, -1, -1, 1, 1};

	/**
	 * Direction codes the client stores in its "came from" grid. They encode
	 * the reverse step: bit 0x2 means "+x to get back", 0x8 means "-x",
	 * 0x1 means "+y", 0x4 means "-y".
	 */
	static final int[] DIRECTION_CODE = {2, 8, 1, 4, 3, 9, 6, 12};

	/** Bit the client sets on tiles it never lets a player path onto (scene border, etc). */
	public static final int BLOCK_MOVEMENT_BORDER = 0x1000000;
	public static final int BLOCK_MOVEMENT_FLOOR = 0x200000;
	public static final int BLOCK_MOVEMENT_FLOOR_DECORATION = 0x40000;
	public static final int BLOCK_MOVEMENT_OBJECT = 0x100;

	public static final int BLOCK_MOVEMENT_NORTH_WEST = 0x1;
	public static final int BLOCK_MOVEMENT_NORTH = 0x2;
	public static final int BLOCK_MOVEMENT_NORTH_EAST = 0x4;
	public static final int BLOCK_MOVEMENT_EAST = 0x8;
	public static final int BLOCK_MOVEMENT_SOUTH_EAST = 0x10;
	public static final int BLOCK_MOVEMENT_SOUTH = 0x20;
	public static final int BLOCK_MOVEMENT_SOUTH_WEST = 0x40;
	public static final int BLOCK_MOVEMENT_WEST = 0x80;

	/** Any of these on the destination tile blocks a step onto it from every direction. */
	public static final int BLOCKED = BLOCK_MOVEMENT_BORDER
		| BLOCK_MOVEMENT_FLOOR
		| BLOCK_MOVEMENT_FLOOR_DECORATION
		| BLOCK_MOVEMENT_OBJECT;

	// Stepping west onto a tile means entering through its EAST edge, and so on.
	static final int ENTER_FROM_EAST = BLOCKED | BLOCK_MOVEMENT_EAST;
	static final int ENTER_FROM_WEST = BLOCKED | BLOCK_MOVEMENT_WEST;
	static final int ENTER_FROM_NORTH = BLOCKED | BLOCK_MOVEMENT_NORTH;
	static final int ENTER_FROM_SOUTH = BLOCKED | BLOCK_MOVEMENT_SOUTH;

	static final int ENTER_FROM_NORTH_EAST = BLOCKED | BLOCK_MOVEMENT_NORTH | BLOCK_MOVEMENT_EAST | BLOCK_MOVEMENT_NORTH_EAST;
	static final int ENTER_FROM_NORTH_WEST = BLOCKED | BLOCK_MOVEMENT_NORTH | BLOCK_MOVEMENT_WEST | BLOCK_MOVEMENT_NORTH_WEST;
	static final int ENTER_FROM_SOUTH_EAST = BLOCKED | BLOCK_MOVEMENT_SOUTH | BLOCK_MOVEMENT_EAST | BLOCK_MOVEMENT_SOUTH_EAST;
	static final int ENTER_FROM_SOUTH_WEST = BLOCKED | BLOCK_MOVEMENT_SOUTH | BLOCK_MOVEMENT_WEST | BLOCK_MOVEMENT_SOUTH_WEST;

	private Traversal()
	{
	}

	/**
	 * @return true when a 1x1 actor standing on (x, y) may step one tile in
	 * the given direction.
	 */
	public static boolean canStep(CollisionGrid g, int x, int y, int direction)
	{
		switch (direction)
		{
			case W:
				return (g.flags(x - 1, y) & ENTER_FROM_EAST) == 0;
			case E:
				return (g.flags(x + 1, y) & ENTER_FROM_WEST) == 0;
			case S:
				return (g.flags(x, y - 1) & ENTER_FROM_NORTH) == 0;
			case N:
				return (g.flags(x, y + 1) & ENTER_FROM_SOUTH) == 0;
			case SW:
				return (g.flags(x - 1, y - 1) & ENTER_FROM_NORTH_EAST) == 0
					&& (g.flags(x - 1, y) & ENTER_FROM_EAST) == 0
					&& (g.flags(x, y - 1) & ENTER_FROM_NORTH) == 0;
			case SE:
				return (g.flags(x + 1, y - 1) & ENTER_FROM_NORTH_WEST) == 0
					&& (g.flags(x + 1, y) & ENTER_FROM_WEST) == 0
					&& (g.flags(x, y - 1) & ENTER_FROM_NORTH) == 0;
			case NW:
				return (g.flags(x - 1, y + 1) & ENTER_FROM_SOUTH_EAST) == 0
					&& (g.flags(x - 1, y) & ENTER_FROM_EAST) == 0
					&& (g.flags(x, y + 1) & ENTER_FROM_SOUTH) == 0;
			case NE:
				return (g.flags(x + 1, y + 1) & ENTER_FROM_SOUTH_WEST) == 0
					&& (g.flags(x + 1, y) & ENTER_FROM_WEST) == 0
					&& (g.flags(x, y + 1) & ENTER_FROM_SOUTH) == 0;
			default:
				throw new IllegalArgumentException("direction " + direction);
		}
	}

	/** @return true when the tile itself can be stood on (ignoring how one gets there). */
	public static boolean isStandable(CollisionGrid g, int x, int y)
	{
		return (g.flags(x, y) & BLOCKED) == 0;
	}
}
