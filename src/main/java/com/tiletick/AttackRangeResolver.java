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

import com.tiletick.movement.AttackRangeTable;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ParamID;
import net.runelite.api.StructComposition;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Works out how far the player can attack from right now: equipped weapon
 * name plus the selected combat style (read the way the Attack Styles plugin
 * reads it, through the weapon-styles enum and style structs).
 *
 * <p>Client thread only.
 */
@Slf4j
final class AttackRangeResolver
{
	private final Client client;

	AttackRangeResolver(Client client)
	{
		this.client = client;
	}

	int currentRange()
	{
		String weapon = equippedWeaponName();
		AttackRangeTable.StyleFamily family = styleFamily();
		return AttackRangeTable.range(weapon, family);
	}

	String equippedWeaponName()
	{
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		if (worn == null)
		{
			return null;
		}
		Item weapon = worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		if (weapon == null || weapon.getId() <= 0)
		{
			return null;
		}
		ItemComposition comp = client.getItemDefinition(weapon.getId());
		return comp == null ? null : comp.getName();
	}

	AttackRangeTable.StyleFamily styleFamily()
	{
		int weaponType = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
		int styleIndex = client.getVarpValue(VarPlayerID.COM_MODE);
		String styleName = styleName(weaponType, styleIndex);
		if (styleName == null)
		{
			return AttackRangeTable.StyleFamily.MELEE;
		}
		String s = styleName.toLowerCase(Locale.ROOT);
		if (s.contains("longrange"))
		{
			return AttackRangeTable.StyleFamily.RANGED_LONGRANGE;
		}
		if (s.contains("rang"))
		{
			return AttackRangeTable.StyleFamily.RANGED;
		}
		if (s.contains("cast"))
		{
			return AttackRangeTable.StyleFamily.MAGIC;
		}
		return AttackRangeTable.StyleFamily.MELEE;
	}

	/** Name of the selected style ("Accurate", "Rapid", "Longrange", "Casting", ...) or null. */
	private String styleName(int weaponType, int styleIndex)
	{
		EnumComposition weaponStyles = client.getEnum(EnumID.WEAPON_STYLES);
		if (weaponStyles == null)
		{
			return null;
		}
		int styleEnumId = weaponStyles.getIntValue(weaponType);
		if (styleEnumId == -1)
		{
			return null;
		}
		EnumComposition styleEnum = client.getEnum(styleEnumId);
		if (styleEnum == null)
		{
			return null;
		}
		int[] structs = styleEnum.getIntVals();
		if (styleIndex < 0 || styleIndex >= structs.length)
		{
			return null;
		}
		StructComposition struct = client.getStructComposition(structs[styleIndex]);
		return struct == null ? null : struct.getStringValue(ParamID.ATTACK_STYLE_NAME);
	}
}
