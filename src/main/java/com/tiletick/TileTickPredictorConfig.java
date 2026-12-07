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
package com.tiletick;

import com.tiletick.movement.MovementMode;
import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(TileTickPredictorConfig.GROUP)
public interface TileTickPredictorConfig extends Config
{
	String GROUP = "tiletickpredictor";

	@ConfigSection(
		name = "Estimates",
		description = "Which numbers the read-out shows",
		position = 0
	)
	String estimatesSection = "estimates";

	@ConfigSection(
		name = "Read-out",
		description = "Where and how the tick read-out is drawn",
		position = 1
	)
	String readoutSection = "readout";

	@ConfigSection(
		name = "Path",
		description = "Drawing the predicted route on the ground",
		position = 2
	)
	String pathSection = "path";

	@ConfigSection(
		name = "Movement range",
		description = "Tiles reachable within N run ticks",
		position = 3
	)
	String rangeSection = "range";

	@ConfigSection(
		name = "Destination tracking",
		description = "Follow a clicked destination until arrival",
		position = 4
	)
	String trackingSection = "tracking";

	// ----- Estimates -----

	@ConfigItem(
		keyName = "movementMode",
		name = "Movement mode",
		description = "Auto-detect reads the run orb, Ctrl-click setting and run energy. The other two force the headline estimate.",
		section = estimatesSection,
		position = 0
	)
	default MovementMode movementMode()
	{
		return MovementMode.AUTO;
	}

	@ConfigItem(
		keyName = "showRunTicks",
		name = "Show run ticks",
		description = "Show the running tick estimate",
		section = estimatesSection,
		position = 1
	)
	default boolean showRunTicks()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showWalkTicks",
		name = "Show walk ticks",
		description = "Show the walking tick estimate",
		section = estimatesSection,
		position = 2
	)
	default boolean showWalkTicks()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showSeconds",
		name = "Show seconds",
		description = "Show the travel time in seconds for the active movement mode (0.6 s per tick)",
		section = estimatesSection,
		position = 3
	)
	default boolean showSeconds()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showDistance",
		name = "Show distance",
		description = "Show the length of the actual route in tiles",
		section = estimatesSection,
		position = 4
	)
	default boolean showDistance()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCoordinates",
		name = "Show coordinates",
		description = "Show the world coordinates of the hovered tile",
		section = estimatesSection,
		position = 5
	)
	default boolean showCoordinates()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showReachability",
		name = "Show reachability",
		description = "Show a status line when the tile is unreachable, on another level, or the game would stop short",
		section = estimatesSection,
		position = 6
	)
	default boolean showReachability()
	{
		return true;
	}

	// ----- Read-out -----

	@ConfigItem(
		keyName = "placement",
		name = "Placement",
		description = "Beside the cursor, floating above the hovered tile, or a fixed panel you can drag",
		section = readoutSection,
		position = 0
	)
	default OverlayPlacement placement()
	{
		return OverlayPlacement.MOUSE;
	}

	@ConfigItem(
		keyName = "hideWhenIdle",
		name = "Hide when not hovering",
		description = "Fixed panel only: hide the panel when no tile is hovered and nothing is being tracked",
		section = readoutSection,
		position = 1
	)
	default boolean hideWhenIdle()
	{
		return true;
	}

	@ConfigItem(
		keyName = "activeColor",
		name = "Active mode colour",
		description = "Colour of the tick count for the movement mode that will actually be used",
		section = readoutSection,
		position = 2
	)
	default Color activeColor()
	{
		return new Color(0, 255, 0);
	}

	// ----- Path -----

	@ConfigItem(
		keyName = "showPath",
		name = "Show path",
		description = "Draw the predicted route from the player to the hovered tile",
		section = pathSection,
		position = 0
	)
	default boolean showPath()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "runPathColor",
		name = "Running route",
		description = "Route colour when the player would run",
		section = pathSection,
		position = 1
	)
	default Color runPathColor()
	{
		return new Color(0, 255, 0, 90);
	}

	@Alpha
	@ConfigItem(
		keyName = "walkPathColor",
		name = "Walking route",
		description = "Route colour when the player would walk",
		section = pathSection,
		position = 2
	)
	default Color walkPathColor()
	{
		return new Color(0, 128, 255, 90);
	}

	@Alpha
	@ConfigItem(
		keyName = "destinationColor",
		name = "Destination",
		description = "Colour of the hovered tile when it can be reached",
		section = pathSection,
		position = 3
	)
	default Color destinationColor()
	{
		return new Color(255, 255, 0, 140);
	}

	@Alpha
	@ConfigItem(
		keyName = "unreachableColor",
		name = "Unreachable",
		description = "Colour of the hovered tile when it cannot be reached",
		section = pathSection,
		position = 4
	)
	default Color unreachableColor()
	{
		return new Color(255, 0, 0, 140);
	}

	@Range(min = 1, max = 4)
	@ConfigItem(
		keyName = "pathStrokeWidth",
		name = "Route border width",
		description = "Border width of route tiles",
		section = pathSection,
		position = 5
	)
	@Units(Units.PIXELS)
	default int pathStrokeWidth()
	{
		return 1;
	}

	// ----- Movement range -----

	@ConfigItem(
		keyName = "showMovementRange",
		name = "Show movement range",
		description = "Highlight every tile reachable within the configured number of run ticks",
		section = rangeSection,
		position = 0
	)
	default boolean showMovementRange()
	{
		return false;
	}

	@Range(min = 1, max = 5)
	@ConfigItem(
		keyName = "maxRangeTicks",
		name = "Range in run ticks",
		description = "How many run ticks of movement to highlight (1-3 use their own colours; further rings reuse the third)",
		section = rangeSection,
		position = 1
	)
	@Units(Units.TICKS)
	default int maxRangeTicks()
	{
		return 2;
	}

	@Alpha
	@ConfigItem(
		keyName = "rangeTier1Color",
		name = "1 tick",
		description = "Tiles reachable in one run tick",
		section = rangeSection,
		position = 2
	)
	default Color rangeTier1Color()
	{
		return new Color(0, 255, 128, 60);
	}

	@Alpha
	@ConfigItem(
		keyName = "rangeTier2Color",
		name = "2 ticks",
		description = "Tiles reachable in two run ticks",
		section = rangeSection,
		position = 3
	)
	default Color rangeTier2Color()
	{
		return new Color(255, 200, 0, 50);
	}

	@Alpha
	@ConfigItem(
		keyName = "rangeTier3Color",
		name = "3+ ticks",
		description = "Tiles reachable in three or more run ticks",
		section = rangeSection,
		position = 4
	)
	default Color rangeTier3Color()
	{
		return new Color(255, 80, 0, 40);
	}

	// ----- Tracking -----

	@ConfigItem(
		keyName = "trackDestination",
		name = "Track clicked destination",
		description = "After a Walk here click, keep showing remaining ticks, elapsed ticks and arrival",
		section = trackingSection,
		position = 0
	)
	default boolean trackDestination()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showTrackingPath",
		name = "Draw remaining route",
		description = "Draw the remaining route to the tracked destination on the ground",
		section = trackingSection,
		position = 1
	)
	default boolean showTrackingPath()
	{
		return true;
	}

	@Range(min = 1, max = 20)
	@ConfigItem(
		keyName = "arrivalLingerTicks",
		name = "Show arrival for",
		description = "How long the arrival summary stays on screen",
		section = trackingSection,
		position = 2
	)
	@Units(Units.TICKS)
	default int arrivalLingerTicks()
	{
		return 5;
	}
}
