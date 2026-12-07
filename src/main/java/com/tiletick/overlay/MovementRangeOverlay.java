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
import com.tiletick.movement.MovementRange;
import com.tiletick.state.PredictionState;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Shades every tile reachable within N run ticks, one colour per tick ring,
 * and outlines only the outer edge of each ring so the picture stays readable.
 * Ring boundary drawing follows the approach of the Movement Range plugin (BSD-2).
 */
public class MovementRangeOverlay extends Overlay
{
	private static final BasicStroke EDGE = new BasicStroke(1.5f);

	private final Client client;
	private final TileTickPredictorPlugin plugin;
	private final TileTickPredictorConfig config;

	@Inject
	MovementRangeOverlay(Client client, TileTickPredictorPlugin plugin, TileTickPredictorConfig config)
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
		if (!config.showMovementRange())
		{
			return null;
		}
		PredictionState state = plugin.getState();
		MovementRange range = state.getRange();
		WorldView wv = client.getTopLevelWorldView();
		if (range == null || wv == null || wv.getPlane() != state.getRangePlane())
		{
			return null;
		}

		int span = range.getSpan();
		int minX = range.getMinX();
		int minY = range.getMinY();
		graphics.setStroke(EDGE);
		for (int lx = 0; lx < span; lx++)
		{
			for (int ly = 0; ly < span; ly++)
			{
				int x = minX + lx;
				int y = minY + ly;
				byte tier = range.tierAt(x, y);
				if (tier <= MovementRange.UNREACHED)
				{
					continue;
				}
				LocalPoint lp = LocalPoint.fromScene(x, y, wv);
				Polygon poly = Perspective.getCanvasTilePoly(client, lp);
				if (poly == null || poly.npoints != 4)
				{
					continue;
				}
				Color fill = colorForTier(tier);
				graphics.setColor(fill);
				graphics.fill(poly);

				Color edge = new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), Math.min(255, fill.getAlpha() + 120));
				graphics.setColor(edge);
				int[] px = poly.xpoints;
				int[] py = poly.ypoints;
				// Perspective.getCanvasTilePoly orders points SW, NW, NE, SE.
				if (outward(range, x - 1, y, tier))
				{
					graphics.drawLine(px[0], py[0], px[1], py[1]); // west edge
				}
				if (outward(range, x, y + 1, tier))
				{
					graphics.drawLine(px[1], py[1], px[2], py[2]); // north edge
				}
				if (outward(range, x + 1, y, tier))
				{
					graphics.drawLine(px[2], py[2], px[3], py[3]); // east edge
				}
				if (outward(range, x, y - 1, tier))
				{
					graphics.drawLine(px[3], py[3], px[0], py[0]); // south edge
				}
			}
		}
		return null;
	}

	/** An edge is drawn when the neighbour is in a later ring or out of range. */
	private static boolean outward(MovementRange range, int x, int y, byte tier)
	{
		byte neighbour = range.tierAt(x, y);
		if (neighbour == MovementRange.UNREACHED)
		{
			return true;
		}
		if (neighbour == MovementRange.ORIGIN)
		{
			return false;
		}
		return neighbour > tier;
	}

	private Color colorForTier(byte tier)
	{
		switch (tier)
		{
			case 1:
				return config.rangeTier1Color();
			case 2:
				return config.rangeTier2Color();
			default:
				return config.rangeTier3Color();
		}
	}
}
