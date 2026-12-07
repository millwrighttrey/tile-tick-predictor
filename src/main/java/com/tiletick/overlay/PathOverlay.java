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

import com.tiletick.TileTickPredictorConfig;
import com.tiletick.TileTickPredictorPlugin;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.PredictionState;
import com.tiletick.state.TrackedDestination;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Stroke;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * Draws the predicted route and destination on the ground. Green for running,
 * blue for walking, yellow for a reachable destination, red for an unreachable
 * one. A tracked destination's remaining route is drawn with a thicker border.
 */
public class PathOverlay extends Overlay
{
	private final Client client;
	private final TileTickPredictorPlugin plugin;
	private final TileTickPredictorConfig config;

	@Inject
	PathOverlay(Client client, TileTickPredictorPlugin plugin, TileTickPredictorConfig config)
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
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return null;
		}

		HoverPrediction hover = state.getHover();
		if (hover != null && config.showPath())
		{
			Stroke stroke = new BasicStroke(config.pathStrokeWidth());
			Color route = hover.isRunning() ? config.runPathColor() : config.walkPathColor();
			drawTiles(graphics, wv, hover.getPathTiles(), route, stroke);

			Color destination = hover.reachesTarget() ? config.destinationColor() : config.unreachableColor();
			drawTile(graphics, wv, hover.getTarget(), destination, stroke);
			if (!hover.reachesTarget() && hover.movesPlayer())
			{
				drawTile(graphics, wv, hover.getEndpoint(), config.destinationColor(), stroke);
			}
		}

		TrackedDestination tracked = state.getTracked();
		if (tracked != null && config.showTrackingPath() && !tracked.isArrived())
		{
			Stroke stroke = new BasicStroke(config.pathStrokeWidth() + 1);
			Color route = tracked.isRunning() ? config.runPathColor() : config.walkPathColor();
			drawTiles(graphics, wv, tracked.getRemainingTiles(), route, stroke);
			drawTile(graphics, wv, tracked.getPredictedEnd(), config.destinationColor(), stroke);
		}
		return null;
	}

	private void drawTiles(Graphics2D graphics, WorldView wv, List<WorldPoint> tiles, Color color, Stroke stroke)
	{
		for (WorldPoint tile : tiles)
		{
			drawTile(graphics, wv, tile, color, stroke);
		}
	}

	private void drawTile(Graphics2D graphics, WorldView wv, WorldPoint tile, Color color, Stroke stroke)
	{
		if (tile == null)
		{
			return;
		}
		LocalPoint lp = LocalPoint.fromWorld(wv, tile);
		if (lp == null)
		{
			return;
		}
		Polygon poly = Perspective.getCanvasTilePoly(client, lp);
		if (poly == null)
		{
			return;
		}
		Color border = new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(255, color.getAlpha() + 100));
		OverlayUtil.renderPolygon(graphics, poly, border, color, stroke);
	}
}
