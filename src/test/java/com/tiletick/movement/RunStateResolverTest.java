package com.tiletick.movement;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RunStateResolverTest
{
	private static final int FULL_ENERGY = 10000;

	@Test
	public void forcedModesIgnoreGameState()
	{
		assertTrue(RunStateResolver.willRun(MovementMode.RUN, false, 0, false, 0));
		assertFalse(RunStateResolver.willRun(MovementMode.WALK, true, 0, false, FULL_ENERGY));
	}

	@Test
	public void autoFollowsRunOrb()
	{
		assertTrue(RunStateResolver.willRun(MovementMode.AUTO, true, RunStateResolver.CTRL_NEVER, false, FULL_ENERGY));
		assertFalse(RunStateResolver.willRun(MovementMode.AUTO, false, RunStateResolver.CTRL_NEVER, false, FULL_ENERGY));
	}

	@Test
	public void noEnergyMeansWalking()
	{
		assertFalse(RunStateResolver.willRun(MovementMode.AUTO, true, RunStateResolver.CTRL_NEVER, false, 0));
		assertTrue(RunStateResolver.willRun(MovementMode.AUTO, true, RunStateResolver.CTRL_NEVER, false, 1));
	}

	@Test
	public void ctrlNeverDoesNothing()
	{
		assertTrue(RunStateResolver.willRun(MovementMode.AUTO, true, RunStateResolver.CTRL_NEVER, true, FULL_ENERGY));
		assertFalse(RunStateResolver.willRun(MovementMode.AUTO, false, RunStateResolver.CTRL_NEVER, true, FULL_ENERGY));
	}

	@Test
	public void ctrlWalkToRunOnly()
	{
		assertTrue(RunStateResolver.willRun(MovementMode.AUTO, false, RunStateResolver.CTRL_WALK_TO_RUN, true, FULL_ENERGY));
		assertTrue(RunStateResolver.willRun(MovementMode.AUTO, true, RunStateResolver.CTRL_WALK_TO_RUN, true, FULL_ENERGY));
	}

	@Test
	public void ctrlRunToWalkOnly()
	{
		assertFalse(RunStateResolver.willRun(MovementMode.AUTO, true, RunStateResolver.CTRL_RUN_TO_WALK, true, FULL_ENERGY));
		assertFalse(RunStateResolver.willRun(MovementMode.AUTO, false, RunStateResolver.CTRL_RUN_TO_WALK, true, FULL_ENERGY));
	}

	@Test
	public void ctrlAlwaysInverts()
	{
		assertFalse(RunStateResolver.willRun(MovementMode.AUTO, true, RunStateResolver.CTRL_ALWAYS, true, FULL_ENERGY));
		assertTrue(RunStateResolver.willRun(MovementMode.AUTO, false, RunStateResolver.CTRL_ALWAYS, true, FULL_ENERGY));
	}
}
