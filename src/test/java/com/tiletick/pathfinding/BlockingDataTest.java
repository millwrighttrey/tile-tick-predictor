package com.tiletick.pathfinding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Map;
import org.junit.Test;

public class BlockingDataTest
{
	@Test
	public void bundledFilesLoad()
	{
		BlockingData data = BlockingData.get();
		assertTrue("object side masks present", data.objectCount() > 2000);
		assertTrue("blocking NPC ids present", data.blockingNpcCount() > 50);
	}

	@Test
	public void knownEntriesParse()
	{
		Map<Integer, Integer> objects = BlockingData.readPairs("loc_blocking.txt");
		// First lines of the bundled file.
		assertEquals(Integer.valueOf(11), objects.get(2));
		assertEquals(Integer.valueOf(14), objects.get(55));
		Map<Integer, Integer> npcs = BlockingData.readPairs("npc_blocking.txt");
		assertEquals("comments after // are ignored", Integer.valueOf(1), npcs.get(691));
	}

	@Test
	public void unknownObjectHasOpenSides()
	{
		assertEquals(0, BlockingData.get().objectSideMask(-12345, 0));
		assertEquals(0, BlockingData.get().objectSideMask(-12345, 3));
	}

	@Test
	public void sideMaskIsRotatedForPlacement()
	{
		BlockingData data = BlockingData.get();
		int unrotated = data.objectSideMask(2, 0);
		assertEquals(11, unrotated);
		assertEquals(ArrivalRules.rotateSideMask(11, 1), data.objectSideMask(2, 1));
		assertEquals(ArrivalRules.rotateSideMask(11, 2), data.objectSideMask(2, 2));
	}
}
