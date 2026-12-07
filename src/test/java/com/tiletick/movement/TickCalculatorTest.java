package com.tiletick.movement;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class TickCalculatorTest
{
	@Test
	public void zeroStepsIsZeroTicks()
	{
		TickEstimate e = TickCalculator.estimate(0);
		assertEquals(0, e.getWalkTicks());
		assertEquals(0, e.getRunTicks());
		assertEquals(0.0, e.runSeconds(), 1e-9);
	}

	@Test
	public void walkingIsOneTilePerTick()
	{
		for (int steps = 0; steps <= 50; steps++)
		{
			assertEquals(steps, TickCalculator.estimate(steps).getWalkTicks());
		}
	}

	@Test
	public void runningIsTwoTilesPerTickRoundedUp()
	{
		assertEquals(1, TickCalculator.estimate(1).getRunTicks());
		assertEquals(1, TickCalculator.estimate(2).getRunTicks());
		assertEquals(2, TickCalculator.estimate(3).getRunTicks());
		assertEquals(6, TickCalculator.estimate(12).getRunTicks());
		assertEquals(7, TickCalculator.estimate(13).getRunTicks());
	}

	@Test
	public void secondsUseSixHundredMillisecondTicks()
	{
		TickEstimate e = TickCalculator.estimate(12);
		assertEquals(3.6, e.runSeconds(), 1e-9);
		assertEquals(7.2, e.walkSeconds(), 1e-9);
		assertEquals(3.6, e.seconds(true), 1e-9);
		assertEquals(7.2, e.seconds(false), 1e-9);
	}

	@Test(expected = IllegalArgumentException.class)
	public void negativeStepsRejected()
	{
		TickCalculator.estimate(-1);
	}
}
