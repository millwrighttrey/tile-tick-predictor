package com.tiletick.pathfinding;

/**
 * Builds collision grids from ASCII maps for tests.
 *
 * <p>Rows are listed north to south (the first string is the highest y), so the
 * picture reads like the in-game map. Characters:
 * <pre>
 *   .  open tile
 *   #  fully blocked tile (object)
 *   ~  floor block (water)
 *   |  wall on the EAST edge of this tile (blocks east-west movement across it)
 *   -  wall on the NORTH edge of this tile (blocks north-south movement across it)
 * </pre>
 * Walls are stored on both sides, as the game does: an east wall on tile A is
 * also a west wall on the tile east of A.
 */
final class GridFixture
{
	private GridFixture()
	{
	}

	static ArrayCollisionGrid parse(String... rows)
	{
		int height = rows.length;
		int width = rows[0].length();
		int[][] flags = new int[width][height];
		for (int r = 0; r < height; r++)
		{
			String row = rows[r];
			if (row.length() != width)
			{
				throw new IllegalArgumentException("ragged row " + r);
			}
			int y = height - 1 - r;
			for (int x = 0; x < width; x++)
			{
				switch (row.charAt(x))
				{
					case '.':
						break;
					case '#':
						flags[x][y] |= Traversal.BLOCK_MOVEMENT_OBJECT;
						break;
					case '~':
						flags[x][y] |= Traversal.BLOCK_MOVEMENT_FLOOR;
						break;
					case '|':
						flags[x][y] |= Traversal.BLOCK_MOVEMENT_EAST;
						if (x + 1 < width)
						{
							flags[x + 1][y] |= Traversal.BLOCK_MOVEMENT_WEST;
						}
						break;
					case '-':
						flags[x][y] |= Traversal.BLOCK_MOVEMENT_NORTH;
						if (y + 1 < height)
						{
							flags[x][y + 1] |= Traversal.BLOCK_MOVEMENT_SOUTH;
						}
						break;
					default:
						throw new IllegalArgumentException("char " + row.charAt(x));
				}
			}
		}
		return new ArrayCollisionGrid(flags);
	}

	/** Open grid of the given size. */
	static ArrayCollisionGrid open(int width, int height)
	{
		return new ArrayCollisionGrid(new int[width][height]);
	}
}
