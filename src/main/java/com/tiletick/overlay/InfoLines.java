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
import com.tiletick.movement.TickEstimate;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.PredictionState;
import com.tiletick.state.TrackedDestination;
import java.awt.Color;
import java.util.Locale;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/**
 * Builds the read-out panel content. Both the floating and the fixed overlay
 * call this, so the text is defined exactly once.
 */
final class InfoLines
{
	static final int PANEL_WIDTH = 150;

	private static final Color WARN = new Color(255, 170, 0);
	private static final Color BAD = new Color(255, 80, 80);
	private static final Color MUTED = new Color(190, 190, 190);
	private static final Color GOOD = new Color(120, 255, 120);

	private InfoLines()
	{
	}

	/** @return true when at least one line was added. */
	static boolean fill(PanelComponent panel, PredictionState state, TileTickPredictorConfig config)
	{
		panel.getChildren().clear();
		boolean any = false;

		HoverPrediction hover = state.getHover();
		if (hover != null)
		{
			any = true;
			addHover(panel, hover, config);
		}

		TrackedDestination locked = state.getLocked();
		if (locked != null)
		{
			any = true;
			addTracked(panel, locked, config, "Locked on");
		}

		TrackedDestination tracked = state.getTracked();
		if (tracked != null)
		{
			any = true;
			addTracked(panel, tracked, config, "Tracking");
		}
		return any;
	}

	private static void addHover(PanelComponent panel, HoverPrediction hover, TileTickPredictorConfig config)
	{
		panel.getChildren().add(TitleComponent.builder().text("Tile Tick").color(Color.WHITE).build());
		if (hover.getTargetName() != null && !hover.getTargetName().isEmpty())
		{
			line(panel, "Target", hover.getTargetName(), MUTED);
		}

		boolean running = hover.isRunning();
		TickEstimate est = hover.getEstimate();
		Color active = config.activeColor();

		if (config.showReachability())
		{
			switch (hover.getStatus())
			{
				case AT_DESTINATION:
					line(panel, "Status", "You are here", MUTED);
					break;
				case NEAREST_TILE:
					line(panel, "Status", "Stops " + hover.getShortfall() + " away", WARN);
					break;
				case TRUNCATED:
					line(panel, "Status", "Too many turns", WARN);
					break;
				case UNREACHABLE:
					line(panel, "Status", "Unreachable", BAD);
					break;
				case DIFFERENT_PLANE:
					line(panel, "Status", "Other level", BAD);
					break;
				case REACHABLE:
				default:
					break;
			}
		}

		if (hover.movesPlayer())
		{
			if (config.showRunTicks())
			{
				line(panel, "Run", ticks(est.getRunTicks()), running ? active : Color.WHITE);
			}
			if (config.showWalkTicks())
			{
				line(panel, "Walk", ticks(est.getWalkTicks()), running ? Color.WHITE : active);
			}
			if (config.showDistance())
			{
				line(panel, "Distance", est.getSteps() + (est.getSteps() == 1 ? " tile" : " tiles"), Color.WHITE);
			}
			if (config.showSeconds())
			{
				line(panel, "Time", seconds(est.seconds(running)), Color.WHITE);
			}
		}

		if (hover.getAttackRange() > 0)
		{
			line(panel, "Attack range", hover.getAttackRange() + (hover.getAttackRange() == 1 ? " tile" : " tiles"), MUTED);
		}

		if (config.showCoordinates())
		{
			line(panel, "Tile", coords(hover.getTarget()), MUTED);
			if (!hover.reachesTarget() && hover.movesPlayer())
			{
				line(panel, "Stops at", coords(hover.getEndpoint()), MUTED);
			}
		}
	}

	private static void addTracked(PanelComponent panel, TrackedDestination tracked, TileTickPredictorConfig config, String title)
	{
		panel.getChildren().add(TitleComponent.builder().text(title).color(Color.WHITE).build());
		if (tracked.getTargetName() != null && !tracked.getTargetName().isEmpty())
		{
			line(panel, "Target", tracked.getTargetName(), MUTED);
		}

		if (tracked.isFollow())
		{
			line(panel, tracked.isArrived() ? "In range" : "To range", ticks(tracked.remainingTicks()), tracked.isArrived() ? GOOD : Color.WHITE);
			if (tracked.getAttackRange() > 0)
			{
				line(panel, "Attack range", tracked.getAttackRange() + (tracked.getAttackRange() == 1 ? " tile" : " tiles"), MUTED);
			}
			return;
		}
		if (tracked.isArrived())
		{
			int observed = tracked.observedArrivalTicks();
			int predicted = tracked.predictedTicks();
			Color color = observed == predicted ? GOOD : WARN;
			line(panel, "Arrived", ticks(observed) + " (est " + predicted + ")", color);
			line(panel, "Elapsed", ticks(tracked.getTicksElapsed()), MUTED);
			return;
		}

		line(panel, "Remaining", ticks(tracked.remainingTicks()) + " est", Color.WHITE);
		line(panel, "Moving", ticks(tracked.getTicksMoving()), MUTED);
		line(panel, "Elapsed", ticks(tracked.getTicksElapsed()), MUTED);
		line(panel, "Predicted", ticks(tracked.predictedTicks()), MUTED);
		if (tracked.hasMismatch())
		{
			line(panel, "Game dest", coords(tracked.getGameDestination()), WARN);
		}
		if (config.showCoordinates())
		{
			line(panel, "Target", coords(tracked.getTarget()), MUTED);
		}
	}

	private static void line(PanelComponent panel, String left, String right, Color rightColor)
	{
		panel.getChildren().add(LineComponent.builder()
			.left(left)
			.right(right)
			.rightColor(rightColor)
			.build());
	}

	static String ticks(int n)
	{
		return n + (n == 1 ? " tick" : " ticks");
	}

	static String seconds(double s)
	{
		return String.format(Locale.ROOT, "%.1fs", s);
	}

	static String coords(net.runelite.api.coords.WorldPoint p)
	{
		if (p == null)
		{
			return "?";
		}
		String s = p.getX() + ", " + p.getY();
		return p.getPlane() == 0 ? s : s + " L" + p.getPlane();
	}
}
