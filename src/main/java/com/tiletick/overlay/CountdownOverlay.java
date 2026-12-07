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
package com.tiletick.overlay;

import com.tiletick.CountdownPlacement;
import com.tiletick.TileTickPredictorConfig;
import com.tiletick.TileTickPredictorPlugin;
import com.tiletick.state.PredictionState;
import com.tiletick.state.TrackedDestination;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * Remaining-tick countdown for a clicked or locked destination, drawn above
 * the player and/or on the destination (above the NPC for actor targets).
 * The number is recomputed every game tick from the player's true position,
 * so it counts down as the player moves and climbs again if a followed actor
 * walks away.
 */
public class CountdownOverlay extends Overlay
{
	private static final int HEAD_CLEARANCE = 40;
	/** Vertical distance between stacked labels above the player, in world units. */
	private static final int LINE_SPACING = 60;

	private final Client client;
	private final TileTickPredictorPlugin plugin;
	private final TileTickPredictorConfig config;

	@Inject
	CountdownOverlay(Client client, TileTickPredictorPlugin plugin, TileTickPredictorConfig config)
	{
		super(plugin);
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		PredictionState state = plugin.getState();
		graphics.setFont(FontManager.getRunescapeBoldFont());
		int playerLines = 0;

		TrackedDestination locked = state.getLocked();
		if (locked != null && config.lockPlacement() != CountdownPlacement.OFF)
		{
			TickText.Label label = TickText.forCountdown(locked, config);
			CountdownPlacement placement = config.lockPlacement();
			if (placement == CountdownPlacement.ABOVE_PLAYER || placement == CountdownPlacement.BOTH)
			{
				drawAbovePlayer(graphics, label, playerLines++);
			}
			if (placement == CountdownPlacement.ON_DESTINATION || placement == CountdownPlacement.BOTH)
			{
				drawAboveActor(graphics, plugin.getLockedActor(), label);
			}
		}

		TrackedDestination tracked = state.getTracked();
		CountdownPlacement placement = config.countdownPlacement();
		if (tracked != null && placement != CountdownPlacement.OFF)
		{
			TickText.Label label = TickText.forCountdown(tracked, config);
			if (placement == CountdownPlacement.ABOVE_PLAYER || placement == CountdownPlacement.BOTH)
			{
				drawAbovePlayer(graphics, label, playerLines++);
			}
			if (placement == CountdownPlacement.ON_DESTINATION || placement == CountdownPlacement.BOTH)
			{
				Actor actor = tracked.isActorTarget() ? plugin.getTrackedActor() : null;
				if (actor != null)
				{
					drawAboveActor(graphics, actor, label);
				}
				else
				{
					drawOnTile(graphics, tracked, label);
				}
			}
		}
		return null;
	}

	/** Stacks labels above the player's head, first line nearest the head. */
	private void drawAbovePlayer(Graphics2D graphics, TickText.Label label, int line)
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return;
		}
		int lift = HEAD_CLEARANCE + line * LINE_SPACING;
		Point p = player.getCanvasTextLocation(graphics, label.text, player.getLogicalHeight() + lift);
		if (p != null)
		{
			OverlayUtil.renderTextLocation(graphics, p, label.text, label.color);
		}
	}

	private void drawAboveActor(Graphics2D graphics, Actor actor, TickText.Label label)
	{
		if (actor == null)
		{
			return;
		}
		Point p = actor.getCanvasTextLocation(graphics, label.text, actor.getLogicalHeight() + HEAD_CLEARANCE);
		if (p != null)
		{
			OverlayUtil.renderTextLocation(graphics, p, label.text, label.color);
		}
	}

	private void drawOnTile(Graphics2D graphics, TrackedDestination tracked, TickText.Label label)
	{
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return;
		}
		LocalPoint lp = LocalPoint.fromWorld(wv, tracked.getPredictedEnd());
		if (lp == null)
		{
			return;
		}
		Point p = Perspective.getCanvasTextLocation(client, graphics, lp, label.text, 0);
		if (p != null)
		{
			OverlayUtil.renderTextLocation(graphics, p, label.text, label.color);
		}
	}
}
