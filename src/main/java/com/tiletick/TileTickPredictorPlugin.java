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
package com.tiletick;

import com.google.inject.Provides;
import com.tiletick.movement.MovementRange;
import com.tiletick.movement.MovementRangeCalculator;
import com.tiletick.movement.RunStateResolver;
import com.tiletick.movement.TickCalculator;
import com.tiletick.movement.TickEstimate;
import com.tiletick.overlay.CountdownOverlay;
import com.tiletick.overlay.FixedInfoOverlay;
import com.tiletick.overlay.FloatingInfoOverlay;
import com.tiletick.overlay.MouseLabelOverlay;
import com.tiletick.overlay.MovementRangeOverlay;
import com.tiletick.overlay.PathOverlay;
import com.tiletick.pathfinding.ArrayCollisionGrid;
import com.tiletick.pathfinding.AttackReach;
import com.tiletick.pathfinding.BlockedTilesGrid;
import com.tiletick.pathfinding.BlockingData;
import com.tiletick.pathfinding.CollisionGrid;
import com.tiletick.pathfinding.GamePathfinder;
import com.tiletick.pathfinding.PathResult;
import com.tiletick.pathfinding.PathTarget;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.PredictionState;
import com.tiletick.state.TargetKind;
import com.tiletick.state.TrackedDestination;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.GameState;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * Predicts how many game ticks it takes to reach whatever the mouse is over:
 * a tile, an object (rock, bank booth, stairs), an NPC, a player or a ground
 * item. After a click the same prediction is tracked until arrival; NPCs and
 * players being fought, or locked through the right-click menu, are followed
 * continuously with the count measured to the nearest tile they can be hit
 * from.
 *
 * <p>All computation happens on the client thread inside event handlers and
 * produces an immutable {@link PredictionState} that the overlays read.
 */
@Slf4j
@PluginDescriptor(
	name = "Tile Tick Predictor",
	description = "Shows how many game ticks it takes to reach the tile, object or NPC under your mouse, using the game's own pathfinding",
	tags = {"tick", "tile", "path", "movement", "run", "walk", "distance", "overlay", "attack", "range"}
)
public class TileTickPredictorPlugin extends Plugin
{
	static final String LOCK_OPTION = "Lock on";
	static final String UNLOCK_OPTION = "Unlock";
	/** Client ticks to wait for the destination marker after a minimap walk before giving up. */
	private static final int PENDING_WALK_MAX_CLIENT_TICKS = 60;
	/** Game ticks after a walk click during which a stale destination marker is ignored. */
	private static final int DESTINATION_SETTLE_TICKS = 2;
	/** Ticks the player may be seen not interacting with a fought actor before follow mode ends. */
	private static final int INTERACTION_GRACE_TICKS = 3;

	@Inject
	private Client client;

	@Inject
	private TileTickPredictorConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private FloatingInfoOverlay floatingInfoOverlay;

	@Inject
	private FixedInfoOverlay fixedInfoOverlay;

	@Inject
	private PathOverlay pathOverlay;

	@Inject
	private MovementRangeOverlay movementRangeOverlay;

	@Inject
	private MouseLabelOverlay mouseLabelOverlay;

	@Inject
	private CountdownOverlay countdownOverlay;

	private final GamePathfinder pathfinder = new GamePathfinder();
	/** The journey from the last movement click. */
	private final DestinationTracker tracker = new DestinationTracker();
	/** The locked actor, independent of clicks. */
	private final DestinationTracker lockTracker = new DestinationTracker();
	private TargetResolver resolver;
	private AttackRangeResolver rangeResolver;

	private volatile PredictionState state = PredictionState.EMPTY;

	/** Identity of the last hover computation; a prediction is reused while this is unchanged. */
	@Value
	private static class HoverKey
	{
		PathTarget target;
		TargetKind kind;
		int attackRange;
		WorldPoint playerTile;
		boolean running;
		int tickVersion;
	}

	@Nullable
	private HoverKey lastHoverKey;
	@Nullable
	private HoverPrediction cachedHover;
	/** Tile under the mouse when the right-click menu opened; frozen while it stays open. */
	@Nullable
	private Tile menuAnchorTile;
	/** Actor being walked to or fought, so a moving NPC or player is followed. */
	@Nullable
	private Actor trackedActor;
	/** Actor locked through the right-click menu; tracked until unlocked or gone. */
	@Nullable
	private Actor lockedActor;
	private int notInteractingTicks;
	/** A Walk-here click with no hovered tile (minimap): its destination is read from the client marker once it changes. */
	private boolean pendingWalk;
	private int pendingWalkClientTicks;
	/** The client's destination marker at the moment of the last walk click; it lags the click by a tick or so. */
	@Nullable
	private WorldPoint walkBaseline;
	/** Collision for the current plane with blocking NPCs layered on; rebuilt each game tick. */
	@Nullable
	private CollisionGrid currentGrid;
	private int currentGridPlane = -1;
	/** Attack range from gear and style, refreshed each game tick. */
	private int cachedAttackRange = AttackReach.MELEE_RANGE;
	/** Bumped every game tick so collision changes (doors, gates, NPCs) invalidate the hover cache. */
	private int tickVersion;
	private boolean rangeDirty = true;

	@Override
	protected void startUp()
	{
		resolver = new TargetResolver(client);
		rangeResolver = new AttackRangeResolver(client);
		overlayManager.add(pathOverlay);
		overlayManager.add(movementRangeOverlay);
		overlayManager.add(countdownOverlay);
		overlayManager.add(mouseLabelOverlay);
		overlayManager.add(floatingInfoOverlay);
		overlayManager.add(fixedInfoOverlay);
		resetState();
		BlockingData data = BlockingData.get();
		log.debug("Tile Tick Predictor started ({} object side masks, {} blocking NPCs)", data.objectCount(), data.blockingNpcCount());
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(pathOverlay);
		overlayManager.remove(movementRangeOverlay);
		overlayManager.remove(countdownOverlay);
		overlayManager.remove(mouseLabelOverlay);
		overlayManager.remove(floatingInfoOverlay);
		overlayManager.remove(fixedInfoOverlay);
		resetState();
		log.debug("Tile Tick Predictor stopped");
	}

	@Provides
	TileTickPredictorConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(TileTickPredictorConfig.class);
	}

	/** Current snapshot for overlays. Never null. */
	public PredictionState getState()
	{
		return state;
	}

	/** The NPC or player currently tracked from a click, for drawing text above it. */
	@Nullable
	public Actor getTrackedActor()
	{
		return trackedActor;
	}

	/** The NPC or player locked through the menu, for drawing text above it. */
	@Nullable
	public Actor getLockedActor()
	{
		return lockedActor;
	}

	private void resetState()
	{
		state = PredictionState.EMPTY;
		lastHoverKey = null;
		cachedHover = null;
		menuAnchorTile = null;
		trackedActor = null;
		lockedActor = null;
		notInteractingTicks = 0;
		pendingWalk = false;
		pendingWalkClientTicks = 0;
		walkBaseline = null;
		currentGrid = null;
		currentGridPlane = -1;
		tracker.clear();
		lockTracker.clear();
		rangeDirty = true;
	}

	private void releaseLock()
	{
		lockedActor = null;
		lockTracker.clear();
	}

	private void stopTracking()
	{
		tracker.clear();
		trackedActor = null;
		notInteractingTicks = 0;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOGGED_IN:
				break;
			case LOADING:
				// New scene: scene coordinates shift but world anchors and actors survive.
				currentGrid = null;
				lastHoverKey = null;
				rangeDirty = true;
				break;
			default:
				resetState();
				break;
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (TileTickPredictorConfig.GROUP.equals(event.getGroup()))
		{
			lastHoverKey = null;
			rangeDirty = true;
			if (!config.trackDestination())
			{
				stopTracking();
				releaseLock();
			}
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		actorGone(event.getActor());
	}

	@Subscribe
	public void onPlayerDespawned(PlayerDespawned event)
	{
		actorGone(event.getActor());
	}

	private void actorGone(Actor actor)
	{
		if (actor == null)
		{
			return;
		}
		if (actor == lockedActor)
		{
			releaseLock();
		}
		if (actor == trackedActor)
		{
			stopTracking();
		}
	}

	// ----- Lock ticks menu option -----

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (!config.lockMenuOption() || !config.trackDestination())
		{
			return;
		}
		MenuEntry entry = event.getMenuEntry();
		MenuAction type = entry.getType();
		Actor actor;
		if (type == MenuAction.EXAMINE_NPC)
		{
			actor = entry.getNpc();
		}
		else if (isPlayerOption(type))
		{
			actor = entry.getPlayer();
			if (actor == null || alreadyHasLockEntry(event.getTarget()))
			{
				return;
			}
		}
		else
		{
			return;
		}
		if (actor == null)
		{
			return;
		}
		final Actor target = actor;
		client.createMenuEntry(-1)
			.setOption(target == lockedActor ? UNLOCK_OPTION : LOCK_OPTION)
			.setTarget(event.getTarget())
			.setIdentifier(event.getIdentifier())
			.setType(MenuAction.RUNELITE)
			.onClick(e -> toggleLock(target));
	}

	private static boolean isPlayerOption(MenuAction type)
	{
		switch (type)
		{
			case PLAYER_FIRST_OPTION:
			case PLAYER_SECOND_OPTION:
			case PLAYER_THIRD_OPTION:
			case PLAYER_FOURTH_OPTION:
			case PLAYER_FIFTH_OPTION:
			case PLAYER_SIXTH_OPTION:
			case PLAYER_SEVENTH_OPTION:
			case PLAYER_EIGHTH_OPTION:
				return true;
			default:
				return false;
		}
	}

	private boolean alreadyHasLockEntry(String target)
	{
		for (MenuEntry e : client.getMenuEntries())
		{
			if (e.getType() == MenuAction.RUNELITE
				&& (LOCK_OPTION.equals(e.getOption()) || UNLOCK_OPTION.equals(e.getOption()))
				&& target != null && target.equals(e.getTarget()))
			{
				return true;
			}
		}
		return false;
	}

	private void toggleLock(Actor actor)
	{
		if (actor == lockedActor)
		{
			releaseLock();
			return;
		}
		lockedActor = actor;
		startLockTracking();
	}

	private void startLockTracking()
	{
		Player player = client.getLocalPlayer();
		WorldView wv = client.getTopLevelWorldView();
		if (player == null || wv == null || lockedActor == null)
		{
			return;
		}
		boolean attack = config.lockAssumesAttack();
		TargetResolver.Resolved resolved = resolver.actor(wv, lockedActor, attack);
		if (resolved == null)
		{
			return;
		}
		HoverPrediction prediction = predict(wv, player.getWorldLocation(), resolved, resolveRunning(), attackRangeFor(resolved, true));
		if (prediction == null)
		{
			return;
		}
		lockTracker.start(prediction, player.getWorldLocation(), client.getTickCount(), true, true);
	}

	// ----- Ticks -----

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tickVersion++;
		rangeDirty = true;
		lastHoverKey = null;
		currentGrid = null;

		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		Player player = client.getLocalPlayer();
		WorldView wv = client.getTopLevelWorldView();
		if (player == null || wv == null)
		{
			stopTracking();
			return;
		}
		cachedAttackRange = config.attackRangeMode() == AttackRangeMode.MANUAL
			? config.manualAttackRange()
			: rangeResolver.currentRange();

		WorldPoint playerTile = player.getWorldLocation();
		WorldPoint gameDestination = currentDestination();
		boolean running = resolveRunning();

		// The lock lives on its own, whatever was clicked.
		if (lockedActor != null && config.trackDestination())
		{
			if (!lockTracker.isActive())
			{
				startLockTracking();
			}
			TrackedDestination locked = lockTracker.current();
			if (locked != null)
			{
				advance(lockTracker, locked, lockedActor, wv, playerTile, null, running);
			}
		}
		else if (lockTracker.isActive())
		{
			lockTracker.clear();
		}

		if (!tracker.isActive())
		{
			return;
		}
		TrackedDestination tracked = tracker.current();
		if (tracked == null)
		{
			return;
		}
		maintainFollowMode(player, tracked);
		tracked = tracker.current();
		if (tracked == null)
		{
			return;
		}
		// The marker lags the click; ignore it while it still shows the previous destination.
		boolean stale = gameDestination != null && gameDestination.equals(walkBaseline)
			&& tracked.getTicksElapsed() < DESTINATION_SETTLE_TICKS;
		advance(tracker, tracked, trackedActor, wv, playerTile, stale ? null : gameDestination, running);

		TrackedDestination after = tracker.current();
		if (after == null)
		{
			trackedActor = null;
			notInteractingTicks = 0;
		}
		else if (after.hasMismatch() && tracked.getGameDestination() == null)
		{
			log.debug("Destination mismatch: predicted {} but client walks to {}", after.getPredictedEnd(), after.getGameDestination());
		}
	}

	@Nullable
	private WorldPoint currentDestination()
	{
		LocalPoint destinationLocal = client.getLocalDestinationLocation();
		return destinationLocal == null ? null : WorldPoint.fromLocal(client, destinationLocal);
	}

	/** One tick of bookkeeping for a tracker: re-resolve its target, recompute the remaining route, feed it in. */
	private void advance(DestinationTracker which, TrackedDestination tracked, @Nullable Actor actor, WorldView wv,
						 WorldPoint playerTile, @Nullable WorldPoint gameDestination, boolean running)
	{
		PathTarget target = null;
		WorldPoint anchor = null;
		TargetResolver.Resolved live = reResolve(wv, tracked, actor);
		if (live != null)
		{
			target = live.getTarget();
			anchor = live.getAnchor();
		}

		PathResult remaining = null;
		List<WorldPoint> remainingTiles = Collections.emptyList();
		CollisionGrid grid = currentGrid(wv);
		LocalPoint playerLocal = LocalPoint.fromWorld(wv, playerTile);
		if (grid != null && playerLocal != null && target != null)
		{
			remaining = pathfinder.findPath(grid, playerLocal.getSceneX(), playerLocal.getSceneY(), target);
			if (tracked.getAttackRange() > 0)
			{
				remaining = AttackReach.apply(grid, remaining, target, tracked.getAttackRange());
			}
			remainingTiles = toWorldPoints(wv, remaining, wv.getPlane());
		}

		which.onGameTick(client.getTickCount(), playerTile, gameDestination, target, anchor,
			remaining, remainingTiles, running, config.arrivalLingerTicks());
	}

	/**
	 * Promote a clicked actor into follow mode once the player is seen
	 * interacting with it, and end follow mode when the interaction stops
	 * (unless the actor is locked).
	 */
	private void maintainFollowMode(Player player, TrackedDestination tracked)
	{
		if (!tracked.isActorTarget() || trackedActor == null)
		{
			return;
		}
		boolean interacting = player.getInteracting() == trackedActor;
		if (tracked.isLocked())
		{
			return;
		}
		if (!tracked.isFollow())
		{
			if (interacting && config.followInteracting())
			{
				tracker.setFollow(true, false);
				notInteractingTicks = 0;
			}
			return;
		}
		if (interacting)
		{
			notInteractingTicks = 0;
			return;
		}
		notInteractingTicks++;
		if (notInteractingTicks > INTERACTION_GRACE_TICKS)
		{
			stopTracking();
		}
	}

	/** Re-resolves a tracked target for this tick: follows actors and survives scene reloads. */
	@Nullable
	private TargetResolver.Resolved reResolve(WorldView wv, TrackedDestination tracked, @Nullable Actor actor)
	{
		if (actor != null)
		{
			if (!actorStillPresent(wv, actor))
			{
				return null;
			}
			return resolver.actor(wv, actor, tracked.getAttackRange() > 0);
		}
		WorldPoint anchor = tracked.getTarget();
		LocalPoint lp = LocalPoint.fromWorld(wv, anchor);
		if (lp == null)
		{
			return null;
		}
		PathTarget target = tracked.getPathTarget().withX(lp.getSceneX()).withY(lp.getSceneY());
		return new TargetResolver.Resolved(tracked.getKind(), tracked.getTargetName(), anchor,
			tracked.getSizeX(), tracked.getSizeY(), target, null, false);
	}

	private static boolean actorStillPresent(WorldView wv, Actor actor)
	{
		if (actor instanceof NPC)
		{
			for (NPC npc : wv.npcs())
			{
				if (npc == actor)
				{
					return true;
				}
			}
			return false;
		}
		for (Player p : wv.players())
		{
			if (p == actor)
			{
				return true;
			}
		}
		return false;
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		Player player = client.getLocalPlayer();
		WorldView wv = client.getTopLevelWorldView();
		if (player == null || wv == null)
		{
			state = PredictionState.EMPTY;
			return;
		}

		boolean running = resolveRunning();
		WorldPoint playerTile = player.getWorldLocation();

		if (pendingWalk)
		{
			completePendingMinimapWalk(wv, player, running);
		}

		MenuEntry[] entries = client.getMenuEntries();
		MenuEntry entry;
		Tile walkTile;
		if (client.isMenuOpen())
		{
			entry = TargetResolver.hoveredMenuEntry(client, entries);
			walkTile = menuAnchorTile;
		}
		else
		{
			entry = TargetResolver.leftClickEntry(entries);
			walkTile = wv.getSelectedSceneTile();
			menuAnchorTile = walkTile;
		}

		TargetResolver.Resolved resolved = entry == null ? null : resolver.resolve(wv, entry, walkTile);
		HoverPrediction hover = null;
		if (resolved != null)
		{
			int attackRange = attackRangeFor(resolved, resolved.getActor() != null && resolved.getActor() == lockedActor);
			HoverKey key = new HoverKey(resolved.getTarget(), resolved.getKind(), attackRange, playerTile, running, tickVersion);
			if (!key.equals(lastHoverKey))
			{
				cachedHover = predict(wv, playerTile, resolved, running, attackRange);
				lastHoverKey = key;
			}
			hover = cachedHover;
		}
		else
		{
			lastHoverKey = null;
			cachedHover = null;
		}

		MovementRange range = state.getRange();
		int rangePlane = state.getRangePlane();
		if (config.showMovementRange())
		{
			if (rangeDirty || range == null)
			{
				range = computeRange(wv, playerTile);
				rangePlane = wv.getPlane();
				rangeDirty = false;
			}
		}
		else
		{
			range = null;
		}

		state = new PredictionState(hover,
			config.trackDestination() ? tracker.current() : null,
			config.trackDestination() ? lockTracker.current() : null,
			range, rangePlane, running);
	}

	/**
	 * A minimap walk has no hovered scene tile, so its destination is read
	 * from the client's own marker once that marker moves off the value it
	 * had at click time. The marker lags the click by about a game tick.
	 */
	private void completePendingMinimapWalk(WorldView wv, Player player, boolean running)
	{
		pendingWalkClientTicks++;
		LocalPoint destination = client.getLocalDestinationLocation();
		WorldPoint dest = destination == null ? null : WorldPoint.fromLocal(client, destination);
		boolean changed = dest != null && !dest.equals(walkBaseline);
		if (!changed)
		{
			if (pendingWalkClientTicks > PENDING_WALK_MAX_CLIENT_TICKS)
			{
				pendingWalk = false;
			}
			return;
		}
		pendingWalk = false;
		PathTarget target = PathTarget.tile(destination.getSceneX(), destination.getSceneY());
		TargetResolver.Resolved resolved = new TargetResolver.Resolved(TargetKind.TILE, null, dest, 1, 1, target, null, false);
		HoverPrediction prediction = predict(wv, player.getWorldLocation(), resolved, running, 0);
		if (prediction == null || !prediction.movesPlayer())
		{
			stopTracking();
			return;
		}
		tracker.start(prediction, player.getWorldLocation(), client.getTickCount(), false, false);
		trackedActor = null;
		notInteractingTicks = 0;
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!config.trackDestination() || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		MenuAction action = event.getMenuAction();
		if (!TargetResolver.isMovementAction(action))
		{
			// Inventory, spells and widgets do not move the player; leave any journey alone.
			return;
		}
		Player player = client.getLocalPlayer();
		WorldView wv = client.getTopLevelWorldView();
		if (player == null || wv == null)
		{
			return;
		}

		if (action == MenuAction.WALK)
		{
			walkBaseline = currentDestination();
			Tile walkTile = client.isMenuOpen() ? menuAnchorTile : hoveredWalkTile(wv);
			if (walkTile == null)
			{
				// No scene tile under the mouse: a minimap walk. Wait for the client's marker.
				pendingWalk = true;
				pendingWalkClientTicks = 0;
				return;
			}
			pendingWalk = false;
			TargetResolver.Resolved resolved = resolver.resolve(wv, event.getMenuEntry(), walkTile);
			HoverPrediction prediction = resolved == null ? null : predict(wv, player.getWorldLocation(), resolved, resolveRunning(), 0);
			if (prediction == null || !prediction.movesPlayer())
			{
				stopTracking();
				return;
			}
			tracker.start(prediction, player.getWorldLocation(), client.getTickCount(), false, false);
			trackedActor = null;
			notInteractingTicks = 0;
			return;
		}

		TargetResolver.Resolved resolved = resolver.resolve(wv, event.getMenuEntry(), null);
		if (resolved == null)
		{
			stopTracking();
			return;
		}
		boolean onLockedActor = resolved.getActor() != null && resolved.getActor() == lockedActor;
		int attackRange = attackRangeFor(resolved, onLockedActor);
		HoverPrediction prediction = predict(wv, player.getWorldLocation(), resolved, resolveRunning(), attackRange);
		if (prediction == null)
		{
			stopTracking();
			return;
		}
		boolean actorTarget = resolved.getActor() != null;
		if (!actorTarget && !prediction.movesPlayer())
		{
			stopTracking();
			return;
		}
		if (onLockedActor)
		{
			// The lock already shows this actor; a second counter would be noise.
			stopTracking();
			return;
		}
		boolean follow = actorTarget && resolved.isAttack() && config.followInteracting();
		tracker.start(prediction, player.getWorldLocation(), client.getTickCount(), follow, false);
		trackedActor = resolved.getActor();
		notInteractingTicks = 0;
	}

	/**
	 * The scene tile under the mouse, only while the game offers "Walk here"
	 * for it. Over the minimap the menu holds just "Cancel", so this is null.
	 */
	@Nullable
	private Tile hoveredWalkTile(WorldView wv)
	{
		Tile tile = wv.getSelectedSceneTile();
		if (tile == null)
		{
			return null;
		}
		for (MenuEntry e : client.getMenuEntries())
		{
			if (e.getType() == MenuAction.WALK)
			{
				return tile;
			}
		}
		return null;
	}

	// ----- Helpers -----

	/** Attack range to cut the route to, or 0 when the target is not being attacked. */
	private int attackRangeFor(TargetResolver.Resolved resolved, boolean locked)
	{
		if (resolved.getActor() == null)
		{
			return 0;
		}
		boolean attacking = resolved.isAttack() || (locked && config.lockAssumesAttack());
		if (!attacking)
		{
			return 0;
		}
		return Math.max(AttackReach.MELEE_RANGE, Math.min(AttackReach.MAX_RANGE, cachedAttackRange));
	}

	private boolean resolveRunning()
	{
		boolean runToggled = client.getVarpValue(VarPlayerID.OPTION_RUN) == 1;
		int ctrlMode = client.getVarbitValue(VarbitID.RUNINVERT_MODE);
		boolean ctrlHeld = client.isKeyPressed(KeyCode.KC_CONTROL);
		return RunStateResolver.willRun(config.movementMode(), runToggled, ctrlMode, ctrlHeld, client.getEnergy());
	}

	@Nullable
	private CollisionGrid baseCollisionGrid(WorldView wv, int plane)
	{
		CollisionData[] maps = wv.getCollisionMaps();
		if (maps == null || plane < 0 || plane >= maps.length || maps[plane] == null)
		{
			return null;
		}
		int[][] flags = maps[plane].getFlags();
		return flags == null ? null : new ArrayCollisionGrid(flags);
	}

	/** Scene collision for the player's plane with movement-blocking NPCs stamped in. Cached per game tick. */
	@Nullable
	private CollisionGrid currentGrid(WorldView wv)
	{
		int plane = wv.getPlane();
		if (currentGrid != null && currentGridPlane == plane)
		{
			return currentGrid;
		}
		CollisionGrid base = baseCollisionGrid(wv, plane);
		if (base == null)
		{
			currentGrid = null;
			return null;
		}
		BlockingData data = BlockingData.get();
		BlockedTilesGrid layered = null;
		for (NPC npc : wv.npcs())
		{
			NPCComposition comp = npc.getTransformedComposition();
			if (comp == null || !data.npcBlocksMovement(comp.getId()))
			{
				continue;
			}
			WorldArea area = npc.getWorldArea();
			if (area == null)
			{
				continue;
			}
			for (int x = area.getX(); x < area.getX() + area.getWidth(); x++)
			{
				for (int y = area.getY(); y < area.getY() + area.getHeight(); y++)
				{
					LocalPoint lp = LocalPoint.fromWorld(wv, x, y);
					if (lp == null)
					{
						continue;
					}
					if (layered == null)
					{
						layered = new BlockedTilesGrid(base);
					}
					layered.block(lp.getSceneX(), lp.getSceneY());
				}
			}
		}
		currentGrid = layered != null ? layered : base;
		currentGridPlane = plane;
		return currentGrid;
	}

	@Nullable
	private HoverPrediction predict(WorldView wv, WorldPoint playerTile, TargetResolver.Resolved resolved, boolean running, int attackRange)
	{
		int plane = wv.getPlane();
		PathTarget target = resolved.getTarget();
		WorldPoint anchor = resolved.getAnchor();
		TickEstimate zero = TickCalculator.estimate(0);

		if (anchor.getPlane() != plane)
		{
			return new HoverPrediction(resolved.getKind(), resolved.getName(), anchor, resolved.getSizeX(), resolved.getSizeY(),
				target, anchor, HoverPrediction.Status.DIFFERENT_PLANE, Collections.emptyList(), zero, running, 0, attackRange);
		}

		CollisionGrid grid = currentGrid(wv);
		LocalPoint playerLocal = LocalPoint.fromWorld(wv, playerTile);
		if (grid == null || playerLocal == null)
		{
			return null;
		}

		PathResult result = pathfinder.findPath(grid, playerLocal.getSceneX(), playerLocal.getSceneY(), target);
		if (attackRange > 0 && target.isActor())
		{
			result = AttackReach.apply(grid, result, target, attackRange);
		}

		if (!result.isFound())
		{
			return new HoverPrediction(resolved.getKind(), resolved.getName(), anchor, resolved.getSizeX(), resolved.getSizeY(),
				target, anchor, HoverPrediction.Status.UNREACHABLE, Collections.emptyList(), zero, running, 0, attackRange);
		}

		WorldPoint endpoint = WorldPoint.fromScene(wv, result.getEndX(), result.getEndY(), plane);
		HoverPrediction.Status status;
		if (result.isTruncated())
		{
			status = HoverPrediction.Status.TRUNCATED;
		}
		else if (!result.isExact())
		{
			status = HoverPrediction.Status.NEAREST_TILE;
		}
		else if (result.length() == 0)
		{
			status = HoverPrediction.Status.AT_DESTINATION;
		}
		else
		{
			status = HoverPrediction.Status.REACHABLE;
		}

		int shortfall = 0;
		if (!result.isExact())
		{
			int d = target.distance(result.getEndX(), result.getEndY());
			shortfall = target.isPlainTile() ? d : Math.max(0, d - 1);
		}

		return new HoverPrediction(resolved.getKind(), resolved.getName(), anchor, resolved.getSizeX(), resolved.getSizeY(),
			target, endpoint, status, toWorldPoints(wv, result, plane), TickCalculator.estimate(result.length()), running, shortfall, attackRange);
	}

	private static List<WorldPoint> toWorldPoints(WorldView wv, @Nullable PathResult result, int plane)
	{
		if (result == null || result.length() == 0)
		{
			return Collections.emptyList();
		}
		int[] xs = result.getPathX();
		int[] ys = result.getPathY();
		List<WorldPoint> tiles = new ArrayList<>(xs.length);
		for (int i = 0; i < xs.length; i++)
		{
			tiles.add(WorldPoint.fromScene(wv, xs[i], ys[i], plane));
		}
		return Collections.unmodifiableList(tiles);
	}

	@Nullable
	private MovementRange computeRange(WorldView wv, WorldPoint playerTile)
	{
		CollisionGrid grid = currentGrid(wv);
		LocalPoint playerLocal = LocalPoint.fromWorld(wv, playerTile);
		if (grid == null || playerLocal == null)
		{
			return null;
		}
		return MovementRangeCalculator.compute(grid, playerLocal.getSceneX(), playerLocal.getSceneY(), config.maxRangeTicks());
	}
}
