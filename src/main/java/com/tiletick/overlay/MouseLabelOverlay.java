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
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/** The compact tick count that follows the cursor while a tile is hovered. */
public class MouseLabelOverlay extends Overlay
{
	private static final int OFFSET_X = 14;
	private static final int OFFSET_Y = 4;

	private final Client client;
	private final TileTickPredictorPlugin plugin;
	private final TileTickPredictorConfig config;

	@Inject
	MouseLabelOverlay(Client client, TileTickPredictorPlugin plugin, TileTickPredictorConfig config)
	{
		super(plugin);
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setMovable(false);
		setSnappable(false);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showMouseLabel())
		{
			return null;
		}
		PredictionState state = plugin.getState();
		HoverPrediction hover = state.getHover();
		if (hover == null || TickText.hoverSuppressed(state, config))
		{
			return null;
		}
		TickText.Label label = TickText.forHover(hover, config);
		if (label == null)
		{
			return null;
		}
		Point mouse = client.getMouseCanvasPosition();
		if (mouse == null || mouse.getX() < 0 || mouse.getY() < 0)
		{
			return null;
		}
		graphics.setFont(FontManager.getRunescapeBoldFont());
		int x = mouse.getX() + OFFSET_X;
		int y = mouse.getY() + OFFSET_Y;
		int width = graphics.getFontMetrics().stringWidth(label.text);
		if (x + width > client.getCanvasWidth())
		{
			x = mouse.getX() - OFFSET_X - width;
		}
		OverlayUtil.renderTextLocation(graphics, new Point(x, y), label.text, label.color);
		return null;
	}
}
