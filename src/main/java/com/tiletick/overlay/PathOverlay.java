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

import com.tiletick.PathStyle;
import com.tiletick.TileTickPredictorConfig;
import com.tiletick.TileTickPredictorPlugin;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.PredictionState;
import com.tiletick.state.TargetKind;
import com.tiletick.state.TrackedDestination;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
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
 * one. The route can be a line through tile centres (default), tile outlines,
 * or filled tiles. While a clicked journey is in progress only that journey's
 * remaining route is drawn, so the picture does not chase the mouse.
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
		PathStyle style = config.pathStyle();
		if (style == PathStyle.OFF)
		{
			return null;
		}
		PredictionState state = plugin.getState();
		WorldView wv = client.getTopLevelWorldView();
		Player player = client.getLocalPlayer();
		if (wv == null || player == null)
		{
			return null;
		}
		Stroke stroke = new BasicStroke(config.pathStrokeWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
		Stroke thin = new BasicStroke(1f);

		TrackedDestination tracked = state.getTracked();
		boolean journeyActive = tracked != null && !tracked.isArrived();

		HoverPrediction hover = state.getHover();
		boolean showHover = hover != null && !(config.hideHoverWhileMoving() && journeyActive);
		if (showHover)
		{
			Color route = hover.isRunning() ? config.runPathColor() : config.walkPathColor();
			drawRoute(graphics, wv, player, hover.getPathTiles(), route, style, stroke);

			Color destination = hover.reachesTarget() ? config.destinationColor() : config.unreachableColor();
			if (hover.isPlainTile())
			{
				drawTileOutline(graphics, wv, hover.getTarget(), destination, thin, style == PathStyle.FILLED);
				if (!hover.reachesTarget() && hover.movesPlayer())
				{
					drawTileOutline(graphics, wv, hover.getEndpoint(), config.destinationColor(), thin, style == PathStyle.FILLED);
				}
			}
			else
			{
				drawFootprint(graphics, wv, hover.getTarget(), hover.getSizeX(), hover.getSizeY(), destination, thin);
				if (hover.movesPlayer())
				{
					drawTileOutline(graphics, wv, hover.getEndpoint(), config.destinationColor(), thin, style == PathStyle.FILLED);
				}
			}
		}

		TrackedDestination locked = state.getLocked();
		if (locked != null && config.showLockPath() && !locked.isArrived())
		{
			Color lockColor = config.lockColor();
			Color route = new Color(lockColor.getRed(), lockColor.getGreen(), lockColor.getBlue(), 150);
			drawRoute(graphics, wv, player, locked.getRemainingTiles(), route, style, stroke);
			drawFootprint(graphics, wv, locked.getTarget(), locked.getSizeX(), locked.getSizeY(), route, thin);
			List<WorldPoint> rem = locked.getRemainingTiles();
			if (!rem.isEmpty())
			{
				drawTileOutline(graphics, wv, rem.get(rem.size() - 1), route, thin, style == PathStyle.FILLED);
			}
		}

		if (journeyActive && config.showTrackingPath())
		{
			Color route = tracked.isRunning() ? config.runPathColor() : config.walkPathColor();
			drawRoute(graphics, wv, player, tracked.getRemainingTiles(), route, style, stroke);
			if (tracked.getKind() == TargetKind.TILE)
			{
				drawTileOutline(graphics, wv, tracked.getPredictedEnd(), config.destinationColor(), thin, style == PathStyle.FILLED);
			}
			else
			{
				drawFootprint(graphics, wv, tracked.getTarget(), tracked.getSizeX(), tracked.getSizeY(), config.destinationColor(), thin);
				List<WorldPoint> rem = tracked.getRemainingTiles();
				if (!rem.isEmpty())
				{
					drawTileOutline(graphics, wv, rem.get(rem.size() - 1), config.destinationColor(), thin, style == PathStyle.FILLED);
				}
			}
		}
		return null;
	}

	private void drawRoute(Graphics2D graphics, WorldView wv, Player player, List<WorldPoint> tiles,
						   Color color, PathStyle style, Stroke stroke)
	{
		if (tiles.isEmpty())
		{
			return;
		}
		if (style == PathStyle.LINE)
		{
			drawLine(graphics, wv, player, tiles, color, stroke);
			return;
		}
		boolean fill = style == PathStyle.FILLED;
		for (WorldPoint tile : tiles)
		{
			drawTileOutline(graphics, wv, tile, color, stroke, fill);
		}
	}

	/** Polyline from the player's current (interpolated) position through each tile centre. */
	private void drawLine(Graphics2D graphics, WorldView wv, Player player, List<WorldPoint> tiles, Color color, Stroke stroke)
	{
		int plane = wv.getPlane();
		Path2D.Float path = new Path2D.Float();
		boolean started = false;

		LocalPoint start = player.getLocalLocation();
		Point p = start == null ? null : Perspective.localToCanvas(client, start, plane);
		if (p != null)
		{
			path.moveTo(p.getX(), p.getY());
			started = true;
		}
		for (WorldPoint tile : tiles)
		{
			LocalPoint lp = LocalPoint.fromWorld(wv, tile);
			if (lp == null)
			{
				continue;
			}
			Point c = Perspective.localToCanvas(client, lp, plane);
			if (c == null)
			{
				continue;
			}
			if (started)
			{
				path.lineTo(c.getX(), c.getY());
			}
			else
			{
				path.moveTo(c.getX(), c.getY());
				started = true;
			}
		}
		if (!started)
		{
			return;
		}
		graphics.setStroke(stroke);
		graphics.setColor(new Color(0, 0, 0, Math.min(255, color.getAlpha())));
		graphics.translate(1, 1);
		graphics.draw(path);
		graphics.translate(-1, -1);
		graphics.setColor(color);
		graphics.draw(path);
	}

	/** Thin outline of every tile an object or actor occupies. */
	private void drawFootprint(Graphics2D graphics, WorldView wv, WorldPoint anchor, int sizeX, int sizeY, Color color, Stroke stroke)
	{
		if (anchor == null)
		{
			return;
		}
		Color faint = new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(40, color.getAlpha() / 2));
		for (int dx = 0; dx < sizeX; dx++)
		{
			for (int dy = 0; dy < sizeY; dy++)
			{
				drawTileOutline(graphics, wv, anchor.dx(dx).dy(dy), faint, stroke, false);
			}
		}
	}

	private void drawTileOutline(Graphics2D graphics, WorldView wv, WorldPoint tile, Color color, Stroke stroke, boolean fill)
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
		Color border = new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(255, color.getAlpha() + 60));
		Color fillColor = fill ? new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(90, color.getAlpha())) : null;
		if (fillColor != null)
		{
			OverlayUtil.renderPolygon(graphics, poly, border, fillColor, stroke);
		}
		else
		{
			OverlayUtil.renderPolygon(graphics, poly, border, stroke);
		}
	}
}
