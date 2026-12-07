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

import com.tiletick.pathfinding.BlockingData;
import com.tiletick.pathfinding.PathTarget;
import com.tiletick.state.TargetKind;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

/**
 * Turns a menu entry (the option the player is about to click, or just
 * clicked) into a {@link PathTarget} the pathfinder can aim at.
 *
 * <p>Objects are looked up on their tile so their shape, rotation and
 * footprint are known; NPCs and players become actor targets sized by their
 * footprint; ground items and "Walk here" become plain tiles. Anything that
 * does not move the player (inventory, spells, widgets) resolves to null.
 */
final class TargetResolver
{
	/** A resolved target plus what it was resolved from. */
	@Value
	static class Resolved
	{
		TargetKind kind;
		@Nullable
		String name;
		/** South-west tile of the footprint. */
		WorldPoint anchor;
		int sizeX;
		int sizeY;
		PathTarget target;
		/** The NPC or player, so a moving target can be followed. */
		@Nullable
		Actor actor;
		/** True when the option is "Attack", so the route ends at the first tile in attack range. */
		boolean attack;
	}

	private static boolean isAttackOption(MenuEntry entry)
	{
		String option = entry.getOption();
		return option != null && option.equalsIgnoreCase("Attack");
	}

	private final Client client;

	TargetResolver(Client client)
	{
		this.client = client;
	}

	/**
	 * The entry a left click would act on. RuneLite lists Examine and its own
	 * entries at the end of the array even though they are never the left
	 * click, so those are skipped from the end.
	 */
	@Nullable
	static MenuEntry leftClickEntry(MenuEntry[] entries)
	{
		for (int i = entries.length - 1; i >= 0; i--)
		{
			MenuEntry entry = entries[i];
			if (!isNeverLeftClick(entry.getType()))
			{
				return entry;
			}
		}
		return null;
	}

	/** With the right-click menu open: the entry under the mouse, or the top entry. */
	static MenuEntry hoveredMenuEntry(Client client, MenuEntry[] entries)
	{
		Point mouse = client.getMouseCanvasPosition();
		if (mouse == null || entries.length == 0)
		{
			return entries.length == 0 ? null : entries[0];
		}
		int menuX = client.getMenuX();
		int menuY = client.getMenuY();
		int menuWidth = client.getMenuWidth();
		int dy = mouse.getY() - menuY - MENU_HEADER_HEIGHT;
		if (dy < 0)
		{
			return entries[0];
		}
		int idx = entries.length - 1 - dy / MENU_ROW_HEIGHT;
		if (mouse.getX() > menuX && mouse.getX() < menuX + menuWidth && idx >= 0 && idx < entries.length)
		{
			return entries[idx];
		}
		return entries[0];
	}

	private static final int MENU_HEADER_HEIGHT = 19;
	private static final int MENU_ROW_HEIGHT = 15;

	private static boolean isNeverLeftClick(MenuAction type)
	{
		switch (type)
		{
			case EXAMINE_ITEM_GROUND:
			case EXAMINE_NPC:
			case EXAMINE_OBJECT:
			case RUNELITE:
			case RUNELITE_HIGH_PRIORITY:
			case RUNELITE_INFOBOX:
			case RUNELITE_OVERLAY:
			case RUNELITE_OVERLAY_CONFIG:
			case RUNELITE_PLAYER:
				return true;
			default:
				return false;
		}
	}

	/** Whether clicking this option makes the player walk somewhere we can model. */
	static boolean isMovementAction(MenuAction type)
	{
		switch (type)
		{
			case WALK:
			case GAME_OBJECT_FIRST_OPTION:
			case GAME_OBJECT_SECOND_OPTION:
			case GAME_OBJECT_THIRD_OPTION:
			case GAME_OBJECT_FOURTH_OPTION:
			case GAME_OBJECT_FIFTH_OPTION:
			case WIDGET_TARGET_ON_GAME_OBJECT:
			case ITEM_USE_ON_GAME_OBJECT:
			case GROUND_ITEM_FIRST_OPTION:
			case GROUND_ITEM_SECOND_OPTION:
			case GROUND_ITEM_THIRD_OPTION:
			case GROUND_ITEM_FOURTH_OPTION:
			case GROUND_ITEM_FIFTH_OPTION:
			case WIDGET_TARGET_ON_GROUND_ITEM:
			case ITEM_USE_ON_GROUND_ITEM:
			case NPC_FIRST_OPTION:
			case NPC_SECOND_OPTION:
			case NPC_THIRD_OPTION:
			case NPC_FOURTH_OPTION:
			case NPC_FIFTH_OPTION:
			case WIDGET_TARGET_ON_NPC:
			case ITEM_USE_ON_NPC:
			case PLAYER_FIRST_OPTION:
			case PLAYER_SECOND_OPTION:
			case PLAYER_THIRD_OPTION:
			case PLAYER_FOURTH_OPTION:
			case PLAYER_FIFTH_OPTION:
			case PLAYER_SIXTH_OPTION:
			case PLAYER_SEVENTH_OPTION:
			case PLAYER_EIGHTH_OPTION:
			case WIDGET_TARGET_ON_PLAYER:
			case ITEM_USE_ON_PLAYER:
				return true;
			default:
				return false;
		}
	}

	/**
	 * @param walkTile the scene tile to use for a plain "Walk here" (the hovered tile); may be null
	 */
	@Nullable
	Resolved resolve(WorldView wv, MenuEntry entry, @Nullable Tile walkTile)
	{
		MenuAction type = entry.getType();
		if (!isMovementAction(type))
		{
			return null;
		}
		int plane = wv.getPlane();
		switch (type)
		{
			case WALK:
				return walkTile == null ? null : tile(wv, walkTile.getSceneLocation().getX(), walkTile.getSceneLocation().getY(), walkTile.getPlane());

			case GAME_OBJECT_FIRST_OPTION:
			case GAME_OBJECT_SECOND_OPTION:
			case GAME_OBJECT_THIRD_OPTION:
			case GAME_OBJECT_FOURTH_OPTION:
			case GAME_OBJECT_FIFTH_OPTION:
			case WIDGET_TARGET_ON_GAME_OBJECT:
			case ITEM_USE_ON_GAME_OBJECT:
				return object(wv, entry.getParam0(), entry.getParam1(), entry.getIdentifier(), plane);

			case GROUND_ITEM_FIRST_OPTION:
			case GROUND_ITEM_SECOND_OPTION:
			case GROUND_ITEM_THIRD_OPTION:
			case GROUND_ITEM_FOURTH_OPTION:
			case GROUND_ITEM_FIFTH_OPTION:
			case WIDGET_TARGET_ON_GROUND_ITEM:
			case ITEM_USE_ON_GROUND_ITEM:
			{
				Resolved r = tile(wv, entry.getParam0(), entry.getParam1(), plane);
				return r == null ? null : new Resolved(TargetKind.GROUND_ITEM, null, r.anchor, 1, 1, r.target, null, false);
			}

			default:
				return actor(wv, entry.getActor(), isAttackOption(entry));
		}
	}

	@Nullable
	private Resolved tile(WorldView wv, int sceneX, int sceneY, int plane)
	{
		WorldPoint anchor = WorldPoint.fromScene(wv, sceneX, sceneY, plane);
		return new Resolved(TargetKind.TILE, null, anchor, 1, 1, PathTarget.tile(sceneX, sceneY), null, false);
	}

	@Nullable
	private Resolved object(WorldView wv, int sceneX, int sceneY, int objectId, int plane)
	{
		TileObject object = findTileObject(wv, sceneX, sceneY, objectId, plane);
		if (object == null)
		{
			return null;
		}
		int x = sceneX;
		int y = sceneY;
		int sizeX = 1;
		int sizeY = 1;
		int config;
		if (object instanceof GameObject)
		{
			GameObject go = (GameObject) object;
			Point min = go.getSceneMinLocation();
			x = min.getX();
			y = min.getY();
			sizeX = go.sizeX();
			sizeY = go.sizeY();
			config = go.getConfig();
		}
		else if (object instanceof WallObject)
		{
			config = ((WallObject) object).getConfig();
		}
		else if (object instanceof DecorativeObject)
		{
			config = ((DecorativeObject) object).getConfig();
		}
		else if (object instanceof GroundObject)
		{
			config = ((GroundObject) object).getConfig();
		}
		else
		{
			return null;
		}
		int rotation = (config >>> 6) & 0x3;
		int sideMask = BlockingData.get().objectSideMask(objectId, rotation);
		PathTarget target = PathTarget.object(x, y, sizeX, sizeY, config, sideMask);
		String name = null;
		ObjectComposition comp = client.getObjectDefinition(objectId);
		if (comp != null)
		{
			name = comp.getName();
		}
		WorldPoint anchor = WorldPoint.fromScene(wv, x, y, plane);
		return new Resolved(TargetKind.OBJECT, name, anchor, sizeX, sizeY, target, null, false);
	}

	@Nullable
	Resolved actor(WorldView wv, @Nullable Actor actor, boolean attack)
	{
		if (actor == null)
		{
			return null;
		}
		WorldPoint wp = actor.getWorldLocation();
		LocalPoint lp = wp == null ? null : LocalPoint.fromWorld(wv, wp);
		if (lp == null)
		{
			return null;
		}
		int size = 1;
		String name = actor.getName();
		TargetKind kind = TargetKind.PLAYER;
		if (actor instanceof NPC)
		{
			kind = TargetKind.NPC;
			NPC npc = (NPC) actor;
			NPCComposition comp = npc.getTransformedComposition();
			if (comp == null)
			{
				comp = npc.getComposition();
			}
			if (comp != null)
			{
				size = Math.max(1, comp.getSize());
				name = comp.getName();
			}
		}
		PathTarget target = PathTarget.actor(lp.getSceneX(), lp.getSceneY(), size);
		return new Resolved(kind, name, wp, size, size, target, actor, attack);
	}

	@Nullable
	private static TileObject findTileObject(WorldView wv, int x, int y, int id, int plane)
	{
		Scene scene = wv.getScene();
		if (scene == null)
		{
			return null;
		}
		Tile[][][] tiles = scene.getTiles();
		if (plane < 0 || plane >= tiles.length || x < 0 || x >= tiles[plane].length || y < 0 || y >= tiles[plane][x].length)
		{
			return null;
		}
		Tile tile = tiles[plane][x][y];
		if (tile == null)
		{
			return null;
		}
		GameObject[] gameObjects = tile.getGameObjects();
		if (gameObjects != null)
		{
			for (GameObject go : gameObjects)
			{
				if (go != null && go.getId() == id)
				{
					return go;
				}
			}
		}
		WallObject wall = tile.getWallObject();
		if (wall != null && wall.getId() == id)
		{
			return wall;
		}
		DecorativeObject deco = tile.getDecorativeObject();
		if (deco != null && deco.getId() == id)
		{
			return deco;
		}
		GroundObject ground = tile.getGroundObject();
		if (ground != null && ground.getId() == id)
		{
			return ground;
		}
		return null;
	}
}
