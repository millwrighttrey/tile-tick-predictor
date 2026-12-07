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
 * The game client's "have I reached the thing I clicked" tests, one per object
 * shape family. The player never walks onto an object; the route ends on the
 * first tile from which the object can be interacted with, and which side that
 * is depends on the object's shape, rotation and side mask.
 *
 * <p>Masks are the client's own: {@link #WALL_REACH} is the set of bits that
 * must be clear on the tile the player stands on for a wall to be usable from
 * there, plus the directional bit facing the wall.
 */
public final class ArrivalRules
{
	/** Shape families as stored in the low 5 bits of an object's config. */
	public static final int SHAPE_STRAIGHT_WALL = 0;
	public static final int SHAPE_L_WALL = 2;
	public static final int SHAPE_DIAGONAL_WALL_DECORATION_OFFSET = 6;
	public static final int SHAPE_DIAGONAL_WALL_DECORATION = 7;
	public static final int SHAPE_DIAGONAL_WALL_DECORATION_BOTH = 8;
	public static final int SHAPE_DIAGONAL_WALL = 9;
	public static final int SHAPE_CENTREPIECE_STRAIGHT = 10;
	public static final int SHAPE_CENTREPIECE_DIAGONAL = 11;
	public static final int SHAPE_GROUND_DECORATION = 22;

	/** Object side mask bits (unrotated: north, east, south, west). */
	public static final int SIDE_NORTH = 0x1;
	public static final int SIDE_EAST = 0x2;
	public static final int SIDE_SOUTH = 0x4;
	public static final int SIDE_WEST = 0x8;

	/** Base bits that make a tile unusable as a wall-interaction position. */
	static final int WALL_REACH = 0x12C0100;
	static final int WALL_REACH_NORTH_CLEAR = WALL_REACH | Traversal.BLOCK_MOVEMENT_NORTH;
	static final int WALL_REACH_EAST_CLEAR = WALL_REACH | Traversal.BLOCK_MOVEMENT_EAST;
	static final int WALL_REACH_SOUTH_CLEAR = WALL_REACH | Traversal.BLOCK_MOVEMENT_SOUTH;
	static final int WALL_REACH_WEST_CLEAR = WALL_REACH | Traversal.BLOCK_MOVEMENT_WEST;

	private ArrivalRules()
	{
	}

	public static boolean hasArrived(CollisionGrid grid, int px, int py, PathTarget t)
	{
		int shape = t.getShape();
		if (shape != PathTarget.SHAPE_ACTOR && t.contains(px, py))
		{
			return true;
		}
		switch (shape)
		{
			case SHAPE_STRAIGHT_WALL:
				return reachStraightWall(grid, px, py, t.getX(), t.getY(), t.getRotation());
			case SHAPE_L_WALL:
				return reachLWall(grid, px, py, t.getX(), t.getY(), t.getRotation());
			case SHAPE_DIAGONAL_WALL_DECORATION_OFFSET:
				return reachDiagonalWallDecoration(grid, px, py, t.getX(), t.getY(), t.getRotation());
			case SHAPE_DIAGONAL_WALL_DECORATION:
				return reachDiagonalWallDecoration(grid, px, py, t.getX(), t.getY(), (t.getRotation() + 2) & 0x3);
			case PathTarget.SHAPE_ACTOR:
			case SHAPE_DIAGONAL_WALL_DECORATION_BOTH:
			case SHAPE_DIAGONAL_WALL:
				return reachRectangle(grid, px, py, t, 0);
			case SHAPE_CENTREPIECE_STRAIGHT:
			case SHAPE_CENTREPIECE_DIAGONAL:
			case SHAPE_GROUND_DECORATION:
				return reachRectangle(grid, px, py, t, t.getBlockingFlags());
			default:
				return false;
		}
	}

	/**
	 * Standing cardinally adjacent to the footprint, on a side the object allows,
	 * with no wall between the player and the object.
	 */
	static boolean reachRectangle(CollisionGrid grid, int px, int py, PathTarget t, int sideMask)
	{
		int west = t.getX();
		int south = t.getY();
		int east = t.maxX();
		int north = t.maxY();
		int flags = grid.flags(px, py);

		if (px == west - 1 && py >= south && py <= north
			&& (flags & Traversal.BLOCK_MOVEMENT_EAST) == 0
			&& (sideMask & SIDE_WEST) == 0)
		{
			return true;
		}
		if (px == east + 1 && py >= south && py <= north
			&& (flags & Traversal.BLOCK_MOVEMENT_WEST) == 0
			&& (sideMask & SIDE_EAST) == 0)
		{
			return true;
		}
		if (py == south - 1 && px >= west && px <= east
			&& (flags & Traversal.BLOCK_MOVEMENT_NORTH) == 0
			&& (sideMask & SIDE_SOUTH) == 0)
		{
			return true;
		}
		return py == north + 1 && px >= west && px <= east
			&& (flags & Traversal.BLOCK_MOVEMENT_SOUTH) == 0
			&& (sideMask & SIDE_NORTH) == 0;
	}

	/** A wall on one edge of its tile: usable from the far side, or from either end of the edge. */
	static boolean reachStraightWall(CollisionGrid grid, int px, int py, int wx, int wy, int rotation)
	{
		int flags = grid.flags(px, py);
		switch (rotation)
		{
			case 0: // wall on the west edge
				return (px == wx - 1 && py == wy)
					|| (px == wx && py == wy + 1 && (flags & WALL_REACH_SOUTH_CLEAR) == 0)
					|| (px == wx && py == wy - 1 && (flags & WALL_REACH_NORTH_CLEAR) == 0);
			case 1: // north edge
				return (px == wx && py == wy + 1)
					|| (px == wx - 1 && py == wy && (flags & WALL_REACH_EAST_CLEAR) == 0)
					|| (px == wx + 1 && py == wy && (flags & WALL_REACH_WEST_CLEAR) == 0);
			case 2: // east edge
				return (px == wx + 1 && py == wy)
					|| (px == wx && py == wy + 1 && (flags & WALL_REACH_SOUTH_CLEAR) == 0)
					|| (px == wx && py == wy - 1 && (flags & WALL_REACH_NORTH_CLEAR) == 0);
			case 3: // south edge
				return (px == wx && py == wy - 1)
					|| (px == wx - 1 && py == wy && (flags & WALL_REACH_EAST_CLEAR) == 0)
					|| (px == wx + 1 && py == wy && (flags & WALL_REACH_WEST_CLEAR) == 0);
			default:
				return false;
		}
	}

	/** An L-shaped corner wall: usable from the four neighbours, the two behind the corner unconditionally. */
	static boolean reachLWall(CollisionGrid grid, int px, int py, int wx, int wy, int rotation)
	{
		int flags = grid.flags(px, py);
		int westMask = WALL_REACH_EAST_CLEAR;
		int northMask = WALL_REACH_SOUTH_CLEAR;
		int eastMask = WALL_REACH_WEST_CLEAR;
		int southMask = WALL_REACH_NORTH_CLEAR;
		switch (rotation)
		{
			case 0:
				westMask = 0;
				northMask = 0;
				break;
			case 1:
				northMask = 0;
				eastMask = 0;
				break;
			case 2:
				eastMask = 0;
				southMask = 0;
				break;
			case 3:
				southMask = 0;
				westMask = 0;
				break;
			default:
				break;
		}
		return (px == wx - 1 && py == wy && (flags & westMask) == 0)
			|| (px == wx && py == wy + 1 && (flags & northMask) == 0)
			|| (px == wx + 1 && py == wy && (flags & eastMask) == 0)
			|| (px == wx && py == wy - 1 && (flags & southMask) == 0);
	}

	/** A decoration on a diagonal wall: usable from the two tiles on its open side. */
	static boolean reachDiagonalWallDecoration(CollisionGrid grid, int px, int py, int wx, int wy, int rotation)
	{
		int flags = grid.flags(px, py);
		switch (rotation)
		{
			case 0:
				return (px == wx + 1 && py == wy && (flags & Traversal.BLOCK_MOVEMENT_WEST) == 0)
					|| (px == wx && py == wy - 1 && (flags & Traversal.BLOCK_MOVEMENT_NORTH) == 0);
			case 1:
				return (px == wx - 1 && py == wy && (flags & Traversal.BLOCK_MOVEMENT_NORTH_EAST) == 0)
					|| (px == wx && py == wy - 1 && (flags & Traversal.BLOCK_MOVEMENT_NORTH) == 0);
			case 2:
				return (px == wx - 1 && py == wy && (flags & Traversal.BLOCK_MOVEMENT_NORTH_EAST) == 0)
					|| (px == wx && py == wy + 1 && (flags & Traversal.BLOCK_MOVEMENT_SOUTH) == 0);
			case 3:
				return (px == wx + 1 && py == wy && (flags & Traversal.BLOCK_MOVEMENT_WEST) == 0)
					|| (px == wx && py == wy + 1 && (flags & Traversal.BLOCK_MOVEMENT_SOUTH) == 0);
			default:
				return false;
		}
	}

	/**
	 * Rotates an unrotated side mask (north, east, south, west in bits 0-3)
	 * by the object's rotation, as the client does.
	 */
	public static int rotateSideMask(int mask, int rotation)
	{
		if (rotation == 0)
		{
			return mask;
		}
		return ((mask << rotation) & 0xF) + (mask >> (4 - rotation));
	}
}
