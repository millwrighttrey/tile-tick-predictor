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
import com.tiletick.pathfinding.PathTarget;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.TargetKind;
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

	/** Scene coords double as world coords in this test (base 0,0). */
	private HoverPrediction predictionTo(int sx, int sy, PathTarget target, TargetKind kind, boolean running)
	{
		PathResult r = pathfinder.findPath(grid, sx, sy, target);
		List<WorldPoint> tiles = new ArrayList<>();
		for (int i = 0; i < r.length(); i++)
		{
			tiles.add(wp(r.getPathX()[i], r.getPathY()[i]));
		}
		return new HoverPrediction(kind, null, wp(target.getX(), target.getY()), target.getSizeX(), target.getSizeY(),
			target, wp(r.getEndX(), r.getEndY()), HoverPrediction.Status.REACHABLE,
			tiles, TickCalculator.estimate(r.length()), running, 0, 0);
	}

	private HoverPrediction tileTo(int sx, int sy, int tx, int ty, boolean running)
	{
		return predictionTo(sx, sy, PathTarget.tile(tx, ty), TargetKind.TILE, running);
	}

	private void tick(DestinationTracker tracker, int tick, WorldPoint player, WorldPoint gameDest)
	{
		TrackedDestination t = tracker.current();
		PathTarget target = t == null ? null : t.getPathTarget();
		PathResult remaining = target == null ? null
			: pathfinder.findPath(grid, player.getX(), player.getY(), target);
		tracker.onGameTick(tick, player, gameDest, target, t == null ? null : t.getTarget(),
			remaining, Collections.emptyList(), t != null && t.isRunning(), LINGER);
	}

	@Test
	public void runningArrivalIsCountedInMovingTicks()
	{
		DestinationTracker tracker = new DestinationTracker();
		// 6 tiles east, running: predicted 3 ticks.
		tracker.start(tileTo(10, 10, 16, 10, true), wp(10, 10), 100, false, false);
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
		tracker.start(tileTo(10, 10, 12, 10, false), wp(10, 10), 0, false, false);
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
		tracker.start(tileTo(10, 10, 11, 10, false), wp(10, 10), 0, false, false);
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
		tracker.start(tileTo(10, 10, 20, 10, true), wp(10, 10), 0, false, false);
		tick(tracker, 1, wp(12, 10), wp(20, 10));
		tick(tracker, 2, wp(40, 40), null);
		assertNull(tracker.current());
	}

	@Test
	public void standingStillAbandonsTracking()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(tileTo(10, 10, 20, 10, true), wp(10, 10), 0, false, false);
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
		tracker.start(tileTo(10, 10, 20, 10, true), wp(10, 10), 0, false, false);
		tick(tracker, 1, wp(12, 10), wp(19, 10));
		TrackedDestination t = tracker.current();
		assertTrue(t.hasMismatch());
		assertEquals(wp(19, 10), t.getGameDestination());
	}

	@Test
	public void planeChangeCancelsTracking()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(tileTo(10, 10, 20, 10, true), wp(10, 10), 0, false, false);
		tick(tracker, 1, new WorldPoint(10, 10, 1), null);
		assertNull(tracker.current());
	}

	@Test
	public void objectArrivalIsAdjacentNotOnTop()
	{
		DestinationTracker tracker = new DestinationTracker();
		// A 1x1 centrepiece object (shape 10) at (20,10), usable from every side.
		PathTarget rock = PathTarget.object(20, 10, 1, 1, 10, 0);
		HoverPrediction p = predictionTo(10, 10, rock, TargetKind.OBJECT, true);
		assertEquals("route ends beside the rock", wp(19, 10), p.getEndpoint());
		assertEquals(9, p.getEstimate().getSteps());

		tracker.start(p, wp(10, 10), 0, false, false);
		tick(tracker, 1, wp(12, 10), wp(19, 10));
		assertEquals(4, tracker.current().remainingTicks());
		tick(tracker, 2, wp(14, 10), wp(19, 10));
		tick(tracker, 3, wp(16, 10), wp(19, 10));
		tick(tracker, 4, wp(18, 10), wp(19, 10));
		tick(tracker, 5, wp(19, 10), null);
		TrackedDestination t = tracker.current();
		assertTrue(t.isArrived());
		assertEquals(5, t.observedArrivalTicks());
		assertFalse("object journeys never report a tile mismatch", t.hasMismatch());
	}

	@Test
	public void movingTargetIsFollowed()
	{
		DestinationTracker tracker = new DestinationTracker();
		PathTarget npc = PathTarget.actor(20, 10, 1);
		HoverPrediction p = predictionTo(10, 10, npc, TargetKind.NPC, true);
		tracker.start(p, wp(10, 10), 0, false, false);

		// NPC wanders two tiles further east; the re-resolved target is passed in each tick.
		PathTarget moved = npc.withX(22);
		PathResult remaining = pathfinder.findPath(grid, 12, 10, moved);
		tracker.onGameTick(1, wp(12, 10), null, moved, wp(22, 10), remaining, Collections.emptyList(), true, LINGER);
		TrackedDestination t = tracker.current();
		assertEquals(wp(22, 10), t.getTarget());
		assertEquals(22, t.getPathTarget().getX());
		// (12,10) -> (21,10) is 9 steps = 5 run ticks.
		assertEquals(5, t.remainingTicks());
	}

	@Test
	public void lostTargetClearsTracking()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, PathTarget.actor(20, 10, 1), TargetKind.NPC, true), wp(10, 10), 0, false, false);
		tracker.onGameTick(1, wp(12, 10), null, null, null, null, Collections.emptyList(), true, LINGER);
		assertNull(tracker.current());
	}

	@Test
	public void followModeNeverExpiresAndClimbsWhenActorWalksAway()
	{
		DestinationTracker tracker = new DestinationTracker();
		PathTarget npc = PathTarget.actor(12, 10, 1);
		HoverPrediction p = predictionTo(10, 10, npc, TargetKind.NPC, true);
		tracker.start(p, wp(10, 10), 0, true, false);

		// Step beside it: in range.
		tick(tracker, 1, wp(11, 10), null);
		assertTrue(tracker.current().isArrived());
		assertEquals(0, tracker.current().remainingTicks());

		// Stay there for longer than the linger: still tracked because follow mode.
		for (int t = 2; t < 2 + LINGER + 3; t++)
		{
			tick(tracker, t, wp(11, 10), null);
		}
		assertNotNull(tracker.current());

		// NPC walks four tiles east: count climbs again.
		PathTarget moved = npc.withX(16);
		PathResult remaining = pathfinder.findPath(grid, 11, 10, moved);
		tracker.onGameTick(20, wp(11, 10), null, moved, wp(16, 10), remaining, Collections.emptyList(), true, LINGER);
		TrackedDestination t = tracker.current();
		assertNotNull(t);
		assertFalse(t.isArrived());
		assertEquals(2, t.remainingTicks());
	}

	@Test
	public void followModeIgnoresIdleAbandon()
	{
		DestinationTracker tracker = new DestinationTracker();
		tracker.start(predictionTo(10, 10, PathTarget.actor(20, 10, 1), TargetKind.NPC, true), wp(10, 10), 0, true, true);
		for (int t = 1; t <= DestinationTracker.IDLE_ABANDON_TICKS * 2; t++)
		{
			tick(tracker, t, wp(10, 10), null);
		}
		assertNotNull("locked journeys are not abandoned for standing still", tracker.current());
		assertTrue(tracker.current().isLocked());
	}
}
