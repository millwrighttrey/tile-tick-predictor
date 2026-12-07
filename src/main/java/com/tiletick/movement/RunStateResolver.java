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
package com.tiletick.movement;

/**
 * Decides whether the next walk click will run or walk, from raw game values.
 * Kept free of RuneLite types so the decision table is unit-testable.
 *
 * <p>Inputs:
 * <ul>
 *   <li>{@code runToggled} - the run orb state (VarPlayer 173 == 1).</li>
 *   <li>{@code ctrlInvertMode} - the "Ctrl-click to toggle run" game setting
 *       (Varbit 13132): 0 never, 1 walk-to-run only, 2 run-to-walk only, 3 always.</li>
 *   <li>{@code ctrlHeld} - whether Ctrl is currently held.</li>
 *   <li>{@code energyHundredths} - run energy in 1/100 of a percent; at zero the
 *       game refuses to run regardless of the orb.</li>
 * </ul>
 */
public final class RunStateResolver
{
	public static final int CTRL_NEVER = 0;
	public static final int CTRL_WALK_TO_RUN = 1;
	public static final int CTRL_RUN_TO_WALK = 2;
	public static final int CTRL_ALWAYS = 3;

	private RunStateResolver()
	{
	}

	public static boolean willRun(MovementMode mode, boolean runToggled, int ctrlInvertMode, boolean ctrlHeld, int energyHundredths)
	{
		switch (mode)
		{
			case RUN:
				return true;
			case WALK:
				return false;
			case AUTO:
			default:
				return autoDetect(runToggled, ctrlInvertMode, ctrlHeld, energyHundredths);
		}
	}

	static boolean autoDetect(boolean runToggled, int ctrlInvertMode, boolean ctrlHeld, int energyHundredths)
	{
		boolean run = runToggled;
		if (ctrlHeld)
		{
			switch (ctrlInvertMode)
			{
				case CTRL_WALK_TO_RUN:
					run = true;
					break;
				case CTRL_RUN_TO_WALK:
					run = false;
					break;
				case CTRL_ALWAYS:
					run = !runToggled;
					break;
				case CTRL_NEVER:
				default:
					break;
			}
		}
		return run && energyHundredths > 0;
	}
}
