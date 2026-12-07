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

import java.util.Locale;

/**
 * Attack range of the equipped weapon, from its name and combat style.
 * Pure so the table can be unit tested; the plugin supplies the inputs.
 *
 * <p>Ranges follow the OSRS wiki "Attack range" article: melee 1, halberds 2,
 * darts 3, knives and thrown axes 4, blowpipe 5, shortbows and crossbows 7,
 * ballistae and chinchompas 9, longbows 9, the long-range bows 10, spells
 * and powered staves 10. Long-range ranged style adds 2 up to a cap of 10.
 * Anything unrecognised in a ranged style is treated as 7, in a magic style
 * as 10, and otherwise as melee 1.
 */
public final class AttackRangeTable
{
	public enum StyleFamily
	{
		MELEE,
		RANGED,
		RANGED_LONGRANGE,
		MAGIC
	}

	public static final int MELEE = 1;
	public static final int HALBERD = 2;
	public static final int DART = 3;
	public static final int KNIFE = 4;
	public static final int BLOWPIPE = 5;
	public static final int SHORTBOW = 7;
	public static final int LONGBOW = 9;
	public static final int LONG_RANGE_BOW = 10;
	public static final int MAGIC = 10;
	public static final int MAX = 10;
	public static final int LONGRANGE_BONUS = 2;

	private AttackRangeTable()
	{
	}

	/**
	 * @param weaponName equipped weapon name, or null when unarmed
	 * @param family     the combat style family currently selected
	 */
	public static int range(String weaponName, StyleFamily family)
	{
		String name = weaponName == null ? "" : weaponName.toLowerCase(Locale.ROOT);
		switch (family)
		{
			case MAGIC:
				return MAGIC;
			case RANGED:
				return rangedBase(name);
			case RANGED_LONGRANGE:
				return Math.min(MAX, rangedBase(name) + LONGRANGE_BONUS);
			case MELEE:
			default:
				return meleeRange(name);
		}
	}

	static int meleeRange(String name)
	{
		if (name.contains("halberd"))
		{
			return HALBERD;
		}
		return MELEE;
	}

	static int rangedBase(String name)
	{
		if (name.contains("salamander"))
		{
			return MELEE;
		}
		if (name.contains("dart"))
		{
			return DART;
		}
		if (name.contains("knife") || name.contains("thrownaxe") || name.contains("throwing axe") || name.contains("atlatl"))
		{
			return KNIFE;
		}
		if (name.contains("blowpipe"))
		{
			return BLOWPIPE;
		}
		if (name.contains("chinchompa") || name.contains("ballista"))
		{
			return LONGBOW;
		}
		if (name.contains("twisted bow") || name.contains("dark bow") || name.contains("crystal bow")
			|| name.contains("faerdhinen") || name.contains("venator bow") || name.contains("craw's bow")
			|| name.contains("webweaver"))
		{
			return LONG_RANGE_BOW;
		}
		if (name.contains("longbow") || name.contains("comp ogre bow") || name.contains("seercull")
			|| name.contains("3rd age bow"))
		{
			return LONGBOW;
		}
		if (name.contains("karil") || name.contains("zaryte"))
		{
			return 8;
		}
		return SHORTBOW;
	}
}
