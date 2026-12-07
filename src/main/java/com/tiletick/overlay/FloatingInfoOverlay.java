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

import com.tiletick.OverlayPlacement;
import com.tiletick.TileTickPredictorConfig;
import com.tiletick.TileTickPredictorPlugin;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.PredictionState;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.PanelComponent;

/**
 * The read-out drawn beside the cursor or above the hovered tile. Active for
 * the {@link OverlayPlacement#MOUSE} and {@link OverlayPlacement#TILE} settings.
 */
public class FloatingInfoOverlay extends Overlay
{
	private static final int MOUSE_OFFSET_X = 14;
	private static final int MOUSE_OFFSET_Y = 18;
	private static final int TILE_GAP = 10;
	private static final int CANVAS_MARGIN = 4;

	private final Client client;
	private final TileTickPredictorPlugin plugin;
	private final TileTickPredictorConfig config;
	private final PanelComponent panel = new PanelComponent();
	/** Size from the previous frame, used to place this frame's panel before it is drawn. */
	private Dimension lastSize = new Dimension(InfoLines.PANEL_WIDTH, 60);

	@Inject
	FloatingInfoOverlay(Client client, TileTickPredictorPlugin plugin, TileTickPredictorConfig config)
	{
		super(plugin);
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setMovable(false);
		setSnappable(false);
		panel.setPreferredSize(new Dimension(InfoLines.PANEL_WIDTH, 0));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		OverlayPlacement placement = config.placement();
		if (!config.showInfoPanel() || placement == OverlayPlacement.FIXED)
		{
			return null;
		}
		PredictionState state = plugin.getState();
		if (!InfoLines.fill(panel, state, config))
		{
			return null;
		}

		Point anchor = placement == OverlayPlacement.TILE
			? tileAnchor(state.getHover())
			: mouseAnchor();
		if (anchor == null)
		{
			anchor = mouseAnchor();
		}
		if (anchor == null)
		{
			return null;
		}

		int x = anchor.getX();
		int y = anchor.getY();
		if (placement == OverlayPlacement.TILE && state.getHover() != null)
		{
			x -= lastSize.width / 2;
			y -= lastSize.height + TILE_GAP;
		}
		else
		{
			x += MOUSE_OFFSET_X;
			y += MOUSE_OFFSET_Y;
		}

		int maxX = client.getCanvasWidth() - lastSize.width - CANVAS_MARGIN;
		int maxY = client.getCanvasHeight() - lastSize.height - CANVAS_MARGIN;
		x = Math.max(CANVAS_MARGIN, Math.min(x, maxX));
		y = Math.max(CANVAS_MARGIN, Math.min(y, maxY));

		panel.setPreferredLocation(new java.awt.Point(x, y));
		Dimension size = panel.render(graphics);
		if (size != null)
		{
			lastSize = size;
		}
		return size;
	}

	private Point mouseAnchor()
	{
		Point mouse = client.getMouseCanvasPosition();
		if (mouse == null || mouse.getX() < 0 || mouse.getY() < 0)
		{
			return null;
		}
		return mouse;
	}

	private Point tileAnchor(HoverPrediction hover)
	{
		if (hover == null)
		{
			return null;
		}
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return null;
		}
		LocalPoint lp = LocalPoint.fromWorld(wv, hover.getTarget());
		if (lp == null)
		{
			return null;
		}
		return Perspective.localToCanvas(client, lp, hover.getTarget().getPlane(), 0);
	}
}
