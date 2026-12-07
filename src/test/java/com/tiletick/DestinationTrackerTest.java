package com.tiletick;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.tiletick.movement.TickCalculator;
import com.tiletick.pathfinding.ArrayCollisionGrid;
import com.tiletick.pathfinding.GamePathfinder;
import com.tiletick.pathfinding.PathResult;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.TrackedDestination;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class DestinationTrackerTest
{
	private static final int LINGER = 5;
	private final GamePathfinder pathfinder = new GamePathfinder();
	private final ArrayCollisionGrid grid = new ArrayCollisionGrid(new int[50][50]);

	private static WorldPoint wp(int x, int y)
	{
		return new WorldPoint(x, y, 0);
	}

	private HoverPrediction predictionTo(int sx, int sy, int tx, int ty, boolean running)
	{
		PathResult r = pathfinder.findPath(grid, sx, sy, tx, ty);
		List<WorldPoint> tiles = new ArrayList<>();
		for (int i = 0; i < r.length(); i++)
		{
			tiles.add(wp(r.getPathX()[i], r.getPathY()[i]));
		}
		return new HoverPrediction(wp(tx, ty), wp(r.getEndX(), r.getEndY()), HoverPrediction.Status.REACHABLE,
			tiles, TickCalculator.estimate(r.length()), running, 0);
	}

	private void tick(DestinationTracker tracker, int tick, WorldPoint player, WorldPoint gameDest)
	{
		TrackedDestination t = tracker.current();
		PathResult remaining = t == null ? null
			: pathfinder.findPath(grid, player.getX(), player.getY(), t.getPredictedEnd().getX(), t.getPredictedEnd().getY());
		tracker.onGameTick(tick, player, gameDest, remaining, Collections.emptyList(), LINGER);
	}

	@Test
	public void runningArrivalIsCountedInMovingTicks()
	{
		DestinationTracker tracker = new DestinationTracker();
		// 6 tiles east, running: predicted 3 ticks.
		tracker.start(predictionTo(10, 10, 16, 10, true), wp(10, 10), 100);
		assertEquals(3, tracker.current().predictedTicks());

		tick(tracker, 101, wp(12, 10), wp(16, 10));
		assertEquals(2, tracker.current().remainingTicks());
		assertEquals(1, tracker.current().getTicksMoving());
		tick(tracker, 102, wp(14, 10), wp(16, 10));
		tick(tracker, 103, wp(16, 10), null);

		TrackedDestination t = tracker.current();
		assertNotNull(t);
		assertTrue(t.isArrived());
		assertEquals(3, t.observedArrivalTicks());
		assertEquals(3, t.getTicksElapsed());
		assertEquals(0, t.remainingTicks());
		assertFalse(t.hasMismatch());
	}

	@Test
	public void idleTickBeforeMovingIsElapsedNotMoving()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, 12, 10, false), wp(10, 10), 0);
		tick(tracker, 1, wp(10, 10), wp(12, 10)); // click processed, no movement yet
		tick(tracker, 2, wp(11, 10), wp(12, 10));
		tick(tracker, 3, wp(12, 10), null);
		TrackedDestination t = tracker.current();
		assertTrue(t.isArrived());
		assertEquals(2, t.observedArrivalTicks());
		assertEquals(3, t.getTicksElapsed());
	}

	@Test
	public void arrivalLingersThenClears()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, 11, 10, false), wp(10, 10), 0);
		tick(tracker, 1, wp(11, 10), null);
		assertTrue(tracker.current().isArrived());
		for (int t = 2; t < 1 + LINGER; t++)
		{
			tick(tracker, t, wp(11, 10), null);
			assertNotNull("should still linger at tick " + t, tracker.current());
		}
		tick(tracker, 1 + LINGER, wp(11, 10), null);
		assertNull(tracker.current());
	}

	@Test
	public void teleportCancelsTracking()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, 20, 10, true), wp(10, 10), 0);
		tick(tracker, 1, wp(12, 10), wp(20, 10));
		tick(tracker, 2, wp(40, 40), null);
		assertNull(tracker.current());
	}

	@Test
	public void standingStillAbandonsTracking()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, 20, 10, true), wp(10, 10), 0);
		for (int t = 1; t <= DestinationTracker.IDLE_ABANDON_TICKS; t++)
		{
			tick(tracker, t, wp(10, 10), null);
		}
		assertNull(tracker.current());
	}

	@Test
	public void gameDestinationMismatchIsReported()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, 20, 10, true), wp(10, 10), 0);
		tick(tracker, 1, wp(12, 10), wp(19, 10));
		TrackedDestination t = tracker.current();
		assertTrue(t.hasMismatch());
		assertEquals(wp(19, 10), t.getGameDestination());
	}

	@Test
	public void planeChangeCancelsTracking()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, 20, 10, true), wp(10, 10), 0);
		tick(tracker, 1, new WorldPoint(10, 10, 1), null);
		assertNull(tracker.current());
	}
}
