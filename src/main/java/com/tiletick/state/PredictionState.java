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
package com.tiletick.state;

import com.tiletick.movement.MovementRange;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;

/**
 * The one state object every overlay renders from. Replaced wholesale on the
 * client thread; overlays only read it. Any field may be null when that
 * feature has nothing to show.
 */
@Value
@With
public class PredictionState
{
	public static final PredictionState EMPTY = new PredictionState(null, null, null, null, -1, false);

	@Nullable
	HoverPrediction hover;
	/** The journey from the last movement click. */
	@Nullable
	TrackedDestination tracked;
	/** The locked actor, independent of whatever was clicked. */
	@Nullable
	TrackedDestination locked;
	@Nullable
	MovementRange range;
	/** Plane the range was computed on, so the overlay can reject stale data. */
	int rangePlane;
	/** Whether the player is currently set to run (after Ctrl and energy rules). */
	boolean running;
}
