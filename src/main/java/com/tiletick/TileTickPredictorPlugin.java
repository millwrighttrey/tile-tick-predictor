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
import com.tiletick.overlay.FixedInfoOverlay;
import com.tiletick.overlay.FloatingInfoOverlay;
import com.tiletick.overlay.MovementRangeOverlay;
import com.tiletick.overlay.PathOverlay;
import com.tiletick.pathfinding.ArrayCollisionGrid;
import com.tiletick.pathfinding.CollisionGrid;
import com.tiletick.pathfinding.GamePathfinder;
import com.tiletick.pathfinding.PathResult;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.PredictionState;
import com.tiletick.state.TrackedDestination;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.GameState;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * Predicts how many game ticks it takes to reach the tile under the mouse.
 *
 * <p>All computation happens on the client thread inside event handlers and
 * produces an immutable {@link PredictionState} that the overlays read. The
 * pathfinder runs only when the hover key (hovered tile, player tile, plane,
 * run state, tick) changes, so moving the mouse within one tile costs nothing.
 */
@Slf4j
@PluginDescriptor(
	name = "Tile Tick Predictor",
	description = "Shows how many game ticks it takes to run or walk to the tile under your mouse, using the game's own pathfinding",
	tags = {"tick", "tile", "path", "movement", "run", "walk", "distance", "overlay"}
)
public class TileTickPredictorPlugin extends Plugin
{
	private static final long NO_KEY = Long.MIN_VALUE;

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

	private final GamePathfinder pathfinder = new GamePathfinder();
	private final DestinationTracker tracker = new DestinationTracker();

	private volatile PredictionState state = PredictionState.EMPTY;

	private long lastHoverKey = NO_KEY;
	@Nullable
	private HoverPrediction cachedHover;
	/** Tile under the mouse when the right-click menu opened; frozen while it stays open. */
	@Nullable
	private Tile menuAnchorTile;
	/** Bumped every game tick so collision changes (doors, gates) invalidate the hover cache. */
	private int tickVersion;
	private boolean rangeDirty = true;

	@Override
	protected void startUp()
	{
		overlayManager.add(pathOverlay);
		overlayManager.add(movementRangeOverlay);
		overlayManager.add(floatingInfoOverlay);
		overlayManager.add(fixedInfoOverlay);
		resetState();
		log.debug("Tile Tick Predictor started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(pathOverlay);
		overlayManager.remove(movementRangeOverlay);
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

	private void resetState()
	{
		state = PredictionState.EMPTY;
		lastHoverKey = NO_KEY;
		cachedHover = null;
		menuAnchorTile = null;
		tracker.clear();
		rangeDirty = true;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			resetState();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (TileTickPredictorConfig.GROUP.equals(event.getGroup()))
		{
			lastHoverKey = NO_KEY;
			rangeDirty = true;
			if (!config.trackDestination())
			{
				tracker.clear();
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tickVersion++;
		rangeDirty = true;
		lastHoverKey = NO_KEY;

		if (!tracker.isActive() || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		Player player = client.getLocalPlayer();
		WorldView wv = client.getTopLevelWorldView();
		if (player == null || wv == null)
		{
			tracker.clear();
			return;
		}

		TrackedDestination tracked = tracker.current();
		WorldPoint playerTile = player.getWorldLocation();
		WorldPoint gameDestination = null;
		LocalPoint destinationLocal = client.getLocalDestinationLocation();
		if (destinationLocal != null)
		{
			gameDestination = WorldPoint.fromLocal(client, destinationLocal);
		}

		PathResult remaining = null;
		List<WorldPoint> remainingTiles = Collections.emptyList();
		CollisionGrid grid = collisionGrid(wv, wv.getPlane());
		LocalPoint playerLocal = LocalPoint.fromWorld(wv, playerTile);
		LocalPoint endLocal = tracked != null ? LocalPoint.fromWorld(wv, tracked.getPredictedEnd()) : null;
		if (grid != null && playerLocal != null && endLocal != null)
		{
			remaining = pathfinder.findPath(grid, playerLocal.getSceneX(), playerLocal.getSceneY(),
				endLocal.getSceneX(), endLocal.getSceneY());
			remainingTiles = toWorldPoints(wv, remaining, wv.getPlane());
		}

		tracker.onGameTick(client.getTickCount(), playerTile, gameDestination, remaining, remainingTiles,
			config.arrivalLingerTicks());

		TrackedDestination after = tracker.current();
		if (after != null && after.hasMismatch() && tracked != null && tracked.getGameDestination() == null)
		{
			log.debug("Destination mismatch: predicted {} but client walks to {}", after.getPredictedEnd(), after.getGameDestination());
		}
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

		Tile hovered;
		if (client.isMenuOpen())
		{
			hovered = menuAnchorTile;
		}
		else
		{
			hovered = hoveredWalkableTile(wv);
			menuAnchorTile = hovered;
		}

		HoverPrediction hover = null;
		if (hovered != null)
		{
			long key = hoverKey(hovered, playerTile, running);
			if (key != lastHoverKey)
			{
				cachedHover = predict(wv, player, playerTile, hovered, running);
				lastHoverKey = key;
			}
			hover = cachedHover;
		}
		else
		{
			lastHoverKey = NO_KEY;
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

		state = new PredictionState(hover, config.trackDestination() ? tracker.current() : null, range, rangePlane, running);
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!config.trackDestination() || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		MenuAction action = event.getMenuAction();
		if (action == MenuAction.WALK)
		{
			Player player = client.getLocalPlayer();
			HoverPrediction hover = cachedHover;
			if (player == null || hover == null || !hover.movesPlayer())
			{
				tracker.clear();
				return;
			}
			tracker.start(hover, player.getWorldLocation(), client.getTickCount());
			return;
		}
		if (causesMovement(action))
		{
			// Walking to an object, NPC or item uses different arrival rules we do not model.
			tracker.clear();
		}
	}

	private static boolean causesMovement(MenuAction action)
	{
		switch (action)
		{
			case GAME_OBJECT_FIRST_OPTION:
			case GAME_OBJECT_SECOND_OPTION:
			case GAME_OBJECT_THIRD_OPTION:
			case GAME_OBJECT_FOURTH_OPTION:
			case GAME_OBJECT_FIFTH_OPTION:
			case WIDGET_TARGET_ON_GAME_OBJECT:
			case NPC_FIRST_OPTION:
			case NPC_SECOND_OPTION:
			case NPC_THIRD_OPTION:
			case NPC_FOURTH_OPTION:
			case NPC_FIFTH_OPTION:
			case WIDGET_TARGET_ON_NPC:
			case GROUND_ITEM_FIRST_OPTION:
			case GROUND_ITEM_SECOND_OPTION:
			case GROUND_ITEM_THIRD_OPTION:
			case GROUND_ITEM_FOURTH_OPTION:
			case GROUND_ITEM_FIFTH_OPTION:
			case WIDGET_TARGET_ON_GROUND_ITEM:
			case PLAYER_FIRST_OPTION:
			case PLAYER_SECOND_OPTION:
			case PLAYER_THIRD_OPTION:
			case PLAYER_FOURTH_OPTION:
			case PLAYER_FIFTH_OPTION:
			case PLAYER_SIXTH_OPTION:
			case PLAYER_SEVENTH_OPTION:
			case PLAYER_EIGHTH_OPTION:
			case WIDGET_TARGET_ON_PLAYER:
				return true;
			default:
				return false;
		}
	}

	/**
	 * The tile under the mouse, but only while the game would offer "Walk here"
	 * for it. Hovering the inventory, chat or other widgets yields null even
	 * though the client still remembers the last scene tile.
	 */
	@Nullable
	private Tile hoveredWalkableTile(WorldView wv)
	{
		Tile tile = wv.getSelectedSceneTile();
		if (tile == null)
		{
			return null;
		}
		MenuEntry[] entries = client.getMenuEntries();
		for (MenuEntry entry : entries)
		{
			if (entry.getType() == MenuAction.WALK)
			{
				return tile;
			}
		}
		return null;
	}

	private boolean resolveRunning()
	{
		boolean runToggled = client.getVarpValue(VarPlayerID.OPTION_RUN) == 1;
		int ctrlMode = client.getVarbitValue(VarbitID.RUNINVERT_MODE);
		boolean ctrlHeld = client.isKeyPressed(KeyCode.KC_CONTROL);
		return RunStateResolver.willRun(config.movementMode(), runToggled, ctrlMode, ctrlHeld, client.getEnergy());
	}

	private long hoverKey(Tile tile, WorldPoint playerTile, boolean running)
	{
		Point scene = tile.getSceneLocation();
		long key = scene.getX() & 0xFF;
		key |= (long) (scene.getY() & 0xFF) << 8;
		key |= (long) (tile.getPlane() & 0x3) << 16;
		key |= (long) (playerTile.getX() & 0x3FFF) << 18;
		key |= (long) (playerTile.getY() & 0x3FFF) << 32;
		key |= (long) (playerTile.getPlane() & 0x3) << 46;
		key |= (running ? 1L : 0L) << 48;
		key |= (long) (tickVersion & 0x3FFF) << 49;
		return key;
	}

	@Nullable
	private CollisionGrid collisionGrid(WorldView wv, int plane)
	{
		CollisionData[] maps = wv.getCollisionMaps();
		if (maps == null || plane < 0 || plane >= maps.length || maps[plane] == null)
		{
			return null;
		}
		int[][] flags = maps[plane].getFlags();
		return flags == null ? null : new ArrayCollisionGrid(flags);
	}

	@Nullable
	private HoverPrediction predict(WorldView wv, Player player, WorldPoint playerTile, Tile hovered, boolean running)
	{
		int plane = wv.getPlane();
		Point targetScene = hovered.getSceneLocation();
		WorldPoint target = WorldPoint.fromScene(wv, targetScene.getX(), targetScene.getY(), hovered.getPlane());

		if (hovered.getPlane() != plane)
		{
			return new HoverPrediction(target, target, HoverPrediction.Status.DIFFERENT_PLANE,
				Collections.emptyList(), TickCalculator.estimate(0), running, 0);
		}

		CollisionGrid grid = collisionGrid(wv, plane);
		LocalPoint playerLocal = LocalPoint.fromWorld(wv, playerTile);
		if (grid == null || playerLocal == null)
		{
			return null;
		}

		PathResult result = pathfinder.findPath(grid, playerLocal.getSceneX(), playerLocal.getSceneY(),
			targetScene.getX(), targetScene.getY());

		if (!result.isFound())
		{
			return new HoverPrediction(target, target, HoverPrediction.Status.UNREACHABLE,
				Collections.emptyList(), TickCalculator.estimate(0), running, 0);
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

		return new HoverPrediction(target, endpoint, status, toWorldPoints(wv, result, plane),
			TickCalculator.estimate(result.length()), running, result.endDistanceToTarget());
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
		CollisionGrid grid = collisionGrid(wv, wv.getPlane());
		LocalPoint playerLocal = LocalPoint.fromWorld(wv, playerTile);
		if (grid == null || playerLocal == null)
		{
			return null;
		}
		return MovementRangeCalculator.compute(grid, playerLocal.getSceneX(), playerLocal.getSceneY(), config.maxRangeTicks());
	}
}
