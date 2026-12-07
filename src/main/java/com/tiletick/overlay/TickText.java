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

import com.tiletick.LabelFormat;
import com.tiletick.TileTickPredictorConfig;
import com.tiletick.movement.TickEstimate;
import com.tiletick.state.HoverPrediction;
import com.tiletick.state.PredictionState;
import com.tiletick.state.TrackedDestination;
import java.awt.Color;
import java.util.Locale;
import javax.annotation.Nullable;

/**
 * Text and colour for the compact labels. Shared by the cursor label and the
 * countdown so both say the same thing about the same journey.
 */
final class TickText
{
	static final Color WARN = new Color(255, 170, 0);
	static final Color BAD = new Color(255, 80, 80);
	static final Color DONE = new Color(120, 255, 120);

	/** A label with its colour. */
	static final class Label
	{
		final String text;
		final Color color;

		Label(String text, Color color)
		{
			this.text = text;
			this.color = color;
		}
	}

	private TickText()
	{
	}

	/** True while a clicked journey is in progress and the hover should step aside. */
	static boolean hoverSuppressed(PredictionState state, TileTickPredictorConfig config)
	{
		TrackedDestination tracked = state.getTracked();
		return config.hideHoverWhileMoving() && tracked != null && !tracked.isArrived();
	}

	@Nullable
	static Label forHover(HoverPrediction hover, TileTickPredictorConfig config)
	{
		switch (hover.getStatus())
		{
			case AT_DESTINATION:
				return null;
			case UNREACHABLE:
			case DIFFERENT_PLANE:
				return new Label("X", BAD);
			case NEAREST_TILE:
			case TRUNCATED:
				return new Label(format(hover.getEstimate(), hover.isRunning(), config.labelFormat()), WARN);
			case REACHABLE:
			default:
				return new Label(format(hover.getEstimate(), hover.isRunning(), config.labelFormat()), config.activeColor());
		}
	}

	static Label forCountdown(TrackedDestination tracked, TileTickPredictorConfig config)
	{
		Color base = tracked.isLocked() ? config.lockColor() : config.activeColor();
		if (tracked.isArrived())
		{
			return new Label("0", tracked.isLocked() ? base : DONE);
		}
		Color color = tracked.hasMismatch() ? WARN : base;
		return new Label(format(tracked.getRemainingEstimate(), tracked.isRunning(), config.labelFormat()), color);
	}

	static String format(TickEstimate estimate, boolean running, LabelFormat format)
	{
		int ticks = estimate.ticks(running);
		switch (format)
		{
			case TICKS:
				return Integer.toString(ticks);
			case TICKS_AND_SECONDS:
				return ticks + "t " + String.format(Locale.ROOT, "%.1fs", estimate.seconds(running));
			case TICKS_SHORT:
			default:
				return ticks + "t";
		}
	}
}
